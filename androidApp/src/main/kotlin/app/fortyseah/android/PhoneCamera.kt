package app.fortyseah.android

import android.Manifest
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SessionConfig
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.viewfinder.core.ImplementationMode
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.fortyseah.design.parts.readQrCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** [Platform.CodeCamera][app.fortyseah.ui.Platform.CodeCamera] by CameraX; it lets go of the camera as the app leaves. */
@Composable
internal fun PhoneCamera(
    onRead: (String) -> Unit,
    onFailed: (refused: Boolean) -> Unit,
    modifier: Modifier,
) {
    var allowed by remember { mutableStateOf(false) }
    val ask =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            if (it) allowed = true else onFailed(true)
        }
    // Answered with no prompt where it is allowed, or refused for good.
    LaunchedEffect(Unit) { ask.launch(Manifest.permission.CAMERA) }

    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var picture by remember { mutableStateOf<SurfaceRequest?>(null) }
    LaunchedEffect(allowed, owner) {
        if (!allowed) return@LaunchedEffect
        val preview = Preview.Builder().build().apply { setSurfaceProvider { picture = it } }
        val analysis = ImageAnalysis.Builder().setResolutionSelector(HD).build()
        analysis.setAnalyzer(Dispatchers.Default.asExecutor()) { image ->
            image.use { it.qrCode() }?.let { launch { onRead(it) } }
        }
        val session = SessionConfig(preview, analysis)
        val back = CameraSelector.DEFAULT_BACK_CAMERA
        try {
            val cameras = ProcessCameraProvider.awaitInstance(context)
            try {
                // Without one, whatever camera there is.
                val camera =
                    cameras.bindToLifecycle(owner, if (cameras.hasCamera(back)) back else ANY_CAMERA, session)
                // From any other error CameraX recovers by itself.
                camera.cameraInfo.cameraState
                    .asFlow()
                    .first { it.error?.type == CameraState.ErrorType.CRITICAL }
            } finally {
                cameras.unbind(session)
            }
        } catch (_: Exception) {
            // CameraX has many for a camera that does not work; the page closing is not one.
            ensureActive()
        }
        onFailed(false)
    }
    Box(modifier) {
        // Drawn in the app's own window, so it slides with its page and is hidden from screenshots as the app is.
        picture?.let { CameraXViewfinder(it, Modifier.matchParentSize(), ImplementationMode.EMBEDDED) }
    }
}

/** Its first plane is how bright each pixel is. */
private fun ImageProxy.qrCode(): String? {
    val (light, stride) = planes[0].run { ByteArray(buffer.remaining()).also(buffer::get) to rowStride }
    return readQrCode(light, stride, width, height)
}

/** CameraX's own 640 by 480 is too coarse for a code that fills a small part of the picture. */
private val HD =
    ResolutionSelector
        .Builder()
        .setResolutionStrategy(
            ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
        ).build()

private val ANY_CAMERA = CameraSelector.Builder().build()
