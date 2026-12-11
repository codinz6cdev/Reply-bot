package com.awaybot.app
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.*

object Geo {
    @SuppressLint("MissingPermission")
    fun register(c: Context) {
        if (!Prefs.hasHome(c)) return
        val (lat, lng) = Prefs.home(c)
        val g = Geofence.Builder().setRequestId("home")
            .setCircularRegion(lat, lng, Prefs.radius(c))
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
            .build()
        val req = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER).addGeofence(g).build()
        val pi = PendingIntent.getBroadcast(c, 0, Intent(c, GeoReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
        try { LocationServices.getGeofencingClient(c).addGeofences(req, pi) } catch (_: Exception) {}
    }
}

class GeoReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val e = GeofencingEvent.fromIntent(i) ?: return
        if (e.hasError()) return
        when (e.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_EXIT -> Prefs.setAway(c, true)
            Geofence.GEOFENCE_TRANSITION_ENTER -> Prefs.setAway(c, false)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { Geo.register(c) }
}
