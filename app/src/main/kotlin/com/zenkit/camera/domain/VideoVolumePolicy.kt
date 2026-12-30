package com.zenkit.camera.domain

import kotlin.math.roundToInt

/** 视频预览音量状态与静音切换：记住最近一次非零音量，静音后再取消可恢复。 */
object VideoVolumePolicy {

    data class State(
        val volume: Float = 1f,
        val lastAudible: Float = 1f,
    )

    fun initial(): State = State()

    fun sanitize(value: Float): Float =
        if (!value.isFinite()) 0f else value.coerceIn(0f, 1f)

    fun effectiveVolume(state: State): Float = sanitize(state.volume)

    fun isMuted(state: State): Boolean = effectiveVolume(state) <= 0f

    /** 静音 / 取消静音：静音前记住当前音量；取消静音恢复最近一次非零音量，缺失时回到满音量。 */
    fun toggleMute(state: State): State {
        val current = effectiveVolume(state)
        return if (current > 0f) {
            State(volume = 0f, lastAudible = current)
        } else {
            val restored = restoreVolume(state)
            State(volume = restored, lastAudible = restored)
        }
    }

    /** 拖动音量：非有限值忽略；拖到 0 即静音，保留最近一次可听音量，调大后自动解除静音。 */
    fun withVolume(state: State, volume: Float): State {
        if (!volume.isFinite()) return state
        val clamped = volume.coerceIn(0f, 1f)
        val lastAudible = if (clamped > 0f) clamped else restoreVolume(state)
        return State(volume = clamped, lastAudible = lastAudible)
    }

    fun percent(state: State): Int = (effectiveVolume(state) * 100f).roundToInt().coerceIn(0, 100)

    fun label(state: State): String = "${percent(state)}%"

    private fun restoreVolume(state: State): Float {
        val candidate = sanitize(state.lastAudible)
        return if (candidate > 0f) candidate else 1f
    }
}
