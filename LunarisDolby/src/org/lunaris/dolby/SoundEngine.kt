/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lunaris.dolby

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemProperties
import android.os.UserHandle
import android.util.Log

/**
 * Lunaris Dolby and Sound by Bose never process audio together. persist.sys.sound_engine is
 * "bose" while Sound by Bose is on; with any other value Dolby follows its own switch, and
 * with both switches off audio stays unprocessed. Without Sound by Bose in the ROM the
 * property is never set and Dolby behaves as before.
 */
object SoundEngine {
    private const val TAG = "Dolby-SoundEngine"
    private const val PROP_ENGINE = "persist.sys.sound_engine"
    private const val DOLBY = "dolby"
    private const val BOSE = "bose"

    /** Ordered broadcast sent by the MiSound page before Sound by Bose takes audio. */
    const val ACTION_RELEASE_AUDIO = "org.lunaris.dolby.action.RELEASE_AUDIO"
    private const val MISOUND_PACKAGE = "com.nullcode.misound.xiaomi"
    private const val MISOUND_RELEASE_AUDIO = "com.nullcode.misound.xiaomi.action.RELEASE_AUDIO"

    /** Unprocessed audio in between, so the music is never cut. */
    private const val SETTLE_MS = 300L

    fun isBose(): Boolean = SystemProperties.get(PROP_ENGINE, DOLBY) == BOSE

    /**
     * Runs [onReady] on the main thread once Sound by Bose is off in the DSP. It is not
     * called when Sound by Bose could not be switched off: both engines running at the same
     * time make the speaker crackle.
     */
    fun takeFromBose(context: Context, onReady: () -> Unit) {
        if (!isBose()) {
            onReady()
            return
        }
        context.sendOrderedBroadcastAsUser(
            Intent(MISOUND_RELEASE_AUDIO)
                .setPackage(MISOUND_PACKAGE)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
            UserHandle.SYSTEM,
            null,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (resultCode != Activity.RESULT_OK) {
                        Log.e(TAG, "Sound by Bose is still on, leaving Dolby off")
                        return
                    }
                    SystemProperties.set(PROP_ENGINE, DOLBY)
                    Handler(Looper.getMainLooper()).postDelayed(onReady, SETTLE_MS)
                }
            },
            Handler(Looper.getMainLooper()),
            Activity.RESULT_OK,
            null,
            null,
        )
    }
}
