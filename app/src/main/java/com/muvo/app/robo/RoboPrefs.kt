package com.muvo.app.robo

import android.content.Context

/** Estado persistente do modo ROBO (ligado, último insight, app observado). */
object RoboPrefs {
    private const val NAME = "muvo_robo"

    fun isActive(context: Context): Boolean =
        prefs(context).getBoolean("active", false)

    fun setActive(context: Context, active: Boolean) {
        prefs(context).edit().putBoolean("active", active).apply()
    }

    fun lastBank(context: Context): String =
        prefs(context).getString("last_bank", "").orEmpty()

    fun setLastBank(context: Context, label: String) {
        prefs(context).edit().putString("last_bank", label).apply()
    }

    fun lastSnapshot(context: Context): String =
        prefs(context).getString("last_snapshot", "").orEmpty()

    fun setLastSnapshot(context: Context, text: String) {
        prefs(context).edit().putString("last_snapshot", text.take(4000)).apply()
    }

    fun lastInsight(context: Context): String =
        prefs(context).getString("last_insight", "").orEmpty()

    fun setLastInsight(context: Context, text: String) {
        prefs(context).edit().putString("last_insight", text.take(2000)).apply()
    }

    fun lastSnapshotHash(context: Context): Int =
        prefs(context).getInt("last_hash", 0)

    fun setLastSnapshotHash(context: Context, hash: Int) {
        prefs(context).edit().putInt("last_hash", hash).apply()
    }

    /** Posição da bolha (px, canto superior esquerdo); -1 quando o usuário ainda não a moveu. */
    fun bubbleX(context: Context): Int = prefs(context).getInt("bubble_x", -1)

    fun bubbleY(context: Context): Int = prefs(context).getInt("bubble_y", -1)

    fun setBubblePosition(context: Context, x: Int, y: Int) {
        prefs(context).edit().putInt("bubble_x", x).putInt("bubble_y", y).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)
}
