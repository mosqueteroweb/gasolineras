package com.gasolineras.app.ui.components

import com.gasolineras.app.R
import androidx.core.net.toUri
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.gasolineras.app.domain.model.GasStation

object NavigationHelper {

    private const val GOOGLE_MAPS = "com.google.android.apps.maps"

    /** Time Google Maps needs to close its previous route before it accepts a new one. */
    private const val ROUTE_RESEND_MS = 1_000L

    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Starts driving directions to the station in the user's navigation app.
     *
     * A plain `geo:` link only shows the place, so Google Maps gets its turn-by-turn intent
     * (see [startGoogleMapsRoute]). Another navigator set as default for maps links (Waze,
     * OsmAnd…) keeps `geo:`.
     */
    fun navigateToStation(context: Context, station: GasStation) {
        val destination = "${station.latitude},${station.longitude}"
        val label = Uri.encode(station.cleanBrand + " - " + station.address)
        val geoIntent = Intent(Intent.ACTION_VIEW, "geo:$destination?q=$destination($label)".toUri())
        val googleMapsIntent = Intent(Intent.ACTION_VIEW, "google.navigation:q=$destination&mode=d".toUri())
            .setPackage(GOOGLE_MAPS)
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            "https://www.google.com/maps/dir/?api=1&destination=$destination&travelmode=driving&dir_action=navigate".toUri()
        )

        val attempts = if (prefersOtherNavigator(context, geoIntent)) {
            listOf(geoIntent, googleMapsIntent, webIntent)
        } else {
            listOf(googleMapsIntent, geoIntent, webIntent)
        }
        for (intent in attempts) {
            try {
                if (intent === googleMapsIntent) startGoogleMapsRoute(context, intent)
                else context.startActivity(intent)
                return
            } catch (e: ActivityNotFoundException) {
                // Try the next way of opening directions.
            }
        }
        Toast.makeText(context, context.getString(R.string.no_maps_app), Toast.LENGTH_SHORT).show()
    }

    /**
     * Google Maps ignores a new destination while it is already guiding, typically from its
     * floating window. Clearing its task ends that route, but the new one can be lost with it,
     * so the same destination is sent again once Maps has closed the old route.
     */
    private fun startGoogleMapsRoute(context: Context, intent: Intent) {
        mainHandler.removeCallbacksAndMessages(null)
        context.startActivity(
            Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        mainHandler.postDelayed({
            try {
                context.startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                // Google Maps was there a moment ago; nothing else to open.
            }
        }, ROUTE_RESEND_MS)
    }

    /** True when the user chose a navigator other than Google Maps as default for maps links. */
    private fun prefersOtherNavigator(context: Context, geoIntent: Intent): Boolean {
        val defaultApp = context.packageManager
            .resolveActivity(geoIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
        // With no default the system resolves to its chooser ("android" or a resolver package).
        return defaultApp != null && defaultApp != GOOGLE_MAPS && defaultApp != "android" &&
            !defaultApp.contains("resolver") && !defaultApp.contains("intentresolver")
    }

    /** Opens an external web page without crashing when the device has no browser. */
    fun openLink(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, context.getString(R.string.no_browser), Toast.LENGTH_SHORT).show()
        }
    }
}
