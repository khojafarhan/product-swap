package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.BelgaumAreas
import com.example.data.ChatMessage
import com.example.data.ItemCondition
import com.example.data.Listing
import com.example.data.ListingCategory
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.PrototypeRepository
import com.example.data.SwapRequest
import com.example.data.UiState
import com.example.data.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class ExploreFilterType(val label: String) {
    ALL("All"),
    SWAP("Swap Only"),
    FREE("FREE Only")
}

class MarketplaceViewModel(
    private val repository: PrototypeRepository = PrototypeRepository()
) : ViewModel() {

    val currentUserId: String = repository.currentUserId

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
        repository.observeUserProfile()
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val listingsState: StateFlow<UiState<List<Listing>>> =
        repository.observePublicListings()
            .map<List<Listing>, UiState<List<Listing>>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val swapRequestsState: StateFlow<UiState<List<SwapRequest>>> =
        repository.observeSwapRequests()
            .map<List<SwapRequest>, UiState<List<SwapRequest>>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications()
            .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun resolvedDisplayName(): String {
        val profile = (userProfileState.value as? UiState.Success)?.data
        return profile?.displayName?.ifBlank { "Farhan K." } ?: "Farhan K."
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
        repository.observeChatMessages(requestId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }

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

    fun markListingCompleted(listingId: String) {
        repository.updateListingStatus(listingId, ListingStatus.COMPLETED)
        _userMessage.tryEmit("Listing marked as completed")
    }

    fun deleteListing(listingId: String, onDeleted: () -> Unit = {}) {
        repository.deleteListing(listingId)
        _userMessage.tryEmit("Listing removed")
        onDeleted()
    }

    fun sendSwapOrFreeRequest(
        listing: Listing,
        offeredListingId: String,
        offeredItemTitle: String,
        message: String,
        onCreated: (String) -> Unit
    ) {
        if (_isSubmitting.value) return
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

    fun respondToRequest(request: SwapRequest, accept: Boolean) {
        repository.respondToRequest(request, accept)
        _userMessage.tryEmit(
            if (accept) "Request accepted! Chat to arrange meetup in Belgaum."
            else "Request declined"
        )
    }

    fun cancelRequest(request: SwapRequest) {
        repository.cancelRequest(request)
        _userMessage.tryEmit("Request cancelled")
    }

    fun confirmExchange(request: SwapRequest, markCompletedByOwner: Boolean = false) {
        val result = repository.confirmExchange(request, markCompletedByOwner)
        result.onSuccess { completed ->
            _userMessage.tryEmit(
                if (completed) "Transaction marked completed! Thank you for sharing in Belgaum."
                else "Exchange confirmed!"
            )
        }
    }

    fun sendChatMessage(request: SwapRequest, text: String, onSent: () -> Unit = {}) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val result = repository.sendChatMessage(request, resolvedDisplayName(), trimmed)
        result.onSuccess { onSent() }
    }

    fun updateUserProfile(displayName: String, belgaumArea: String, bio: String) {
        val result = repository.updateUserProfile(displayName, belgaumArea, bio)
        result.onSuccess { _userMessage.tryEmit("Profile updated") }
            .onFailure { _userMessage.tryEmit(it.message ?: "Could not save profile") }
    }

    fun markNotificationRead(notificationId: String) {
        repository.markNotificationRead(notificationId)
    }

    fun markAllNotificationsRead(notifications: List<AppNotification>) {
        if (notifications.any { !it.read }) {
            repository.markAllNotificationsRead()
        }
    }
}
