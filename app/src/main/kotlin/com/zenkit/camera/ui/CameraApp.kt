package com.zenkit.camera.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zenkit.camera.data.MediaPreviewLoader
import com.zenkit.camera.domain.CameraPreferences
import com.zenkit.camera.domain.CaptureActionPolicy
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.PermissionPolicy
import com.zenkit.camera.ui.theme.CameraMotion
import com.zenkit.camera.ui.theme.CameraTheme
import com.zenkit.camera.ui.theme.LocalCameraPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.graphics.Color as AndroidColor

/** 应用根界面：主题 + 权限闸门 + 取景页 + 最近拍摄预览 + 设置面板 + Snackbar 提示。 */
@Composable
fun CameraApp(
    viewModel: CameraViewModel,
    previewLoader: MediaPreviewLoader,
    preferences: CameraPreferences,
    deleteCapture: (LastCapture) -> Result<Unit> = { Result.success(Unit) },
) {
    CameraTheme {
        CameraContent(
            viewModel = viewModel,
            previewLoader = previewLoader,
            preferences = preferences,
            deleteCapture = deleteCapture,
        )
    }
}

@Composable
private fun CameraContent(
    viewModel: CameraViewModel,
    previewLoader: MediaPreviewLoader,
    preferences: CameraPreferences,
    deleteCapture: (LastCapture) -> Result<Unit>,
) {
    val palette = LocalCameraPalette.current
    val context = LocalContext.current
    val activity = LocalActivity.current
    val systemDark = isSystemInDarkTheme()
    val sdkInt = Build.VERSION.SDK_INT
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var deletingUri by remember { mutableStateOf<String?>(null) }

    fun canShowRationale(): Boolean {
        val host = activity ?: return false
        return PermissionPolicy.required(sdkInt).any { host.shouldShowRequestPermissionRationale(it) }
    }

    var grants by remember { mutableStateOf(readGrants(context, sdkInt)) }
    var everRequested by remember { mutableStateOf(preferences.wasPermissionRequested()) }
    var canRationale by remember { mutableStateOf(canShowRationale()) }

    val permissions = remember(sdkInt) { PermissionPolicy.requested(sdkInt).toTypedArray() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        if (!everRequested) {
            everRequested = true
            preferences.markPermissionRequested()
        }
        grants = readGrants(context, sdkInt)
        canRationale = canShowRationale()
    }

    // 从系统设置返回时重新检查权限（用户可能手动开启 / 关闭）与申请理由可用性
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                grants = readGrants(context, sdkInt)
                canRationale = canShowRationale()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 保存结果 / 引擎错误等一次性提示统一走 Snackbar；展示结束后再清除，避免 key 变为 null 重启 effect 把提示立即取消
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    val cameraAccess = PermissionPolicy.hasCameraAccess(sdkInt, grants)
    val denied = !cameraAccess && everRequested
    val permanentlyDenied = PermissionPolicy.isPermanentlyDenied(cameraAccess, everRequested, canRationale)

    // 状态栏 / 导航栏图标对比度：权限页与浅色系统用深色图标，取景页相机黑场或系统深色用浅色图标
    LaunchedEffect(activity, cameraAccess, systemDark) {
        if (activity is ComponentActivity) {
            val style = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) {
                cameraAccess || systemDark
            }
            activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        AnimatedContent(
            targetState = cameraAccess,
            transitionSpec = { CameraMotion.gateEnter() togetherWith CameraMotion.gateExit() },
            label = "cameraGate",
            modifier = Modifier.fillMaxSize(),
        ) { access ->
            if (!access) {
                PermissionScreen(
                    denied = denied,
                    permanentlyDenied = permanentlyDenied,
                    onRequest = { permissionLauncher.launch(permissions) },
                    onOpenSettings = { openAppSettings(context) },
                )
            } else {
                CameraScreen(
                    state = state,
                    controller = viewModel.controller,
                    viewModel = viewModel,
                    previewLoader = previewLoader,
                    audioGranted = PermissionPolicy.canRecordAudio(grants),
                )
            }
        }

        val capture = state.lastCapture
        AnimatedVisibility(
            visible = state.previewVisible && capture != null,
            enter = CameraMotion.overlayEnter(),
            exit = CameraMotion.overlayExit(),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (capture != null) {
                PhotoPreviewScreen(
                    capture = capture,
                    previewLoader = previewLoader,
                    onClose = viewModel::closePreview,
                    onShare = {
                        val target = activity ?: context
                        if (!shareCapture(target, capture)) viewModel.onShareUnavailable()
                    },
                    onDelete = {
                        if (deletingUri == null) {
                            deletingUri = capture.uri
                            scope.launch {
                                val result = withContext(Dispatchers.IO) { deleteCapture(capture) }
                                deletingUri = null
                                result.onSuccess { viewModel.onCaptureDeleted(capture) }
                                    .onFailure { viewModel.onCaptureDeleteFailed(capture, it.message) }
                            }
                        }
                    },
                    deleting = deletingUri == capture.uri,
                )
            }
        }

        if (state.settingsVisible) {
            SettingsSheet(
                settings = state.settings,
                videoStabilizationSupported = state.hasVideoStabilization,
                onPhotoAspectRatio = viewModel::setPhotoAspectRatio,
                onPhotoResolution = viewModel::setPhotoResolution,
                onPhotoQuality = viewModel::setPhotoQuality,
                onVideoQuality = viewModel::setVideoQuality,
                onVideoBitrate = viewModel::setVideoBitrate,
                onVideoStabilization = viewModel::setVideoStabilizationEnabled,
                onCountdown = viewModel::setCountdownSeconds,
                onBurst = viewModel::setBurstEnabled,
                onBurstCount = viewModel::setBurstCount,
                onWatermark = viewModel::setWatermarkEnabled,
                onWatermarkTitle = viewModel::setWatermarkTitle,
                onWatermarkPosition = viewModel::setWatermarkPosition,
                onGrid = viewModel::setGridEnabled,
                onLevel = viewModel::setLevelEnabled,
                onDismiss = viewModel::closeSettings,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = palette.text,
                contentColor = palette.background,
                shape = RoundedCornerShape(14.dp),
            )
        }
    }
}

private fun readGrants(context: Context, sdkInt: Int): Set<String> =
    PermissionPolicy.requested(sdkInt).filter { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }.toSet()

private fun shareCapture(context: Context, capture: LastCapture): Boolean {
    val uri = Uri.parse(capture.uri)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = CaptureActionPolicy.mimeType(capture.kind)
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(capture.displayName, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(send, CaptureActionPolicy.shareChooserTitle(capture.kind)).apply {
        if (context !is ComponentActivity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(chooser) }.isSuccess
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
