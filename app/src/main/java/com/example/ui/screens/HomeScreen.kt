package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BelgaumAreas
import com.example.data.Listing
import com.example.data.ListingCategory
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.UiState
import com.example.ui.ExploreFilterType
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.GiveawayAmber
import com.example.ui.theme.MintSurface

@Composable
fun HomeScreen(
    listingsState: UiState<List<Listing>>,
    selectedArea: String,
    searchQuery: String,
    unreadNotificationsCount: Int,
    onSelectArea: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onActionSwapItems: () -> Unit,
    onActionGiveAwayFree: () -> Unit,
    onActionExploreItems: (ExploreFilterType, ListingCategory?) -> Unit,
    onOpenListing: (String) -> Unit,
    onOpenAddItem: (ListingType) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAreaSheet by remember { mutableStateOf(false) }

    if (showAreaSheet) {
        AreaSelectorBottomSheet(
            title = "Choose Location in Belgaum",
            areas = BelgaumAreas.filterOptions,
            selectedArea = selectedArea,
            onSelect = onSelectArea,
            onDismiss = { showAreaSheet = false }
        )
    }

    val allListings = (listingsState as? UiState.Success)?.data.orEmpty()
    val activeListings = remember(allListings) {
        allListings.filter { it.statusEnum() == ListingStatus.ACTIVE }
    }
    val searchedListings = remember(activeListings, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) activeListings
        else activeListings.filter {
            it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.category.lowercase().contains(q) ||
                it.area.lowercase().contains(q) ||
                it.wantedItem.lowercase().contains(q)
        }
    }

    val swapListings = remember(searchedListings) {
        searchedListings.filter { it.listingTypeEnum() == ListingType.SWAP }
    }
    val freeListings = remember(searchedListings) {
        searchedListings.filter { it.listingTypeEnum() == ListingType.FREE }
    }
    val nearbyListings = remember(searchedListings, selectedArea) {
        if (selectedArea == BelgaumAreas.ALL_BELGAUM) searchedListings
        else searchedListings.filter { it.area.equals(selectedArea, ignoreCase = true) }
    }
    val categoryCounts = remember(activeListings) {
        activeListings.groupingBy { it.category }.eachCount()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Top Brand Header: Logo, Belgaum Location Selector & Notifications
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BelgaumSwapsLogo(iconSize = 36.dp)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier
                                .testTag("location_selector_button")
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showAreaSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            color = MintSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = stringResource(R.string.cd_location_selector),
                                    tint = ForestGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (selectedArea == BelgaumAreas.ALL_BELGAUM) "Belgaum" else selectedArea,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ForestGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = ForestGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationsCount > 0) {
                                        Badge(containerColor = GiveawayAmber) {
                                            Text(
                                                text = if (unreadNotificationsCount > 9) "9+" else unreadNotificationsCount.toString(),
                                                color = CrispWhite
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search bar: "What are you looking for?"
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = ForestGreen
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ForestGreen,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )
            }
        }

        // 2. Hero Community Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(164.dp),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_belgaum_banner_1796400228973),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        DarkCharcoal.copy(alpha = 0.88f),
                                        DarkCharcoal.copy(alpha = 0.48f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ForestGreen
                        ) {
                            Text(
                                text = "BELGAUM COMMUNITY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CrispWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.headlineSmall,
                            color = CrispWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Zero money. Reuse locally across Belagavi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrispWhite.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // 3. Three Main Action Buttons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeQuickActionCard(
                    title = stringResource(R.string.action_swap_items),
                    subtitle = "Barter locally",
                    icon = Icons.Rounded.SwapHoriz,
                    containerColor = ForestGreen,
                    contentColor = CrispWhite,
                    onClick = onActionSwapItems,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("action_swap_items_button")
                )
                HomeQuickActionCard(
                    title = stringResource(R.string.action_give_away_free),
                    subtitle = "Share kindness",
                    icon = Icons.Rounded.CardGiftcard,
                    containerColor = GiveawayAmber,
                    contentColor = CrispWhite,
                    onClick = onActionGiveAwayFree,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("action_give_away_free_button")
                )
                HomeQuickActionCard(
                    title = stringResource(R.string.action_explore_items),
                    subtitle = "Browse all",
                    icon = Icons.Rounded.Explore,
                    containerColor = DarkCharcoal,
                    contentColor = CrispWhite,
                    onClick = { onActionExploreItems(ExploreFilterType.ALL, null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("action_explore_items_button")
                )
            }
        }

        // 4. Popular Categories
        item {
            Column {
                HomeSectionHeader(
                    title = stringResource(R.string.section_popular_categories),
                    actionLabel = "All 12",
                    onAction = { onActionExploreItems(ExploreFilterType.ALL, null) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ListingCategory.entries) { category ->
                        val count = categoryCounts[category.displayName] ?: 0
                        CategoryQuickTile(
                            category = category,
                            count = count,
                            onClick = { onActionExploreItems(ExploreFilterType.ALL, category) }
                        )
                    }
                }
            }
        }

        // Handle Loading / Error / Empty States cleanly
        when (listingsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ForestGreen)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = listingsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (searchedListings.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            EmptyMarketplaceView(
                                title = if (searchQuery.isNotBlank()) {
                                    "No items matching \"$searchQuery\""
                                } else {
                                    "Be the first to share in Belgaum!"
                                },
                                subtitle = "Post an item to swap with neighbors or give away something useful completely FREE.",
                                actionLabel = "Post First Item",
                                onAction = { onOpenAddItem(ListingType.SWAP) }
                            )
                        }
                    }
                } else {
                    // 5. Recently Added Items
                    item {
                        Column {
                            HomeSectionHeader(
                                title = stringResource(R.string.section_recently_added),
                                actionLabel = "See All",
                                onAction = { onActionExploreItems(ExploreFilterType.ALL, null) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(searchedListings.take(8), key = { "recent_${it.id}" }) { listing ->
                                    ListingCard(
                                        listing = listing,
                                        onClick = { onOpenListing(listing.id) },
                                        modifier = Modifier.width(216.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 6. Items Available for Swapping
                    item {
                        Column {
                            HomeSectionHeader(
                                title = stringResource(R.string.section_available_for_swap),
                                actionLabel = "Browse Swaps",
                                onAction = { onActionExploreItems(ExploreFilterType.SWAP, null) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            if (swapListings.isEmpty()) {
                                InlineEmptyPrompt(
                                    text = "No swap items yet. List something you want to trade!",
                                    buttonLabel = "List for Swap",
                                    onClick = { onOpenAddItem(ListingType.SWAP) }
                                )
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(swapListings.take(8), key = { "swap_${it.id}" }) { listing ->
                                        ListingCard(
                                            listing = listing,
                                            onClick = { onOpenListing(listing.id) },
                                            modifier = Modifier.width(216.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 7. Free Giveaway Items
                    item {
                        Column {
                            HomeSectionHeader(
                                title = stringResource(R.string.section_free_giveaways),
                                actionLabel = "All Free",
                                onAction = { onActionExploreItems(ExploreFilterType.FREE, null) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            if (freeListings.isEmpty()) {
                                InlineEmptyPrompt(
                                    text = "Have unused books, clothes, or kitchen items? Give them away FREE to a neighbor!",
                                    buttonLabel = "Give Away FREE",
                                    onClick = { onOpenAddItem(ListingType.FREE) }
                                )
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(freeListings.take(8), key = { "free_${it.id}" }) { listing ->
                                        ListingCard(
                                            listing = listing,
                                            onClick = { onOpenListing(listing.id) },
                                            modifier = Modifier.width(216.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 8. Nearby Listings in Selected Belgaum Locality
                    item {
                        HomeSectionHeader(
                            title = if (selectedArea == BelgaumAreas.ALL_BELGAUM) {
                                stringResource(R.string.section_nearby_listings)
                            } else {
                                "Nearby in $selectedArea"
                            },
                            actionLabel = "Change Area",
                            onAction = { showAreaSheet = true }
                        )
                    }

                    if (nearbyListings.isEmpty()) {
                        item {
                            InlineEmptyPrompt(
                                text = "No listings in $selectedArea yet. Try switching to All Belgaum or post one!",
                                buttonLabel = "Show All Belgaum",
                                onClick = { onSelectArea(BelgaumAreas.ALL_BELGAUM) }
                            )
                        }
                    } else {
                        val rows = nearbyListings.take(10).chunked(2)
                        items(rows) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { listing ->
                                    ListingCard(
                                        listing = listing,
                                        onClick = { onOpenListing(listing.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(104.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CategoryQuickTile(
    category: ListingCategory,
    count: Int,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("category_tile_${category.name}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MintSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = category.displayName,
                    tint = ForestGreen,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = category.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (count > 0) {
                Text(
                    text = "$count items",
                    style = MaterialTheme.typography.labelSmall,
                    color = ForestGreen
                )
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = ForestGreen
            )
        }
    }
}

@Composable
private fun InlineEmptyPrompt(
    text: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = onClick) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = ForestGreen
                )
            }
        }
    }
}
