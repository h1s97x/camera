package com.zenkit.camera.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.camera.ui.theme.CameraMotion
import com.zenkit.camera.ui.theme.CameraShapes
import com.zenkit.camera.ui.theme.LocalCameraPalette

/** 取景页顶部工具按钮：半透明圆底 + 图标 + 可选小标签（如闪光灯当前档位），档位变化时图标与标签原地淡入淡出。 */
@Composable
fun CameraToolButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    label: String? = null,
    enabled: Boolean = true,
) {
    val palette = LocalCameraPalette.current
    val haptics = rememberCameraHaptics()
    val interaction = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        targetValue = if (active) palette.accentSoft.copy(alpha = 0.92f) else Color(0x66000000),
        animationSpec = CameraMotion.mediumTween(),
        label = "toolContainer",
    )
    val tint by animateColorAsState(
        targetValue = if (active) palette.onAccentSoft else Color.White,
        animationSpec = CameraMotion.mediumTween(),
        label = "toolTint",
    )
    Column(
        modifier = modifier.alpha(if (enabled) 1f else 0.4f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .pressBounce(interaction, pressedScale = 0.86f, enabled = enabled)
                .clip(CircleShape)
                .background(container)
                .border(1.dp, palette.hairline, CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(color = Color.White.copy(alpha = 0.24f)),
                    role = Role.Button,
                    enabled = enabled,
                    onClick = {
                        haptics.select()
                        onClick()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = { CameraMotion.contentEnter() togetherWith CameraMotion.contentExit() },
                label = "toolIcon",
            ) { image ->
                Icon(
                    imageVector = image,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (label != null) {
            Spacer(Modifier.height(4.dp))
            AnimatedContent(
                targetState = label,
                transitionSpec = { CameraMotion.contentEnter() togetherWith CameraMotion.contentExit() },
                label = "toolLabel",
            ) { text ->
                Text(
                    text = text,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (active) palette.onAccentSoft else Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

/** 取景页圆形图标按钮（缩略图旁的暂停/继续、预览页的播放键等）；[iconModifier] 可用于图标旋转等动效。 */
@Composable
fun CameraCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    background: Color = Color(0x66000000),
    tint: Color = Color.White,
    enabled: Boolean = true,
    iconModifier: Modifier = Modifier,
) {
    val haptics = rememberCameraHaptics()
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.35f)
            .pressBounce(interaction, pressedScale = 0.86f, enabled = enabled)
            .clip(CircleShape)
            .background(background)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = tint.copy(alpha = 0.22f)),
                role = Role.Button,
                enabled = enabled,
                onClick = {
                    haptics.tick()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .then(iconModifier),
        )
    }
}

/** 分段选择器（画质档位等）：选中底色与文字颜色平滑过渡，按压时轻弹。 */
@Composable
fun CameraSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val haptics = rememberCameraHaptics()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CameraShapes.Segment)
            .background(palette.surfaceAlt)
            .border(1.dp, palette.hairline, CameraShapes.Segment)
            .padding(3.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val interaction = remember(label) { MutableInteractionSource() }
            val background by animateColorAsState(
                targetValue = if (selected) palette.accent else Color.Transparent,
                animationSpec = CameraMotion.mediumTween(),
                label = "segmentBg",
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) palette.onAccent else palette.text,
                animationSpec = CameraMotion.mediumTween(),
                label = "segmentText",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .pressBounce(interaction, pressedScale = 0.95f)
                    .clip(CameraShapes.Segment)
                    .background(background)
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(
                            color = if (selected) palette.onAccent.copy(alpha = 0.18f) else palette.accent.copy(alpha = 0.2f),
                        ),
                        role = Role.Tab,
                        onClick = {
                            if (!selected) {
                                haptics.select()
                                onSelect(index)
                            }
                        },
                    )
                    .semantics { this.selected = selected }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

/** 设置面板中的开关行：整行可点（Role.Switch），开关本体只负责展示，按压有轻微回弹。 */
@Composable
fun CameraToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalCameraPalette.current
    val haptics = rememberCameraHaptics()
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .pressBounce(interaction, pressedScale = 0.98f, enabled = enabled)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = ripple(color = palette.accent.copy(alpha = 0.16f)),
                role = Role.Switch,
                enabled = enabled,
                onValueChange = {
                    haptics.select()
                    onCheckedChange(it)
                },
            )
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.text,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
            )
        }
        Spacer(Modifier.size(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                checkedBorderColor = palette.accent,
                uncheckedThumbColor = palette.muted,
                uncheckedTrackColor = palette.surfaceAlt,
                uncheckedBorderColor = palette.hairline,
            ),
        )
    }
}

