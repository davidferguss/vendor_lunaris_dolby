/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lunaris.dolby

import android.media.audiofx.DynamicsProcessing

/**
 * Fixed gain in front of Dolby on the built-in speaker, from
 * R.integer.dolby_speaker_gain_db. Shared by every repository of this process.
 */
object SpeakerGain {
    private const val TAG = "SpeakerGain"
    private const val CHANNELS = 2

    private var effect: DynamicsProcessing? = null

    @Synchronized
    fun update(gainDb: Int, active: Boolean) {
        if (gainDb == 0 || !active) {
            release()
            return
        }
        try {
            if (effect?.hasControl() == true) return
        } catch (e: IllegalStateException) {
            DolbyConstants.dlog(TAG, "Effect is gone: ${e.message}")
        }
        release()
        try {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                CHANNELS,
                false, 0, // pre-EQ: unused
                false, 0, // MBC: unused
                false, 0, // post-EQ: unused
                false,    // limiter: unused
            ).setInputGainAllChannelsTo(gainDb.toFloat()).build()
            effect = DynamicsProcessing(0, 0, config).apply { setEnabled(true) }
        } catch (e: RuntimeException) {
            DolbyConstants.dlog(TAG, "Could not apply the speaker gain: ${e.message}")
            release()
        }
    }

    private fun release() {
        try {
            effect?.release()
        } catch (e: RuntimeException) {
            DolbyConstants.dlog(TAG, "Could not release the speaker gain: ${e.message}")
        }
        effect = null
    }
}
