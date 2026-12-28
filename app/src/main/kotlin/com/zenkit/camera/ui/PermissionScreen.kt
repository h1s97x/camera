package com.zenkit.camera.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.camera.ui.components.CameraIcons
import com.zenkit.camera.ui.theme.CameraShapes
import com.zenkit.camera.ui.theme.LocalCameraPalette

/** 无权限时的引导页：说明用途 + 申请相机 / 麦克风权限 + 被拒后引导去系统设置。 */
@Composable
fun PermissionScreen(
    denied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .systemBarsPadding()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .background(palette.accentSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CameraIcons.Camera,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = palette.onAccentSoft,
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "需要相机权限",
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "「相机」需要相机权限来预览画面、拍照和录像；麦克风权限用于录制带声音的视频。拍摄的照片和视频只保存在本机相册，不会上传，也不会联网。",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onRequest,
                shape = CameraShapes.Pill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                contentPadding = PaddingValues(horizontal = 38.dp, vertical = 13.dp),
            ) {
                Text(
                    text = if (denied) "重新授权" else "允许使用相机",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (denied) {
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onOpenSettings) {
                    Text(
                        text = "前往系统设置开启权限",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onAccentSoft,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "如果系统不再弹出授权窗口，请到系统设置 → 应用 → 相机 → 权限中开启。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = "无网络权限 · 无账号 · 不收集任何数据",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted.copy(alpha = 0.85f),
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
