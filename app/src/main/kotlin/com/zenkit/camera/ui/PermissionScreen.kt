package com.zenkit.camera.ui

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.camera.domain.PermissionPolicy
import com.zenkit.camera.ui.components.CameraIcons
import com.zenkit.camera.ui.components.CameraReveal
import com.zenkit.camera.ui.components.pressBounce
import com.zenkit.camera.ui.components.rememberCameraHaptics
import com.zenkit.camera.ui.theme.CameraMotion
import com.zenkit.camera.ui.theme.CameraShapes
import com.zenkit.camera.ui.theme.LocalCameraPalette

/**
 * 无权限时的引导页：顶部径向光晕 + 渐变图标主视觉，标题与说明、主按钮、隐私胶囊错峰入场；
 * 被拒后展开「前往系统设置开启权限」次按钮与提示。跟随系统深浅色。
 */
@Composable
fun PermissionScreen(
    denied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    permanentlyDenied: Boolean = false,
) {
    val palette = LocalCameraPalette.current
    val haptics = rememberCameraHaptics()
    val requestInteraction = remember { MutableInteractionSource() }
    val settingsInteraction = remember { MutableInteractionSource() }
    val showSettingsEntry = denied && !permanentlyDenied
    val showGuide = denied || permanentlyDenied
    val guide = PermissionPolicy.guide(denied, permanentlyDenied)
    val items = remember { PermissionPolicy.items(Build.VERSION.SDK_INT) }

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    Box(modifier = modifier.fillMaxSize().background(palette.background)) {
        // 顶部柔和光晕，突出图标主视觉
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(460.dp)
                .align(Alignment.TopCenter)
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.accentSoft.copy(alpha = 0.95f),
                                palette.accentSoft.copy(alpha = 0f),
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.26f),
                            radius = size.width * 0.85f,
                        ),
                    )
                },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // 图标主视觉：外圈柔和光环 + 内圈渐变圆 + 白色相机图标
            CameraReveal(shown = entered, delayMs = 0, slide = 18) {
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .background(palette.accentSoft.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .shadow(
                                elevation = 18.dp,
                                shape = CircleShape,
                                clip = false,
                                ambientColor = palette.accent.copy(alpha = 0.5f),
                                spotColor = palette.accent.copy(alpha = 0.55f),
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(palette.accent, palette.accent.copy(alpha = 0.84f)),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = CameraIcons.Camera,
                            contentDescription = null,
                            modifier = Modifier.size(42.dp),
                            tint = palette.onAccent,
                        )
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            CameraReveal(shown = entered, delayMs = 60, slide = 18, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 25.sp,
                            lineHeight = 32.sp,
                            letterSpacing = (-0.3).sp,
                        ),
                        color = palette.text,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = guide.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // 权限说明卡片：区分必需 / 可选权限，被拒后仍保留以便用户理解用途
            CameraReveal(shown = entered, delayMs = 90, slide = 16, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .clip(CameraShapes.InnerCard)
                        .background(palette.surface.copy(alpha = 0.88f))
                        .border(1.dp, palette.hairline, CameraShapes.InnerCard)
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    items.forEachIndexed { index, item ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(palette.hairline),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(if (item.required) palette.accent else palette.muted, CircleShape),
                            )
                            Spacer(Modifier.size(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.text,
                                )
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted,
                                )
                            }
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = if (item.required) "必需" else "可选",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = if (item.required) palette.onAccentSoft else palette.muted,
                                modifier = Modifier
                                    .clip(CameraShapes.Pill)
                                    .background(
                                        if (item.required) palette.accentSoft else palette.surfaceAlt,
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            CameraReveal(shown = entered, delayMs = 120, slide = 18, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .heightIn(min = 52.dp)
                            .pressBounce(requestInteraction, pressedScale = 0.95f)
                            .shadow(
                                elevation = 12.dp,
                                shape = CameraShapes.Pill,
                                clip = false,
                                ambientColor = palette.accent.copy(alpha = 0.45f),
                                spotColor = palette.accent.copy(alpha = 0.5f),
                            )
                            .clip(CameraShapes.Pill)
                            .background(palette.accent)
                            .clickable(
                                interactionSource = requestInteraction,
                                indication = ripple(color = palette.onAccent.copy(alpha = 0.2f)),
                                role = Role.Button,
                                onClick = {
                                    haptics.tick()
                                    if (permanentlyDenied) onOpenSettings() else onRequest()
                                },
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when {
                                permanentlyDenied -> "前往系统设置开启权限"
                                denied -> "重新授权"
                                else -> "允许使用相机"
                            },
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onAccent,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // 被拒后展开：系统仍可弹窗时提供次按钮（前往系统设置），永久拒绝时仅保留提示文案
            AnimatedVisibility(
                visible = showGuide,
                enter = fadeIn(CameraMotion.mediumTween()) + expandVertically(CameraMotion.mediumTween()),
                exit = fadeOut(CameraMotion.fastTween()) + shrinkVertically(CameraMotion.fastTween()),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (showSettingsEntry) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .heightIn(min = 46.dp)
                                .pressBounce(settingsInteraction, pressedScale = 0.95f)
                                .clip(CameraShapes.Pill)
                                .background(palette.surface)
                                .border(1.dp, palette.hairline, CameraShapes.Pill)
                                .clickable(
                                    interactionSource = settingsInteraction,
                                    indication = ripple(color = palette.accent.copy(alpha = 0.2f)),
                                    role = Role.Button,
                                    onClick = {
                                        haptics.tick()
                                        onOpenSettings()
                                    },
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "前往系统设置开启权限",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onAccentSoft,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "如果系统不再弹出授权窗口，请到系统设置 → 应用 → 相机 → 权限中开启。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            // 隐私承诺胶囊
            CameraReveal(shown = entered, delayMs = 200, slide = 14) {
                Row(
                    modifier = Modifier
                        .clip(CameraShapes.Pill)
                        .background(palette.surface.copy(alpha = 0.82f))
                        .border(1.dp, palette.hairline, CameraShapes.Pill)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(palette.accent, CircleShape),
                    )
                    Spacer(Modifier.size(7.dp))
                    Text(
                        text = "无网络权限 · 无账号 · 不收集任何数据",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}
