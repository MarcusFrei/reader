package com.example.bookreader.device

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.speech.tts.TextToSpeech

/**
 * Единая точка проверки возможностей устройства.
 * Звуковые функции (озвучка, фоновые звуки) будут спрашивать её и скрываться на читалках без динамиков.
 */
class DeviceCapabilities(private val context: Context) {
    val hasAudioOutput: Boolean
        get() = runCatching {
            val audio = context.getSystemService(AudioManager::class.java)
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_AUDIO_OUTPUT) &&
                audio?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.isNotEmpty() == true
        }.getOrDefault(false)

    val hasTtsEngine: Boolean
        get() = runCatching {
            context.packageManager
                .queryIntentServices(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), 0)
                .isNotEmpty()
        }.getOrDefault(false)

    val canPlayAudio: Boolean get() = hasAudioOutput
    val canUseTts: Boolean get() = hasAudioOutput && hasTtsEngine
}
