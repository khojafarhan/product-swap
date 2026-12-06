package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BelgaumSwapsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    // --- User Profile ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        photoUrl: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user profile write." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Belgaum Member" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "belgaumArea" to "Tilakwadi",
                    "bio" to "Member of the Belgaum Swaps community",
                    "photoUrl" to photoUrl?.take(500),
                    "swapsCompleted" to 0L,
                    "itemsGivenFree" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        belgaumArea: String,
        bio: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user profile update." }
            val cleanName = displayName.trim().take(60)
            val cleanArea = belgaumArea.trim().take(60)
            val cleanBio = bio.trim().take(240)
            require(cleanName.isNotEmpty()) { "Display name is required" }
            require(cleanArea.isNotEmpty()) { "Belgaum locality is required" }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "belgaumArea" to cleanArea,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Marketplace Listings ---

    fun observePublicListings(userId: String): Flow<List<Listing>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Listing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createListing(
        ownerName: String,
        title: String,
        description: String,
        category: ListingCategory,
        condition: ItemCondition,
        area: String,
        listingType: ListingType,
        wantedItem: String,
        flexibleExchange: Boolean,
        photos: List<String>
    ): Result<String> {
        var docPath = "listings"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanArea = area.trim()
            val cleanWanted = if (listingType == ListingType.SWAP) wantedItem.trim() else ""
            val safeOwnerName = ownerName.trim().ifBlank { "Belgaum Member" }.take(60)
            val safePhotos = photos.take(5)

            require(cleanTitle.length in 2..100) { "Item name must be 2 to 100 characters" }
            require(cleanDesc.length in 5..1000) { "Description must be at least 5 characters" }
            require(cleanArea.length in 2..60) { "Please select a Belgaum area" }
            if (listingType == ListingType.SWAP) {
                require(cleanWanted.length in 2..120) {
                    "Please enter what item you want in exchange"
                }
            }

            val docRef = db.collection("listings").document()
            docPath = docRef.path
            val payload = mapOf(
                "ownerId" to uid,
                "ownerName" to safeOwnerName,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "category" to category.displayName,
                "condition" to condition.name,
                "area" to cleanArea,
                "city" to "Belgaum",
                "listingType" to listingType.name,
                "wantedItem" to cleanWanted,
                "flexibleExchange" to (if (listingType == ListingType.SWAP) flexibleExchange else false),
                "photos" to safePhotos,
                "status" to ListingStatus.ACTIVE.name,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListingStatus(listingId: String, status: ListingStatus): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID is required" }
            db.collection("listings").document(listingId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID is required" }
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Swap & Free Giveaway Requests ---

    fun observeSwapRequests(userId: String): Flow<List<SwapRequest>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "swap_requests"
        emitAll(
            db.collection("swap_requests")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SwapRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createSwapOrFreeRequest(
        listing: Listing,
        requesterName: String,
        offeredListingId: String,
        offeredItemTitle: String,
        message: String
    ): Result<String> {
        var docPath = "swap_requests"
        return try {
            val uid = requireUserId()
            require(listing.id.isNotBlank()) { "Listing ID is missing" }
            require(listing.ownerId != uid) { "You cannot request your own listing" }
            val cleanMessage = message.trim().take(500)
            require(cleanMessage.isNotEmpty()) { "Please write a short message" }

            val requestType = listing.listingTypeEnum()
            val cleanOfferedTitle = if (requestType == ListingType.SWAP) {
                offeredItemTitle.trim().take(120)
            } else {
                ""
            }
            if (requestType == ListingType.SWAP) {
                require(cleanOfferedTitle.length >= 2) {
                    "Please select or describe an item to offer in exchange"
                }
            }

            val safeRequester = requesterName.trim().ifBlank { "Belgaum Neighbor" }.take(60)
            val reqRef = db.collection("swap_requests").document()
            docPath = reqRef.path

            val reqPayload = mapOf(
                "listingId" to listing.id,
                "listingTitle" to listing.title.take(100),
                "listingCategory" to listing.category.take(60),
                "listingArea" to listing.area.take(60),
                "listingPhoto" to listing.photos.firstOrNull().orEmpty().take(135_000),
                "requestType" to requestType.name,
                "ownerId" to listing.ownerId,
                "ownerName" to listing.ownerName.ifBlank { "Owner" }.take(60),
                "requesterId" to uid,
                "requesterName" to safeRequester,
                "participantIds" to listOf(listing.ownerId, uid),
                "offeredListingId" to offeredListingId.take(128),
                "offeredItemTitle" to cleanOfferedTitle,
                "message" to cleanMessage,
                "status" to SwapRequestStatus.PENDING.name,
                "ownerConfirmed" to false,
                "requesterConfirmed" to false,
                "lastMessageText" to cleanMessage.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            reqRef.set(reqPayload).await()

            // Create initial message in chat subcollection
            val msgRef = reqRef.collection("messages").document()
            msgRef.set(
                mapOf(
                    "requestId" to reqRef.id,
                    "senderId" to uid,
                    "senderName" to safeRequester,
                    "text" to cleanMessage.take(600),
                    "participantIds" to listOf(listing.ownerId, uid),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Send notification to listing owner
            val notifTitle = if (requestType == ListingType.SWAP) {
                "New Swap Offer"
            } else {
                "New Free Item Request"
            }
            val notifBody = if (requestType == ListingType.SWAP) {
                "$safeRequester offered $cleanOfferedTitle for ${listing.title}"
            } else {
                "$safeRequester requested your free item: ${listing.title}"
            }
            sendNotificationSafe(
                recipientId = listing.ownerId,
                actorId = uid,
                actorName = safeRequester,
                requestId = reqRef.id,
                listingTitle = listing.title,
                type = if (requestType == ListingType.SWAP) "SWAP_REQUEST" else "FREE_REQUEST",
                title = notifTitle,
                body = notifBody
            )

            Result.success(reqRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun respondToRequest(
        request: SwapRequest,
        actorName: String,
        accept: Boolean
    ): Result<Unit> {
        val docPath = "swap_requests/${request.id}"
        return try {
            val uid = requireUserId()
            check(uid == request.ownerId) { "Only the listing owner can respond to this request" }
            val nextStatus = if (accept) SwapRequestStatus.ACCEPTED else SwapRequestStatus.REJECTED

            db.collection("swap_requests").document(request.id).update(
                mapOf(
                    "status" to nextStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (accept) {
                // Mark listing as RESERVED so neighbors know an exchange is in progress
                try {
                    db.collection("listings").document(request.listingId).update(
                        mapOf(
                            "status" to ListingStatus.RESERVED.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.UPDATE, "listings/${request.listingId}")
                }
            }

            val safeActor = actorName.trim().ifBlank { request.ownerName }.take(60)
            sendNotificationSafe(
                recipientId = request.requesterId,
                actorId = uid,
                actorName = safeActor,
                requestId = request.id,
                listingTitle = request.listingTitle,
                type = if (accept) "ACCEPTED" else "REJECTED",
                title = if (accept) "Request Accepted!" else "Request Declined",
                body = if (accept) {
                    "$safeActor accepted your request for ${request.listingTitle}. Chat to arrange meetup in Belgaum."
                } else {
                    "$safeActor declined the request for ${request.listingTitle}."
                }
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelRequest(request: SwapRequest): Result<Unit> {
        val docPath = "swap_requests/${request.id}"
        return try {
            val uid = requireUserId()
            check(uid == request.requesterId) { "Only the requester can cancel this request" }
            db.collection("swap_requests").document(request.id).update(
                mapOf(
                    "status" to SwapRequestStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun confirmExchange(
        request: SwapRequest,
        actorName: String,
        markCompletedByOwner: Boolean = false
    ): Result<Boolean> {
        val docPath = "swap_requests/${request.id}"
        return try {
            val uid = requireUserId()
            val isOwner = uid == request.ownerId
            val isRequester = uid == request.requesterId
            check(isOwner || isRequester) { "Only participants can confirm this exchange" }

            val willComplete = if (isOwner) {
                markCompletedByOwner || request.requesterConfirmed
            } else {
                request.ownerConfirmed
            }
            val nextStatus = if (willComplete) {
                SwapRequestStatus.COMPLETED.name
            } else {
                SwapRequestStatus.ACCEPTED.name
            }

            val updateMap = if (isOwner) {
                mapOf(
                    "ownerConfirmed" to true,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "requesterConfirmed" to true,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            db.collection("swap_requests").document(request.id).update(updateMap).await()

            if (willComplete) {
                if (isOwner) {
                    try {
                        db.collection("listings").document(request.listingId).update(
                            mapOf(
                                "status" to ListingStatus.COMPLETED.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.UPDATE, "listings/${request.listingId}")
                    }
                }
                // Increment current user's profile counter
                val counterField = if (request.requestTypeEnum() == ListingType.FREE && isOwner) {
                    "itemsGivenFree"
                } else {
                    "swapsCompleted"
                }
                try {
                    db.collection("users").document(uid).update(
                        mapOf(
                            counterField to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
                }
            }

            val recipientId = if (isOwner) request.requesterId else request.ownerId
            val safeActor = actorName.trim().ifBlank { "Neighbor" }.take(60)
            sendNotificationSafe(
                recipientId = recipientId,
                actorId = uid,
                actorName = safeActor,
                requestId = request.id,
                listingTitle = request.listingTitle,
                type = if (willComplete) "COMPLETED" else "CONFIRMED",
                title = if (willComplete) "Exchange Completed!" else "Exchange Confirmed",
                body = if (willComplete) {
                    "Transaction for ${request.listingTitle} is now marked completed."
                } else {
                    "$safeActor confirmed the exchange for ${request.listingTitle}. Tap to confirm!"
                }
            )

            Result.success(willComplete)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Negotiation Chat Messages ---

    fun observeChatMessages(requestId: String, userId: String): Flow<List<ChatMessage>> = flow {
        require(requestId.isNotBlank() && userId.isNotBlank()) { "Request ID and User ID required" }
        val path = "swap_requests/$requestId/messages"
        emitAll(
            db.collection("swap_requests")
                .document(requestId)
                .collection("messages")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendChatMessage(
        request: SwapRequest,
        senderName: String,
        text: String
    ): Result<Unit> {
        val path = "swap_requests/${request.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(600)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val safeSender = senderName.trim().ifBlank { "Neighbor" }.take(60)

            val msgRef = db.collection("swap_requests")
                .document(request.id)
                .collection("messages")
                .document()

            msgRef.set(
                mapOf(
                    "requestId" to request.id,
                    "senderId" to uid,
                    "senderName" to safeSender,
                    "text" to cleanText,
                    "participantIds" to request.participantIds,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("swap_requests").document(request.id).update(
                mapOf(
                    "lastMessageText" to cleanText.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val recipientId = if (uid == request.ownerId) request.requesterId else request.ownerId
            sendNotificationSafe(
                recipientId = recipientId,
                actorId = uid,
                actorName = safeSender,
                requestId = request.id,
                listingTitle = request.listingTitle,
                type = "NEW_MESSAGE",
                title = "New message from $safeSender",
                body = cleanText.take(200)
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Notifications ---

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user notification update" }
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(userId: String, unreadIds: List<String>): Result<Unit> {
        val path = "users/$userId/notifications"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user notification update" }
            if (unreadIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unreadIds.take(40).forEach { id ->
                val ref = db.collection("users").document(uid)
                    .collection("notifications").document(id)
                batch.update(ref, mapOf("read" to true))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun sendNotificationSafe(
        recipientId: String,
        actorId: String,
        actorName: String,
        requestId: String,
        listingTitle: String,
        type: String,
        title: String,
        body: String
    ) {
        if (recipientId.isBlank() || recipientId == actorId) return
        val path = "users/$recipientId/notifications"
        try {
            val notifRef = db.collection("users").document(recipientId)
                .collection("notifications").document()
            notifRef.set(
                mapOf(
                    "recipientId" to recipientId,
                    "actorId" to actorId,
                    "actorName" to actorName.take(60),
                    "requestId" to requestId,
                    "listingTitle" to listingTitle.take(100),
                    "type" to type,
                    "title" to title.take(100),
                    "body" to body.take(300),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }
}
