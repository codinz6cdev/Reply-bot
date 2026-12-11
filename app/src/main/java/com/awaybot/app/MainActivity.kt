package com.awaybot.app
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.button.MaterialButtonToggleGroup

class MainActivity : AppCompatActivity() {
    private var pending: (() -> Unit)? = null
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ensurePerms() }
    private lateinit var dot: View
    private lateinit var statusTitle: TextView
    private lateinit var statusDetail: TextView
    private lateinit var modeHint: TextView
    private lateinit var logView: TextView

    private fun has(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun ensurePerms(then: (() -> Unit)? = null) {
        if (then != null) pending = then
        if (!has(Manifest.permission.ACCESS_FINE_LOCATION)) { permLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION); return }
        if (Build.VERSION.SDK_INT >= 29 && !has(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
            Toast.makeText(this, "Choose \"Allow all the time\"", Toast.LENGTH_LONG).show()
            permLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION); return
        }
        pending?.invoke(); pending = null
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContentView(R.layout.activity_main)
        dot = findViewById(R.id.dot)
        statusTitle = findViewById(R.id.statusTitle)
        statusDetail = findViewById(R.id.statusDetail)
        modeHint = findViewById(R.id.modeHint)
        logView = findViewById(R.id.log)

        val modes = findViewById<MaterialButtonToggleGroup>(R.id.modes)
        modes.check(when (Prefs.mode(this)) { 1 -> R.id.modeOn; 2 -> R.id.modeAuto; else -> R.id.modeOff })
        modes.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            Prefs.setMode(this, when (id) { R.id.modeOn -> 1; R.id.modeAuto -> 2; else -> 0 })
            if (id == R.id.modeAuto) ensurePerms { Geo.register(this); refresh() }
            refresh()
        }

        val msg = findViewById<EditText>(R.id.msg); msg.setText(Prefs.message(this))
        val kw = findViewById<EditText>(R.id.kw); kw.setText(Prefs.keywords(this))
        val cd = findViewById<EditText>(R.id.cd); cd.setText(Prefs.cooldownHours(this).toString())
        val rad = findViewById<EditText>(R.id.rad); rad.setText(Prefs.radius(this).toInt().toString())
        val ig = findViewById<CompoundButton>(R.id.ig); ig.isChecked = Prefs.ignoreGroups(this)

        findViewById<View>(R.id.save).setOnClickListener {
            Prefs.setMessage(this, msg.text.toString())
            Prefs.setKeywords(this, kw.text.toString())
            Prefs.setCooldownHours(this, cd.text.toString().toFloatOrNull() ?: 3f)
            Prefs.setRadius(this, (rad.text.toString().toFloatOrNull() ?: 200f).coerceAtLeast(100f))
            Prefs.setIgnoreGroups(this, ig.isChecked)
            Geo.register(this)
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show(); refresh()
        }
        findViewById<View>(R.id.sethome).setOnClickListener {
            ensurePerms {
                @Suppress("MissingPermission")
                LocationServices.getFusedLocationProviderClient(this)
                    .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { l ->
                        if (l == null) { Toast.makeText(this, "Couldn't get location. Turn GPS on.", Toast.LENGTH_LONG).show() }
                        else {
                            Prefs.setHome(this, l.latitude, l.longitude)
                            Prefs.setAway(this, false)
                            Geo.register(this)
                            Toast.makeText(this, "Home saved", Toast.LENGTH_SHORT).show(); refresh()
                        }
                    }
            }
        }
        findViewById<View>(R.id.access).setOnClickListener {
            startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
        }
        findViewById<View>(R.id.battery).setOnClickListener {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        val access = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?.contains(packageName) == true
        val active = Prefs.active(this)
        dot.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, if (active) R.color.ok else R.color.idle))
        statusTitle.text = if (active) "Auto-reply is active" else "Auto-reply is inactive"

        val mode = Prefs.mode(this)
        modeHint.text = when (mode) {
            1 -> "Replies to every new message until you turn it off."
            2 -> "Replies only while you are outside your home area."
            else -> "Auto-reply is disabled."
        }
        val location = when {
            mode != 2 -> null
            !Prefs.hasHome(this) -> "Location: home not set"
            Prefs.away(this) -> "Location: away from home"
            else -> "Location: at home"
        }
        val lines = mutableListOf<String>()
        location?.let { lines.add(it) }
        lines.add("Notification access: " + if (access) "granted" else "required")
        statusDetail.text = lines.joinToString("\n")
        logView.text = Prefs.log(this).ifBlank { "No replies sent yet." }
    }
}
