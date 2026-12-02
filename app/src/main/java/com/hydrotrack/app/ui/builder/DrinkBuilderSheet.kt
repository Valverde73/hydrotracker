package com.hydrotrack.app.ui.builder

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hydrotrack.app.domain.model.BeverageCategory
import com.hydrotrack.app.domain.model.DrinkComponent
import com.hydrotrack.app.domain.model.DrinkPreset
import com.hydrotrack.app.ui.components.DrinkIconMapper
import java.util.Locale
import kotlin.math.roundToInt

private class IngredientDraft(
    val uid: Int,
    category: BeverageCategory,
    volumeInput: String,
    useCustomBhi: Boolean,
    customBhi: Float
) {
    var category by mutableStateOf(category)
    var volumeInput by mutableStateOf(volumeInput)
    var useCustomBhi by mutableStateOf(useCustomBhi)
    var customBhi by mutableFloatStateOf(customBhi)

    fun toDrinkComponentOrNull(): DrinkComponent? {
        val vol = volumeInput.trim().toIntOrNull() ?: return null
        if (vol <= 0) return null
        val bhi = if (useCustomBhi) {
            customBhi.coerceIn(BeverageCategory.MIN_BHI, BeverageCategory.MAX_BHI)
        } else {
            null
        }
        return DrinkComponent(
            category = category,
            volumeMl = vol,
            customBhi = bhi
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrinkBuilderSheet(
    editingPreset: DrinkPreset?,
    onDismiss: () -> Unit,
    onSave: (id: Long?, name: String, iconName: String, components: List<DrinkComponent>) -> Unit,
    onDelete: (id: Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val presetKey = editingPreset?.id ?: -1L

    var name by rememberSaveable(presetKey) {
        mutableStateOf(editingPreset?.name ?: "")
    }
    var selectedIconName by rememberSaveable(presetKey) {
        mutableStateOf(editingPreset?.iconName ?: "water_glass")
    }
    var nextUid by remember(presetKey) { mutableIntStateOf(1) }
    val ingredients = remember(presetKey) {
        mutableStateListOf<IngredientDraft>().apply {
            val initial = editingPreset?.components.orEmpty()
            if (initial.isEmpty()) {
                add(
                    IngredientDraft(
                        uid = 0,
                        category = BeverageCategory.AGUA,
                        volumeInput = "250",
                        useCustomBhi = false,
                        customBhi = BeverageCategory.AGUA.defaultBhi
                    )
                )
            } else {
                initial.forEachIndexed { index, component ->
                    add(
                        IngredientDraft(
                            uid = index,
                            category = component.category,
                            volumeInput = component.volumeMl.toString(),
                            useCustomBhi = component.customBhi != null,
                            customBhi = component.customBhi ?: component.category.defaultBhi
                        )
                    )
                }
                nextUid = initial.size
            }
        }
    }

    val validComponents = ingredients.mapNotNull { it.toDrinkComponentOrNull() }
    val allIngredientsValid = ingredients.isNotEmpty() && validComponents.size == ingredients.size
    val totalVolumePreview = validComponents.sumOf { it.volumeMl }
    val effectiveHydrationPreview = validComponents.sumOf {
        it.volumeMl.toDouble() * it.effectiveBhi.toDouble()
    }.roundToInt()
    val effectiveRatio = if (totalVolumePreview > 0) {
        effectiveHydrationPreview.toFloat() / totalVolumePreview.toFloat()
    } else {
        1.0f
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingPreset == null) "Nueva bebida o receta" else "Editar bebida",
                    style = MaterialTheme.typography.titleLarge
                )
                if (editingPreset != null) {
                    TextButton(
                        onClick = { onDelete(editingPreset.id) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Eliminar",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre de la bebida") },
                placeholder = { Text("Ej. Batido proteico") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Icono",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrinkIconMapper.options.forEach { option ->
                    FilterChip(
                        selected = selectedIconName == option.id,
                        onClick = { selectedIconName = option.id },
                        label = { Text(option.label) },
                        leadingIcon = {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ingredientes (${ingredients.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(
                    onClick = {
                        ingredients.add(
                            IngredientDraft(
                                uid = nextUid++,
                                category = BeverageCategory.AGUA,
                                volumeInput = "100",
                                useCustomBhi = false,
                                customBhi = BeverageCategory.AGUA.defaultBhi
                            )
                        )
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Añadir ingrediente")
                }
            }

            ingredients.forEachIndexed { index, ingredient ->
                IngredientEditorCard(
                    index = index,
                    draft = ingredient,
                    canRemove = ingredients.size > 1,
                    onRemove = { ingredients.removeAt(index) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(6.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Previsualización en vivo",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "BHI medio: x${String.format(Locale.US, "%.2f", effectiveRatio)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$effectiveHydrationPreview ml ef.",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Volumen total: $totalVolumePreview ml",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        onSave(
                            editingPreset?.id,
                            name.trim(),
                            selectedIconName,
                            validComponents
                        )
                    },
                    enabled = name.isNotBlank() && allIngredientsValid,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (editingPreset == null) "Guardar" else "Actualizar")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun IngredientEditorCard(
    index: Int,
    draft: IngredientDraft,
    canRemove: Boolean,
    onRemove: () -> Unit
) {
    var categoryMenuExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ingrediente ${index + 1}",
                    style = MaterialTheme.typography.labelLarge
                )
                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Quitar ingrediente",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1.3f)) {
                    OutlinedButton(
                        onClick = { categoryMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Text(
                            text = "${draft.category.displayName} (x${String.format(Locale.US, "%.2f", draft.category.defaultBhi)})",
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        BeverageCategory.entries.forEach { category ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${category.displayName} (x${String.format(Locale.US, "%.2f", category.defaultBhi)})"
                                    )
                                },
                                onClick = {
                                    draft.category = category
                                    if (!draft.useCustomBhi) {
                                        draft.customBhi = category.defaultBhi
                                    }
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                val parsedVol = draft.volumeInput.trim().toIntOrNull()
                OutlinedTextField(
                    value = draft.volumeInput,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 4) {
                            draft.volumeInput = input
                        }
                    },
                    label = { Text("ml") },
                    isError = parsedVol == null || parsedVol <= 0,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Factor BHI personalizado",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = if (draft.useCustomBhi) {
                            "Activo: x${String.format(Locale.US, "%.2f", draft.customBhi)}"
                        } else {
                            "Por defecto (${draft.category.displayName}): x${String.format(Locale.US, "%.2f", draft.category.defaultBhi)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = draft.useCustomBhi,
                    onCheckedChange = { enabled ->
                        draft.useCustomBhi = enabled
                        if (enabled && draft.customBhi == 0f) {
                            draft.customBhi = draft.category.defaultBhi
                        }
                    }
                )
            }

            if (draft.useCustomBhi) {
                Slider(
                    value = draft.customBhi.coerceIn(
                        BeverageCategory.MIN_BHI,
                        BeverageCategory.MAX_BHI
                    ),
                    onValueChange = { raw ->
                        val stepped = ((raw * 20f).roundToInt() / 20f)
                            .coerceIn(BeverageCategory.MIN_BHI, BeverageCategory.MAX_BHI)
                        draft.customBhi = stepped
                    },
                    valueRange = BeverageCategory.MIN_BHI..BeverageCategory.MAX_BHI,
                    steps = 19,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
