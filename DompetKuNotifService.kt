package com.dompetku.app

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.regex.Pattern

class DompetKuNotifService : NotificationListenerService() {

    private val packageToWallet = mapOf(
        "com.bca" to "BCA",
        "com.bca.mybca" to "BCA",
        "id.co.seabank.digitalbank" to "SeaBank",
        "com.bankmandiri.mandirionline" to "Mandiri",
        "id.co.bri.brimo" to "BRI",
        "src.com.bni" to "BNI",
        "com.gojek.app" to "GoPay",
        "com.gopay.app" to "GoPay",
        "id.dana" to "DANA",
        "ovo.id" to "OVO",
        "com.shopee.id" to "ShopeePay"
    )

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        val walletName = packageToWallet[pkg] ?: return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: text
        val combined = "$title $bigText".trim()
        if (combined.isEmpty()) return

        val prefs = getSharedPreferences("dk_notif_prefs", Context.MODE_PRIVATE)
        val allowedJson = prefs.getString("allowed_apps", "") ?: ""
        if (allowedJson.isNotEmpty() && !allowedJson.contains(walletName, ignoreCase = true)) {
            return
        }

        val amount = extractRupiahAmount(combined)
        if (amount <= 0L) return

        val lower = combined.lowercase(Locale.getDefault())
        val isIncome = lower.contains("terima") ||
                lower.contains("masuk") ||
                lower.contains("top up") ||
                lower.contains("topup") ||
                lower.contains("kredit") ||
                lower.contains("cashback")

        val txType = if (isIncome) "Pemasukan" else "Pengeluaran"
        val category = if (isIncome) "Lainnya" else "Belanja"

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        val dateStr = sdf.format(Date(sbn.postTime))

        val dedupKey = "apk_${pkg}_${sbn.postTime / 10000}_$amount"

        val txObj = JSONObject().apply {
            put("cid", dedupKey)
            put("date", dateStr)
            put("type", txType)
            put("category", category)
            put("wallet", walletName)
            put("amount", amount)
            put("desc", title.ifEmpty { bigText }.take(70))
        }

        val arr = try {
            JSONArray(prefs.getString("pending_tx", "[]") ?: "[]")
        } catch (e: Exception) {
            JSONArray()
        }

        for (i in 0 until arr.length()) {
            if (arr.optJSONObject(i)?.optString("cid") == dedupKey) return
        }
        arr.put(txObj)
        prefs.edit().putString("pending_tx", arr.toString()).apply()

        MainActivity.activeWebView?.let { wv ->
            val jsonArrStr = JSONArray().apply { put(txObj) }.toString()
            wv.post {
                wv.evaluateJavascript("window.onDompetKuNotifBatch && window.onDompetKuNotifBatch($jsonArrStr);", null)
            }
        }
    }

    private fun extractRupiahAmount(text: String): Long {
        val p = Pattern.compile("(?:rp\\.?|idr)\\s*([0-9][0-9.,]*)", Pattern.CASE_INSENSITIVE)
        val m = p.matcher(text)
        if (!m.find()) return 0L
        var raw = (m.group(1) ?: "").trim()
        raw = raw.replace(Regex("[,.]\\d{2}$"), "")
        raw = raw.replace(".", "").replace(",", "")
        return raw.toLongOrNull() ?: 0L
    }
}
