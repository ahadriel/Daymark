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
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
        override fun onCreateScreen(intent: Intent): Screen = TravelHomeScreen(carContext)
    }
}

private fun money(value: Double): String =
    NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)

private class TravelHomeScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val places = LocalData.places(carContext)
        val ledgers = LocalData.ledgerEvents(carContext)
        val entries = LocalData.ledgerEntries(carContext)
        val selectedLedger = ledgers.firstOrNull()
        val ledgerEntries = entries.filter { selectedLedger != null && it.eventId == selectedLedger.id }
        val income = ledgerEntries.filter { it.kind == "income" }.sumOf { it.amount }
        val expenses = ledgerEntries.filter { it.kind != "income" }.sumOf { it.amount }
        val balance = (selectedLedger?.opening ?: 0.0) + income - expenses
        val now = System.currentTimeMillis()
        val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(now))
        val date = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(now))
        val builder = ItemList.Builder()

        builder.addItem(
            Row.Builder()
                .setTitle(CarText.create("Local time · $time"))
                .addText(CarText.create(date))
                .build()
        )

        builder.addItem(
            Row.Builder()
                .setTitle(CarText.create("Budget · " + (selectedLedger?.name ?: "Overview")))
                .addText(
                    CarText.create(
                        if (selectedLedger == null) {
                            "No ledger yet · Travel spend " + money(LocalData.spends(carContext).sumOf { it.amount })
                        } else {
                            "Balance " + money(balance) + " · Income " + money(income) + " · Spent " + money(expenses)
                        }
                    )
                )
                .setBrowsable(true)
                .setOnClickListener { screenManager.push(BudgetSummaryScreen(carContext)) }
                .build()
        )

        val trackingLabel = if (LocalData.tracking(carContext)) "tracking active" else "tracking paused"
        builder.addItem(
            Row.Builder()
                .setTitle(CarText.create("Trip overview"))
                .addText(CarText.create("%.1f km · %s".format(Locale.US, LocalData.tripKm(carContext), trackingLabel)))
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

private class BudgetSummaryScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val ledgers = LocalData.ledgerEvents(carContext)
        val entries = LocalData.ledgerEntries(carContext)
        val list = ItemList.Builder()

        if (ledgers.isEmpty()) {
            list.addItem(
                Row.Builder()
                    .setTitle(CarText.create("No budget ledger yet"))
                    .addText(CarText.create("Create a Daily, Travel or Custom ledger in EONIS on your phone."))
                    .build()
            )
        } else {
            ledgers.forEach { ledger ->
                val ledgerEntries = entries.filter { it.eventId == ledger.id }
                val income = ledgerEntries.filter { it.kind == "income" }.sumOf { it.amount }
                val expenses = ledgerEntries.filter { it.kind != "income" }.sumOf { it.amount }
                val balance = ledger.opening + income - expenses
                list.addItem(
                    Row.Builder()
                        .setTitle(CarText.create(ledger.name + " · " + money(balance)))
                        .addText(CarText.create("Opening " + money(ledger.opening) + " · In " + money(income) + " · Out " + money(expenses)))
                        .build()
                )
            }
        }

        val travelSpend = LocalData.spends(carContext).sumOf { it.amount }
        list.addItem(
            Row.Builder()
                .setTitle(CarText.create("Recorded travel expenses"))
                .addText(CarText.create(money(travelSpend) + " · " + LocalData.spends(carContext).size + " entries"))
                .build()
        )

        return ListTemplate.Builder()
            .setTitle("EONIS · Budget")
            .setHeaderAction(Action.BACK)
            .setSingleList(list.build())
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
                    .addText(CarText.create("%.1f km".format(Locale.US, LocalData.tripKm(carContext))))
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle(CarText.create("Fuel logged"))
                    .addText(CarText.create("%d fills · %s".format(fuels.size, money(totalFuel))))
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle(CarText.create("Travel expenses"))
                    .addText(CarText.create("%d entries · %s".format(spends.size, money(totalTravelSpend))))
                    .build()
            )
        fuels.take(3).forEach { fuel ->
            list.addItem(
                Row.Builder()
                    .setTitle(CarText.create("Fuel · %.1f L".format(Locale.US, fuel.litres)))
                    .addText(CarText.create(money(fuel.cost) + " · " + SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(fuel.time))))
                    .build()
            )
        }
        spends.take(3).forEach { spend ->
            list.addItem(
                Row.Builder()
                    .setTitle(CarText.create(spend.category + " · " + spend.title))
                    .addText(CarText.create(money(spend.amount)))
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
                    .addText(CarText.create("%.5f, %.5f".format(Locale.US, place.lat, place.lon)))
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
