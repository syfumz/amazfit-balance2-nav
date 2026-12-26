package id.amazfit.navcompanion

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat

/**
 * Rich, profile-aware Turn-by-Turn Notification Engine for wearables that receive
 * navigation cards via companion apps (Mi Fitness, Huawei Health, Zepp, Gadgetbridge):
 * - `compact_band`: Xiaomi Smart Band 11 (212x520) / Huawei Band 9-11 Basic (194x368)
 * - `pro_band`: Huawei Band 11 Pro (286x482) — adds ETA clock, climb/pace & speed alerts
 * - `watch`: Redmi Watch 6 (432x514) / Amazfit GTR 1-2 / GTS 2e / Universal Watch
 */
object UniversalBandNotifier {

    const val CHANNEL_ID = "amazfit_nav_gtr1"
    const val CHANNEL_ALERTS_ID = "amazfit_nav_band_alerts"
    const val NOTIF_ID = 8766

    const val PROFILE_COMPACT_BAND = "compact_band"
    const val PROFILE_PRO_BAND = "pro_band"
    const val PROFILE_WATCH = "watch"

    @Volatile private var lastStageKey: String = ""
    @Volatile private var lastOverspeedMs: Long = 0L
    @Volatile private var lastWpKey: String = ""
    @Volatile private var lastHeadingBackSent: Boolean = false

    fun profileLabel(profile: String): String = when (profile) {
        PROFILE_COMPACT_BAND -> "Band Basic (Xiaomi Band 11 / Huawei Band)"
        PROFILE_PRO_BAND -> "Band Pro (Huawei Band 11 Pro)"
        else -> "Smartwatch (Redmi Watch 6 / GTR / Universal)"
    }

