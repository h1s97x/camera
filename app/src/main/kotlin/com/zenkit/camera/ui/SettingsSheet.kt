package com.zenkit.camera.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenkit.camera.domain.BurstPolicy
import com.zenkit.camera.domain.COUNTDOWN_OPTIONS
import com.zenkit.camera.domain.CameraSettings
import com.zenkit.camera.domain.PhotoAspectRatio
import com.zenkit.camera.domain.PhotoQuality
import com.zenkit.camera.domain.PhotoResolution
import com.zenkit.camera.domain.VideoBitrate
import com.zenkit.camera.domain.VideoQuality
import com.zenkit.camera.domain.WatermarkFormatter
import com.zenkit.camera.domain.WatermarkPosition
import com.zenkit.camera.ui.components.CameraHairline
import com.zenkit.camera.ui.components.CameraReveal
import com.zenkit.camera.ui.components.CameraSectionLabel
import com.zenkit.camera.ui.components.CameraSegmented
import com.zenkit.camera.ui.components.CameraSettingCard
import com.zenkit.camera.ui.components.CameraToggleRow
import com.zenkit.camera.ui.components.pressBounce
import com.zenkit.camera.ui.components.rememberCameraHaptics
import com.zenkit.camera.ui.theme.CameraShapes
import com.zenkit.camera.ui.theme.LocalCameraPalette

