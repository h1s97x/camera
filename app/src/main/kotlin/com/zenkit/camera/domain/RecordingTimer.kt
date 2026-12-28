package com.zenkit.camera.domain

import java.util.Locale

/**
 * 录像计时状态机：只累计有效录制时段，暂停期间不计时。
 * [anchorMs] 是当前录制段的起始单调时钟时间。
 */
data class RecordingTimer(
    val status: RecordingStatus = RecordingStatus.IDLE,
    val accumulatedMs: Long = 0L,
    val anchorMs: Long = 0L,
) {
    fun start(nowMs: Long): RecordingTimer =
        RecordingTimer(status = RecordingStatus.RECORDING, accumulatedMs = 0L, anchorMs = nowMs)

    fun pause(nowMs: Long): RecordingTimer = when (status) {
        RecordingStatus.RECORDING -> RecordingTimer(
            status = RecordingStatus.PAUSED,
            accumulatedMs = accumulatedMs + (nowMs - anchorMs).coerceAtLeast(0L),
            anchorMs = 0L,
        )
        else -> this
    }

    fun resume(nowMs: Long): RecordingTimer = when (status) {
        RecordingStatus.PAUSED -> copy(status = RecordingStatus.RECORDING, anchorMs = nowMs)
        else -> this
    }

    fun stop(): RecordingTimer = RecordingTimer()

    fun elapsed(nowMs: Long): Long = when (status) {
        RecordingStatus.IDLE -> 0L
        RecordingStatus.PAUSED -> accumulatedMs
        RecordingStatus.RECORDING -> accumulatedMs + (nowMs - anchorMs).coerceAtLeast(0L)
    }

    companion object {
        /** mm:ss，超过 1 小时显示 h:mm:ss。 */
        fun formatDuration(ms: Long): String {
            val totalSeconds = ms.coerceAtLeast(0L) / 1000L
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0) {
                String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%02d:%02d", minutes, seconds)
            }
        }
    }
}
