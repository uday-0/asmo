package com.asmo.browser

import android.system.Os
import org.wpewebkit.WPEApplication

class AsmoApplication : WPEApplication() {
    override fun onCreate() {
        // Must be set before WPE/GStreamer initializes in both the main and :WPEWebProcess* processes.
        Os.setenv("GST_PLUGIN_FEATURE_RANK", GST_PLUGIN_FEATURE_RANK_VALUE, true)
        super.onCreate()
    }

    private companion object {
        val GST_PLUGIN_FEATURE_RANK_VALUE = listOf(
            // Boost bundled software audio decoders above Android MediaCodec (amcauddec-*).
            "opusdec:MAX",
            "avdec_opus:MAX",
            "avdec_aac:MAX",
            "avdec_aac_latm:MAX",
            "avdec_aac_fixed:MAX",
            "vorbisdec:MAX",
            "mpg123audiodec:MAX",
            "avdec_mp3:MAX",
            "avdec_mp3float:MAX",
            "flacdec:MAX",
            "avdec_flac:MAX",
            "speexdec:MAX",
            "a52dec:MAX",
            "dtsdec:MAX",
            "amrnbdec:MAX",
            "amrwbdec:MAX",
            "alawdec:MAX",
            "mulawdec:MAX",
            // Disable crashing libgstandroidmedia.so audio decoder factories while keeping amcviddec-*.
            "amcauddec-omxgoogleaacdecoder:NONE",
            "amcauddec-omxgoogleopusdecoder:NONE",
            "amcauddec-omxgooglemp3decoder:NONE",
            "amcauddec-omxgoogleflacdecoder:NONE",
            "amcauddec-omxgoogleamrnbdecoder:NONE",
            "amcauddec-omxgoogleamrwbdecoder:NONE",
            "amcauddec-c2androidaacdecoder:NONE",
            "amcauddec-c2androidopusdecoder:NONE",
            "amcauddec-c2androidvorbisdecoder:NONE",
            "amcauddec-c2androidmp3decoder:NONE",
            "amcauddec-c2androidflacdecoder:NONE",
            "amcauddec-c2androidamrnbdecoder:NONE",
            "amcauddec-c2androidamrwbdecoder:NONE",
            "amcauddec-c2androidinprocaacdecoder:NONE",
            "amcauddec-c2androidinprocopusdecoder:NONE",
            "amcauddec-c2androidinprocmp3decoder:NONE",
            "amcauddec-c2androidinprocflacdecoder:NONE",
            "amcauddec-c2qtiaachwdecoder:NONE",
            "amcauddec-c2qtiflacswdecoder:NONE",
        ).joinToString(",")
    }
}
