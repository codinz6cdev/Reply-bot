package com.awaybot.app
import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.text.SimpleDateFormat
import java.util.*

class WaListener : NotificationListenerService() {
    private val last = HashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.whatsapp" && sbn.packageName != "com.whatsapp.w4b") return
        if (!Prefs.active(this)) return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val ex = n.extras
        val name = ex.getCharSequence("android.title")?.toString() ?: return
        val text = ex.getCharSequence("android.text")?.toString() ?: ""
        val isGroup = ex.getBoolean("android.isGroupConversation") || ex.getCharSequence("android.conversationTitle") != null
        if (Prefs.ignoreGroups(this) && isGroup) return
        if (name == "WhatsApp" || Regex("\\d+ (new )?messages?").containsMatchIn(text)) return

        val now = System.currentTimeMillis()
        val cd = (Prefs.cooldownHours(this) * 3600000).toLong()
        if (now - (last[name] ?: 0L) < cd) return

        val actions = (n.actions?.toList() ?: emptyList()) + Notification.WearableExtender(n).actions
        val a = actions.firstOrNull { it.remoteInputs?.isNotEmpty() == true } ?: return
        val reply = buildReply(name, text, now)

        try {
            val inputs = a.remoteInputs
            val b = Bundle().apply { putCharSequence(inputs[0].resultKey, reply) }
            val intent = Intent()
            RemoteInput.addResultsToIntent(inputs, intent, b)
            a.actionIntent.send(this, 0, intent)
            last[name] = now
            Prefs.addLog(this, "${SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(now))}  $name")
        } catch (_: Exception) {}
    }

    private fun buildReply(name: String, text: String, now: Long): String {
        // Keyword replies: one per line, "keyword=reply"
        for (line in Prefs.keywords(this).lines()) {
            val i = line.indexOf('=')
            if (i <= 0) continue
            val k = line.substring(0, i).trim()
            if (k.isNotEmpty() && text.contains(k, ignoreCase = true)) return fill(line.substring(i + 1).trim(), name, now)
        }
        return fill(Prefs.message(this), name, now)
    }

    private fun fill(t: String, name: String, now: Long) =
        t.replace("{name}", name).replace("{time}", SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)))
}
