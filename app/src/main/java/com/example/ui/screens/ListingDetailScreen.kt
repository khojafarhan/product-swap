package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Listing
import com.example.data.ListingPhotoImage
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.GiveawayAmber
import com.example.ui.theme.GiveawayAmberSoft
import com.example.ui.theme.MintSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    listing: Listing?,
    currentUserId: String,
    myActiveListings: List<Listing>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSendRequest: (
        listing: Listing,
        offeredListingId: String,
        offeredItemTitle: String,
        message: String,
        onCreated: (String) -> Unit
    ) -> Unit,
    onRequestCreated: (String) -> Unit,
    onMarkCompleted: (String) -> Unit,
    onDeleteListing: (String) -> Unit
) {
    if (listing == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Item not found", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Back to Marketplace") }
            }
        }
        return
    }

    val isOwner = listing.ownerId == currentUserId
    val type = listing.listingTypeEnum()
    val status = listing.statusEnum()
    var showRequestSheet by remember { mutableStateOf(false) }

    if (showRequestSheet) {
        RequestProposalSheet(
            listing = listing,
            myActiveListings = myActiveListings.filter { it.id != listing.id },
            isSubmitting = isSubmitting,
            onSubmit = { offeredId, offeredTitle, message ->
                onSendRequest(listing, offeredId, offeredTitle, message) { reqId ->
                    showRequestSheet = false
                    onRequestCreated(reqId)
                }
            },
            onDismiss = { showRequestSheet = false }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isOwner) {
                        if (status != ListingStatus.COMPLETED) {
                            Button(
                                onClick = { onMarkCompleted(listing.id) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("mark_listing_completed_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mark Completed")
                            }
                        }
                        OutlinedButton(
                            onClick = { onDeleteListing(listing.id) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DangerRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("delete_listing_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete listing")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remove")
                        }
                    } else if (status == ListingStatus.ACTIVE) {
                        Button(
                            onClick = { showRequestSheet = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (type == ListingType.FREE) GiveawayAmber else ForestGreen,
                                contentColor = CrispWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("primary_request_button")
                        ) {
                            Icon(
                                imageVector = if (type == ListingType.FREE) Icons.Rounded.CardGiftcard else Icons.Rounded.SwapHoriz,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (type == ListingType.FREE) "Request Free Item" else "Send Swap Request",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "This item is currently ${status.label.lowercase()}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // Photo Gallery with Overlay Back Button
            val photoCount = listing.photos.size.coerceAtLeast(1)
            val pagerState = rememberPagerState(pageCount = { photoCount })

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    ListingPhotoImage(
                        photoRef = listing.photos.getOrNull(page),
                        category = listing.categoryEnum(),
                        contentDescription = "${listing.title} photo ${page + 1}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(12.dp)
                        .align(Alignment.TopStart)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(DarkCharcoal.copy(alpha = 0.65f))
                        .testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = CrispWhite
                    )
                }

                ListingTypeBadge(
                    listingType = type,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(14.dp)
                        .align(Alignment.TopEnd)
                )

                if (photoCount > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(DarkCharcoal.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repeat(photoCount) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == idx) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (pagerState.currentPage == idx) CrispWhite
                                        else CrispWhite.copy(alpha = 0.45f)
                                    )
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Category & Condition pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(999.dp), color = MintSurface) {
                        Text(
                            text = listing.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = listing.conditionEnum().label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${listing.area}, Belgaum · Posted ${formatRelativeTime(listing.createdAt)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Swap Preferences OR Free Giveaway highlight card
                if (type == ListingType.SWAP) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MintSurface),
                        border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    tint = ForestGreen
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Looking to Swap For",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ForestGreen
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = listing.wantedItem.ifBlank { "Open to swap proposals" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkCharcoal
                            )
                            if (listing.flexibleExchange) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Flexible exchange: Owner is also open to other reasonable swap offers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ForestGreen
                                )
                            }
                        }
                    }
                } else {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = GiveawayAmberSoft),
                        border = BorderStroke(1.dp, GiveawayAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = GiveawayAmber,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "100% FREE Giveaway",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkCharcoal
                                )
                                Text(
                                    text = "No money needed. Request this item and coordinate pickup in ${listing.area}, Belgaum.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkCharcoal.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                // Description Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "About this item",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = listing.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Owner Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserInitialsAvatar(name = listing.ownerName, size = 46.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isOwner) "${listing.ownerName} (You)" else listing.ownerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Belgaum Swaps Neighbor · ${listing.area}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestProposalSheet(
    listing: Listing,
    myActiveListings: List<Listing>,
    isSubmitting: Boolean,
    onSubmit: (offeredListingId: String, offeredItemTitle: String, message: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isSwap = listing.listingTypeEnum() == ListingType.SWAP

    var selectedOfferedListing by remember { mutableStateOf<Listing?>(myActiveListings.firstOrNull()) }
    var customOfferTitle by remember { mutableStateOf("") }
    var useCustomOffer by remember { mutableStateOf(myActiveListings.isEmpty()) }
    var message by remember {
        mutableStateOf(
            if (isSwap) "Hi ${listing.ownerName}, I'd love to swap for your ${listing.title}! Let's chat."
            else "Hi ${listing.ownerName}, I can really use your ${listing.title}. Happy to pick it up in ${listing.area}!"
        )
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isSwap) "Propose a Swap" else "Request Free Giveaway",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (isSwap) {
                    "Offer one of your items in exchange for \"${listing.title}\"."
                } else {
                    "Send a polite pickup note to ${listing.ownerName} in ${listing.area}."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isSwap) {
                if (myActiveListings.isNotEmpty()) {
                    Text(
                        text = "Choose one of your items to offer:",
                        style = MaterialTheme.typography.titleSmall
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(myActiveListings, key = { it.id }) { myItem ->
                            val selected = !useCustomOffer && selectedOfferedListing?.id == myItem.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        useCustomOffer = false
                                        selectedOfferedListing = myItem
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MintSurface else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) ForestGreen else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = myItem.categoryEnum().icon,
                                        contentDescription = null,
                                        tint = ForestGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = myItem.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${myItem.conditionEnum().label} · ${myItem.area}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { useCustomOffer = true },
                                shape = RoundedCornerShape(12.dp),
                                color = if (useCustomOffer) MintSurface else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    if (useCustomOffer) 2.dp else 1.dp,
                                    if (useCustomOffer) ForestGreen else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Text(
                                    text = "+ Offer a different item not listed yet",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ForestGreen,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                if (useCustomOffer) {
                    OutlinedTextField(
                        value = customOfferTitle,
                        onValueChange = { if (it.length <= 120) customOfferTitle = it },
                        label = { Text("Item you are offering *") },
                        placeholder = { Text("e.g., Hero Sprint 26T Bicycle") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ForestGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_offer_input")
                    )
                }
            }

            OutlinedTextField(
                value = message,
                onValueChange = { if (it.length <= 500) message = it },
                label = { Text(if (isSwap) "Message to Owner *" else "Pickup Note *") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ForestGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_message_input")
            )

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val offeredId = if (isSwap && !useCustomOffer) selectedOfferedListing?.id.orEmpty() else ""
                    val offeredTitle = when {
                        !isSwap -> ""
                        useCustomOffer -> customOfferTitle.trim()
                        else -> selectedOfferedListing?.title.orEmpty()
                    }
                    when {
                        isSwap && offeredTitle.length < 2 ->
                            errorText = "Please choose or type an item to offer in exchange."
                        message.trim().isEmpty() ->
                            errorText = "Please write a short message."
                        else -> {
                            errorText = null
                            onSubmit(offeredId, offeredTitle, message.trim())
                        }
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSwap) ForestGreen else GiveawayAmber,
                    contentColor = CrispWhite
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_request_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = CrispWhite,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isSwap) "Send Swap Request" else "Send Free Request",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
