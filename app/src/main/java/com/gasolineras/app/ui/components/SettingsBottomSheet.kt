package com.gasolineras.app.ui.components

import androidx.compose.ui.res.stringResource
import android.widget.Toast
import com.gasolineras.app.BuildConfig
import com.gasolineras.app.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.domain.model.SortOption

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsBottomSheet(
    visibleFuels: List<FuelType>,
    defaultSelectedFuels: Set<FuelType>,
    defaultView: String,
    defaultRadiusKm: Double,
    defaultSort: SortOption,
    themeMode: String,
    onSavePreferences: (
        visibleFuels: List<FuelType>,
        defaultSelectedFuels: Set<FuelType>,
        defaultView: String,
        defaultRadiusKm: Double,
        defaultSort: SortOption,
        themeMode: String
    ) -> Unit,
    onRefreshPrices: () -> Unit,
    onDismissRequest: () -> Unit,
    onClearData: (String) -> Unit = {},
    rememberLocation: Boolean = true
) {
    val context = LocalContext.current
    // Reserve the same two text lines and padding for every choice, including large fonts.
    val choiceHeight = with(LocalDensity.current) {
        (20.sp.toDp() * 2 + 16.dp).coerceAtLeast(64.dp)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var tempVisibleFuels by remember { mutableStateOf(visibleFuels.take(3)) }
    var tempDefaultSelectedFuels by remember {
        mutableStateOf(
            defaultSelectedFuels.filter { visibleFuels.contains(it) }.take(3).toSet().ifEmpty {
                setOf(visibleFuels.firstOrNull() ?: FuelType.GASOLEO_A)
            }
        )
    }
    var tempDefaultView by remember { mutableStateOf(defaultView) }
    var tempDefaultRadius by remember { mutableStateOf(defaultRadiusKm) }
    var tempDefaultSort by remember { mutableStateOf(defaultSort) }
    var tempThemeMode by remember { mutableStateOf(themeMode) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.95f).navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismissRequest) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close)) }
            }
        Column(
            modifier = Modifier
                .fillMaxWidth().weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Text(stringResource(R.string.settings_subtitle), style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(16.dp))

            // 1. Carburantes visibles en pantalla (máximo 3)
            Text(
                text = stringResource(R.string.settings_fuels_on_screen),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.settings_fuels_on_screen_hint, tempVisibleFuels.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FuelType.entries.forEach { fuel ->
                    val isChecked = tempVisibleFuels.contains(fuel)
                    FilterChip(
                        selected = isChecked,
                        onClick = {
                            if (isChecked) {
                                if (tempVisibleFuels.size > 1) {
                                    val nextList = tempVisibleFuels - fuel
                                    tempVisibleFuels = nextList
                                    tempDefaultSelectedFuels = tempDefaultSelectedFuels - fuel
                                    if (tempDefaultSelectedFuels.isEmpty()) {
                                        tempDefaultSelectedFuels = setOf(nextList.first())
                                    }
                                } else {
                                    Toast.makeText(context, context.getString(R.string.settings_keep_one_fuel), Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                if (tempVisibleFuels.size < 3) {
                                    val nextList = tempVisibleFuels + fuel
                                    tempVisibleFuels = nextList
                                    tempDefaultSelectedFuels = tempDefaultSelectedFuels + fuel
                                } else {
                                    Toast.makeText(context, context.getString(R.string.settings_max_three), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        label = {
                            Text(
                                text = stringResource(fuel.nameRes),
                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        modifier = Modifier.height(choiceHeight),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Carburante(s) activos al abrir la app (máximo 3)
            Text(
                text = stringResource(R.string.settings_fuels_at_start),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.settings_fuels_at_start_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                tempVisibleFuels.forEach { fuel ->
                    val isChecked = tempDefaultSelectedFuels.contains(fuel)
                    FilterChip(
                        selected = isChecked,
                        onClick = {
                            if (isChecked) {
                                if (tempDefaultSelectedFuels.size > 1) {
                                    tempDefaultSelectedFuels = tempDefaultSelectedFuels - fuel
                                } else {
                                    Toast.makeText(context, context.getString(R.string.settings_keep_one_selected), Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                if (tempDefaultSelectedFuels.size < 3) {
                                    tempDefaultSelectedFuels = tempDefaultSelectedFuels + fuel
                                }
                            }
                        },
                        label = {
                            Text(
                                text = stringResource(fuel.shortNameRes),
                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        leadingIcon = {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).height(choiceHeight)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(20.dp))

            // 3. Vista y Búsqueda por defecto
            Text(
                text = stringResource(R.string.settings_view_search),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Vista inicial: Lista o Mapa
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { tempDefaultView = "LIST" },
                    modifier = Modifier.weight(1f).height(choiceHeight),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (tempDefaultView == "LIST") MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (tempDefaultView == "LIST") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_view_list),
                        fontWeight = if (tempDefaultView == "LIST") FontWeight.Bold else FontWeight.Normal,
                        color = if (tempDefaultView == "LIST") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        maxLines = 2
                    )
                }

                OutlinedButton(
                    onClick = { tempDefaultView = "MAP" },
                    modifier = Modifier.weight(1f).height(choiceHeight),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (tempDefaultView == "MAP") MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (tempDefaultView == "MAP") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_view_map),
                        fontWeight = if (tempDefaultView == "MAP") FontWeight.Bold else FontWeight.Normal,
                        color = if (tempDefaultView == "MAP") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        maxLines = 2
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Radio inicial (Modo lista)
            Text(
                text = stringResource(R.string.settings_start_radius),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(3.0, 10.0, 25.0, 100.0).forEach { radius ->
                    val isSelected = tempDefaultRadius == radius
                    FilterChip(
                        selected = isSelected,
                        onClick = { tempDefaultRadius = radius },
                        label = { SettingsChoiceLabel("${radius.toInt()}\nkm") },
                        modifier = Modifier.weight(1f).height(choiceHeight)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Ordenación inicial
            Text(
                text = stringResource(R.string.settings_start_sort),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { tempDefaultSort = SortOption.CHEAPEST },
                    modifier = Modifier.weight(1f).height(choiceHeight),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (tempDefaultSort == SortOption.CHEAPEST) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (tempDefaultSort == SortOption.CHEAPEST) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = stringResource(R.string.settings_sort_cheapest),
                        fontWeight = if (tempDefaultSort == SortOption.CHEAPEST) FontWeight.Bold else FontWeight.Normal,
                        color = if (tempDefaultSort == SortOption.CHEAPEST) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }

                OutlinedButton(
                    onClick = { tempDefaultSort = SortOption.NEAREST },
                    modifier = Modifier.weight(1f).height(choiceHeight),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (tempDefaultSort == SortOption.NEAREST) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (tempDefaultSort == SortOption.NEAREST) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = stringResource(R.string.settings_sort_nearest),
                        fontWeight = if (tempDefaultSort == SortOption.NEAREST) FontWeight.Bold else FontWeight.Normal,
                        color = if (tempDefaultSort == SortOption.NEAREST) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(20.dp))

            // 4. Tema de la aplicación
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("SYSTEM" to stringResource(R.string.settings_theme_system), "LIGHT" to stringResource(R.string.settings_theme_light), "DARK" to stringResource(R.string.settings_theme_dark)).forEach { (mode, label) ->
                    val isSelected = tempThemeMode == mode
                    FilterChip(
                        selected = isSelected,
                        onClick = { tempThemeMode = mode },
                        label = { SettingsChoiceLabel(label) },
                        modifier = Modifier.weight(1f).height(choiceHeight)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(20.dp))

            // 5. Mantenimiento y Caché
            Text(
                text = stringResource(R.string.settings_data),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    onRefreshPrices()
                    onDismissRequest()
                },
                modifier = Modifier.fillMaxWidth().height(choiceHeight)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                SettingsChoiceLabel(stringResource(R.string.settings_refresh_prices))
            }

            Text(
                text = stringResource(R.string.settings_offline_note),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(stringResource(R.string.settings_privacy), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_remember_location), modifier = Modifier.weight(1f))
                androidx.compose.material3.Switch(checked = rememberLocation, onCheckedChange = { onClearData("remember") })
            }
            listOf("location" to stringResource(R.string.settings_clear_location), "favorites" to stringResource(R.string.settings_clear_favourites), "prices" to stringResource(R.string.settings_clear_prices), "map" to stringResource(R.string.settings_clear_map)).forEach { (kind, label) ->
                OutlinedButton(onClick = { onClearData(kind) }, modifier = Modifier.fillMaxWidth().height(choiceHeight)) { SettingsChoiceLabel(label) }
            }
            Spacer(modifier = Modifier.height(24.dp))

        }
            val dirty = tempVisibleFuels != visibleFuels || tempDefaultSelectedFuels != defaultSelectedFuels ||
                tempDefaultView != defaultView || tempDefaultRadius != defaultRadiusKm ||
                tempDefaultSort != defaultSort || tempThemeMode != themeMode
            Text(stringResource(if (dirty) R.string.settings_unsaved else R.string.settings_no_changes), modifier = Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onDismissRequest, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.settings_cancel)) }
            // Botón Guardar
            Button(
                onClick = {
                    onSavePreferences(
                        tempVisibleFuels,
                        tempDefaultSelectedFuels,
                        tempDefaultView,
                        tempDefaultRadius,
                        tempDefaultSort,
                        tempThemeMode
                    )
                    Toast.makeText(context, context.getString(R.string.settings_saved), Toast.LENGTH_SHORT).show()
                    onDismissRequest()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth().padding(horizontal = 20.dp)
                    .height(choiceHeight)
            ) {
                Text(stringResource(R.string.settings_save), fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 2, textAlign = TextAlign.Center)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/** Shared two-line labels prevent short options from becoming smaller buttons. */
@Composable
private fun SettingsChoiceLabel(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        maxLines = 2,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}
