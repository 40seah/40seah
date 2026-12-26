package app.fortyseah.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureMetadataOutput
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureSessionRuntimeErrorNotification
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataMachineReadableCodeObject
import platform.AVFoundation.AVMetadataObjectTypeQRCode
import platform.AVFoundation.requestAccessForMediaType
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIView
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_queue_create
import kotlin.coroutines.resume

/** The phone's camera, or null where it has none. */
internal fun camera(): AVCaptureDevice? = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo)

/** [Platform.CodeCamera] by the iPhone's own reader; iOS itself takes the camera away while the app is left. */
@OptIn(ExperimentalForeignApi::class)
@Composable
internal fun PhoneCamera(
    onRead: (String) -> Unit,
    onFailed: (refused: Boolean) -> Unit,
    modifier: Modifier,
) {
    var allowed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // Only the first time is there a prompt; after it, iOS repeats her answer.
        allowed =
            suspendCancellableCoroutine { answer ->
                AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { answer.resume(it) }
            }
        if (!allowed) onFailed(true)
    }
    Box(modifier) {
        if (allowed) {
            UIKitView(
                factory = { CameraView(onRead, onFailed = { onFailed(false) }) },
                modifier = Modifier.matchParentSize(),
                onRelease = CameraView::stop,
                // Touches scroll the page under it.
                properties = UIKitInteropProperties(interactionMode = null),
            )
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private class CameraView(
    private val onRead: (String) -> Unit,
    private val onFailed: () -> Unit,
) : UIView(frame = CGRectZero.readValue()),
    AVCaptureMetadataOutputObjectsDelegateProtocol {
    private val session = AVCaptureSession()
    private val picture =
        AVCaptureVideoPreviewLayer(session = session).apply { videoGravity = AVLayerVideoGravityResizeAspectFill }

    // Starting and stopping the camera hold up the thread they are on.
    private val queue = dispatch_queue_create("app.fortyseah.camera", null)

    // Also when it does not start. That iOS takes the camera away while the app is left is no error.
    private val errors =
        NSNotificationCenter.defaultCenter.addObserverForName(
            AVCaptureSessionRuntimeErrorNotification,
            session,
            NSOperationQueue.mainQueue,
        ) { _ -> onFailed() }

    init {
        layer.addSublayer(picture)
        dispatch_async(queue) { start() }
    }

    private fun start() {
        val input = camera()?.let { AVCaptureDeviceInput.deviceInputWithDevice(it, null) }
        val codes = AVCaptureMetadataOutput()
        if (input == null || !session.canAddInput(input) || !session.canAddOutput(codes)) {
            return dispatch_async(dispatch_get_main_queue(), onFailed)
        }
        session.addInput(input)
        session.addOutput(codes)
        // Only once it is added does it know of any types.
        codes.metadataObjectTypes = listOf(AVMetadataObjectTypeQRCode)
        codes.setMetadataObjectsDelegate(this, dispatch_get_main_queue())
        session.startRunning()
    }

    fun stop() {
        NSNotificationCenter.defaultCenter.removeObserver(errors)
        dispatch_async(queue) { session.stopRunning() }
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        picture.frame = bounds
    }

    override fun captureOutput(
        output: AVCaptureOutput,
        didOutputMetadataObjects: List<*>,
        fromConnection: AVCaptureConnection,
    ) {
        didOutputMetadataObjects
            .firstNotNullOfOrNull { (it as? AVMetadataMachineReadableCodeObject)?.stringValue }
            ?.let(onRead)
    }
}
