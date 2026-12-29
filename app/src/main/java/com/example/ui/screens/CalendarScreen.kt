package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ArabicCalendar2027
import com.example.data.DailyWisdom
import com.example.ui.theme.AmiriFontFamily
import kotlin.math.ceil

@Composable
fun CalendarScreen(
    allWisdom: List<DailyWisdom>,
    filteredWisdom: List<DailyWisdom>,
    todayDayOfYear: Int,
    selectedMonth: Int,
    searchQuery: String,
    selectedCategory: String,
    completedDays: Set<Int>,
    bookmarkedDays: Set<Int>,
    journalNotes: Map<Int, String>,
    onSelectMonth: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isFiltering = searchQuery.isNotBlank() || selectedCategory != "الكل"

    val monthWisdom = remember(allWisdom, selectedMonth) {
        allWisdom.filter { it.month == selectedMonth }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = statusTop + 16.dp,
            bottom = 28.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.calendar_title),
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = AmiriFontFamily),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.calendar_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Search input
        item(key = "search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("calendar_clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.search_clear)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_search_input")
            )
        }

        // Category chips
        item(key = "categories") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArabicCalendar2027.allCategories.forEach { category ->
                    val selected = category == selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f),
                            selectedBorderWidth = 1.2.dp
                        ),
                        modifier = Modifier.testTag("category_chip_$category")
                    )
                }
            }
        }

        if (!isFiltering) {
            // Interactive 2027 Month grid card
            item(key = "month_grid") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Month switcher
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    val prev = if (selectedMonth <= 1) 12 else selectedMonth - 1
                                    onSelectMonth(prev)
                                },
                                modifier = Modifier.testTag("calendar_prev_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                    contentDescription = stringResource(R.string.action_prev_day)
                                )
                            }

                            Text(
                                text = "${ArabicCalendar2027.monthName(selectedMonth)} 2027",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )

                            IconButton(
                                onClick = {
                                    val next = if (selectedMonth >= 12) 1 else selectedMonth + 1
                                    onSelectMonth(next)
                                },
                                modifier = Modifier.testTag("calendar_next_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                    contentDescription = stringResource(R.string.action_next_day)
                                )
                            }
                        }

                        // Month quick pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (m in 1..12) {
                                val isActive = m == selectedMonth
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSelectMonth(m) }
                                        .testTag("month_pill_$m")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = ArabicCalendar2027.monthName(m),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Weekday headers (Sat -> Fri)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            ArabicCalendar2027.weekdayShortNames.forEach { dayName ->
                                Text(
                                    text = dayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }

                        // Days grid
                        val offset = ArabicCalendar2027.firstDayOffsetSatStart(selectedMonth)
                        val daysCount = ArabicCalendar2027.daysInMonth(selectedMonth)
                        val totalCells = offset + daysCount
                        val weeks = ceil(totalCells / 7.0).toInt()

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (week in 0 until weeks) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (col in 0 until 7) {
                                        val cellIndex = week * 7 + col
                                        val dayNum = cellIndex - offset + 1
                                        if (dayNum in 1..daysCount) {
                                            val dayOfYear = ArabicCalendar2027.toDayOfYear(selectedMonth, dayNum)
                                            val isToday = dayOfYear == todayDayOfYear
                                            val isDone = completedDays.contains(dayOfYear)
                                            val isFav = bookmarkedDays.contains(dayOfYear)
                                            val hasNote = !journalNotes[dayOfYear].isNullOrBlank()

                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = when {
                                                    isDone -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                                    isToday -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                                    else -> Color.Transparent
                                                },
                                                border = if (isToday) {
                                                    BorderStroke(1.8.dp, MaterialTheme.colorScheme.tertiary)
                                                } else {
                                                    BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { onOpenDay(dayOfYear) }
                                                    .testTag("calendar_day_$dayOfYear")
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center,
                                                    modifier = Modifier.padding(vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = dayNum.toString(),
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = if (isToday || isDone) FontWeight.Bold else FontWeight.Normal
                                                        ),
                                                        color = if (isToday) {
                                                            MaterialTheme.colorScheme.tertiary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                        modifier = Modifier.height(7.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        if (isDone) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                                            )
                                                        }
                                                        if (isFav) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                                                            )
                                                        }
                                                        if (hasNote) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .background(MaterialTheme.colorScheme.secondary, CircleShape)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // Compact legend
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendItem(
                                color = MaterialTheme.colorScheme.primary,
                                label = stringResource(R.string.legend_completed)
                            )
                            LegendItem(
                                color = MaterialTheme.colorScheme.tertiary,
                                label = stringResource(R.string.legend_bookmarked)
                            )
                            LegendItem(
                                color = MaterialTheme.colorScheme.secondary,
                                label = stringResource(R.string.legend_journal)
                            )
                            LegendItem(
                                color = MaterialTheme.colorScheme.tertiary,
                                label = stringResource(R.string.legend_today),
                                outlined = true
                            )
                        }
                    }
                }
            }

            // Month list items
            items(items = monthWisdom, key = { "month_item_${it.dayOfYear}" }) { wisdom ->
                WisdomListItemCard(
                    wisdom = wisdom,
                    isCompleted = completedDays.contains(wisdom.dayOfYear),
                    isBookmarked = bookmarkedDays.contains(wisdom.dayOfYear),
                    hasNote = !journalNotes[wisdom.dayOfYear].isNullOrBlank(),
                    onClick = { onOpenDay(wisdom.dayOfYear) }
                )
            }
        } else {
            item(key = "results_count") {
                Text(
                    text = stringResource(R.string.search_results_count, filteredWisdom.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (filteredWisdom.isEmpty()) {
                item(key = "empty_search") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = stringResource(R.string.search_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.search_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(items = filteredWisdom, key = { "search_item_${it.dayOfYear}" }) { wisdom ->
                    WisdomListItemCard(
                        wisdom = wisdom,
                        isCompleted = completedDays.contains(wisdom.dayOfYear),
                        isBookmarked = bookmarkedDays.contains(wisdom.dayOfYear),
                        hasNote = !journalNotes[wisdom.dayOfYear].isNullOrBlank(),
                        onClick = { onOpenDay(wisdom.dayOfYear) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    outlined: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (outlined) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, color),
                modifier = Modifier.size(10.dp)
            ) {}
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WisdomListItemCard(
    wisdom: DailyWisdom,
    isCompleted: Boolean,
    isBookmarked: Boolean,
    hasNote: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("wisdom_row_${wisdom.dayOfYear}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isBookmarked) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                },
                modifier = Modifier.width(50.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    val badgeContentColor = if (isBookmarked) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    Text(
                        text = wisdom.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeContentColor
                    )
                    Text(
                        text = ArabicCalendar2027.monthName(wisdom.month),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeContentColor.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = wisdom.quote,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = wisdom.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = stringResource(R.string.legend_completed),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (isBookmarked) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = stringResource(R.string.legend_bookmarked),
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (hasNote) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = stringResource(R.string.legend_journal),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}
