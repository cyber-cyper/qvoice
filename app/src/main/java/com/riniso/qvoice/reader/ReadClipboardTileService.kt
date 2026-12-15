package com.riniso.qvoice.reader

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import com.riniso.qvoice.ui.ReaderActivity

/** A momentary navigation action, not a playback switch or clipboard reader. */
class ReadClipboardTileService : TileService() {
    // Only the latest tap may launch, once. Tile callbacks run on the main thread.
    private var generation = 0L

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.let {
            it.state = Tile.STATE_INACTIVE
            it.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val tap = ++generation
        try {
            if (isLocked) unlockAndRun { launchIfCurrent(tap) }
            else launchIfCurrent(tap)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Unable to open reader from tile", e)
        }
    }

    private fun launchIfCurrent(tap: Long) {
        if (tap != generation) return
        ++generation // Consume before any platform call; duplicate callbacks do nothing.
        try {
            if (isLocked) return
            val intent = Intent(this, ReaderActivity::class.java)
                .setAction(ReaderLaunchPolicy.ACTION_READ_CLIPBOARD)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            // This action offers consent only; ReaderActivity still checks focus,
            // keyguard and explicit confirmation before any clipboard access.
            if (Build.VERSION.SDK_INT >= 34) {
                val launch = PendingIntent.getActivity(
                    this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT,
                )
                startActivityAndCollapse(launch)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        } catch (e: RuntimeException) {
            Log.w(TAG, "Unable to open reader from tile", e)
        }
    }

    override fun onTileRemoved() {
        ++generation
        super.onTileRemoved()
    }

    override fun onDestroy() {
        ++generation
        super.onDestroy()
    }

    private companion object {
        const val TAG = "QVoiceReadTile"
    }
}
