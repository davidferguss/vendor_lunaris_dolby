/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lunaris.dolby

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import org.lunaris.dolby.data.DolbyRepository
import org.lunaris.dolby.service.DolbyEffectService

/**
 * Sound by Bose is about to take audio: turn Dolby off, the same as with its own switch, and
 * report back whether the DSP did it. The sender only turns Sound by Bose on after that.
 */
class AudioReleaseReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SoundEngine.ACTION_RELEASE_AUDIO) return
        val off = try {
            DolbyRepository(context).use { it.releaseAudio() }
        } catch (e: Exception) {
            Log.e(TAG, "Could not turn Dolby off", e)
            false
        }
        if (off) DolbyEffectService.stop(context)
        Log.d(TAG, "Giving audio to Sound by Bose: off=$off")
        if (isOrderedBroadcast) {
            resultCode = if (off) Activity.RESULT_OK else Activity.RESULT_CANCELED
        }
    }

    companion object {
        private const val TAG = "Dolby-Release"
    }
}
