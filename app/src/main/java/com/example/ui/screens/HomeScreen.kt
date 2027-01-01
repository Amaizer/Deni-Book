package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.domain.CustomerSummary
import com.example.domain.DateUtils
import com.example.domain.MoneyUtils
import com.example.ui.DeniBookUiState
import com.example.ui.HomeFilter
import com.example.ui.LocalAppStrings
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer

@Composable
fun HomeScreen(
    uiState: DeniBookUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (HomeFilter) -> Unit,
    onAddCustomerClick: () -> Unit,
    onCustomerClick: (Long) -> Unit,
    onHelpClick: () -> Unit,
    onBackupClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val filtered = uiState.filteredCustomers

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (uiState.dashboard.customerSummaries.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onAddCustomerClick,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(strings.addCustomer, fontWeight = FontWeight.SemiBold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("add_customer_fab"),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header row with app name, quick language pill, and help icon
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Surface(
                            onClick = onToggleLanguage,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_language_toggle"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Text(
                                    text = if (uiState.language == AppLanguage.EN) "EN • SW" else "SW • EN",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        IconButton(
                            onClick = onHelpClick,
                            modifier = Modifier.testTag("home_help_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = strings.helpButtonDesc,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }

                // Hero summary card — Total Owed & Overdue
                item {
                    TotalsHeroCard(
                        totalOwedCents = uiState.dashboard.totalOwedCents,
                        totalOverdueCents = uiState.dashboard.totalOverdueCents,
                        owingCount = uiState.dashboard.owingCustomersCount,
                        overdueCount = uiState.dashboard.overdueCustomersCount,
                    )
                }

                // Gentle backup reminder banner when records exist and backup is missing/old
                item {
                    AnimatedVisibility(visible = uiState.shouldShowBackupBanner) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.backUpBannerTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = onBackupClick,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("home_backup_banner_button"),
                                ) {
                                    Text(
                                        text = strings.backUpBannerAction,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Search bar + filter chips (shown once there is at least 1 customer)
                if (uiState.dashboard.customerSummaries.isNotEmpty()) {
                    item {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text(strings.searchPlaceholder) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchChange("") },
                                        modifier = Modifier.testTag("clear_search_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.clearSearch,
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_customer_input"),
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = uiState.activeFilter == HomeFilter.ALL,
                                onClick = { onFilterChange(HomeFilter.ALL) },
                                label = { Text("${strings.filterAll} (${uiState.dashboard.customerSummaries.size})") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("filter_all"),
                            )
                            FilterChip(
                                selected = uiState.activeFilter == HomeFilter.OVERDUE,
                                onClick = { onFilterChange(HomeFilter.OVERDUE) },
                                label = { Text("${strings.filterOverdue} (${uiState.dashboard.overdueCustomersCount})") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("filter_overdue"),
                            )
                            FilterChip(
                                selected = uiState.activeFilter == HomeFilter.OWING,
                                onClick = { onFilterChange(HomeFilter.OWING) },
                                label = { Text("${strings.filterOwing} (${uiState.dashboard.owingCustomersCount})") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("filter_owing"),
                            )
                        }
                    }
                }

                // Empty state or customer list
                if (uiState.dashboard.customerSummaries.isEmpty()) {
                    item {
                        EmptyBookCard(onAddCustomerClick = onAddCustomerClick)
                    }
                } else if (filtered.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.noSearchMatch,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(28.dp),
                            )
                        }
                    }
                } else {
                    items(
                        items = filtered,
                        key = { it.customer.id },
                    ) { summary ->
                        CustomerSummaryCard(
                            summary = summary,
                            todayEpochDay = uiState.todayEpochDay,
                            onClick = { onCustomerClick(summary.customer.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalsHeroCard(
    totalOwedCents: Long,
    totalOverdueCents: Long,
    owingCount: Int,
    overdueCount: Int,
) {
    val strings = LocalAppStrings.current
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.86f),
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.totalOwed,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                )
                Text(
                    text = MoneyUtils.formatKsh(totalOwedCents),
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("home_total_owed"),
                )
                Text(
                    text = strings.customersOwingLabel(owingCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (totalOverdueCents > 0L) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (totalOverdueCents > 0L) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Column {
                            Text(
                                text = strings.overdueTotal,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (totalOverdueCents > 0L) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                },
                            )
                            if (totalOverdueCents > 0L) {
                                Text(
                                    text = strings.overdueCustomersLabel(overdueCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                    Text(
                        text = MoneyUtils.formatKsh(totalOverdueCents),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        color = if (totalOverdueCents > 0L) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        },
                        modifier = Modifier.testTag("home_total_overdue"),
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerSummaryCard(
    summary: CustomerSummary,
    todayEpochDay: Long,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val initial = summary.customer.name.trim().firstOrNull()?.uppercase() ?: "?"

    val borderColor = if (summary.isOverdue) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    val avatarBg = when {
        summary.isOverdue -> MaterialTheme.colorScheme.errorContainer
        summary.balanceCents > 0L -> MaterialTheme.colorScheme.secondaryContainer
        else -> PaidGreenContainer
    }
    val avatarFg = when {
        summary.isOverdue -> MaterialTheme.colorScheme.error
        summary.balanceCents > 0L -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> PaidGreen
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (summary.isOverdue) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_card_${summary.customer.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(avatarBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleLarge,
                    color = avatarFg,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = summary.customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (summary.isOverdue) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = strings.badgeOverdue,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } else if (summary.balanceCents == 0L && summary.debts.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PaidGreenContainer,
                        ) {
                            Text(
                                text = strings.badgePaid,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PaidGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                val subtitle = when {
                    summary.isOverdue -> {
                        val due = summary.earliestUnpaidDueDay?.let {
                            DateUtils.formatShortDate(it, strings.language)
                        }
                        if (due != null) {
                            "${strings.dueLabel(due)} • ${strings.overdueAmountLabel(MoneyUtils.formatKsh(summary.overdueCents))}"
                        } else {
                            strings.overdueAmountLabel(MoneyUtils.formatKsh(summary.overdueCents))
                        }
                    }
                    summary.balanceCents > 0L -> {
                        val due = summary.earliestUnpaidDueDay?.let {
                            DateUtils.formatRelativeDate(it, todayEpochDay, strings.language)
                        }
                        if (due != null) strings.dueLabel(due) else summary.customer.phone
                    }
                    summary.customer.phone.isNotBlank() -> summary.customer.phone
                    else -> strings.noPhoneSaved
                }

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (summary.isOverdue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = MoneyUtils.formatKsh(summary.balanceCents),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = when {
                        summary.isOverdue -> MaterialTheme.colorScheme.error
                        summary.balanceCents > 0L -> MaterialTheme.colorScheme.onSurface
                        else -> PaidGreen
                    },
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun EmptyBookCard(onAddCustomerClick: () -> Unit) {
    val strings = LocalAppStrings.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_customers_1798791862535)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_empty_customers_1798791862535,
                contentDescription = strings.emptyTitle,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(18.dp)),
            )
            Text(
                text = strings.emptyTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = strings.emptySubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAddCustomerClick,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("empty_add_customer_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.addCustomer,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
