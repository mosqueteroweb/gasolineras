package com.gasolineras.app.domain.model

import androidx.annotation.StringRes
import com.gasolineras.app.R
import com.gasolineras.app.domain.util.NumberLocale
import java.util.Locale

enum class FuelType(
    val code: String,
    @StringRes val nameRes: Int,
    @StringRes val shortNameRes: Int
) {
    GASOLINA_95_E5(
        code = "Precio Gasolina 95 E5",
        nameRes = R.string.fuel_gasolina_95_e5,
        shortNameRes = R.string.fuel_gasolina_95_e5_short
    ),
    GASOLEO_A(
        code = "Precio Gasoleo A",
        nameRes = R.string.fuel_gasoleo_a,
        shortNameRes = R.string.fuel_gasoleo_a_short
    ),
    GASOLINA_98_E5(
        code = "Precio Gasolina 98 E5",
        nameRes = R.string.fuel_gasolina_98_e5,
        shortNameRes = R.string.fuel_gasolina_98_e5_short
    ),
    GASOLEO_PREMIUM(
        code = "Precio Gasoleo Premium",
        nameRes = R.string.fuel_gasoleo_premium,
        shortNameRes = R.string.fuel_gasoleo_premium_short
    ),
    GLP(
        code = "Precio Gases licuados del petróleo",
        nameRes = R.string.fuel_glp,
        shortNameRes = R.string.fuel_glp_short
    ),
    GNC(
        code = "Precio Gas Natural Comprimido",
        nameRes = R.string.fuel_gnc,
        shortNameRes = R.string.fuel_gnc_short
    ),
    GNL(
        code = "Precio Gas Natural Licuado",
        nameRes = R.string.fuel_gnl,
        shortNameRes = R.string.fuel_gnl_short
    ),
    BIODIESEL(
        code = "Precio Biodiesel",
        nameRes = R.string.fuel_biodiesel,
        shortNameRes = R.string.fuel_biodiesel_short
    ),
    GASOLEO_B(
        code = "Precio Gasoleo B",
        nameRes = R.string.fuel_gasoleo_b,
        shortNameRes = R.string.fuel_gasoleo_b_short
    ),
    ADBLUE(
        code = "Precio Adblue",
        nameRes = R.string.fuel_adblue,
        shortNameRes = R.string.fuel_adblue_short
    ),
    DIESEL_RENOVABLE(
        code = "Precio Diésel Renovable",
        nameRes = R.string.fuel_diesel_renovable,
        shortNameRes = R.string.fuel_diesel_renovable_short
    ),
    HIDROGENO(
        code = "Precio Hidrogeno",
        nameRes = R.string.fuel_hidrogeno,
        shortNameRes = R.string.fuel_hidrogeno_short
    );

    val unit: String
        get() = if (this in setOf(GNC, GNL, HIDROGENO)) "€/kg" else "€/L"

    val isPricedByKilo: Boolean
        get() = unit == "€/kg"

    fun formatPrice(price: Double, locale: Locale = NumberLocale.current): String =
        String.format(locale, "%.3f %s", price, unit)

    /** Price as plain digits for screen readers, to be read with "euros por litro/kilo". */
    fun spokenNumber(price: Double, locale: Locale = NumberLocale.current): String =
        String.format(locale, "%.3f", price)

    companion object {
        val default = GASOLINA_95_E5
    }
}
