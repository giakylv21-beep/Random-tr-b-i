package com.example.ui.picker

import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.hardware.display.DisplayManager
import android.util.Log
import android.view.Display
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.AmberSpotlight
import com.example.util.BitmapUtils
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val TAG = "CameraPreviewView"

class CameraCaptureController {
    internal var imageCapture: ImageCapture? = null
    internal var isFrontCamera: Boolean = false

    fun capture(
        executor: java.util.concurrent.Executor,
        onBitmapReady: (Bitmap) -> Unit,
        onError: (String) -> Unit,
    ) {
        val captureUseCase = imageCapture ?: run {
            onError("Camera chưa sẵn sàng. Bạn có thể thử lại hoặc chọn ảnh có sẵn.")
            return
        }
        captureUseCase.takePicture(
            executor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        val fallbackRotation = image.imageInfo.rotationDegrees
                        val normalized = if (image.format == ImageFormat.JPEG && image.planes.isNotEmpty()) {
                            val buffer = image.planes[0].buffer
                            val bytes = ByteArray(buffer.remaining())
                            buffer.get(bytes)
                            BitmapUtils.decodeCameraJpegWithExif(
                                bytes = bytes,
                                fallbackRotationDegrees = fallbackRotation,
                                mirrorHorizontal = isFrontCamera
                            )
                        } else {
                            val rawBitmap = image.toBitmap()
                            BitmapUtils.rotateAndMirror(
                                bitmap = rawBitmap,
                                rotationDegrees = fallbackRotation,
                                mirrorHorizontal = isFrontCamera
                            )
                        }
                        if (normalized != null) {
                            onBitmapReady(normalized)
                        } else {
                            onError("Không đọc được ảnh từ camera. Vui lòng thử lại.")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed converting captured frame", e)
                        onError("Không xử lý được khung hình camera. Vui lòng thử lại.")
                    } finally {
                        image.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Camera capture failed", exception)
                    onError("Chụp ảnh thất bại. Vui lòng thử lại hoặc chọn ảnh từ thư viện.")
                }
            }
        )
    }
}

@Composable
fun CameraPreviewView(
    controller: CameraCaptureController,
    useFrontCamera: Boolean,
    torchEnabled: Boolean,
    onCameraError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    var cameraInstance by remember { mutableStateOf<Camera?>(null) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    val focusAlpha = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    LaunchedEffect(useFrontCamera, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val cameraProvider = providerFuture.get()
                val displayRotation = context.getSystemService(DisplayManager::class.java)
                    ?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

                val preview = Preview.Builder()
                    .setTargetRotation(displayRotation)
                    .build()
                    .also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetRotation(displayRotation)
                    .build()

                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                val bound = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageCapture
                )
                cameraInstance = bound
                controller.imageCapture = imageCapture
                controller.isFrontCamera = useFrontCamera
            } catch (e: Exception) {
                Log.e(TAG, "Failed to bind camera use cases", e)
                onCameraError("Không thể khởi động camera trên thiết bị này. Bạn vẫn có thể nhấn 'Chọn ảnh có sẵn'.")
            }
        }, mainExecutor)
    }

    LaunchedEffect(torchEnabled, cameraInstance) {
        cameraInstance?.let { cam ->
            if (cam.cameraInfo.hasFlashUnit()) {
                runCatching { cam.cameraControl.enableTorch(torchEnabled) }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(cameraInstance) {
                detectTapGestures { offset ->
                    focusPoint = offset
                    scope.launch {
                        focusAlpha.snapTo(1f)
                        focusAlpha.animateTo(0f, animationSpec = tween(durationMillis = 850))
                    }
                    cameraInstance?.let { cam ->
                        val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                        val action = FocusMeteringAction.Builder(point)
                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                            .build()
                        runCatching { cam.cameraControl.startFocusAndMetering(action) }
                    }
                }
            }
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        val pt = focusPoint
        if (pt != null && focusAlpha.value > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = AmberSpotlight.copy(alpha = focusAlpha.value),
                    radius = 28.dp.toPx() * (0.85f + (1f - focusAlpha.value) * 0.25f),
                    center = pt,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = AmberSpotlight.copy(alpha = focusAlpha.value * 0.8f),
                    radius = 3.dp.toPx(),
                    center = pt,
                )
            }
        }
    }
}
