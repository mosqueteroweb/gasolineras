package com.gasolineras.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gasolineras.app.R
import com.gasolineras.app.domain.model.FuelType

/** What a screen reader should say: "1,769 euros por litro" rather than "1,769 euro barra L". */
@Composable
fun spokenPrice(fuel: FuelType, price: Double): String = stringResource(
    if (fuel.isPricedByKilo) R.string.price_spoken_kilo else R.string.price_spoken_litre,
    fuel.spokenNumber(price)
)

/** The Ministry leaves some opening hours blank. */
@Composable
fun scheduleText(schedule: String): String =
    schedule.ifBlank { stringResource(R.string.schedule_unknown) }
