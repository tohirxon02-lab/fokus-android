package uz.shoolimxonov.fokus

import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class MainActivity : Activity() {

    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0B0F26")
        window.navigationBarColor = Color.parseColor("#080B1C")

        web = WebView(this)
        web.setBackgroundColor(Color.parseColor("#080B1C"))
        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.allowFileAccess = false
        s.allowContentAccess = false
        s.textZoom = 100
        web.addJavascriptInterface(Bridge(this), "Fokus")
        web.loadUrl("file:///android_asset/index.html")
        setContentView(web)
    }

    override fun onResume() {
        super.onResume()
        if (::web.isInitialized) {
            web.evaluateJavascript("window.nativeSync && window.nativeSync();", null)
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    class Bridge(private val ctx: Activity) {

        @JavascriptInterface
        fun ready(): Boolean = true

        @JavascriptInterface
        fun hasPerm(): Boolean {
            return try {
                val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ops.unsafeCheckOpNoThrow(
                        AppOpsManager.OPSTR_GET_USAGE_STATS,
                        android.os.Process.myUid(), ctx.packageName
                    )
                } else {
                    @Suppress("DEPRECATION")
                    ops.checkOpNoThrow(
                        AppOpsManager.OPSTR_GET_USAGE_STATS,
                        android.os.Process.myUid(), ctx.packageName
                    )
                }
                mode == AppOpsManager.MODE_ALLOWED
            } catch (e: Exception) {
                false
            }
        }

        @JavascriptInterface
        fun openPerm() {
            try {
                ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (e: Exception) {
                try { ctx.startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (e2: Exception) { }
            }
        }

        /** dayOffset: 0 = bugun, 1 = kecha ... */
        @JavascriptInterface
        fun stats(dayOffset: Int): String {
            val out = JSONObject()
            try {
                if (!hasPerm()) return out.put("err", "noperm").toString()

                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -dayOffset)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                val now = System.currentTimeMillis()
                val end = minOf(start + 24L * 60 * 60 * 1000, now)
                if (end <= start) return out.put("err", "range").toString()

                val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                val events = usm.queryEvents(start, end)

                val totals = HashMap<String, Long>()
                val openAt = HashMap<String, Long>()
                var unlocksKeyguard = 0
                var unlocksScreen = 0
                val ev = UsageEvents.Event()

                while (events.hasNextEvent()) {
                    events.getNextEvent(ev)
                    val pkg = ev.packageName ?: continue
                    when (ev.eventType) {
                        UsageEvents.Event.MOVE_TO_FOREGROUND -> openAt[pkg] = ev.timeStamp
                        UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                            val st = openAt.remove(pkg)
                            if (st != null && ev.timeStamp > st) {
                                totals[pkg] = (totals[pkg] ?: 0L) + (ev.timeStamp - st)
                            }
                        }
                        18 -> unlocksKeyguard++   // KEYGUARD_HIDDEN
                        15 -> unlocksScreen++     // SCREEN_INTERACTIVE
                    }
                }
                // hali ochiq turgan ilovalar
                for ((pkg, st) in openAt) {
                    if (end > st) totals[pkg] = (totals[pkg] ?: 0L) + (end - st)
                }

                // Zaxira: hodisalar bo'sh bo'lsa, kunlik statistikadan olamiz
                if (totals.isEmpty()) {
                    val list = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                    if (list != null) {
                        for (us in list) {
                            if (us.totalTimeInForeground > 0) {
                                totals[us.packageName] =
                                    (totals[us.packageName] ?: 0L) + us.totalTimeInForeground
                            }
                        }
                    }
                }

                val pm = ctx.packageManager
                val arr = JSONArray()
                var totalMs = 0L
                val sorted = totals.entries.sortedByDescending { it.value }
                for ((pkg, ms) in sorted) {
                    if (pkg == ctx.packageName) continue
                    totalMs += ms
                    if (arr.length() < 8 && ms >= 60_000L) {
                        val label = try {
                            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                        } catch (e: PackageManager.NameNotFoundException) {
                            pkg.substringAfterLast('.')
                        }
                        arr.put(JSONObject().put("n", label).put("m", (ms / 60000L).toInt()))
                    }
                }

                out.put("screenMin", (totalMs / 60000L).toInt())
                out.put("unlocks", if (unlocksKeyguard > 0) unlocksKeyguard else unlocksScreen)
                out.put("apps", arr)
                out.put("ok", true)
            } catch (e: Exception) {
                out.put("err", e.javaClass.simpleName)
            }
            return out.toString()
        }
    }
}
