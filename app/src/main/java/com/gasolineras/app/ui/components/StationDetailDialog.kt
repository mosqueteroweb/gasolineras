package com.gasolineras.app.ui.components

import com.gasolineras.app.R
import androidx.compose.ui.res.stringResource
import com.gasolineras.app.ui.theme.priceColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.ui.theme.glpHighlight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasolineras.app.domain.model.GasStation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationDetailDialog(
    station: GasStation,
    onDismiss: () -> Unit,
    onNavigate: () -> Unit,
    onToggleFavorite: () -> Unit,
    distanceOrigin: String? = null,
    preferredFuels: List<FuelType> = emptyList()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header: Brand Avatar + Name + Municipality + Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(getDetailBrandColor(station.cleanBrand))
                        .clearAndSetSemantics { },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = station.cleanBrand.take(2).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = station.cleanBrand,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = station.displayPlace,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (station.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(if (station.isFavorite) R.string.favourite_remove else R.string.favourite_add, station.cleanBrand),
                        tint = if (station.isFavorite) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(14.dp))

            // Location
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (station.postalCode.isBlank()) station.displayAddress
                        else stringResource(R.string.detail_address_postcode, station.displayAddress, station.postalCode),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Schedule info
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = scheduleText(station.schedule),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Distance
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.detail_distance, station.formattedDistance,
                        distanceOrigin ?: stringResource(R.string.detail_reference_point)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // GLP Highlight
            if (station.hasGLP) {
                val glp = glpHighlight()
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = glp.container,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.detail_has_glp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = glp.label
                            )
                            Text(
                                text = stringResource(R.string.detail_glp_pump),
                                fontSize = 11.sp,
                                color = glp.label.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = listOfNotNull(station.formattedGlpPrice, station.oldPriceDay(FuelType.GLP)).joinToString(" · "),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = glp.price
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Prices Title
            Text(
                text = stringResource(R.string.detail_fuels),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Prices list
            if (station.prices.isEmpty()) {
                Text(
                    text = stringResource(R.string.detail_no_prices),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            } else {
                // Same order as the fuel buttons first, then the rest in the usual catalogue order.
                val order = preferredFuels + FuelType.entries.filterNot { it in preferredFuels }
                station.prices.entries.sortedBy { order.indexOf(it.key) }.forEach { (fuelType, price) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val fuelName = stringResource(fuelType.nameRes)
                            val oldDay = station.oldPriceDay(fuelType)
                            val spokenValue = "$fuelName: " + spokenPrice(fuelType, price)
                            val spoken = if (oldDay != null) stringResource(R.string.price_day_spoken, spokenValue, oldDay) else spokenValue
                            Text(
                                text = fuelName,
                                // Read as one item: "Gasolina 95 E5: 1,619 euros por litro".
                                modifier = Modifier.weight(1f).clearAndSetSemantics {
                                    contentDescription = spoken
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = listOfNotNull(fuelType.formatPrice(price), oldDay).joinToString(" · "),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = priceColor(),
                                softWrap = false,
                                modifier = Modifier.clearAndSetSemantics { }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Navigation button - large, ergonomic for one-handed thumb click
            Button(
                onClick = onNavigate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(
                    imageVector = Icons.Default.Navigation,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.detail_directions_gps),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun getDetailBrandColor(brand: String): Color {
    val b = brand.uppercase()
    return when {
        b.contains("REPSOL") -> Color(0xFFF05023)
        b.contains("CEPSA") -> Color(0xFFD61A22)
        b.contains("BP") -> Color(0xFF009900)
        b.contains("GALP") -> Color(0xFFFF6600)
        b.contains("SHELL") -> Color(0xFFFBCE07)
        b.contains("PLENOIL") -> Color(0xFF005691)
        b.contains("BALLENOIL") -> Color(0xFF0088CC)
        b.contains("PETROPRIX") -> Color(0xFF00A651)
        b.contains("AVIA") -> Color(0xFFE20613)
        b.contains("CARREFOUR") -> Color(0xFF00387B)
        b.contains("ALCAMPO") -> Color(0xFFE2001A)
        else -> Color(0xFF546E7A)
    }
}
