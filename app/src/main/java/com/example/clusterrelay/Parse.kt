package com.example.clusterrelay

import androidx.car.app.model.Distance
import androidx.car.app.navigation.model.Maneuver

/** Best-effort parsing of Google Maps' navigation notification text. */
object Parse {
    private val dist = Regex("""(\d+(?:[.,]\d+)?)\s*(ft|feet|mi|miles?|km|m|yd)\b""", RegexOption.IGNORE_CASE)

    fun distance(s: String): Distance? {
        val m = dist.find(s) ?: return null
        val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val unit = when (m.groupValues[2].lowercase()) {
            "ft", "feet" -> Distance.UNIT_FEET
            "mi", "mile", "miles" -> Distance.UNIT_MILES
            "km" -> Distance.UNIT_KILOMETERS
            "yd" -> Distance.UNIT_YARDS
            else -> Distance.UNIT_METERS
        }
        return Distance.create(v, unit)
    }

    fun maneuver(s: String): Int {
        val t = s.lowercase()
        val left = "left" in t
        val right = "right" in t
        return when {
            "u-turn" in t || "u turn" in t ->
                if (right) Maneuver.TYPE_U_TURN_RIGHT else Maneuver.TYPE_U_TURN_LEFT
            "sharp" in t && left -> Maneuver.TYPE_TURN_SHARP_LEFT
            "sharp" in t && right -> Maneuver.TYPE_TURN_SHARP_RIGHT
            "slight" in t && left -> Maneuver.TYPE_TURN_SLIGHT_LEFT
            "slight" in t && right -> Maneuver.TYPE_TURN_SLIGHT_RIGHT
            "keep" in t && left -> Maneuver.TYPE_KEEP_LEFT
            "keep" in t && right -> Maneuver.TYPE_KEEP_RIGHT
            "merge" in t && left -> Maneuver.TYPE_MERGE_LEFT
            "merge" in t && right -> Maneuver.TYPE_MERGE_RIGHT
            left -> Maneuver.TYPE_TURN_NORMAL_LEFT
            right -> Maneuver.TYPE_TURN_NORMAL_RIGHT
            "arrive" in t || "destination" in t -> Maneuver.TYPE_DESTINATION
            "continue" in t || "head" in t || "straight" in t -> Maneuver.TYPE_STRAIGHT
            else -> Maneuver.TYPE_UNKNOWN
        }
    }
}
