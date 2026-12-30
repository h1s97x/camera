package com.zenkit.camera.domain

import kotlin.math.roundToLong

/** 视频逐帧步进策略：优先按采集帧率计算每帧时长，其次按总帧数 / 时长估算，非法值回退 30fps。 */
object FrameStepPolicy {

    const val DEFAULT_FRAME_RATE = 30f
    const val DEFAULT_STEP_MS = 33L
    private const val MIN_FRAME_RATE = 1f
    private const val MAX_FRAME_RATE = 240f
    private const val MAX_STEP_MS = 10_000L

    fun stepMsForRate(frameRate: Float?): Long? {
        val rate = frameRate ?: return null
        if (!rate.isFinite() || rate < MIN_FRAME_RATE || rate > MAX_FRAME_RATE) return null
        return (1000.0 / rate).roundToLong().coerceAtLeast(1L)
    }

    fun stepMsForCount(frameCount: Int?, durationMs: Long?): Long? {
        if (frameCount == null || frameCount <= 0 || durationMs == null || durationMs <= 0) return null
        return (durationMs / frameCount).coerceAtLeast(1L)
    }

    /** 解析每帧步进毫秒数：帧率优先，其次总帧数估算，最后回退 33ms（30fps）。 */
    fun resolveStepMs(frameRate: Float? = null, frameCount: Int? = null, durationMs: Long? = null): Long =
        stepMsForRate(frameRate) ?: stepMsForCount(frameCount, durationMs) ?: DEFAULT_STEP_MS

    /** 从当前位置前进 / 后退 [deltaFrames] 帧，结果夹取在 [0, durationMs] 内；非法步长回退默认值。 */
    fun step(positionMs: Long, deltaFrames: Int, durationMs: Long, stepMs: Long = DEFAULT_STEP_MS): Long {
        val duration = durationMs.coerceAtLeast(0L)
        val safeStep = if (stepMs in 1..MAX_STEP_MS) stepMs else DEFAULT_STEP_MS
        val base = positionMs.coerceIn(0L, duration)
        val target = base + deltaFrames.toLong() * safeStep
        return target.coerceIn(0L, duration)
    }
}
