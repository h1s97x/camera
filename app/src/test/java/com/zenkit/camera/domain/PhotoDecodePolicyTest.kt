package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhotoDecodePolicyTest {

    @Test
    fun originalAndInvalidInputsUseFullDecode() {
        assertEquals(1, PhotoDecodePolicy.sampleSize(8000, 6000, null))
        assertEquals(1, PhotoDecodePolicy.sampleSize(0, 6000, 1920))
        assertEquals(1, PhotoDecodePolicy.sampleSize(8000, -10, 1920))
        assertEquals(1, PhotoDecodePolicy.sampleSize(8000, 6000, 0))
        assertEquals(1, PhotoDecodePolicy.sampleSize(8000, 6000, -1920))
        assertEquals(1, PhotoDecodePolicy.sampleSize(4000, 3000, 4096))
    }

    @Test
    fun standardTierSamplesHighResolutionSources() {
        // 8000x6000 长边降到 1920：采样 4 倍得 2000x1500，仍高于目标 1920，最终再精确缩放到 1920
        assertEquals(4, PhotoDecodePolicy.sampleSize(8000, 6000, PhotoResolution.STANDARD.maxLongEdge))
        assertEquals(4, PhotoDecodePolicy.sampleSize(6000, 8000, PhotoResolution.STANDARD.maxLongEdge))
        // 4800x3600：采样 2 倍得 2400，采样 4 倍得 1200（低于 1920 的 90%），故取 2
        assertEquals(2, PhotoDecodePolicy.sampleSize(4800, 3600, PhotoResolution.STANDARD.maxLongEdge))
        // 1920 以内不采样
        assertEquals(1, PhotoDecodePolicy.sampleSize(1920, 1440, PhotoResolution.STANDARD.maxLongEdge))
    }

    @Test
    fun highTierSamplesVeryLargeSourcesWithinQuota() {
        // 8160x6120（约 50MP）：采样 2 倍得 4080x3060，长边 4080 不低于 4096 的 90%
        assertEquals(2, PhotoDecodePolicy.sampleSize(8160, 6120, PhotoResolution.HIGH.maxLongEdge))
        // 12000x9000：采样 2 倍得 6000，采样 4 倍得 3000（低于 3686），故取 2
        assertEquals(2, PhotoDecodePolicy.sampleSize(12000, 9000, PhotoResolution.HIGH.maxLongEdge))
        // 4096 以内不采样
        assertEquals(1, PhotoDecodePolicy.sampleSize(4096, 3072, PhotoResolution.HIGH.maxLongEdge))
    }

    @Test
    fun sampleSizeIsPowerOfTwoAndKeepsMinimumEdge() {
        val cases = listOf(
            Triple(16000, 12000, 1920),
            Triple(1080, 1920, 640),
            Triple(999, 1001, 100),
            Triple(2, 2, 1),
        )
        cases.forEach { (width, height, cap) ->
            val sample = PhotoDecodePolicy.sampleSize(width, height, cap)
            assertTrue(sample >= 1 && sample and (sample - 1) == 0, "sample=$sample 应为 2 的幂")
            val sampledLongEdge = (maxOf(width, height) + sample - 1) / sample
            val minEdge = (cap.toLong() * 90 + 99) / 100
            assertTrue(sampledLongEdge >= minEdge, "sampled=$sampledLongEdge 应不低于 $minEdge")
        }
        // 极小目标边长不会无限放大采样倍率
        val extreme = PhotoDecodePolicy.sampleSize(10_000_000, 10_000_000, 1)
        assertTrue(extreme in 2..1024)
        assertTrue(extreme and (extreme - 1) == 0)
    }
}
