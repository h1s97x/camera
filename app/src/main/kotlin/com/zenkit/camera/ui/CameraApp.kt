package com.zenkit.camera.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import com.zenkit.camera.camera.CameraXController
import com.zenkit.camera.data.MediaPreviewLoader
import com.zenkit.camera.domain.PermissionPolicy
import com.zenkit.camera.ui.theme.CameraTheme
import com.zenkit.camera.ui.theme.LocalCameraPalette

/** 应用根界面：主题 + 权限闸门 + 取景页 + 最近拍摄预览 + Snackbar 提示。 */
@Composable
fun CameraApp(
    viewModel: CameraViewModel,
    controller: CameraXController,
    previewLoader: MediaPreviewLoader,
) {
    CameraTheme {
        CameraContent(viewModel = viewModel, controller = controller, previewLoader = previewLoader)
    }
}

@Composable
private fun CameraContent(
    viewModel: CameraViewModel,
    controller: CameraXController,
    previewLoader: MediaPreviewLoader,
) {
    val palette = LocalCameraPalette.current
    val context = LocalContext.current
    val sdkInt = Build.VERSION.SDK_INT
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var grants by remember { mutableStateOf(readGrants(context, sdkInt)) }
    var denied by remember { mutableStateOf(false) }

    val permissions = remember(sdkInt) { PermissionPolicy.requested(sdkInt).toTypedArray() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val now = readGrants(context, sdkInt)
        grants = now
        denied = !PermissionPolicy.hasCameraAccess(sdkInt, now)
    }

    // 从系统设置返回时重新检查权限（用户可能手动开启 / 关闭）
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = readGrants(context, sdkInt)
                grants = now
                if (PermissionPolicy.hasCameraAccess(sdkInt, now)) denied = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 保存结果 / 引擎错误等一次性提示统一走 Snackbar
    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            viewModel.consumeMessage()
            snackbarHostState.showSnackbar(message)
        }
    }

    val cameraAccess = PermissionPolicy.hasCameraAccess(sdkInt, grants)

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        if (!cameraAccess) {
            PermissionScreen(
                denied = denied,
                onRequest = { permissionLauncher.launch(permissions) },
                onOpenSettings = { openAppSettings(context) },
            )
        } else {
            CameraScreen(
                state = state,
                controller = controller,
                viewModel = viewModel,
                previewLoader = previewLoader,
                audioGranted = PermissionPolicy.canRecordAudio(grants),
            )
        }

        val capture = state.lastCapture
        if (state.previewVisible && capture != null) {
            PhotoPreviewScreen(
                capture = capture,
                previewLoader = previewLoader,
                onClose = viewModel::closePreview,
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
                shape = RoundedCornerShape(12.dp),
            )
        }
    }
}

private fun readGrants(context: Context, sdkInt: Int): Set<String> =
    PermissionPolicy.requested(sdkInt).filter { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }.toSet()

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
