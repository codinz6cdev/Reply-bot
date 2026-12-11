package com.awaybot.app
import android.content.Context

object Prefs {
    const val DEFAULT_MSG = "Hi {name}, I'm not home right now (auto-reply sent at {time}). I'll get back to you when I'm back."
    private fun sp(c: Context) = c.getSharedPreferences("awaybot", Context.MODE_PRIVATE)

    // mode: 0 = OFF, 1 = ON (manual), 2 = AUTO (geofence)
    fun mode(c: Context) = sp(c).getInt("mode", 0)
    fun setMode(c: Context, v: Int) = sp(c).edit().putInt("mode", v).apply()
    fun away(c: Context) = sp(c).getBoolean("away", false)
    fun setAway(c: Context, v: Boolean) = sp(c).edit().putBoolean("away", v).apply()
    fun active(c: Context) = when (mode(c)) { 1 -> true; 2 -> away(c); else -> false }

    fun message(c: Context) = sp(c).getString("msg", DEFAULT_MSG)!!
    fun setMessage(c: Context, v: String) = sp(c).edit().putString("msg", v).apply()
    fun keywords(c: Context) = sp(c).getString("kw", "")!!
    fun setKeywords(c: Context, v: String) = sp(c).edit().putString("kw", v).apply()
    fun cooldownHours(c: Context) = sp(c).getFloat("cd", 3f)
    fun setCooldownHours(c: Context, v: Float) = sp(c).edit().putFloat("cd", v).apply()
    fun radius(c: Context) = sp(c).getFloat("radius", 200f)
    fun setRadius(c: Context, v: Float) = sp(c).edit().putFloat("radius", v).apply()
    fun ignoreGroups(c: Context) = sp(c).getBoolean("ig", true)
    fun setIgnoreGroups(c: Context, v: Boolean) = sp(c).edit().putBoolean("ig", v).apply()

    fun hasHome(c: Context) = sp(c).contains("lat")
    fun home(c: Context) = Pair(sp(c).getFloat("lat", 0f).toDouble(), sp(c).getFloat("lng", 0f).toDouble())
    fun setHome(c: Context, lat: Double, lng: Double) =
        sp(c).edit().putFloat("lat", lat.toFloat()).putFloat("lng", lng.toFloat()).apply()

    fun log(c: Context) = sp(c).getString("log", "")!!
    fun addLog(c: Context, line: String) {
        val lines = (listOf(line) + log(c).split("\n").filter { it.isNotBlank() }).take(30)
        sp(c).edit().putString("log", lines.joinToString("\n")).apply()
    }
}
