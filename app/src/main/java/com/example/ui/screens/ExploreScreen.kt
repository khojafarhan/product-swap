package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.GiveawayAmber
import com.example.ui.theme.MintSurface

@Composable
fun ExploreScreen(
    listingsState: UiState<List<Listing>>,
    selectedArea: String,
    searchQuery: String,
    selectedCategory: ListingCategory?,
    filterType: ExploreFilterType,
    onSelectArea: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (ListingCategory?) -> Unit,
    onSelectFilterType: (ExploreFilterType) -> Unit,
    onOpenListing: (String) -> Unit,
    onOpenAddItem: (ListingType) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAreaSheet by remember { mutableStateOf(false) }

    if (showAreaSheet) {
        AreaSelectorBottomSheet(
            title = "Filter by Belgaum Locality",
            areas = BelgaumAreas.filterOptions,
            selectedArea = selectedArea,
            onSelect = onSelectArea,
            onDismiss = { showAreaSheet = false }
        )
    }

    val allListings = (listingsState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(allListings, selectedArea, searchQuery, selectedCategory, filterType) {
        val q = searchQuery.trim().lowercase()
        allListings.filter { item ->
            item.statusEnum() == ListingStatus.ACTIVE &&
                (selectedArea == BelgaumAreas.ALL_BELGAUM || item.area.equals(selectedArea, ignoreCase = true)) &&
                (selectedCategory == null || item.category == selectedCategory.displayName) &&
                when (filterType) {
                    ExploreFilterType.ALL -> true
                    ExploreFilterType.SWAP -> item.listingTypeEnum() == ListingType.SWAP
                    ExploreFilterType.FREE -> item.listingTypeEnum() == ListingType.FREE
                } &&
                (q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.wantedItem.lowercase().contains(q) ||
                    item.category.lowercase().contains(q) ||
                    item.area.lowercase().contains(q))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Search + Filter Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(top = 14.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Explore Belgaum",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { showAreaSheet = true }
                        .testTag("explore_area_chip"),
                    shape = RoundedCornerShape(999.dp),
                    color = MintSurface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "Select area",
                            tint = ForestGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (selectedArea == BelgaumAreas.ALL_BELGAUM) "All Belgaum" else selectedArea,
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestGreen
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = ForestGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyMedium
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
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ForestGreen,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("explore_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Listing Type Filter Pills (All / Swap Only / FREE Only)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExploreFilterType.entries.forEach { tab ->
                    val selected = tab == filterType
                    val activeColor = if (tab == ExploreFilterType.FREE) GiveawayAmber else ForestGreen
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilterType(tab) },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = activeColor,
                            selectedLabelColor = CrispWhite
                        ),
                        modifier = Modifier.testTag("explore_filter_${tab.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 12-Category Horizontal Filter Bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All Categories") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintSurface,
                            selectedLabelColor = ForestGreen
                        )
                    )
                }
                items(ListingCategory.entries) { cat ->
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCategory(if (isSelected) null else cat) },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(cat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintSurface,
                            selectedLabelColor = ForestGreen,
                            selectedLeadingIconColor = ForestGreen
                        )
                    )
                }
            }
        }

        when (listingsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ForestGreen)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = listingsState.message,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        EmptyMarketplaceView(
                            title = "No matching items found",
                            subtitle = "Try clearing filters or post an item for Belgaum neighbors to discover.",
                            actionLabel = if (filterType == ExploreFilterType.FREE) "Give Away FREE" else "Post an Item",
                            onAction = {
                                onOpenAddItem(
                                    if (filterType == ExploreFilterType.FREE) ListingType.FREE else ListingType.SWAP
                                )
                            }
                        )
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val columns = when {
                            maxWidth >= 840.dp -> 4
                            maxWidth >= 600.dp -> 3
                            else -> 2
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filtered, key = { it.id }) { listing ->
                                ListingCard(
                                    listing = listing,
                                    onClick = { onOpenListing(listing.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
