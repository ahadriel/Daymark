package com.eonis.travel

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*

class TripLocationService : Service() {
    private lateinit var client: FusedLocationProviderClient
    private lateinit var callback: LocationCallback
    private val dwell = mutableMapOf<String, Long>()
    private val alerted = mutableMapOf<String, Long>()
    private var previous: Location? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification: Notification = NotificationCompat.Builder(this, "trip_tracking")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("EONIS trip tracking is on")
            .setContentText("Distance and saved fuel-stop arrival alerts are active. Tap to open EONIS.")
            .setContentIntent(open).setOngoing(true).setPriority(NotificationCompat.PRIORITY_LOW).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(41, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION) else startForeground(41, notification)
        client = LocationServices.getFusedLocationProviderClient(this)
        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                previous?.let { old ->
                    val delta = old.distanceTo(loc).toDouble() / 1000.0
                    if (delta in 0.01..2.0) LocalData.setTripKm(this@TripLocationService, LocalData.tripKm(this@TripLocationService) + delta)
                }
                previous = loc
                checkFuelStops(loc)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return START_NOT_STICKY
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 15000L)
            .setMinUpdateDistanceMeters(20f).build()
        client.requestLocationUpdates(request, callback, mainLooper)
        return START_STICKY
    }

    private fun checkFuelStops(loc: Location) {
        val now = System.currentTimeMillis()
        val stopped = loc.hasSpeed() && loc.speed <= 2.0f
        LocalData.places(this).forEach { place ->
            val target = Location("saved").apply { latitude = place.lat; longitude = place.lon }
            val distance = loc.distanceTo(target)
            val key = place.title + ":" + place.lat + ":" + place.lon + ":" + place.kind
            if (stopped && distance <= 120f) {
                val since = dwell.getOrPut(key) { now }
                val last = alerted[key] ?: 0L
                if (now - since >= 90000L && now - last >= 3600000L) {
                    val open = PendingIntent.getActivity(this, key.hashCode(), Intent(this, MainActivity::class.java).apply {
                        putExtra("eonis_open_travel", true)
                    }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    val action = when (place.kind.lowercase()) {
                        "fuel" -> "log a fuel fill-up or expense"
                        "parking" -> "log parking or an expense"
                        "food" -> "log a food stop or expense"
                        "rest" -> "record this rest stop"
                        else -> "view this saved place or add an expense"
                    }
                    val notification = NotificationCompat.Builder(this, "place_alerts")
                        .setSmallIcon(android.R.drawable.ic_dialog_map)
                        .setContentTitle("Stopped near " + place.title + "?")
                        .setContentText("You have been stationary near this saved " + place.kind.lowercase() + " place. Open EONIS to " + action + ".")
                        .setContentIntent(open).setAutoCancel(true).build()
                    (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(key.hashCode(), notification)
                    alerted[key] = now
                }
            } else {
                dwell.remove(key)
            }
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel("trip_tracking", "Trip tracking", NotificationManager.IMPORTANCE_LOW))
            manager.createNotificationChannel(NotificationChannel("place_alerts", "Nearby fuel-stop prompts", NotificationManager.IMPORTANCE_DEFAULT))
        }
    }

    override fun onDestroy() {
        if (::client.isInitialized && ::callback.isInitialized) client.removeLocationUpdates(callback)
        LocalData.setTracking(this, false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