/**
 * 设置面板：照片画幅比例 / 分辨率 / 画质、视频分辨率 / 码率 / 防抖、倒计时与辅助功能（水印、网格线、水平仪、连拍）。
 * 卡片化分组 + 头部 / 各区块错峰入场；面板跟随系统深浅色（由根部 CameraTheme 提供调色板）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: CameraSettings,
    videoStabilizationSupported: Boolean,
    onPhotoAspectRatio: (PhotoAspectRatio) -> Unit,
    onPhotoResolution: (PhotoResolution) -> Unit,
    onPhotoQuality: (PhotoQuality) -> Unit,
    onVideoQuality: (VideoQuality) -> Unit,
    onVideoBitrate: (VideoBitrate) -> Unit,
    onVideoStabilization: (Boolean) -> Unit,
    onCountdown: (Int) -> Unit,
    onBurst: (Boolean) -> Unit,
    onBurstCount: (Int) -> Unit,
    onWatermark: (Boolean) -> Unit,
    onWatermarkTitle: (String) -> Unit,
    onWatermarkPosition: (WatermarkPosition) -> Unit,
    onGrid: (Boolean) -> Unit,
    onLevel: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalCameraPalette.current
    val haptics = rememberCameraHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val photoAspectRatios = PhotoAspectRatio.entries
    val photoResolutions = PhotoResolution.entries
    val photoQualities = PhotoQuality.entries
    val videoQualities = VideoQuality.entries
    val videoBitrates = VideoBitrate.entries
    val doneInteraction = remember { MutableInteractionSource() }

    // 面板内容入场：先显示容器，再把头部与各分组依次推入
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.text,
        shape = CameraShapes.Sheet,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .background(palette.muted.copy(alpha = 0.45f), CameraShapes.Pill),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
        ) {
            // 头部：标题 + 副标题 + 完成胶囊
            CameraReveal(
                shown = revealed,
                delayMs = 0,
                slide = 14,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "相机设置",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.text,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "修改即时生效并自动保存",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .pressBounce(doneInteraction, pressedScale = 0.94f)
                            .clip(CameraShapes.Pill)
                            .background(palette.accentSoft)
                            .clickable(
                                interactionSource = doneInteraction,
                                indication = ripple(color = palette.accent.copy(alpha = 0.2f)),
                                role = Role.Button,
                                onClick = {
                                    haptics.confirm()
                                    onDismiss()
                                },
                            )
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "完成",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onAccentSoft,
                        )
                    }
                }
            }

            CameraReveal(
                shown = revealed,
                delayMs = 60,
                slide = 16,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CameraSectionLabel("照片画幅比例")
                    CameraSettingCard {
                        CameraSegmented(
                            options = photoAspectRatios.map { it.label },
                            selectedIndex = photoAspectRatios.indexOf(settings.photoAspectRatio),
                            onSelect = { onPhotoAspectRatio(photoAspectRatios[it]) },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "竖屏成片对应当前 ${settings.photoAspectRatio.portraitLabel}，取景与成片保持同一画幅",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
            }

            CameraReveal(
                shown = revealed,
                delayMs = 120,
                slide = 16,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CameraSectionLabel("照片分辨率")
                    CameraSettingCard {
                        CameraSegmented(
                            options = photoResolutions.map { it.label },
                            selectedIndex = photoResolutions.indexOf(settings.photoResolution),
                            onSelect = { onPhotoResolution(photoResolutions[it]) },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "当前${settings.photoResolution.detail}；标准 / 高清在保存前按长边降采样，与照片画质（压缩率）独立",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
            }

            CameraReveal(
                shown = revealed,
                delayMs = 180,
                slide = 16,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CameraSectionLabel("照片画质")
                    CameraSettingCard {
                        CameraSegmented(
                            options = photoQualities.map { "${it.label} · ${it.jpegQuality}%" },
                            selectedIndex = photoQualities.indexOf(settings.photoQuality),
                            onSelect = { onPhotoQuality(photoQualities[it]) },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "标准更省空间，高清保留更多细节",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
            }

            CameraReveal(
                shown = revealed,
                delayMs = 240,
                slide = 16,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CameraSectionLabel("视频分辨率")
                    CameraSettingCard {
                        CameraSegmented(
                            options = videoQualities.map { it.label },
                            selectedIndex = videoQualities.indexOf(settings.videoQuality),
                            onSelect = { onVideoQuality(videoQualities[it]) },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "当前 ${settings.videoQuality.resolution}，设备不支持时自动回退到相近档位",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
            }

            CameraReveal(
                shown = revealed,
                delayMs = 300,
                slide = 16,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CameraSectionLabel("视频码率")
                    CameraSettingCard {
                        CameraSegmented(
                            options = videoBitrates.map { it.label },
                            selectedIndex = videoBitrates.indexOf(settings.videoBitrate),
                            onSelect = { onVideoBitrate(videoBitrates[it]) },
                        )
                        Spacer(Modifier.height(8.dp))
                        val targetMbps = settings.videoBitrate.targetMbps(settings.videoQuality)
                        Text(
                            text = if (targetMbps == null) {
                                "自动码率由设备与 CameraX 决定；标准 / 高按分辨率设定目标码率，并提高开录前所需空间"
                            } else {
                                "当前 ${settings.videoQuality.label} 目标码率 $targetMbps Mbps；编码器可能按设备能力调整"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
            }

            CameraReveal(
                shown = revealed,
                delayMs = 330,
                slide = 16,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CameraSectionLabel("视频防抖")
                    CameraSettingCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)) {
                        CameraToggleRow(
                            title = "录像防抖",
                            subtitle = if (videoStabilizationSupported) {
                                "开启后减少手持录像抖动；部分画质或高帧率下由设备自动调整"
                            } else {
                                "当前设备不支持录像防抖，已自动降级，不影响录像拍摄"
                            },
                            checked = videoStabilizationSupported && settings.videoStabilizationEnabled,
                            onCheckedChange = onVideoStabilization,
                            enabled = videoStabilizationSupported,
                        )
                    }
                }
            }

            CameraReveal(
                shown = revealed,
                delayMs = 360,
                slide = 16,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CameraSectionLabel("倒计时拍照")
                    CameraSettingCard {
                        CameraSegmented(
                            options = COUNTDOWN_OPTIONS.map { if (it == 0) "关闭" else "$it 秒" },
                            selectedIndex = COUNTDOWN_OPTIONS.indexOf(settings.countdownSeconds).coerceAtLeast(0),
                            onSelect = { onCountdown(COUNTDOWN_OPTIONS[it]) },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "按下快门后倒计时结束自动拍照，倒计时中再按一次快门可取消",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
            }

            CameraReveal(
                shown = revealed,
                delayMs = 420,
                slide = 16,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CameraSectionLabel("辅助功能")
                    CameraSettingCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)) {
                        CameraToggleRow(
                            title = "水印",
                            subtitle = "在照片角落添加标题与拍摄时间，位置可选、标题可自定义（仅照片）",
                            checked = settings.watermarkEnabled,
                            onCheckedChange = onWatermark,
                        )
                        if (settings.watermarkEnabled) {
                            OutlinedTextField(
                                value = settings.watermarkTitle,
                                onValueChange = onWatermarkTitle,
                                singleLine = true,
                                label = { Text("水印标题") },
                                placeholder = { Text(WatermarkFormatter.TITLE) },
                                supportingText = {
                                    Text("最多 ${WatermarkFormatter.MAX_TITLE_LENGTH} 个字，留空恢复默认「${WatermarkFormatter.TITLE}」")
                                },
                                shape = CameraShapes.InnerCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 6.dp),
                            )
                            Text(
                                text = "水印位置",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            CameraSegmented(
                                options = WatermarkPosition.entries.map { it.label },
                                selectedIndex = WatermarkPosition.entries.indexOf(settings.watermarkPosition).coerceAtLeast(0),
                                onSelect = { onWatermarkPosition(WatermarkPosition.entries[it]) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 10.dp),
                            )
                        }
                        CameraHairline()
                        CameraToggleRow(
                            title = "网格线",
                            subtitle = "九宫格辅助构图，仅在取景时显示",
                            checked = settings.gridEnabled,
                            onCheckedChange = onGrid,
                        )
                        CameraHairline()
                        CameraToggleRow(
                            title = "水平仪",
                            subtitle = "取景时显示水平参考线；设备无重力传感器或不可用时自动隐藏（仅取景显示）",
                            checked = settings.levelEnabled,
                            onCheckedChange = onLevel,
                        )
                        CameraHairline()
                        CameraToggleRow(
                            title = "连拍模式",
                            subtitle = "按下快门连续拍摄 ${settings.burstCount} 张；长按快门也可连拍（仅拍照模式）",
                            checked = settings.burstEnabled,
                            onCheckedChange = onBurst,
                        )
                        if (settings.burstEnabled) {
                            CameraHairline()
                            Text(
                                text = "连拍张数",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                            CameraSegmented(
                                options = BurstPolicy.COUNT_OPTIONS.map { "$it 张" },
                                selectedIndex = BurstPolicy.COUNT_OPTIONS.indexOf(settings.burstCount).coerceAtLeast(0),
                                onSelect = { onBurstCount(BurstPolicy.COUNT_OPTIONS[it]) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 10.dp),
                            )
                        }
                    }
                }
            }

            CameraReveal(
                shown = revealed,
                delayMs = 480,
                slide = 12,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .fillMaxWidth()
                        .clip(CameraShapes.InnerCard)
                        .background(palette.surfaceAlt.copy(alpha = 0.7f))
                        .border(1.dp, palette.hairline, CameraShapes.InnerCard)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(palette.accent, CircleShape),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "照片和视频保存在系统相册的 DCIM/Camera 目录，可在「相册」应用中直接查看。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                }
            }
        }
    }
}
