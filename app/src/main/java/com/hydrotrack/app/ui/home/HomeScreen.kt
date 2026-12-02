package com.hydrotrack.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hydrotrack.app.data.local.entity.IntakeLogEntity
import com.hydrotrack.app.domain.model.DrinkPreset
import com.hydrotrack.app.ui.builder.DrinkBuilderSheet
import com.hydrotrack.app.ui.components.DrinkIconMapper
import com.hydrotrack.app.ui.components.HydrationProgressRing
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val layoutDirection = LocalLayoutDirection.current
    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
    }

    var isBuilderOpen by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<DrinkPreset?>(null) }

    LaunchedEffect(viewModel) {
        var snackbarDismissJob: Job? = null
        viewModel.events.collect { event ->
            snackbarDismissJob?.cancel()
            snackbarHostState.currentSnackbarData?.dismiss()

            when (event) {
                is HomeEvent.ShowUndoLogAdded -> {
                    val timeoutJob = launch {
                        delay(5_000L)
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                    snackbarDismissJob = timeoutJob
                    val result = snackbarHostState.showSnackbar(
                        message = "+${event.effectiveMl} ml ef. (${event.drinkName})",
                        actionLabel = "Deshacer",
                        duration = SnackbarDuration.Indefinite
                    )
                    timeoutJob.cancel()
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoLogAdded(event.logId)
                    }
                }

                is HomeEvent.ShowUndoLogDeleted -> {
                    val timeoutJob = launch {
                        delay(5_000L)
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                    snackbarDismissJob = timeoutJob
                    val result = snackbarHostState.showSnackbar(
                        message = "Toma eliminada (${event.deletedLog.drinkName})",
                        actionLabel = "Deshacer",
                        duration = SnackbarDuration.Indefinite
                    )
                    timeoutJob.cancel()
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoLogDeleted(event.deletedLog)
                    }
                }

                is HomeEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    val mergedPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
        top = contentPadding.calculateTopPadding() + 12.dp,
        end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
        bottom = contentPadding.calculateBottomPadding() + 24.dp
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val gridColumns = when {
            maxWidth >= 840.dp -> 4
            maxWidth >= 560.dp -> 3
            else -> 2
        }
        val presetRows = remember(uiState.presets, gridColumns) {
            uiState.presets.chunked(gridColumns)
        }

        LazyColumn(
            state = listState,
            contentPadding = mergedPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(contentPadding)
        ) {
            item(key = "header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "HydroTrack",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Hidratación efectiva diaria",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StreakChip(
                        streakDays = uiState.streakDays,
                        isTodayMet = uiState.isTodayGoalMet
                    )
                }
            }

            item(key = "ring", contentType = "progress_ring") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HydrationProgressRing(
                        effectiveMl = uiState.effectiveHydrationMl,
                        totalVolumeMl = uiState.totalVolumeMl,
                        targetMl = uiState.targetMl
                    )
                }
            }

            item(key = "context_chips", contentType = "context_chips") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.isTrainingDay,
                        onClick = viewModel::toggleTrainingDay,
                        label = {
                            Text("🏋️ Día de entreno (+${uiState.trainingBonusMl} ml)")
                        }
                    )
                    FilterChip(
                        selected = uiState.isHotWeather,
                        onClick = viewModel::toggleHotWeather,
                        label = {
                            Text("☀️ Calor (+${uiState.heatBonusMl} ml)")
                        }
                    )
                }
            }

            item(key = "quick_intake_header", contentType = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ingesta rápida",
                        style = MaterialTheme.typography.titleLarge
                    )
                    FilledTonalButton(
                        onClick = {
                            editingPreset = null
                            isBuilderOpen = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nueva bebida")
                    }
                }
            }

            if (presetRows.isEmpty()) {
                item(key = "empty_presets", contentType = "empty_state") {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No tienes bebidas guardadas. Pulsa \"Nueva bebida\" para crear tu primer preset.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(
                    items = presetRows,
                    key = { row -> row.joinToString("-") { it.id.toString() } },
                    contentType = { "preset_row" }
                ) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { preset ->
                            QuickIntakeCard(
                                preset = preset,
                                onLog = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.logPreset(preset)
                                },
                                onEdit = {
                                    editingPreset = preset
                                    isBuilderOpen = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(gridColumns - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item(key = "today_logs_header", contentType = "section_header") {
                Text(
                    text = "Tomas de hoy (${uiState.todayLogs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (uiState.todayLogs.isEmpty()) {
                item(key = "empty_logs", contentType = "empty_state") {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Aún no has registrado ninguna toma hoy. Toca cualquier bebida arriba para empezar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.todayLogs,
                    key = { log -> log.id },
                    contentType = { "intake_log" }
                ) { log ->
                    IntakeLogRow(
                        log = log,
                        formattedTime = timeFormatter.format(Instant.ofEpochMilli(log.timestamp)),
                        onDelete = { viewModel.deleteLog(log) }
                    )
                }
            }
        }
    }

    if (isBuilderOpen) {
        DrinkBuilderSheet(
            editingPreset = editingPreset,
            onDismiss = { isBuilderOpen = false },
            onSave = { id, name, iconName, components ->
                viewModel.savePreset(id, name, iconName, components)
                isBuilderOpen = false
            },
            onDelete = { id ->
                viewModel.deletePreset(id)
                isBuilderOpen = false
            }
        )
    }
}

@Composable
private fun StreakChip(
    streakDays: Int,
    isTodayMet: Boolean
) {
    val active = streakDays > 0 || isTodayMet
    AssistChip(
        onClick = {},
        label = {
            val dayLabel = if (streakDays == 1) "día" else "días"
            Text(
                text = "🔥 $streakDays $dayLabel",
                fontWeight = FontWeight.SemiBold
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = "Racha",
                modifier = Modifier.size(18.dp)
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = if (active) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            labelColor = if (active) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            leadingIconContentColor = if (active) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    )
}

@Composable
private fun QuickIntakeCard(
    preset: DrinkPreset,
    onLog: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onLog,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = DrinkIconMapper.iconFor(preset.iconName),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Editar ${preset.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = preset.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "${preset.effectiveHydrationMl} ml ef.",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            if (preset.totalVolumeMl != preset.effectiveHydrationMl) {
                Text(
                    text = "Total: ${preset.totalVolumeMl} ml",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "BHI x1.00",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun IntakeLogRow(
    log: IntakeLogEntity,
    formattedTime: String,
    onDelete: () -> Unit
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = log.drinkName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (log.totalVolumeMl != log.effectiveHydrationMl) {
                            "${log.effectiveHydrationMl} ml ef. · ${log.totalVolumeMl} ml totales"
                        } else {
                            "${log.effectiveHydrationMl} ml efectivos"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar toma",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