    fun resetState() {
        lastStageKey = ""
        lastOverspeedMs = 0L
        lastWpKey = ""
        lastHeadingBackSent = false
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Navigasi Band & Watch (Turn-by-Turn)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Petunjuk belokan real-time untuk Redmi Watch 6, Xiaomi Band 11, Huawei Band Basic/Pro, dan GTR 1"
                enableVibration(true)
            }
        )
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ALERTS_ID,
                "Peringatan Kecepatan & Waypoint",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Peringatan batas kecepatan, waypoint hiking, dan balik arah"
                enableVibration(true)
            }
        )
    }

    /**
     * Evaluates distance stages (300m, 150m, 50m, arrive), waypoint proximity,
     * auto heading-back transition, and overspeed alerts.
     */
    fun dispatchTurnUpdate(
        context: Context,
        profile: String,
        ongoing: Boolean,
        baseKey: String,
        maneuver: String,
        glyph: String,
        distToTurnM: Double,
        turnProgress: Double,
        streetInstruction: String,
        nextStreet: String,
        totalDistM: Double,
        etaSeconds: Int,
        arrivalClock: String,
        speedKmh: Int,
        speedLimit: Int,
        overspeed: Boolean,
        paceText: String,
        trailMode: Boolean,
        headingBack: Boolean,
        nextWpName: String,
        nextWpDistM: Int,
        climbAheadM: Int,
        destLabel: String
    ) {
        val now = System.currentTimeMillis()

        // 1. Heading back alert (once per reversal)
        if (headingBack && !lastHeadingBackSent) {
            lastHeadingBackSent = true
            val body = if (profile == PROFILE_COMPACT_BAND) {
                "Ke Start • ${fmtDist(totalDistM)}"
            } else {
                "Rute dibalik ke titik Start • Sisa ${fmtDist(totalDistM)} (ETA $arrivalClock)"
            }
            sendRaw(
                context = context,
                channelId = CHANNEL_ALERTS_ID,
                title = "↩ Balik Arah",
                body = body,
                ongoing = false
            )
        } else if (!headingBack) {
            lastHeadingBackSent = false
        }

        // 2. Overspeed warning (throttled every 20s)
        if (overspeed && speedLimit > 0 && now - lastOverspeedMs >= 20_000L) {
            lastOverspeedMs = now
            val title = "⚠ $speedKmh km/j (Maks $speedLimit)"
            val body = if (profile == PROFILE_COMPACT_BAND) {
                "Kurangi kecepatan!"
            } else {
                "Melebihi batas kecepatan $speedLimit km/j — kurangi laju Anda"
            }
            sendRaw(context, CHANNEL_ALERTS_ID, title, body, ongoing = false)
            return
        }

        // 3. Trail waypoint alert (<= 90m)
        if (trailMode && nextWpName.isNotBlank() && nextWpDistM in 1..90) {
            val wpKey = "${nextWpName}_${nextWpDistM / 30}"
            if (wpKey != lastWpKey) {
                lastWpKey = wpKey
                val climbSuffix = if (climbAheadM > 0) " • ↑${climbAheadM}m" else ""
                sendRaw(
                    context,
                    CHANNEL_ALERTS_ID,
                    "▲ $nextWpName",
                    "${nextWpDistM} m lagi$climbSuffix",
                    ongoing = false
                )
            }
        }

        // 4. 4-stage turn triggers: arrive, 50m, 150m, 300m
        val stage = when {
            maneuver == "arrive" && distToTurnM <= 35.0 -> "arr"
            distToTurnM <= 50.0 -> "50"
            distToTurnM in 110.0..180.0 -> "150"
            distToTurnM in 260.0..340.0 -> "300"
            else -> return
        }

        val stageKey = "${baseKey}_$stage"
        if (stageKey == lastStageKey) return
        lastStageKey = stageKey

        if (stage == "arr") {
            sendRaw(
                context = context,
                channelId = CHANNEL_ID,
                title = "🏁 Tiba di Tujuan",
                body = destLabel.ifBlank { "Anda telah sampai" },
                ongoing = false
            )
            return
        }

        val bar = buildProgressBar(turnProgress)
        val distStr = fmtDist(distToTurnM)
        val etaStr = fmtEta(etaSeconds)
        val shortStreet = streetInstruction.trim().ifBlank { "Lanjutkan perjalanan" }

        val (title, body) = when (profile) {
            PROFILE_COMPACT_BAND -> {
                // Ultra-clean 2-line card tailored for 212x520 (Xiaomi Band 11) & 194x368 (Huawei Band Basic)
                val t = "$glyph $distStr $bar"
                val b = if (trailMode && climbAheadM > 0) {
                    "${shortStreet.take(22)}\n$etaStr • ↑${climbAheadM}m"
                } else {
                    "${shortStreet.take(24)}\n$etaStr • ${fmtDist(totalDistM)}"
                }
                t to b
            }

            PROFILE_PRO_BAND -> {
                // Tailored for Huawei Band 11 Pro (286x482)
                val t = "$glyph $distStr • $arrivalClock"
                val meta = if (trailMode) {
                    val pacePart = if (paceText != "--:--") " • $paceText/km" else ""
                    val wpPart = if (nextWpName.isNotBlank()) " • ${nextWpName.take(12)}" else ""
                    "$bar ↑${climbAheadM}m$pacePart$wpPart"
                } else {
                    val spdPart = if (speedLimit > 0) "$speedKmh/$speedLimit km/j" else "$speedKmh km/j"
                    "$bar $etaStr • ${fmtDist(totalDistM)} • $spdPart"
                }
                t to "${shortStreet.take(36)}\n$meta"
            }

            else -> {
                // Full card for Redmi Watch 6 (432x514), GTR 1/2, Universal Watch
                val t = "$glyph $distStr — ${fmtDist(totalDistM)}"
                val nextLine = if (nextStreet.isNotBlank() && nextStreet != shortStreet) {
                    "Lalu: ${nextStreet.take(30)}"
                } else {
                    "ETA $etaStr ($arrivalClock)"
                }
                val extra = if (trailMode && climbAheadM > 0) {
                    "↑${climbAheadM}m • $paceText/km"
                } else if (speedLimit > 0) {
                    "$speedKmh/$speedLimit km/j"
                } else {
                    "$speedKmh km/j"
                }
                t to "${shortStreet.take(42)}\n$bar $nextLine • $extra"
            }
        }

        sendRaw(
            context = context,
            channelId = CHANNEL_ID,
            title = title,
            body = body,
            ongoing = ongoing && stage != "arr"
        )
    }

    fun sendTestNotification(context: Context, profile: String) {
        ensureChannels(context)
        val (title, body) = when (profile) {
            PROFILE_COMPACT_BAND -> "↱ 120 m ▰▰▰▱▱" to "Jl. Sudirman\n14 mnt • 4.2 km"
            PROFILE_PRO_BAND -> "↱ 120 m • 18:45" to "Jl. Sudirman → Bundaran HI\n▰▰▰▱▱ 14 mnt • 4.2 km • 38/60 km/j"
            else -> "↱ 120 m — 4.2 km" to "Belok kanan ke Jl. Sudirman\n▰▰▰▱▱ ETA 14 mnt (18:45) • 38/60 km/j"
        }
        sendRaw(context, CHANNEL_ID, title, body, ongoing = false)
    }

    private fun sendRaw(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        ongoing: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            ensureChannels(context)
            val mgr = context.getSystemService(NotificationManager::class.java) ?: return
            val notif = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_menu_directions)
                .setContentTitle(title)
                .setContentText(body.lineSequence().firstOrNull() ?: body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
                .setOngoing(ongoing)
                .setOnlyAlertOnce(false)
                .setAutoCancel(!ongoing)
                .build()
            mgr.notify(NOTIF_ID, notif)
        } catch (_: Exception) {
        }
    }

    fun clearOngoing(context: Context) {
        try {
            val mgr = context.getSystemService(NotificationManager::class.java) ?: return
            mgr.cancel(NOTIF_ID)
        } catch (_: Exception) {
        }
    }

    private fun buildProgressBar(progress: Double): String {
        val total = 5
        val filled = (progress.coerceIn(0.0, 1.0) * total).toInt().coerceIn(0, total)
        return "▰".repeat(filled) + "▱".repeat(total - filled)
    }

    private fun fmtDist(meters: Double): String {
        return if (meters >= 1000.0) {
            String.format(java.util.Locale.US, "%.1f km", meters / 1000.0)
        } else {
            "${meters.toInt().coerceAtLeast(0)} m"
        }
    }

    private fun fmtEta(seconds: Int): String {
        if (seconds <= 0) return "--"
        val mins = (seconds / 60).coerceAtLeast(1)
        return if (mins >= 60) "${mins / 60}j ${mins % 60}m" else "$mins mnt"
    }
}
