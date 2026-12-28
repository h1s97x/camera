package com.zenkit.camera.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zenkit.camera.domain.CameraSettings
import com.zenkit.camera.domain.PhotoQuality
import com.zenkit.camera.domain.VideoQuality
import com.zenkit.camera.ui.components.CameraSectionLabel
import com.zenkit.camera.ui.components.CameraSegmented
import com.zenkit.camera.ui.components.CameraToggleRow
import com.zenkit.camera.ui.theme.CameraShapes
import com.zenkit.camera.ui.theme.LocalCameraPalette

/** 基础设置面板：照片画质、视频画质、水印与网格线。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: CameraSettings,
    onPhotoQuality: (PhotoQuality) -> Unit,
    onVideoQuality: (VideoQuality) -> Unit,
    onWatermark: (Boolean) -> Unit,
    onGrid: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalCameraPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val photoQualities = PhotoQuality.entries
    val videoQualities = VideoQuality.entries

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.text,
        shape = CameraShapes.Sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.muted) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "相机设置",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.text,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "完成",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onAccentSoft,
                    )
                }
            }

            CameraSectionLabel("照片画质")
            CameraSegmented(
                options = photoQualities.map { "${it.label} · ${it.jpegQuality}%" },
                selectedIndex = photoQualities.indexOf(settings.photoQuality),
                onSelect = { onPhotoQuality(photoQualities[it]) },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "标准更省空间，高清保留更多细节",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
            )

            CameraSectionLabel("视频画质")
            CameraSegmented(
                options = videoQualities.map { it.label },
                selectedIndex = videoQualities.indexOf(settings.videoQuality),
                onSelect = { onVideoQuality(videoQualities[it]) },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "当前 ${settings.videoQuality.resolution}，设备不支持时自动回退到相近档位",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
            )

            CameraSectionLabel("辅助功能")
            CameraToggleRow(
                title = "水印",
                subtitle = "在照片左下角添加「ZenKit 相机」与拍摄时间（仅照片）",
                checked = settings.watermarkEnabled,
                onCheckedChange = onWatermark,
            )
            CameraToggleRow(
                title = "网格线",
                subtitle = "九宫格辅助构图，仅在取景时显示",
                checked = settings.gridEnabled,
                onCheckedChange = onGrid,
            )

            Spacer(Modifier.height(10.dp))
            Text(
                text = "照片和视频保存在系统相册的 DCIM/Camera 目录，可在「相册」应用中直接查看。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
            )
        }
    }
}
