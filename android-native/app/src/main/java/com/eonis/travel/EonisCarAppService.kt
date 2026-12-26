package com.eonis.travel

import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.CarText
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator

class EonisCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator {
        return if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(this)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build()
        }
    }

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = FuelPlacesScreen(carContext)
    }
}

private class FuelPlacesScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val places = LocalData.places(carContext)
        val builder = ItemList.Builder()
        val trackingLabel = if (LocalData.tracking(carContext)) "tracking active" else "tracking paused"

        builder.addItem(
            Row.Builder()
                .setTitle(CarText.create("Trip overview"))
                .addText(CarText.create("%.1f km · %s".format(LocalData.tripKm(carContext), trackingLabel)))
                .setBrowsable(true)
                .setOnClickListener { screenManager.push(TripSummaryScreen(carContext)) }
                .build()
        )

        places.take(8).forEach { place ->
            builder.addItem(
                Row.Builder()
                    .setTitle(CarText.create(place.title))
                    .addText(CarText.create(place.kind + " · saved place"))
                    .setBrowsable(true)
                    .setOnClickListener { screenManager.push(FuelPlaceDetailScreen(carContext, place)) }
                    .build()
            )
        }
        if (places.isEmpty()) {
            builder.addItem(
                Row.Builder()
                    .setTitle(CarText.create("No saved places yet"))
                    .addText(CarText.create("Add fuel, food, parking or rest stops in EONIS on your phone while parked. EONIS never starts or changes navigation routes."))
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setTitle("EONIS · Travel companion")
            .setHeaderAction(Action.APP_ICON)
            .setSingleList(builder.build())
            .build()
    }
}

private class TripSummaryScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val fuels = LocalData.fuels(carContext).sortedByDescending { it.time }
        val spends = LocalData.spends(carContext).sortedByDescending { it.time }
        val totalFuel = fuels.sumOf { it.cost }
        val totalTravelSpend = spends.sumOf { it.amount }
        val list = ItemList.Builder()
            .addItem(
                Row.Builder()
                    .setTitle(CarText.create("Distance recorded"))
                    .addText(CarText.create("%.1f km".format(LocalData.tripKm(carContext))))
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle(CarText.create("Fuel logged"))
                    .addText(CarText.create("%d fills · ₹%.0f".format(fuels.size, totalFuel)))
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle(CarText.create("Travel expenses"))
                    .addText(CarText.create("%d entries · ₹%.0f".format(spends.size, totalTravelSpend)))
                    .build()
            )
        fuels.take(3).forEach { fuel ->
            list.addItem(
                Row.Builder()
                    .setTitle(CarText.create("Fuel · %.1f L".format(fuel.litres)))
                    .addText(CarText.create("₹%.0f · %s".format(fuel.cost, java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault()).format(java.util.Date(fuel.time)))))
                    .build()
            )
        }
        spends.take(3).forEach { spend ->
            list.addItem(
                Row.Builder()
                    .setTitle(CarText.create(spend.category + " · " + spend.title))
                    .addText(CarText.create("₹%.0f".format(spend.amount)))
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setTitle("EONIS · Trip summary")
            .setHeaderAction(Action.BACK)
            .setSingleList(list.build())
            .build()
    }
}

private class FuelPlaceDetailScreen(carContext: CarContext, private val place: SavedPlace) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
            .addItem(
                Row.Builder()
                    .setTitle(CarText.create("Saved location"))
                    .addText(CarText.create("%.5f, %.5f".format(place.lat, place.lon)))
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle(CarText.create("Stop reminder"))
                    .addText(CarText.create("When parked, open EONIS on your phone to record a visit, fuel fill-up or expense. EONIS does not modify your navigation."))
                    .build()
            )
            .build()
        return ListTemplate.Builder()
            .setTitle(place.title)
            .setHeaderAction(Action.BACK)
            .setSingleList(list)
            .build()
    }
}
