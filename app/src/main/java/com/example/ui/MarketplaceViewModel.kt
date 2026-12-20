package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.BelgaumAreas
import com.example.data.BelgaumSwapsRepository
import com.example.data.ChatMessage
import com.example.data.ItemCondition
import com.example.data.Listing
import com.example.data.ListingCategory
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.SwapRequest
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ExploreFilterType(val label: String) {
    ALL("All"),
    SWAP("Swap Only"),
    FREE("FREE Only")
}

class MarketplaceViewModel(
    private val repository: BelgaumSwapsRepository,
    val currentUserId: String,
    val initialUserName: String,
    val initialUserPhotoUrl: String?
) : ViewModel() {

    private val _selectedArea = MutableStateFlow(BelgaumAreas.ALL_BELGAUM)
    val selectedArea: StateFlow<String> = _selectedArea.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ListingCategory?>(null)
    val selectedCategory: StateFlow<ListingCategory?> = _selectedCategory.asStateFlow()

    private val _exploreFilterType = MutableStateFlow(ExploreFilterType.ALL)
    val exploreFilterType: StateFlow<ExploreFilterType> = _exploreFilterType.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error -> handleStreamError("profile", error) { emit(it) } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val listingsState: StateFlow<UiState<List<Listing>>> =
        repository.observePublicListings(currentUserId)
            .map<List<Listing>, UiState<List<Listing>>> { UiState.Success(it) }
            .catch { error -> handleStreamError("listings", error) { emit(it) } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val swapRequestsState: StateFlow<UiState<List<SwapRequest>>> =
        repository.observeSwapRequests(currentUserId)
            .map<List<SwapRequest>, UiState<List<SwapRequest>>> { UiState.Success(it) }
            .catch { error -> handleStreamError("swap requests", error) { emit(it) } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId)
            .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
            .catch { error -> handleStreamError("notifications", error) { emit(it) } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialUserName, initialUserPhotoUrl)
        }
    }

    fun resolvedDisplayName(): String {
        val profile = (userProfileState.value as? UiState.Success)?.data
        return profile?.displayName?.ifBlank { initialUserName } ?: initialUserName.ifBlank { "Belgaum Member" }
    }

    fun selectArea(area: String) {
        _selectedArea.value = area
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ListingCategory?) {
        _selectedCategory.value = category
    }

    fun selectExploreFilterType(filterType: ExploreFilterType) {
        _exploreFilterType.value = filterType
    }

    fun observeChatMessages(requestId: String): Flow<UiState<List<ChatMessage>>> =
        repository.observeChatMessages(requestId, currentUserId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error -> handleStreamError("chat messages", error) { emit(it) } }

    fun publishListing(
        title: String,
        description: String,
        category: ListingCategory,
        condition: ItemCondition,
        area: String,
        listingType: ListingType,
        wantedItem: String,
        flexibleExchange: Boolean,
        photos: List<String>,
        onSuccess: (String) -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createListing(
                ownerName = resolvedDisplayName(),
                title = title,
                description = description,
                category = category,
                condition = condition,
                area = area,
                listingType = listingType,
                wantedItem = wantedItem,
                flexibleExchange = flexibleExchange,
                photos = photos
            )
            _isSubmitting.value = false
            result.onSuccess { listingId ->
                val label = if (listingType == ListingType.FREE) "Free Giveaway" else "Swap Listing"
                _userMessage.tryEmit("$label published in $area, Belgaum!")
                onSuccess(listingId)
            }.onFailure { err ->
                _userMessage.tryEmit(err.message ?: "Could not publish listing")
            }
        }
    }

    fun markListingCompleted(listingId: String) {
        viewModelScope.launch {
            val result = repository.updateListingStatus(listingId, ListingStatus.COMPLETED)
            result.onSuccess {
                _userMessage.tryEmit("Listing marked as completed")
            }.onFailure { err ->
                _userMessage.tryEmit(err.message ?: "Failed to update listing")
            }
        }
    }

    fun deleteListing(listingId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteListing(listingId)
            result.onSuccess {
                _userMessage.tryEmit("Listing removed")
                onDeleted()
            }.onFailure { err ->
                _userMessage.tryEmit(err.message ?: "Could not remove listing")
            }
        }
    }

    fun sendSwapOrFreeRequest(
        listing: Listing,
        offeredListingId: String,
        offeredItemTitle: String,
        message: String,
        onCreated: (String) -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createSwapOrFreeRequest(
                listing = listing,
                requesterName = resolvedDisplayName(),
                offeredListingId = offeredListingId,
                offeredItemTitle = offeredItemTitle,
                message = message
            )
            _isSubmitting.value = false
            result.onSuccess { reqId ->
                val msg = if (listing.listingTypeEnum() == ListingType.FREE) {
                    "Free item request sent to ${listing.ownerName}!"
                } else {
                    "Swap request sent to ${listing.ownerName}!"
                }
                _userMessage.tryEmit(msg)
                onCreated(reqId)
            }.onFailure { err ->
                _userMessage.tryEmit(err.message ?: "Could not send request")
            }
        }
    }

    fun respondToRequest(request: SwapRequest, accept: Boolean) {
        viewModelScope.launch {
            val result = repository.respondToRequest(request, resolvedDisplayName(), accept)
            result.onSuccess {
                _userMessage.tryEmit(
                    if (accept) "Request accepted! Chat to finalize exchange."
                    else "Request declined"
                )
            }.onFailure { err ->
                _userMessage.tryEmit(err.message ?: "Could not update request")
            }
        }
    }

    fun cancelRequest(request: SwapRequest) {
        viewModelScope.launch {
            val result = repository.cancelRequest(request)
            result.onSuccess {
                _userMessage.tryEmit("Request cancelled")
            }.onFailure { err ->
                _userMessage.tryEmit(err.message ?: "Could not cancel request")
            }
        }
    }

    fun confirmExchange(request: SwapRequest, markCompletedByOwner: Boolean = false) {
        viewModelScope.launch {
            val result = repository.confirmExchange(
                request = request,
                actorName = resolvedDisplayName(),
                markCompletedByOwner = markCompletedByOwner
            )
            result.onSuccess { completed ->
                _userMessage.tryEmit(
                    if (completed) "Transaction marked completed! Thank you for sharing in Belgaum."
                    else "Exchange confirmed! Waiting for the other member to confirm."
                )
            }.onFailure { err ->
                _userMessage.tryEmit(err.message ?: "Could not confirm exchange")
            }
        }
    }

    fun sendChatMessage(request: SwapRequest, text: String, onSent: () -> Unit = {}) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val result = repository.sendChatMessage(request, resolvedDisplayName(), trimmed)
            result.onSuccess {
                onSent()
            }.onFailure { err ->
                _userMessage.tryEmit(err.message ?: "Could not send message")
            }
        }
    }

    fun updateUserProfile(displayName: String, belgaumArea: String, bio: String) {
        viewModelScope.launch {
            val result = repository.updateUserProfile(currentUserId, displayName, belgaumArea, bio)
            result.onSuccess {
                _userMessage.tryEmit("Profile updated")
            }.onFailure { err ->
                _userMessage.tryEmit(err.message ?: "Could not save profile")
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notificationId)
        }
    }

    fun markAllNotificationsRead(notifications: List<AppNotification>) {
        val unreadIds = notifications.filter { !it.read }.map { it.id }.filter { it.isNotBlank() }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(currentUserId, unreadIds)
        }
    }

    private suspend fun <T> handleStreamError(
        label: String,
        error: Throwable,
        emitError: suspend (UiState<T>) -> Unit
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emitError(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
    }

    private companion object {
        const val TAG = "MarketplaceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
