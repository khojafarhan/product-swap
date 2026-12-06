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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ListingCategory
import com.example.data.ListingPhotoImage
import com.example.data.ListingType
import com.example.data.SwapRequest
import com.example.data.SwapRequestStatus
import com.example.data.UiState
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.MintSurface

@Composable
fun SwapsHubScreen(
    requestsState: UiState<List<SwapRequest>>,
    currentUserId: String,
    onOpenChat: (String) -> Unit,
    onRespond: (SwapRequest, Boolean) -> Unit,
    onExploreItems: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val allRequests = (requestsState as? UiState.Success)?.data.orEmpty()

    val incoming = remember(allRequests, currentUserId) {
        allRequests.filter {
            it.ownerId == currentUserId &&
                it.statusEnum() in listOf(SwapRequestStatus.PENDING, SwapRequestStatus.ACCEPTED)
        }
    }
    val sent = remember(allRequests, currentUserId) {
        allRequests.filter {
            it.requesterId == currentUserId &&
                it.statusEnum() in listOf(SwapRequestStatus.PENDING, SwapRequestStatus.ACCEPTED)
        }
    }
    val history = remember(allRequests) {
        allRequests.filter {
            it.statusEnum() in listOf(
                SwapRequestStatus.COMPLETED,
                SwapRequestStatus.REJECTED,
                SwapRequestStatus.CANCELLED
            )
        }
    }

    val tabs = listOf(
        "Incoming (${incoming.size})",
        "Sent (${sent.size})",
        "History (${history.size})"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(top = 14.dp)
        ) {
            Text(
                text = "Swaps & Requests",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Text(
                text = "Accept offers, chat with Belgaum neighbors & confirm handoffs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = ForestGreen,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = ForestGreen
                    )
                }
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("swaps_tab_$idx")
                    )
                }
            }
        }

        when (requestsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ForestGreen)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    Text(text = requestsState.message, color = MaterialTheme.colorScheme.error)
                }
            }

            is UiState.Success -> {
                val activeList = when (selectedTab) {
                    0 -> incoming
                    1 -> sent
                    else -> history
                }
                if (activeList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        EmptyMarketplaceView(
                            title = when (selectedTab) {
                                0 -> "No incoming requests yet"
                                1 -> "You haven't sent any requests yet"
                                else -> "No completed swaps yet"
                            },
                            subtitle = "Explore items across Belgaum to propose a swap or claim a free giveaway!",
                            actionLabel = "Explore Items",
                            onAction = onExploreItems
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(activeList, key = { it.id }) { req ->
                            SwapRequestCard(
                                request = req,
                                isOwner = req.ownerId == currentUserId,
                                onOpenChat = { onOpenChat(req.id) },
                                onAccept = { onRespond(req, true) },
                                onDecline = { onRespond(req, false) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwapRequestCard(
    request: SwapRequest,
    isOwner: Boolean,
    onOpenChat: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val type = request.requestTypeEnum()
    val status = request.statusEnum()
    val counterparty = if (isOwner) request.requesterName else request.ownerName

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("swap_request_card_${request.id}")
            .clickable(onClick = onOpenChat),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ListingTypeBadge(listingType = type)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isOwner) "From $counterparty" else "To $counterparty",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                RequestStatusPill(status = status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                ListingPhotoImage(
                    photoRef = request.listingPhoto.ifBlank { null },
                    category = ListingCategory.fromDisplayName(request.listingCategory),
                    contentDescription = request.listingTitle,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.listingTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (type == ListingType.SWAP && request.offeredItemTitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Offered: ${request.offeredItemTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ForestGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = request.lastMessageText.ifBlank { request.message },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isOwner && status == SwapRequestStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDecline,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DangerRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("decline_request_${request.id}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Decline")
                    }
                    Button(
                        onClick = onAccept,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accept_request_${request.id}")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Accept")
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Chat,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (status) {
                                    SwapRequestStatus.ACCEPTED -> "Open Chat & Confirm Exchange"
                                    SwapRequestStatus.COMPLETED -> "Exchange Completed · View Chat"
                                    else -> "Open Chat Thread"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = ForestGreen
                            )
                        }
                        Text(
                            text = formatRelativeTime(request.updatedAt ?: request.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = ForestGreen
                        )
                    }
                }
            }
        }
    }
}
