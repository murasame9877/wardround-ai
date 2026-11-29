package com.example.wardround

import android.app.Application
import android.util.Log
import com.iflytek.sparkchain.core.LogLvl
import com.iflytek.sparkchain.core.SparkChain
import com.iflytek.sparkchain.core.SparkChainConfig
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WardRoundApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initSparkChain()
    }

    private fun initSparkChain() {
        val config = SparkChainConfig.builder()
            .appID(BuildConfig.IFLYTEK_ASR_APP_ID)
            .apiKey(BuildConfig.IFLYTEK_ASR_API_KEY)
            .apiSecret(BuildConfig.IFLYTEK_ASR_API_SECRET)
            .logPath(externalCacheDir?.absolutePath + "/SparkChain.log")
            .logLevel(LogLvl.VERBOSE.value)
        val ret = SparkChain.getInst().init(this, config)
        Log.d("WardRoundApp", "SparkChain init result: $ret")
    }
}