/** 设置面板的小节标题。 */
@Composable
fun CameraSectionLabel(text: String, modifier: Modifier = Modifier) {
    val palette = LocalCameraPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = palette.muted,
        modifier = modifier.padding(top = 14.dp, bottom = 6.dp),
    )
}

/** 设置项卡片：比面板底色略深一层的圆角卡片 + 发丝描边。 */
@Composable
fun CameraSettingCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalCameraPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CameraShapes.InnerCard)
            .background(palette.surfaceAlt)
            .border(1.dp, palette.hairline, CameraShapes.InnerCard)
            .padding(contentPadding),
        content = content,
    )
}

/** 卡片内部的分隔发丝线。 */
@Composable
fun CameraHairline(modifier: Modifier = Modifier) {
    val palette = LocalCameraPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(palette.hairline),
    )
}

/** 胶囊按钮：主按钮橙底白字，次按钮描边底 + 强调文字；自带按压回弹与触感。 */
@Composable
fun CameraPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    height: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp),
) {
    val palette = LocalCameraPalette.current
    val haptics = rememberCameraHaptics()
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = height)
            .pressBounce(interaction, pressedScale = 0.95f)
            .clip(CameraShapes.Pill)
            .background(if (primary) palette.accent else palette.surfaceAlt)
            .then(if (primary) Modifier else Modifier.border(1.dp, palette.hairline, CameraShapes.Pill))
            .clickable(
                interactionSource = interaction,
                indication = ripple(
                    color = if (primary) palette.onAccent.copy(alpha = 0.2f) else palette.accent.copy(alpha = 0.18f),
                ),
                role = Role.Button,
                onClick = {
                    haptics.tick()
                    onClick()
                },
            )
            .padding(contentPadding)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) palette.onAccent else palette.onAccentSoft,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/** 页面级加载态：转圈 + 一行说明文字。 */
@Composable
fun CameraLoadingBlock(text: String, modifier: Modifier = Modifier) {
    val palette = LocalCameraPalette.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 2.5.dp,
            color = palette.accent,
        )
        Spacer(Modifier.height(12.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = palette.muted)
    }
}

/** 页面级空态 / 失败态：双环图标 + 标题 + 说明，带轻微回弹入场。 */
@Composable
fun CameraEmptyBlock(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val alpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = CameraMotion.mediumTween(),
        label = "emptyAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.92f,
        animationSpec = CameraMotion.SettleSpring,
        label = "emptyScale",
    )
    Column(
        modifier = modifier
            .padding(horizontal = 40.dp)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(108.dp)
                .background(palette.accentSoft.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .background(palette.accentSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(38.dp),
                    tint = palette.onAccentSoft,
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.text,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp),
        )
    }
}

/** 缩略图加载中的闪光占位块（斜向高光扫过）。 */
@Composable
fun CameraShimmerBox(modifier: Modifier = Modifier, shape: Shape = RectangleShape) {
    val palette = LocalCameraPalette.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1300, easing = LinearEasing)),
        label = "shimmerProgress",
    )
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                drawRect(color = palette.thumbPlaceholder)
                val span = maxOf(size.width, size.height).coerceAtLeast(1f) * 1.25f
                val startX = -span + progress * (size.width + span)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.thumbPlaceholder,
                            palette.thumbHighlight,
                            palette.thumbPlaceholder,
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + span, span * 0.6f),
                    ),
                )
            },
    )
}
