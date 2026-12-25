package com.example.performance

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.example.core.PerformanceMode

data class DeviceResourceProfile(
    val totalRamMb: Long,
    val isLowRamDevice: Boolean,
    val supportsRenderEffectBlur: Boolean,
    val recommendedMode: PerformanceMode,
    val summary: String
)

object DevicePerformanceAdvisor {
    fun inspect(context: Context): DeviceResourceProfile {
        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1024L)
        val isLowRam = am?.isLowRamDevice == true || totalRamMb <= 3600L
        val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val recommended = when {
            isLowRam || totalRamMb <= 4200L -> PerformanceMode.PERFORMANCE
            totalRamMb <= 6500L || !supportsBlur -> PerformanceMode.BALANCED
            else -> PerformanceMode.PREMIUM
        }
        val gbText = "%.1f GB RAM".format(totalRamMb / 1024f)
        val summary = when (recommended) {
            PerformanceMode.PERFORMANCE -> "$gbText detected • Performance Mode recommended"
            PerformanceMode.BALANCED -> "$gbText detected • Balanced Mode recommended"
            PerformanceMode.PREMIUM -> "$gbText detected • Premium Blur supported"
        }
        return DeviceResourceProfile(
            totalRamMb = totalRamMb,
            isLowRamDevice = isLowRam,
            supportsRenderEffectBlur = supportsBlur,
            recommendedMode = recommended,
            summary = summary
        )
    }
}
