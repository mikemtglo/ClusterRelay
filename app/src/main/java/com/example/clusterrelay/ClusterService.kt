package com.example.clusterrelay

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.DateTimeWithZone
import androidx.car.app.model.Template
import androidx.car.app.navigation.NavigationManager
import androidx.car.app.navigation.NavigationManagerCallback
import androidx.car.app.navigation.model.Destination
import androidx.car.app.navigation.model.Maneuver
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.navigation.model.Step
import androidx.car.app.navigation.model.TravelEstimate
import androidx.car.app.navigation.model.Trip
import androidx.car.app.validation.HostValidator
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import java.util.TimeZone

class ClusterService : CarAppService() {
    // Sideload/testing only: accept any host.
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = ClusterScreen(carContext)
    }
}

class ClusterScreen(ctx: CarContext) : Screen(ctx) {
    private val nav = ctx.getCarService(NavigationManager::class.java)
    private var started = false
    private val listener: () -> Unit = { relay() }

    init {
        nav.setNavigationManagerCallback(
            ContextCompat.getMainExecutor(ctx),
            object : NavigationManagerCallback {
                override fun onStopNavigation() {
                    started = false
                    NavState.carStatus = "Car asked to stop navigation"
                    invalidate()
                }
                override fun onAutoDriveEnabled() {}
            }
        )
        NavState.carStatus = "Car app running, waiting for Google Maps directions"
        NavState.addListener(listener)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                NavState.removeListener(listener)
                if (started) try { nav.navigationEnded() } catch (_: Exception) {}
                started = false
            }
        })
        relay()
    }

    private fun relay() {
        try {
            if (NavState.active) {
                if (!started) { nav.navigationStarted(); started = true }
                nav.updateTrip(buildTrip())
                NavState.carStatus = "Sent trip to car: ${NavState.title} | ${NavState.text}"
            } else if (started) {
                nav.navigationEnded(); started = false
                NavState.carStatus = "Maps navigation ended"
            }
        } catch (e: Exception) {
            NavState.carStatus = "Car API error: ${e.javaClass.simpleName}: ${e.message}"
        }
        invalidate()
    }

    private fun buildTrip(): Trip {
        val blob = listOf(NavState.title, NavState.text, NavState.sub).joinToString(" ")
        val cue = NavState.title.ifBlank { NavState.text.ifBlank { "Follow route" } }
        val road = NavState.text.ifBlank { NavState.title }
        val dist = Parse.distance(blob)
            ?: androidx.car.app.model.Distance.create(0.0, androidx.car.app.model.Distance.UNIT_METERS)
        val eta = DateTimeWithZone.create(System.currentTimeMillis() + 10 * 60_000L, TimeZone.getDefault())

        val step = Step.Builder(cue)
            .setManeuver(Maneuver.Builder(Parse.maneuver(blob)).build())
            .setRoad(road)
            .build()
        val stepEstimate = TravelEstimate.Builder(dist, eta).build()
        val destination = Destination.Builder().setName("Google Maps route").build()

        return Trip.Builder()
            .addDestination(destination, TravelEstimate.Builder(dist, eta).build())
            .addStep(step, stepEstimate)
            .setCurrentRoad(road)
            .setLoading(false)
            .build()
    }

    override fun onGetTemplate(): Template =
        NavigationTemplate.Builder()
            .setActionStrip(
                ActionStrip.Builder()
                    .addAction(
                        Action.Builder()
                            .setTitle("Close")
                            .setOnClickListener { carContext.finishCarApp() }
                            .build()
                    ).build()
            ).build()
}
