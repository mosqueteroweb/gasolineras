package com.gasolineras.app.ui.components

import com.gasolineras.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import com.gasolineras.app.ui.theme.priceColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.domain.model.GasStation
import com.gasolineras.app.ui.theme.cheapestHighlight
import com.gasolineras.app.ui.theme.glpHighlight
import com.gasolineras.app.ui.theme.isAppInDarkTheme

@Composable
fun StationCard(
    station: GasStation,
    selectedFuels: Set<FuelType>,
    visibleFuels: List<FuelType> = emptyList(),
    isCheapestInArea: Boolean = false,
    cheapestForFuels: List<FuelType> = emptyList(),
    onClick: () -> Unit,
    onNavigateClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val directionsLabel = stringResource(R.string.directions_to, station.cleanBrand, station.displayAddress)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.card_open_details), onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top row: Brand icon/avatar, Name, Open 24h tag, Favorite button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Brand Logo avatar
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(getBrandColor(station.cleanBrand))
                        .clearAndSetSemantics { },
                    contentAlignment = Alignment.Center
                ) {
                    // Decorative initials inside a fixed circle: keep them from outgrowing it with large text.
                    Text(
                        text = station.cleanBrand.take(2).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = (15f / LocalDensity.current.fontScale).sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = station.cleanBrand,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (station.isOpen24Hours) {
                            val isDark = isAppInDarkTheme()
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isDark) Color(0xFF1E3A5F) else Color(0xFFE3F2FD)
                            ) {
                                Text(
                                    text = "24H",
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color.White else Color(0xFF0D47A1),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "${station.displayAddress}, ${station.displayMunicipality}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Heart favorite button
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (station.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(if (station.isFavorite) R.string.favourite_remove else R.string.favourite_add, station.cleanBrand),
                        tint = if (station.isFavorite) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sub-row: Distance badge & Cheapest badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Distance badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = station.formattedDistance,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                val showCheapest = isCheapestInArea || cheapestForFuels.isNotEmpty()
                if (showCheapest) {
                    val fuelsLabel = if (cheapestForFuels.isNotEmpty()) {
                        stringResource(R.string.card_cheapest_for,
                            cheapestForFuels.map { stringResource(it.shortNameRes) }.joinToString(", "))
                    } else {
                        stringResource(R.string.card_cheapest)
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = cheapestHighlight().container,
                        modifier = Modifier.weight(1f, fill = false)
                            .clearAndSetSemantics { contentDescription = fuelsLabel.removePrefix("🏆 ") }
                    ) {
                        Text(
                            text = fuelsLabel,
                            color = cheapestHighlight().label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Fuel Prices Row for selected fuels (up to 3)
            val fuelsToShow = if (visibleFuels.isNotEmpty()) {
                visibleFuels.filter { selectedFuels.contains(it) }.take(3)
            } else {
                FuelType.entries.filter { selectedFuels.contains(it) }.take(3)
            }

            val showDays = fuelsToShow.any { it in station.oldPrices }
            if (fuelsToShow.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    fuelsToShow.forEach { fuel ->
                        val p = station.priceFor(fuel)
                        val pText = if (p != null) fuel.formatPrice(p) else "—"
                        val label = stringResource(fuel.shortNameRes)
                        val spokenValue = "$label: " + if (p != null) spokenPrice(fuel, p) else stringResource(R.string.price_none)
                        val oldDay = station.oldPriceDay(fuel)
                        val datedValue = if (oldDay != null) stringResource(R.string.price_day_spoken, spokenValue, oldDay) else spokenValue
                        val spoken = if (cheapestForFuels.contains(fuel))
                            stringResource(R.string.price_cheapest_suffix, datedValue) else datedValue
                        val isGLP = fuel == FuelType.GLP
                        val isCheapestThisFuel = cheapestForFuels.contains(fuel)
                        val highlight = when {
                            isCheapestThisFuel -> cheapestHighlight()
                            isGLP -> glpHighlight()
                            else -> null
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = highlight?.container ?: MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = spoken }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                BasicText(
                                    text = when {
                                        isCheapestThisFuel -> "🏆 $label"
                                        isGLP -> "🟢 $label"
                                        else -> label
                                    },
                                    style = TextStyle(
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        color = highlight?.label ?: MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = 10.5.sp)
                                )
                                // One line that shrinks with large text, instead of splitting "€/" and "L".
                                BasicText(
                                    text = pText,
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        color = highlight?.price ?: priceColor()
                                    ),
                                    maxLines = 1,
                                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 14.sp)
                                )
                                // The day goes on every price as soon as one of them is not from today.
                                if (showDays && p != null) {
                                    Text(
                                        text = oldDay ?: stringResource(R.string.price_today),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = highlight?.label ?: MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Destacado especial si tiene GLP pero GLP no estaba entre los seleccionados
            if (station.hasGLP && !selectedFuels.contains(FuelType.GLP)) {
                val glp = glpHighlight()
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = glp.container,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.card_glp_available),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = glp.label
                        )
                        Text(
                            text = listOfNotNull(station.formattedGlpPrice, station.oldPriceDay(FuelType.GLP)).joinToString(" · "),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = glp.price
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom row: Schedule + "Cómo llegar" button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = scheduleText(station.schedule),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onNavigateClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.height(48.dp).semantics { contentDescription = directionsLabel }
                ) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_go),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun getBrandColor(brand: String): Color {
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
