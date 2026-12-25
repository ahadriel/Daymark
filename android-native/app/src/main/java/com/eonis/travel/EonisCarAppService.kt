package com.eonis.travel

import android.content.Intent
import android.net.Uri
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
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = FuelPlacesScreen(carContext)
    }
}

private class FuelPlacesScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val places=LocalData.places(carContext).filter { it.kind=="Fuel" }
        val builder=ItemList.Builder()
        places.take(8).forEach { place ->
            builder.addItem(Row.Builder()
                .setTitle(CarText.create(place.title))
                .addText(CarText.create("Saved fuel stop"))
                .setBrowsable(false)
                .setOnClickListener {
                    val uri=Uri.parse("geo:${place.lat},${place.lon}?q=${place.lat},${place.lon}(${Uri.encode(place.title)})")
                    carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE,uri))
                }.build())
        }
        if(places.isEmpty()) builder.addItem(Row.Builder().setTitle(CarText.create("No saved fuel stops")).addText(CarText.create("Add fuel stations in EONIS on your phone while parked.")).build())
        return ListTemplate.Builder().setTitle("EONIS · Fuel stops").setHeaderAction(Action.APP_ICON).setSingleList(builder.build()).build()
    }
}
