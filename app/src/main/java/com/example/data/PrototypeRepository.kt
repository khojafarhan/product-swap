package com.example.data

import com.google.firebase.Timestamp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

class PrototypeRepository(
    val currentUserId: String = DEMO_USER_ID
) {
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun pastTimestamp(minutesAgo: Long): Timestamp {
        val ms = System.currentTimeMillis() - (minutesAgo * 60_000L)
        return Timestamp(Date(ms))
    }

    private val _profile = MutableStateFlow(
        UserProfile(
            id = currentUserId,
            userId = currentUserId,
            displayName = "Farhan K.",
            belgaumArea = "Tilakwadi",
            bio = "Swapping gadgets, books & eco-friendly gear across Belgaum.",
            photoUrl = "",
            swapsCompleted = 4L,
            itemsGivenFree = 3L,
            createdAt = pastTimestamp(43_200),
            updatedAt = pastTimestamp(60)
        )
    )

    private val _listings = MutableStateFlow(seedListings())
    private val _requests = MutableStateFlow(seedRequests())
    private val _messagesByRequest = MutableStateFlow(seedMessages())
    private val _notifications = MutableStateFlow(seedNotifications())

    fun observeUserProfile(): Flow<UserProfile?> = _profile

    fun observePublicListings(): Flow<List<Listing>> = _listings

    fun observeSwapRequests(): Flow<List<SwapRequest>> = _requests

    fun observeNotifications(): Flow<List<AppNotification>> = _notifications

    fun observeChatMessages(requestId: String): Flow<List<ChatMessage>> =
        _messagesByRequest.map { it[requestId].orEmpty() }

    fun updateUserProfile(displayName: String, belgaumArea: String, bio: String): Result<Unit> {
        val cleanName = displayName.trim().take(60)
        val cleanArea = belgaumArea.trim().take(60)
        if (cleanName.isEmpty() || cleanArea.isEmpty()) {
            return Result.failure(IllegalArgumentException("Name and area are required"))
        }
        _profile.update {
            it.copy(
                displayName = cleanName,
                belgaumArea = cleanArea,
                bio = bio.trim().take(240),
                updatedAt = Timestamp.now()
            )
        }
        return Result.success(Unit)
    }

    fun createListing(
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
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        val cleanWanted = if (listingType == ListingType.SWAP) wantedItem.trim() else ""
        if (cleanTitle.length < 2) return Result.failure(IllegalArgumentException("Item name is too short"))
        if (cleanDesc.length < 5) return Result.failure(IllegalArgumentException("Description is too short"))
        if (listingType == ListingType.SWAP && cleanWanted.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter what you want in exchange"))
        }

        val id = "listing_${UUID.randomUUID().toString().take(8)}"
        val now = Timestamp.now()
        val item = Listing(
            id = id,
            ownerId = currentUserId,
            ownerName = ownerName.ifBlank { _profile.value.displayName },
            title = cleanTitle,
            description = cleanDesc,
            category = category.displayName,
            condition = condition.name,
            area = area.trim(),
            city = "Belgaum",
            listingType = listingType.name,
            wantedItem = cleanWanted,
            flexibleExchange = if (listingType == ListingType.SWAP) flexibleExchange else false,
            photos = photos.take(5),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = now,
            updatedAt = now
        )
        _listings.update { listOf(item) + it }
        return Result.success(id)
    }

    fun updateListingStatus(listingId: String, status: ListingStatus): Result<Unit> {
        _listings.update { list ->
            list.map { if (it.id == listingId) it.copy(status = status.name, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    fun deleteListing(listingId: String): Result<Unit> {
        _listings.update { list -> list.filterNot { it.id == listingId } }
        return Result.success(Unit)
    }

    fun createSwapOrFreeRequest(
        listing: Listing,
        requesterName: String,
        offeredListingId: String,
        offeredItemTitle: String,
        message: String
    ): Result<String> {
        val cleanMsg = message.trim()
        if (cleanMsg.isEmpty()) return Result.failure(IllegalArgumentException("Please write a message"))
        val type = listing.listingTypeEnum()
        if (type == ListingType.SWAP && offeredItemTitle.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Please select or enter an item to offer"))
        }

        val reqId = "req_${UUID.randomUUID().toString().take(8)}"
        val now = Timestamp.now()
        val safeRequester = requesterName.ifBlank { _profile.value.displayName }

        val newReq = SwapRequest(
            id = reqId,
            listingId = listing.id,
            listingTitle = listing.title,
            listingCategory = listing.category,
            listingArea = listing.area,
            listingPhoto = listing.photos.firstOrNull().orEmpty(),
            requestType = type.name,
            ownerId = listing.ownerId,
            ownerName = listing.ownerName,
            requesterId = currentUserId,
            requesterName = safeRequester,
            participantIds = listOf(listing.ownerId, currentUserId),
            offeredListingId = offeredListingId,
            offeredItemTitle = if (type == ListingType.SWAP) offeredItemTitle.trim() else "",
            message = cleanMsg,
            status = SwapRequestStatus.PENDING.name,
            ownerConfirmed = false,
            requesterConfirmed = false,
            lastMessageText = cleanMsg,
            createdAt = now,
            updatedAt = now
        )

        val initialMsg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            requestId = reqId,
            senderId = currentUserId,
            senderName = safeRequester,
            text = cleanMsg,
            participantIds = newReq.participantIds,
            createdAt = now
        )

        _requests.update { listOf(newReq) + it }
        _messagesByRequest.update { current ->
            current + (reqId to listOf(initialMsg))
        }

        // Simulate a friendly Belgaum neighbor response in prototype mode so the flow is testable end-to-end
        backgroundScope.launch {
            delay(1_100L)
            val replyText = if (type == ListingType.SWAP) {
                "Namaste $safeRequester! Your ${offeredItemTitle.trim()} sounds great. I am near ${listing.area}, shall we meet this evening?"
            } else {
                "Hi $safeRequester! Happy to share this with you. You can pick it up near ${listing.area} anytime after 5 PM."
            }
            val replyMsg = ChatMessage(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                requestId = reqId,
                senderId = listing.ownerId,
                senderName = listing.ownerName,
                text = replyText,
                participantIds = newReq.participantIds,
                createdAt = Timestamp.now()
            )
            _messagesByRequest.update { map ->
                val existing = map[reqId].orEmpty()
                map + (reqId to (existing + replyMsg))
            }
            _requests.update { reqs ->
                reqs.map { r ->
                    if (r.id == reqId && r.statusEnum() == SwapRequestStatus.PENDING) {
                        r.copy(
                            status = SwapRequestStatus.ACCEPTED.name,
                            lastMessageText = replyText,
                            updatedAt = Timestamp.now()
                        )
                    } else r
                }
            }
            pushLocalNotification(
                actorId = listing.ownerId,
                actorName = listing.ownerName,
                requestId = reqId,
                listingTitle = listing.title,
                type = "ACCEPTED",
                title = "${listing.ownerName} accepted your request!",
                body = replyText
            )
        }

        return Result.success(reqId)
    }

    fun respondToRequest(request: SwapRequest, accept: Boolean): Result<Unit> {
        val nextStatus = if (accept) SwapRequestStatus.ACCEPTED else SwapRequestStatus.REJECTED
        _requests.update { list ->
            list.map {
                if (it.id == request.id) it.copy(status = nextStatus.name, updatedAt = Timestamp.now())
                else it
            }
        }
        if (accept) {
            updateListingStatus(request.listingId, ListingStatus.RESERVED)
        }
        return Result.success(Unit)
    }

    fun cancelRequest(request: SwapRequest): Result<Unit> {
        _requests.update { list ->
            list.map {
                if (it.id == request.id) it.copy(status = SwapRequestStatus.CANCELLED.name, updatedAt = Timestamp.now())
                else it
            }
        }
        return Result.success(Unit)
    }

    fun confirmExchange(request: SwapRequest, markCompletedByOwner: Boolean): Result<Boolean> {
        val isOwner = request.ownerId == currentUserId
        val willComplete = if (isOwner) {
            markCompletedByOwner || request.requesterConfirmed
        } else {
            true // In prototype mode, neighbor confirms automatically right alongside you
        }
        val nextStatus = if (willComplete) SwapRequestStatus.COMPLETED.name else SwapRequestStatus.ACCEPTED.name

        _requests.update { list ->
            list.map { r ->
                if (r.id == request.id) {
                    r.copy(
                        ownerConfirmed = if (isOwner || willComplete) true else r.ownerConfirmed,
                        requesterConfirmed = if (!isOwner || willComplete) true else r.requesterConfirmed,
                        status = nextStatus,
                        updatedAt = Timestamp.now()
                    )
                } else r
            }
        }

        if (willComplete) {
            updateListingStatus(request.listingId, ListingStatus.COMPLETED)
            _profile.update { p ->
                if (request.requestTypeEnum() == ListingType.FREE && isOwner) {
                    p.copy(itemsGivenFree = p.itemsGivenFree + 1L, updatedAt = Timestamp.now())
                } else {
                    p.copy(swapsCompleted = p.swapsCompleted + 1L, updatedAt = Timestamp.now())
                }
            }
            pushLocalNotification(
                actorId = if (isOwner) request.requesterId else request.ownerId,
                actorName = if (isOwner) request.requesterName else request.ownerName,
                requestId = request.id,
                listingTitle = request.listingTitle,
                type = "COMPLETED",
                title = "Exchange Completed!",
                body = "Your Belgaum Swaps handoff for ${request.listingTitle} is complete."
            )
        }
        return Result.success(willComplete)
    }

    fun sendChatMessage(request: SwapRequest, senderName: String, text: String): Result<Unit> {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
        val now = Timestamp.now()
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            requestId = request.id,
            senderId = currentUserId,
            senderName = senderName.ifBlank { _profile.value.displayName },
            text = cleanText,
            participantIds = request.participantIds,
            createdAt = now
        )
        _messagesByRequest.update { map ->
            map + (request.id to (map[request.id].orEmpty() + msg))
        }
        _requests.update { list ->
            list.map { r ->
                if (r.id == request.id) r.copy(lastMessageText = cleanText, updatedAt = now) else r
            }
        }

        // Friendly prototype auto-reply from the Belgaum neighbor
        val counterpartyId = if (request.ownerId == currentUserId) request.requesterId else request.ownerId
        val counterpartyName = if (request.ownerId == currentUserId) request.requesterName else request.ownerName
        if (request.statusEnum() in listOf(SwapRequestStatus.PENDING, SwapRequestStatus.ACCEPTED)) {
            backgroundScope.launch {
                delay(900L)
                val replies = listOf(
                    "Sounds perfect! Let's meet near RPD Cross in ${request.listingArea}.",
                    "Great, I will bring it along around 5:30 PM. See you in ${request.listingArea}!",
                    "Works for me! Once we meet and check the item, let's tap Confirm Exchange."
                )
                val replyText = replies[(cleanText.length) % replies.size]
                val reply = ChatMessage(
                    id = "msg_${UUID.randomUUID().toString().take(8)}",
                    requestId = request.id,
                    senderId = counterpartyId,
                    senderName = counterpartyName,
                    text = replyText,
                    participantIds = request.participantIds,
                    createdAt = Timestamp.now()
                )
                _messagesByRequest.update { map ->
                    map + (request.id to (map[request.id].orEmpty() + reply))
                }
                _requests.update { list ->
                    list.map { r ->
                        if (r.id == request.id) r.copy(lastMessageText = replyText, updatedAt = Timestamp.now())
                        else r
                    }
                }
            }
        }
        return Result.success(Unit)
    }

    fun markNotificationRead(notificationId: String) {
        _notifications.update { list ->
            list.map { if (it.id == notificationId) it.copy(read = true) else it }
        }
    }

    fun markAllNotificationsRead() {
        _notifications.update { list -> list.map { it.copy(read = true) } }
    }

    private fun pushLocalNotification(
        actorId: String,
        actorName: String,
        requestId: String,
        listingTitle: String,
        type: String,
        title: String,
        body: String
    ) {
        val notif = AppNotification(
            id = "notif_${UUID.randomUUID().toString().take(8)}",
            recipientId = currentUserId,
            actorId = actorId,
            actorName = actorName,
            requestId = requestId,
            listingTitle = listingTitle,
            type = type,
            title = title,
            body = body,
            read = false,
            createdAt = Timestamp.now()
        )
        _notifications.update { listOf(notif) + it }
    }

    private fun seedListings(): List<Listing> = listOf(
        Listing(
            id = "demo_bicycle_1",
            ownerId = "neighbor_sneha",
            ownerName = "Sneha Patil",
            title = "Hero Sprint 26T Geared Bicycle",
            description = "21-speed hybrid bicycle with front suspension, disc brakes, and rear carrier. Serviced last month near Shahapur Cycle Mart. Rides smoothly for morning rides on Club Road.",
            category = ListingCategory.BICYCLES_SPORTS.displayName,
            condition = ItemCondition.LIKE_NEW.name,
            area = "Shahapur",
            city = "Belgaum",
            listingType = ListingType.SWAP.name,
            wantedItem = "Android Smartphone or Tablet",
            flexibleExchange = true,
            photos = listOf("res://bicycle"),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(22),
            updatedAt = pastTimestamp(22)
        ),
        Listing(
            id = "demo_phone_mine",
            ownerId = currentUserId,
            ownerName = "Farhan K.",
            title = "Samsung Galaxy S21 FE 5G",
            description = "Clean 128GB Graphite edition with original box, braided cable, and matte case. Zero scratches on display. Looking to exchange for a geared bicycle in Belgaum.",
            category = ListingCategory.MOBILES_ELECTRONICS.displayName,
            condition = ItemCondition.LIKE_NEW.name,
            area = "Tilakwadi",
            city = "Belgaum",
            listingType = ListingType.SWAP.name,
            wantedItem = "Geared Mountain / Hybrid Bicycle",
            flexibleExchange = true,
            photos = listOf("res://phone"),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(48),
            updatedAt = pastTimestamp(48)
        ),
        Listing(
            id = "demo_free_books",
            ownerId = "neighbor_prashant",
            ownerName = "Prashant Desai",
            title = "VTU Engineering & GATE Books Set",
            description = "Complete set of 12 Computer Science & Mathematics reference books in clean condition with minimal highlights. Giving away FREE to any college student in Belgaum.",
            category = ListingCategory.BOOKS_EDUCATION.displayName,
            condition = ItemCondition.GOOD.name,
            area = "Sadashiv Nagar",
            city = "Belgaum",
            listingType = ListingType.FREE.name,
            wantedItem = "",
            flexibleExchange = false,
            photos = emptyList(),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(75),
            updatedAt = pastTimestamp(75)
        ),
        Listing(
            id = "demo_study_table",
            ownerId = "neighbor_ananya",
            ownerName = "Ananya Joshi",
            title = "Solid Teakwood Study Desk",
            description = "Sturdy 4ft x 2ft wooden study desk with side drawer and keyboard tray. Ideal for work-from-home or student room. Located near 2nd Gate, Tilakwadi.",
            category = ListingCategory.FURNITURE.displayName,
            condition = ItemCondition.GOOD.name,
            area = "Tilakwadi",
            city = "Belgaum",
            listingType = ListingType.SWAP.name,
            wantedItem = "Cordless Drill Kit or Microwave Oven",
            flexibleExchange = true,
            photos = emptyList(),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(140),
            updatedAt = pastTimestamp(140)
        ),
        Listing(
            id = "demo_free_stroller",
            ownerId = "neighbor_meera",
            ownerName = "Meera Kulkarni",
            title = "Foldable Baby Stroller & Soft Toys",
            description = "Lightweight foldable baby stroller with safety harness plus a clean basket of washed plush toys. Our toddler outgrew it—happy to pass it on FREE to a Belgaum family.",
            category = ListingCategory.TOYS_BABY.displayName,
            condition = ItemCondition.LIKE_NEW.name,
            area = "Hindwadi",
            city = "Belgaum",
            listingType = ListingType.FREE.name,
            wantedItem = "",
            flexibleExchange = false,
            photos = emptyList(),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(195),
            updatedAt = pastTimestamp(195)
        ),
        Listing(
            id = "demo_laptop_swap",
            ownerId = "neighbor_vikram",
            ownerName = "Vikram Naik",
            title = "HP Pavilion 14 Laptop + Cooling Pad",
            description = "Core i5 10th Gen, 8GB RAM, 512GB SSD, fresh battery installed recently. Great for students and coding. Looking to swap for an iPad or DSLR camera.",
            category = ListingCategory.LAPTOPS_COMPUTERS.displayName,
            condition = ItemCondition.GOOD.name,
            area = "Camp",
            city = "Belgaum",
            listingType = ListingType.SWAP.name,
            wantedItem = "Tablet / iPad or DSLR Camera",
            flexibleExchange = true,
            photos = emptyList(),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(260),
            updatedAt = pastTimestamp(260)
        ),
        Listing(
            id = "demo_free_kitchen",
            ownerId = "neighbor_sunita",
            ownerName = "Sunita Angadi",
            title = "Stainless Steel Tiffin & Spice Box Set",
            description = "Unused 4-tier stainless steel lunch carrier and classic masala dabba. Extra kitchenware from home shifting in Vadgaon—free for pickup.",
            category = ListingCategory.KITCHEN_ITEMS.displayName,
            condition = ItemCondition.NEW.name,
            area = "Vadgaon",
            city = "Belgaum",
            listingType = ListingType.FREE.name,
            wantedItem = "",
            flexibleExchange = false,
            photos = emptyList(),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(340),
            updatedAt = pastTimestamp(340)
        ),
        Listing(
            id = "demo_drill_mine",
            ownerId = currentUserId,
            ownerName = "Farhan K.",
            title = "Bosch Home Tool & Drill Kit (40 pcs)",
            description = "Compact home DIY kit with hammer, screwdrivers, measuring tape, and corded drill in carry case. Rarely used.",
            category = ListingCategory.TOOLS_HARDWARE.displayName,
            condition = ItemCondition.LIKE_NEW.name,
            area = "Tilakwadi",
            city = "Belgaum",
            listingType = ListingType.SWAP.name,
            wantedItem = "Wooden Study Desk or Bookshelf",
            flexibleExchange = true,
            photos = emptyList(),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(420),
            updatedAt = pastTimestamp(420)
        ),
        Listing(
            id = "demo_mixer_swap",
            ownerId = "neighbor_kavita",
            ownerName = "Kavita Chougule",
            title = "Philips 750W Mixer Grinder (3 Jars)",
            description = "Working cleanly with all 3 stainless steel jars and lids. Upgrading to a food processor so willing to swap for indoor plants, induction stove, or wall shelf.",
            category = ListingCategory.HOME_APPLIANCES.displayName,
            condition = ItemCondition.GOOD.name,
            area = "Hanuman Nagar",
            city = "Belgaum",
            listingType = ListingType.SWAP.name,
            wantedItem = "Induction Cooktop or Wall Shelf",
            flexibleExchange = true,
            photos = emptyList(),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(510),
            updatedAt = pastTimestamp(510)
        ),
        Listing(
            id = "demo_free_jackets",
            ownerId = "neighbor_irfan",
            ownerName = "Irfan Mulla",
            title = "Warm Winter Hoodies & Jackets (Size M/L)",
            description = "3 freshly washed winter hoodies and a windcheater jacket ideal for Belgaum chilly mornings. Giving away FREE to anyone who needs them.",
            category = ListingCategory.CLOTHES_SHOES.displayName,
            condition = ItemCondition.GOOD.name,
            area = "Udyambag",
            city = "Belgaum",
            listingType = ListingType.FREE.name,
            wantedItem = "",
            flexibleExchange = false,
            photos = emptyList(),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(680),
            updatedAt = pastTimestamp(680)
        ),
        Listing(
            id = "demo_helmet_swap",
            ownerId = "neighbor_rohan",
            ownerName = "Rohan Gokhale",
            title = "Studds Full-Face Helmet + Riding Gloves",
            description = "ISI-certified matte black helmet (Size L) with clear anti-scratch visor and padded riding gloves. Looking to trade for a backpack or dumbbells.",
            category = ListingCategory.VEHICLES_ACCESSORIES.displayName,
            condition = ItemCondition.LIKE_NEW.name,
            area = "Bhagya Nagar",
            city = "Belgaum",
            listingType = ListingType.SWAP.name,
            wantedItem = "Travel Backpack or Fitness Dumbbells",
            flexibleExchange = true,
            photos = emptyList(),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(890),
            updatedAt = pastTimestamp(890)
        ),
        Listing(
            id = "demo_free_plants",
            ownerId = "neighbor_deepa",
            ownerName = "Deepa Hegde",
            title = "Potted Money Plants & Ceramic Planters",
            description = "4 healthy indoor money plant saplings in terracotta pots from our balcony garden near Club Road. Free for fellow plant lovers in Belgaum!",
            category = ListingCategory.OTHER_ITEMS.displayName,
            condition = ItemCondition.NEW.name,
            area = "Club Road",
            city = "Belgaum",
            listingType = ListingType.FREE.name,
            wantedItem = "",
            flexibleExchange = false,
            photos = emptyList(),
            status = ListingStatus.ACTIVE.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(1_050),
            updatedAt = pastTimestamp(1_050)
        ),
        Listing(
            id = "demo_bookshelf_mine_free",
            ownerId = currentUserId,
            ownerName = "Farhan K.",
            title = "Compact Tabletop Wooden Bookshelf",
            description = "Neat 2-tier wooden desktop organizer for novels and notebooks. Giving away free in Tilakwadi.",
            category = ListingCategory.FURNITURE.displayName,
            condition = ItemCondition.GOOD.name,
            area = "Tilakwadi",
            city = "Belgaum",
            listingType = ListingType.FREE.name,
            wantedItem = "",
            flexibleExchange = false,
            photos = emptyList(),
            status = ListingStatus.RESERVED.name,
            visibility = "PUBLIC",
            createdAt = pastTimestamp(1_320),
            updatedAt = pastTimestamp(90)
        )
    )

    private fun seedRequests(): List<SwapRequest> = listOf(
        SwapRequest(
            id = "demo_req_incoming_swap",
            listingId = "demo_phone_mine",
            listingTitle = "Samsung Galaxy S21 FE 5G",
            listingCategory = ListingCategory.MOBILES_ELECTRONICS.displayName,
            listingArea = "Tilakwadi",
            listingPhoto = "res://phone",
            requestType = ListingType.SWAP.name,
            ownerId = currentUserId,
            ownerName = "Farhan K.",
            requesterId = "neighbor_sneha",
            requesterName = "Sneha Patil",
            participantIds = listOf(currentUserId, "neighbor_sneha"),
            offeredListingId = "demo_bicycle_1",
            offeredItemTitle = "Hero Sprint 26T Geared Bicycle",
            message = "Hi Farhan! I listed my Hero Sprint 26T geared bicycle in Shahapur and I'm looking for a Samsung phone. Would love to swap!",
            status = SwapRequestStatus.PENDING.name,
            ownerConfirmed = false,
            requesterConfirmed = false,
            lastMessageText = "Hi Farhan! I listed my Hero Sprint 26T geared bicycle in Shahapur and I'm looking for a Samsung phone. Would love to swap!",
            createdAt = pastTimestamp(18),
            updatedAt = pastTimestamp(18)
        ),
        SwapRequest(
            id = "demo_req_accepted_free",
            listingId = "demo_bookshelf_mine_free",
            listingTitle = "Compact Tabletop Wooden Bookshelf",
            listingCategory = ListingCategory.FURNITURE.displayName,
            listingArea = "Tilakwadi",
            listingPhoto = "",
            requestType = ListingType.FREE.name,
            ownerId = currentUserId,
            ownerName = "Farhan K.",
            requesterId = "neighbor_rohit",
            requesterName = "Rohit Deshpande",
            participantIds = listOf(currentUserId, "neighbor_rohit"),
            offeredListingId = "",
            offeredItemTitle = "",
            message = "Hi! I am a student at Gogte Institute and this bookshelf would be super helpful. Can I pick it up near RPD Cross?",
            status = SwapRequestStatus.ACCEPTED.name,
            ownerConfirmed = false,
            requesterConfirmed = true,
            lastMessageText = "Thank you so much! I can come by RPD Cross at 6 PM today.",
            createdAt = pastTimestamp(110),
            updatedAt = pastTimestamp(35)
        ),
        SwapRequest(
            id = "demo_req_sent_swap",
            listingId = "demo_study_table",
            listingTitle = "Solid Teakwood Study Desk",
            listingCategory = ListingCategory.FURNITURE.displayName,
            listingArea = "Tilakwadi",
            listingPhoto = "",
            requestType = ListingType.SWAP.name,
            ownerId = "neighbor_ananya",
            ownerName = "Ananya Joshi",
            requesterId = currentUserId,
            requesterName = "Farhan K.",
            participantIds = listOf("neighbor_ananya", currentUserId),
            offeredListingId = "demo_drill_mine",
            offeredItemTitle = "Bosch Home Tool & Drill Kit (40 pcs)",
            message = "Hi Ananya! Saw you wanted a drill kit—I have a lightly used Bosch 40-piece tool & drill kit in Tilakwadi.",
            status = SwapRequestStatus.ACCEPTED.name,
            ownerConfirmed = true,
            requesterConfirmed = false,
            lastMessageText = "That Bosch drill kit is exactly what we need! Come check out the desk near 2nd Gate.",
            createdAt = pastTimestamp(240),
            updatedAt = pastTimestamp(55)
        )
    )

    private fun seedMessages(): Map<String, List<ChatMessage>> = mapOf(
        "demo_req_incoming_swap" to listOf(
            ChatMessage(
                id = "m_1",
                requestId = "demo_req_incoming_swap",
                senderId = "neighbor_sneha",
                senderName = "Sneha Patil",
                text = "Hi Farhan! I listed my Hero Sprint 26T geared bicycle in Shahapur and I'm looking for a Samsung phone. Would love to swap!",
                participantIds = listOf(currentUserId, "neighbor_sneha"),
                createdAt = pastTimestamp(18)
            )
        ),
        "demo_req_accepted_free" to listOf(
            ChatMessage(
                id = "m_2",
                requestId = "demo_req_accepted_free",
                senderId = "neighbor_rohit",
                senderName = "Rohit Deshpande",
                text = "Hi! I am a student at Gogte Institute and this bookshelf would be super helpful. Can I pick it up near RPD Cross?",
                participantIds = listOf(currentUserId, "neighbor_rohit"),
                createdAt = pastTimestamp(110)
            ),
            ChatMessage(
                id = "m_3",
                requestId = "demo_req_accepted_free",
                senderId = currentUserId,
                senderName = "Farhan K.",
                text = "Sure Rohit! It's yours. Let me know when you're nearby Tilakwadi.",
                participantIds = listOf(currentUserId, "neighbor_rohit"),
                createdAt = pastTimestamp(60)
            ),
            ChatMessage(
                id = "m_4",
                requestId = "demo_req_accepted_free",
                senderId = "neighbor_rohit",
                senderName = "Rohit Deshpande",
                text = "Thank you so much! I can come by RPD Cross at 6 PM today.",
                participantIds = listOf(currentUserId, "neighbor_rohit"),
                createdAt = pastTimestamp(35)
            )
        ),
        "demo_req_sent_swap" to listOf(
            ChatMessage(
                id = "m_5",
                requestId = "demo_req_sent_swap",
                senderId = currentUserId,
                senderName = "Farhan K.",
                text = "Hi Ananya! Saw you wanted a drill kit—I have a lightly used Bosch 40-piece tool & drill kit in Tilakwadi.",
                participantIds = listOf("neighbor_ananya", currentUserId),
                createdAt = pastTimestamp(240)
            ),
            ChatMessage(
                id = "m_6",
                requestId = "demo_req_sent_swap",
                senderId = "neighbor_ananya",
                senderName = "Ananya Joshi",
                text = "That Bosch drill kit is exactly what we need! Come check out the desk near 2nd Gate.",
                participantIds = listOf("neighbor_ananya", currentUserId),
                createdAt = pastTimestamp(55)
            )
        )
    )

    private fun seedNotifications(): List<AppNotification> = listOf(
        AppNotification(
            id = "notif_demo_1",
            recipientId = currentUserId,
            actorId = "neighbor_sneha",
            actorName = "Sneha Patil",
            requestId = "demo_req_incoming_swap",
            listingTitle = "Samsung Galaxy S21 FE 5G",
            type = "SWAP_REQUEST",
            title = "New Swap Offer from Sneha Patil",
            body = "Offered Hero Sprint 26T Geared Bicycle for your Samsung Galaxy S21 FE 5G.",
            read = false,
            createdAt = pastTimestamp(18)
        ),
        AppNotification(
            id = "notif_demo_2",
            recipientId = currentUserId,
            actorId = "neighbor_rohit",
            actorName = "Rohit Deshpande",
            requestId = "demo_req_accepted_free",
            listingTitle = "Compact Tabletop Wooden Bookshelf",
            type = "CONFIRMED",
            title = "Rohit confirmed giveaway pickup",
            body = "Tap to chat or mark the giveaway completed.",
            read = false,
            createdAt = pastTimestamp(35)
        ),
        AppNotification(
            id = "notif_demo_3",
            recipientId = currentUserId,
            actorId = "neighbor_ananya",
            actorName = "Ananya Joshi",
            requestId = "demo_req_sent_swap",
            listingTitle = "Solid Teakwood Study Desk",
            type = "ACCEPTED",
            title = "Swap Accepted by Ananya Joshi",
            body = "Ananya accepted your Bosch Tool Kit offer for the Solid Teakwood Study Desk!",
            read = true,
            createdAt = pastTimestamp(55)
        )
    )

    companion object {
        const val DEMO_USER_ID = "belgaum_member_demo"
    }
}
