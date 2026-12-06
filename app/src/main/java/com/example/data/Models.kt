package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ListingCategory(
    val displayName: String,
    val shortLabel: String,
    val icon: ImageVector
) {
    MOBILES_ELECTRONICS("Mobiles & Electronics", "Mobiles", Icons.Rounded.PhoneAndroid),
    LAPTOPS_COMPUTERS("Laptops & Computers", "Laptops", Icons.Rounded.LaptopMac),
    FURNITURE("Furniture", "Furniture", Icons.Rounded.Chair),
    HOME_APPLIANCES("Home Appliances", "Appliances", Icons.Rounded.Kitchen),
    CLOTHES_SHOES("Clothes & Shoes", "Fashion", Icons.Rounded.Checkroom),
    BOOKS_EDUCATION("Books & Education", "Books", Icons.Rounded.MenuBook),
    TOYS_BABY("Toys & Baby Products", "Toys & Baby", Icons.Rounded.ChildCare),
    BICYCLES_SPORTS("Bicycles & Sports", "Cycles", Icons.Rounded.DirectionsBike),
    KITCHEN_ITEMS("Kitchen Items", "Kitchen", Icons.Rounded.SoupKitchen),
    TOOLS_HARDWARE("Tools & Hardware", "Tools", Icons.Rounded.Build),
    VEHICLES_ACCESSORIES("Vehicles & Accessories", "Vehicles", Icons.Rounded.DirectionsCar),
    OTHER_ITEMS("Other Items", "Other", Icons.Rounded.Category);

    companion object {
        fun fromDisplayName(raw: String): ListingCategory =
            entries.firstOrNull { it.displayName == raw } ?: OTHER_ITEMS
    }
}

enum class ItemCondition(val label: String) {
    NEW("New"),
    LIKE_NEW("Like New"),
    GOOD("Good"),
    USED("Used");

    companion object {
        fun fromRaw(raw: String): ItemCondition =
            entries.firstOrNull { it.name == raw } ?: GOOD
    }
}

enum class ListingType(val label: String) {
    SWAP("Available for Swap"),
    FREE("Give Away FREE");

    companion object {
        fun fromRaw(raw: String): ListingType =
            entries.firstOrNull { it.name == raw } ?: SWAP
    }
}

enum class ListingStatus(val label: String) {
    ACTIVE("Available"),
    RESERVED("Reserved"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): ListingStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class SwapRequestStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    REJECTED("Declined"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): SwapRequestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

object BelgaumAreas {
    const val ALL_BELGAUM = "All Belgaum"
    val neighborhoods: List<String> = listOf(
        "Tilakwadi",
        "Shahapur",
        "Camp",
        "Vadgaon",
        "Hindwadi",
        "Sadashiv Nagar",
        "Hanuman Nagar",
        "Bhagya Nagar",
        "Udyambag",
        "Angol",
        "Khasbag",
        "Mahantesh Nagar",
        "Nehru Nagar",
        "Bauxite Road",
        "Club Road",
        "Shivabasava Nagar"
    )
    val filterOptions: List<String> = listOf(ALL_BELGAUM) + neighborhoods
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val belgaumArea: String = "Tilakwadi",
    val bio: String = "",
    val photoUrl: String = "",
    val swapsCompleted: Long = 0L,
    val itemsGivenFree: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Listing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = ListingCategory.OTHER_ITEMS.displayName,
    val condition: String = ItemCondition.GOOD.name,
    val area: String = "Tilakwadi",
    val city: String = "Belgaum",
    val listingType: String = ListingType.SWAP.name,
    val wantedItem: String = "",
    val flexibleExchange: Boolean = true,
    val photos: List<String> = emptyList(),
    val status: String = ListingStatus.ACTIVE.name,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun conditionEnum(): ItemCondition = ItemCondition.fromRaw(condition)
    fun listingTypeEnum(): ListingType = ListingType.fromRaw(listingType)
    fun statusEnum(): ListingStatus = ListingStatus.fromRaw(status)
    fun categoryEnum(): ListingCategory = ListingCategory.fromDisplayName(category)
}

@Keep
@IgnoreExtraProperties
data class SwapRequest(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingCategory: String = "",
    val listingArea: String = "",
    val listingPhoto: String = "",
    val requestType: String = ListingType.SWAP.name,
    val ownerId: String = "",
    val ownerName: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val participantIds: List<String> = emptyList(),
    val offeredListingId: String = "",
    val offeredItemTitle: String = "",
    val message: String = "",
    val status: String = SwapRequestStatus.PENDING.name,
    val ownerConfirmed: Boolean = false,
    val requesterConfirmed: Boolean = false,
    val lastMessageText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun requestTypeEnum(): ListingType = ListingType.fromRaw(requestType)
    fun statusEnum(): SwapRequestStatus = SwapRequestStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val participantIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val requestId: String = "",
    val listingTitle: String = "",
    val type: String = "SWAP_REQUEST",
    val title: String = "",
    val body: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
