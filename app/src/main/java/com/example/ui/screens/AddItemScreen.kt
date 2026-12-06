package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BelgaumAreas
import com.example.data.ItemCondition
import com.example.data.ListingCategory
import com.example.data.ListingPhotoImage
import com.example.data.ListingType
import com.example.data.PhotoEncoder
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.GiveawayAmber
import com.example.ui.theme.GiveawayAmberSoft
import com.example.ui.theme.MintSurface
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemScreen(
    initialListingType: ListingType,
    defaultArea: String,
    isSubmitting: Boolean,
    onPublish: (
        title: String,
        description: String,
        category: ListingCategory,
        condition: ItemCondition,
        area: String,
        listingType: ListingType,
        wantedItem: String,
        flexibleExchange: Boolean,
        photos: List<String>,
        onPublished: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var listingType by remember { mutableStateOf(initialListingType) }
    LaunchedEffect(initialListingType) {
        listingType = initialListingType
    }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ListingCategory.MOBILES_ELECTRONICS) }
    var selectedCondition by remember { mutableStateOf(ItemCondition.GOOD) }
    var selectedArea by remember {
        mutableStateOf(
            if (defaultArea in BelgaumAreas.neighborhoods) defaultArea else BelgaumAreas.neighborhoods.first()
        )
    }
    var wantedItem by remember { mutableStateOf("") }
    var flexibleExchange by remember { mutableStateOf(true) }
    var photos by remember { mutableStateOf<List<String>>(emptyList()) }
    var isProcessingPhotos by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showCategorySheet by remember { mutableStateOf(false) }
    var showAreaSheet by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isProcessingPhotos = true
                val remainingSlots = (5 - photos.size).coerceAtLeast(0)
                val encoded = uris.take(remainingSlots).mapNotNull { uri ->
                    PhotoEncoder.encodeUriToDataUrl(context, uri)
                }
                photos = (photos + encoded).take(5)
                isProcessingPhotos = false
            }
        }
    }

    if (showAreaSheet) {
        AreaSelectorBottomSheet(
            title = "Select Item Location in Belgaum",
            areas = BelgaumAreas.neighborhoods,
            selectedArea = selectedArea,
            onSelect = { selectedArea = it },
            onDismiss = { showAreaSheet = false }
        )
    }

    if (showCategorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCategorySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Select Category",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(ListingCategory.entries) { cat ->
                        val isSelected = cat == selectedCategory
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) MintSurface else Color.Transparent)
                                .clickable {
                                    selectedCategory = cat
                                    showCategorySheet = false
                                }
                                .padding(horizontal = 12.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) ForestGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = cat.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) ForestGreen else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = ForestGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Column {
            Text(
                text = "Post an Item",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Share with neighbors across Belgaum — zero money involved.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Listing Type Selector (Swap vs Give Away FREE)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Listing Type",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ListingTypeOptionCard(
                    title = "Available for Swap",
                    subtitle = "Trade for another item",
                    icon = Icons.Rounded.SwapHoriz,
                    selected = listingType == ListingType.SWAP,
                    accentColor = ForestGreen,
                    onClick = { listingType = ListingType.SWAP },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("type_swap_card")
                )
                ListingTypeOptionCard(
                    title = "Give Away FREE",
                    subtitle = "Donate to a neighbor",
                    icon = Icons.Rounded.CardGiftcard,
                    selected = listingType == ListingType.FREE,
                    accentColor = GiveawayAmber,
                    onClick = { listingType = ListingType.FREE },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("type_free_card")
                )
            }
        }

        // Upload up to 5 Photos via Android Photo Picker
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Item Photos",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MintSurface
                    ) {
                        Text(
                            text = "${photos.size} / 5 Photos",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (photos.size < 5) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isProcessingPhotos) {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("upload_photos_button"),
                                shape = RoundedCornerShape(14.dp),
                                color = MintSurface,
                                border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    if (isProcessingPhotos) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = ForestGreen,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AddPhotoAlternate,
                                            contentDescription = "Add photos",
                                            tint = ForestGreen,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Add Photo",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ForestGreen
                                        )
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(photos) { idx, photoRef ->
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            ListingPhotoImage(
                                photoRef = photoRef,
                                category = selectedCategory,
                                contentDescription = "Uploaded photo ${idx + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            IconButton(
                                onClick = {
                                    photos = photos.toMutableList().also { it.removeAt(idx) }
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(DarkCharcoal.copy(alpha = 0.78f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove photo",
                                    tint = CrispWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Item Name
        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 100) title = it },
            label = { Text("Item Name *") },
            placeholder = { Text("e.g., Samsung Galaxy A54, Hero Bicycle, Study Table") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ForestGreen,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("item_name_input")
        )

        // Category & Location selectors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SelectorFieldBox(
                label = "Category *",
                value = selectedCategory.displayName,
                leadingIcon = selectedCategory.icon,
                onClick = { showCategorySheet = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("category_selector_button")
            )
            SelectorFieldBox(
                label = "Belgaum Area *",
                value = selectedArea,
                leadingIcon = Icons.Rounded.LocationOn,
                onClick = { showAreaSheet = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("area_selector_button")
            )
        }

        // Condition selector chips
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Item Condition *",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ItemCondition.entries.forEach { cond ->
                    val isSelected = cond == selectedCondition
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCondition = cond },
                        label = { Text(cond.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreen,
                            selectedLabelColor = CrispWhite
                        ),
                        modifier = Modifier.testTag("condition_chip_${cond.name}")
                    )
                }
            }
        }

        // Description
        OutlinedTextField(
            value = description,
            onValueChange = { if (it.length <= 1000) description = it },
            label = { Text("Description *") },
            placeholder = { Text("Describe item condition, age, accessories included, and pickup landmarks in Belgaum...") },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ForestGreen,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("item_description_input")
        )

        // Conditional Swap Preferences OR Free Giveaway Preview Card
        if (listingType == ListingType.SWAP) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MintSurface),
                border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = ForestGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Swap Preferences",
                            style = MaterialTheme.typography.titleMedium,
                            color = ForestGreen
                        )
                    }
                    OutlinedTextField(
                        value = wantedItem,
                        onValueChange = { if (it.length <= 120) wantedItem = it },
                        label = { Text("What item do you want in exchange? *") },
                        placeholder = { Text("e.g., Mountain Bicycle, Bookshelf, or Laptop Bag") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForestGreen,
                            focusedContainerColor = CrispWhite,
                            unfocusedContainerColor = CrispWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wanted_item_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Flexible Exchange Preferences",
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkCharcoal
                            )
                            Text(
                                text = "Allow Belgaum neighbors to propose other creative swaps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = flexibleExchange,
                            onCheckedChange = { flexibleExchange = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen),
                            modifier = Modifier.testTag("flexible_exchange_switch")
                        )
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = GiveawayAmberSoft),
                border = BorderStroke(1.dp, GiveawayAmber.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ListingTypeBadge(listingType = ListingType.FREE)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Free Community Giveaway",
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkCharcoal
                        )
                        Text(
                            text = "Your item will display a bright FREE badge. Interested neighbors can request pickup and chat with you.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkCharcoal.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        if (validationError != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Button(
            onClick = {
                val err = when {
                    title.trim().length < 2 -> "Please enter an item name (at least 2 characters)."
                    description.trim().length < 5 -> "Please add a short description (at least 5 characters)."
                    listingType == ListingType.SWAP && wantedItem.trim().length < 2 ->
                        "Please specify what item you would like in exchange."
                    else -> null
                }
                if (err != null) {
                    validationError = err
                } else {
                    validationError = null
                    onPublish(
                        title,
                        description,
                        selectedCategory,
                        selectedCondition,
                        selectedArea,
                        listingType,
                        wantedItem,
                        flexibleExchange,
                        photos
                    ) {
                        title = ""
                        description = ""
                        wantedItem = ""
                        photos = emptyList()
                    }
                }
            },
            enabled = !isSubmitting && !isProcessingPhotos,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (listingType == ListingType.FREE) GiveawayAmber else ForestGreen,
                contentColor = CrispWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("publish_listing_button")
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = CrispWhite,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Publishing...", style = MaterialTheme.typography.titleMedium)
            } else {
                Text(
                    text = if (listingType == ListingType.FREE) "Publish FREE Giveaway" else "Publish Swap Listing",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ListingTypeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SelectorFieldBox(
    label: String,
    value: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
