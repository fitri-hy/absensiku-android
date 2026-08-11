package com.fhylabs.attendance.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

class SettingsManager(context: Context) {
    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    private fun bool(k: String, d: Boolean) = prefs.getBoolean(k, d);
    private fun float(k: String, d: Float) = prefs.getFloat(k, d);
    private fun int(k: String, d: Int) = prefs.getInt(k, d);
    private fun string(k: String, d: String) = prefs.getString(k, null) ?: d
    private fun put(k: String, v: Any) {
        prefs.edit().apply {
            when (v) {
                is Boolean -> putBoolean(k, v); is Float -> putFloat(k, v); is Int -> putInt(
                k,
                v
            ); is String -> putString(k, v)
            }
        }.apply()
    }

    fun getSchoolName() = string("school_name", "Nama Sekolah");
    fun setSchoolName(v: String) = put("school_name", v.trim().ifBlank { "Nama Sekolah" })
    fun isTtsEnabled() = bool("tts_enabled", true);
    fun getTtsSpeed() = float("tts_speed", 1f);
    fun getTtsVolume() = int("tts_volume", 100);
    fun getTtsPitch() = float("tts_pitch", 1f);
    fun isVibrationEnabled() = bool("tts_vibration", true)
    fun setTtsEnabled(v: Boolean) = put("tts_enabled", v);
    fun setTtsSpeed(v: Float) = put("tts_speed", v);
    fun setTtsPitch(v: Float) = put("tts_pitch", v);
    fun setVibrationEnabled(v: Boolean) = put("tts_vibration", v)
    fun getTemplateSuccess() = string("tpl_success", "{nama}, absensi {tipe} berhasil.");
    fun getTemplateDuplicate() = string("tpl_duplicate", "{nama} sudah melakukan absensi {tipe}.");
    fun getTemplateError() = string("tpl_error", "QR Code tidak dapat dikenali.");
    fun getTemplateInvalid() = string("tpl_invalid", "QR Code tidak valid.")
    fun setTemplateSuccess(v: String) = put("tpl_success", v);
    fun setTemplateDuplicate(v: String) = put("tpl_duplicate", v);
    fun setTemplateError(v: String) = put("tpl_error", v);
    fun setTemplateInvalid(v: String) = put("tpl_invalid", v)
    fun isEntryEnabled() = bool("entry_enabled", true);
    fun isExitEnabled() = bool("exit_enabled", true);
    fun getEntryTime() = string("entry_time", "07:00");
    fun getExitTime() = string("exit_time", "15:00");
    fun getLateThreshold() = int("late_threshold", 15)
    fun setEntryEnabled(v: Boolean) = put("entry_enabled", v);
    fun setExitEnabled(v: Boolean) = put("exit_enabled", v);
    fun setEntryTime(v: String) = put("entry_time", v);
    fun setExitTime(v: String) = put("exit_time", v);
    fun setLateThreshold(v: Int) = put("late_threshold", v)
}

class TtsManager(private val context: Context) {
    private var tts: TextToSpeech? = null;
    private var initialized = false;
    private var settings: SettingsManager? = null;
    private var callback: TtsCallback? = null;

    interface TtsCallback {
        fun onSpeechFinished();
        fun onSpeechError(error: String)
    }

    fun init(s: SettingsManager, c: TtsCallback? = null) {
        settings = s; callback = c; if (initialized) return; tts = TextToSpeech(context) {
            if (it == TextToSpeech.SUCCESS) {
                val r = tts?.setLanguage(
                    Locale(
                        "id",
                        "ID"
                    )
                ); if (r == null || r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) tts?.setLanguage(
                    Locale.getDefault()
                ); tts?.setSpeechRate(s.getTtsSpeed()); tts?.setPitch(s.getTtsPitch()); initialized =
                    true
            }
        }
    }

    fun setCallback(c: TtsCallback?) {
        callback = c; tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onDone(id: String?) {
                callback?.onSpeechFinished()
            };
            override fun onError(id: String?) {
                callback?.onSpeechError("TTS error")
            };
            override fun onStart(id: String?) {}
        })
    }

    fun speak(text: String) {
        if (initialized && settings?.isTtsEnabled() == true) tts?.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "ATT_${UUID.randomUUID()}"
        )
    };
    fun stop() {
        tts?.stop()
    };
    fun shutdown() {
        tts?.shutdown(); tts = null; initialized = false
    }
}
