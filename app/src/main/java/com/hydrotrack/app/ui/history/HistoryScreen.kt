package com.hydrotrack.app.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hydrotrack.app.domain.model.DailyHydrationRecord
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val layoutDirection = LocalLayoutDirection.current
    var selectedDateIso by rememberSaveable { mutableStateOf<String?>(null) }

    val shortDayFormatter = remember {
        DateTimeFormatter.ofPattern("d/M", Locale("es", "ES"))
    }
    val fullDateFormatter = remember {
        DateTimeFormatter.ofPattern("EEE d MMM", Locale("es", "ES"))
    }

    val selectedRecord = remember(uiState.records, selectedDateIso) {
        uiState.records.firstOrNull { it.date.toString() == selectedDateIso }
            ?: uiState.records.lastOrNull()
    }

    val mergedPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
        top = contentPadding.calculateTopPadding() + 12.dp,
        end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
        bottom = contentPadding.calculateBottomPadding() + 24.dp
    )

    LazyColumn(
        state = listState,
        contentPadding = mergedPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(contentPadding)
    ) {
        item(key = "history_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Histórico",
                    style = MaterialTheme.typography.headlineMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.selectedDays == 7,
                        onClick = { viewModel.selectDays(7) },
                        label = { Text("7 días") }
                    )
                    FilterChip(
                        selected = uiState.selectedDays == 14,
                        onClick = { viewModel.selectDays(14) },
                        label = { Text("14 días") }
                    )
                }
            }
        }

        item(key = "kpi_row", contentType = "kpi_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "Media diaria",
                    value = "${uiState.averageEffectiveMl} ml",
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Cumplidos",
                    value = "${uiState.daysGoalMet}/${uiState.selectedDays}",
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Racha",
                    value = "${uiState.streakDays} d",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "bar_chart", contentType = "bar_chart") {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Hidratación efectiva vs objetivo",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Toca una barra para ver el detalle del día",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    HydrationBarChart(
                        records = uiState.records,
                        selectedDateIso = selectedRecord?.date?.toString(),
                        shortDayFormatter = shortDayFormatter,
                        onSelectDate = { dateIso -> selectedDateIso = dateIso }
                    )

                    if (selectedRecord != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = selectedRecord.date.format(fullDateFormatter),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "Bebido total: ${selectedRecord.totalVolumeMl} ml",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${selectedRecord.effectiveHydrationMl} / ${selectedRecord.targetMl} ml",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selectedRecord.isGoalMet) {
                                            Color(0xFF1B8A5A)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (selectedRecord.isGoalMet) "Objetivo cumplido" else "Por debajo del objetivo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "daily_list_header", contentType = "section_header") {
            Text(
                text = "Detalle diario",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(
            items = uiState.records.reversed(),
            key = { record -> record.date.toString() },
            contentType = { "history_day_row" }
        ) { record ->
            HistoryDayRow(
                record = record,
                dateText = record.date.format(fullDateFormatter)
            )
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun HydrationBarChart(
    records: List<DailyHydrationRecord>,
    selectedDateIso: String?,
    shortDayFormatter: DateTimeFormatter,
    onSelectDate: (String) -> Unit
) {
    if (records.isEmpty()) return

    val maxScale = remember(records) {
        val peak = records.maxOf { maxOf(it.effectiveHydrationMl, it.targetMl) }
        maxOf(1000, peak).toFloat()
    }

    val metColor = MaterialTheme.colorScheme.secondary
    val partialColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val targetLineColor = MaterialTheme.colorScheme.tertiary
    val selectedOutlineColor = MaterialTheme.colorScheme.onSurface

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(records) {
                        detectTapGestures { offset ->
                            val count = records.size
                            if (count > 0 && size.width > 0) {
                                val index = ((offset.x / size.width.toFloat()) * count)
                                    .toInt()
                                    .coerceIn(0, count - 1)
                                onSelectDate(records[index].date.toString())
                            }
                        }
                    }
            ) {
                val count = records.size
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.56f).coerceIn(10f, 44f)
                val chartHeight = size.height

                records.forEachIndexed { index, record ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val left = centerX - barWidth / 2f
                    val corner = CornerRadius(8f, 8f)

                    val targetRatio = (record.targetMl / maxScale).coerceIn(0f, 1f)
                    val targetHeight = chartHeight * targetRatio
                    val targetTop = chartHeight - targetHeight

                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, targetTop),
                        size = Size(barWidth, targetHeight),
                        cornerRadius = corner
                    )

                    val effectiveRatio = (record.effectiveHydrationMl / maxScale).coerceIn(0f, 1f)
                    val effectiveHeight = chartHeight * effectiveRatio
                    val effectiveTop = chartHeight - effectiveHeight
                    if (effectiveHeight > 0f) {
                        drawRoundRect(
                            color = if (record.isGoalMet) metColor else partialColor,
                            topLeft = Offset(left, effectiveTop),
                            size = Size(barWidth, effectiveHeight),
                            cornerRadius = corner
                        )
                    }

                    // Draw goal marker cap across the bar slot
                    drawLine(
                        color = targetLineColor,
                        start = Offset(left - 3f, targetTop),
                        end = Offset(left + barWidth + 3f, targetTop),
                        strokeWidth = 3f
                    )

                    if (record.date.toString() == selectedDateIso) {
                        drawLine(
                            color = selectedOutlineColor,
                            start = Offset(centerX - barWidth / 2f, chartHeight - 2f),
                            end = Offset(centerX + barWidth / 2f, chartHeight - 2f),
                            strokeWidth = 4f
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            val step = if (records.size > 10) 2 else 1
            records.forEachIndexed { index, record ->
                Text(
                    text = if (index % step == 0 || index == records.lastIndex) {
                        record.date.format(shortDayFormatter)
                    } else {
                        ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (record.date.toString() == selectedDateIso) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HistoryDayRow(
    record: DailyHydrationRecord,
    dateText: String
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (record.isTrainingDay) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("🏋️", style = MaterialTheme.typography.bodySmall)
                    }
                    if (record.isHotWeather) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("☀️", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(
                    text = "Bebido total: ${record.totalVolumeMl} ml",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${record.effectiveHydrationMl} / ${record.targetMl} ml",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (record.isGoalMet) {
                        Color(0xFF1B8A5A)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = if (record.isGoalMet) "Cumplido" else "Incompleto",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
