package com.abdul.mystrip

import android.Manifest
import android.net.Uri
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.abdul.mystrip.extension.PrefsManager
import kotlinx.coroutines.delay
import kotlin.coroutines.resume
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.resumeWithException
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.abdul.mystrip.ui.theme.NeoBorderWidth
import com.abdul.mystrip.ui.theme.NeoButton
import com.abdul.mystrip.ui.theme.NeoIconButton
import com.abdul.mystrip.ui.theme.NeoInk
import com.abdul.mystrip.ui.theme.NeoLime
import com.abdul.mystrip.ui.theme.RomanSerifApp
import com.abdul.mystrip.ui.theme.neoSurface
import androidx.compose.material3.MaterialTheme
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Matrix
import android.graphics.BitmapFactory
import android.graphics.Bitmap // Format kalkulasi matematika sekaligus implementasi warna
import androidx.exifinterface.media.ExifInterface
import android.view.View
import android.util.Size
import android.graphics.Rect
import android.graphics.ImageFormat
import android.graphics.YuvImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import java.util.stream.IntStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

// Membuat class (variabel) untuk menyimpan filter
enum class PhotoFilter(val filterName : String) {
    NORMAL("Normal"),
    BW("B&W"),
    RIO("Rio De Janeiro"),
    HYPER("Hyper"),
    LO_RES("Lo-Res"),
    HANDHELD("Handheld"),
    ZOOM_BLUR("Zoom Blur"),
}

// Filter piksel (spasial) tidak bisa lewat ColorMatrix, diproses per bitmap
fun PhotoFilter.isPixelEffect(): Boolean =
    this == PhotoFilter.LO_RES || this == PhotoFilter.HANDHELD || this == PhotoFilter.ZOOM_BLUR

// Matriks warna tiap filter, dipakai di preview (GPU) dan saat menyimpan foto
fun PhotoFilter.toColorMatrix(): ColorMatrix = when (this) {
    PhotoFilter.NORMAL -> ColorMatrix()
    // Formula Luminance B&W
    PhotoFilter.BW -> ColorMatrix(floatArrayOf(
        0.299f, 0.587f, 0.114f, 0f, 0f,
        0.299f, 0.587f, 0.114f, 0f, 0f,
        0.299f, 0.587f, 0.114f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))
    // Formula Chrominance Ungu
    PhotoFilter.RIO -> ColorMatrix(floatArrayOf(
        1.2f, 0f, 0f, 0f, 10f,
        0f, 0.9f, 0f, 0f, 0f,
        0f, 0f, 1.3f, 0f, 15f,
        0f, 0f, 0f, 1f, 0f
    ))
    // Formula Chrominance Kuning / Hyper
    PhotoFilter.HYPER -> ColorMatrix(floatArrayOf(
        1.25f, 0f, 0f, 0f, 15f,
        0f, 1.15f, 0f, 0f, 10f,
        0f, 0f, 0.7f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))
    // Filter piksel tidak memakai matriks warna
    PhotoFilter.LO_RES, PhotoFilter.HANDHELD, PhotoFilter.ZOOM_BLUR -> ColorMatrix()
}

// Terapkan filter ke satu bitmap (dipanggil sekali per foto, bukan per frame)
fun applyFilter(sourceBitmap: Bitmap, filter: PhotoFilter): Bitmap = when (filter) {
    PhotoFilter.NORMAL -> sourceBitmap
    PhotoFilter.BW, PhotoFilter.RIO, PhotoFilter.HYPER -> {
        val result = Bitmap.createBitmap(sourceBitmap.width, sourceBitmap.height, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(filter.toColorMatrix()) }
        Canvas(result).drawBitmap(sourceBitmap, 0f, 0f, paint)
        result
    }
    PhotoFilter.LO_RES -> applyLoResEffect(sourceBitmap)
    PhotoFilter.HANDHELD -> applyHandheldEffect(sourceBitmap)
    PhotoFilter.ZOOM_BLUR -> applyZoomBlurEffect(sourceBitmap)
}

// Lebar frame preview (tempat parameter piksel dirancang). Parameter diskalakan ke lebar bitmap
// agar hasil foto sama dengan preview, bukan hilang di resolusi penuh
private const val EFFECT_REFERENCE_WIDTH = 240f

// Jalankan loop baris secara paralel di semua core (aman karena tiap baris menulis indeks sendiri)
private fun forEachRowParallel(height: Int, body: (Int) -> Unit) {
    IntStream.range(0, height).parallel().forEach { body(it) }
}

// Lo-Res: pixelation (sampel titik tengah blok B x B) + quantisasi L level per channel
fun applyLoResEffect(source: Bitmap, blockSize: Int = 3, levels: Int = 16): Bitmap {
    val width = source.width
    val height = source.height
    val src = IntArray(width * height)
    source.getPixels(src, 0, width, 0, 0, width, height)
    val out = IntArray(width * height)

    val unit = width / EFFECT_REFERENCE_WIDTH
    val block = (blockSize * unit).roundToInt().coerceAtLeast(1)
    val step = 255f / (levels.coerceAtLeast(2) - 1)
    // Lookup table: round(round(C / step) * step) untuk C 0..255
    val quant = IntArray(256) { c -> ((c / step).roundToInt() * step).roundToInt().coerceIn(0, 255) }

    forEachRowParallel(height) { y ->
        val ySrc = ((y / block) * block + block / 2).coerceAtMost(height - 1)
        for (x in 0 until width) {
            val xSrc = ((x / block) * block + block / 2).coerceAtMost(width - 1)
            val pixel = src[ySrc * width + xSrc]

            val a = (pixel shr 24) and 0xFF
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF

            out[y * width + x] = (a shl 24) or (quant[r] shl 16) or (quant[g] shl 8) or quant[b]
        }
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
        setPixels(out, 0, width, 0, 0, width, height)
    }
}

// Handheld: rotasi kecil + skala ~1.008, lalu rata-rata sampel sepanjang lintasan getaran sinusoidal
// Sampel sedikit tapi jauh terpisah, sehingga tampak ghosting arah getaran (bukan blur radial)
fun applyHandheldEffect(
    source: Bitmap,
    angleDegrees: Float = 0.9f,
    scale: Float = 1.008f,
    amplitudeX: Float = 8f,
    amplitudeY: Float = 2f,
    samples: Int = 5,
): Bitmap {
    val width = source.width
    val height = source.height
    val src = IntArray(width * height)
    source.getPixels(src, 0, width, 0, 0, width, height)
    val out = IntArray(width * height)

    val unit = width / EFFECT_REFERENCE_WIDTH
    val n = samples.coerceAtLeast(1)
    val theta = Math.toRadians(angleDegrees.toDouble())
    val cosT = cos(theta)
    val sinT = sin(theta)
    val cx = width / 2.0
    val cy = height / 2.0
    val dxs = DoubleArray(n) { i -> amplitudeX * unit * sin(i * PI / n) }
    val dys = DoubleArray(n) { i -> amplitudeY * unit * cos(i * PI / n) }

    forEachRowParallel(height) { y ->
        val vy = y - cy
        for (x in 0 until width) {
            val vx = x - cx
            val xr = cx + (vx * cosT - vy * sinT) / scale
            val yr = cy + (vx * sinT + vy * cosT) / scale

            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (i in 0 until n) {
                val sx = (xr + dxs[i]).roundToInt().coerceIn(0, width - 1)
                val sy = (yr + dys[i]).roundToInt().coerceIn(0, height - 1)
                val p = src[sy * width + sx]
                sumR += (p shr 16) and 0xFF
                sumG += (p shr 8) and 0xFF
                sumB += p and 0xFF
            }
            out[y * width + x] = (0xFF shl 24) or ((sumR / n) shl 16) or ((sumG / n) shl 8) or (sumB / n)
        }
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
        setPixels(out, 0, width, 0, 0, width, height)
    }
}

// Zoom Blur: sampel radial dari piksel menuju pusat, rata-rata per channel
// Zoom kuat dan banyak sampel: garis radial tebal, pusat tetap tajam
fun applyZoomBlurEffect(source: Bitmap, strength: Float = 0.10f, samples: Int = 23): Bitmap {
    val width = source.width
    val height = source.height
    val src = IntArray(width * height)
    source.getPixels(src, 0, width, 0, 0, width, height)
    val out = IntArray(width * height)

    val n = samples.coerceAtLeast(2)
    val cx = width / 2f
    val cy = height / 2f
    val scales = FloatArray(n) { i -> 1f - strength * (i.toFloat() / (n - 1)) }

    forEachRowParallel(height) { y ->
        val vy = y - cy
        for (x in 0 until width) {
            val vx = x - cx

            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (i in 0 until n) {
                val sx = (cx + vx * scales[i]).roundToInt().coerceIn(0, width - 1)
                val sy = (cy + vy * scales[i]).roundToInt().coerceIn(0, height - 1)
                val p = src[sy * width + sx]
                sumR += (p shr 16) and 0xFF
                sumG += (p shr 8) and 0xFF
                sumB += p and 0xFF
            }
            out[y * width + x] = (0xFF shl 24) or ((sumR / n) shl 16) or ((sumG / n) shl 8) or (sumB / n)
        }
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
        setPixels(out, 0, width, 0, 0, width, height)
    }
}

// Terapkan filter ke foto yang sudah tersimpan (MediaStore atau cache) lalu tulis ulang file-nya
fun applyFilterToSavedPhoto(context: Context, uri: Uri, filter: PhotoFilter) {
    if (filter == PhotoFilter.NORMAL) return
    val original = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return
    val orientation = context.contentResolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } ?: ExifInterface.ORIENTATION_NORMAL
    // Decode tidak membaca EXIF, jadi rotasi diterapkan ke pixel sebelum disimpan ulang
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    val upright = if (degrees == 0f) original else
        Bitmap.createBitmap(original, 0, 0, original.width, original.height, Matrix().apply { postRotate(degrees) }, true)
    val filtered = applyFilter(upright, filter)
    context.contentResolver.openOutputStream(uri, "wt")?.use {
        filtered.compress(Bitmap.CompressFormat.JPEG, 100, it)
    }
}

// Helper konversi frame CameraX (hasil tangkapan kamera) menjadi Bitmap
fun ImageProxy.toBitmapCustom(): Bitmap? {
    val nv21 = yuv420888ToNv21(this)
    val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)
    val out = ByteArrayOutputStream()
    yuvImage.compressToJpeg(Rect(0, 0, width, height), 100, out)
    val imageBytes = out.toByteArray()

    val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size) ?: return null

    // Rotasi Bitmap sesuai orientasi sensor kamera
    val matrix = Matrix().apply {
        postRotate(imageInfo.rotationDegrees.toFloat())
    }

    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

// Helper untuk konversi YUV_420_888 ke NV21 ByteArray
private fun yuv420888ToNv21(image: ImageProxy): ByteArray {
    val width = image.width
    val height = image.height

    val yPlane = image.planes[0]
    val uPlane = image.planes[1]
    val vPlane = image.planes[2]

    val yBuffer = yPlane.buffer
    val uBuffer = uPlane.buffer
    val vBuffer = vPlane.buffer

    val nv21 = ByteArray(width * height + width * height / 2)

    var position = 0

    val yRowStride = yPlane.rowStride
    val yPixelStride = yPlane.pixelStride

    for (row in 0 until height) {
        val rowStart = row * yRowStride
        for (col in 0 until width) {
            val index = rowStart + col * yPixelStride
            nv21[position++] = yBuffer.get(index)
        }
    }

    val chromaWidth = width / 2
    val chromaHeight = height / 2

    val uRowStride = uPlane.rowStride
    val uPixelStride = uPlane.pixelStride

    val vRowStride = vPlane.rowStride
    val vPixelStride = vPlane.pixelStride

    for (row in 0 until chromaHeight) {
        for (col in 0 until chromaWidth) {
            val uIndex = row * uRowStride + col * uPixelStride
            val vIndex = row * vRowStride + col * vPixelStride

            nv21[position++] = vBuffer.get(vIndex)
            nv21[position++] = uBuffer.get(uIndex)
        }
    }

    return nv21
}

enum class StripLayout(val title: String, val maxPhotos: Int) {
    ONE_BY_ONE("1x1 (Big)", 1),
    THREE_BY_ONE("3x1 (Strip)", 3),
    FOUR_BY_ONE("4x1 (Strip)", 4),
}

@Composable
fun CameraScreen(onCloseCamera: () -> Unit, onTransitionToPreEdit: (List<Uri>) -> Unit) {
    // State for camera loop logic
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    // State for Layout Grid Strip
    var selectedLayout by remember { mutableStateOf(StripLayout.FOUR_BY_ONE) }
    var isLayoutMenuExpanded by remember { mutableStateOf(false) }
    // State for Save list of the picture
    var capturedPhotos by remember { mutableStateOf(listOf<Uri>()) }
    // For easy method, change capturedPhotosCount to direct read from the long list photo
    val capturedPhotosCount = capturedPhotos.size
    // State for flash black effect
    var isFlashing by remember { mutableStateOf(false)}
    // State for timer
    var timerSetting by remember { mutableIntStateOf(3) }
    var currentCountdown by remember { mutableStateOf<Int?>(null) }
    // State for overlay Gallery
    var showGalleryOverlay by remember { mutableStateOf(false) }
    // State for Multi position camera
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    // State for Continuous Shoot / Pause After Shoot
    var isContinuousMode by remember { mutableStateOf(true) }
    var isShootingProcess by remember { mutableStateOf(false) }
    // True while a saved photo is being filtered, so preview analysis does not compete for CPU
    var isApplyingFilter by remember { mutableStateOf(false) }


    // State for checking the camera's user permission
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Launcher for pop-up request the camera permission
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            hasCameraPermission = isGranted
        }
    )

    // While the camera screen is first opened, direct to request permission if isn't
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Make the Object Capture
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    // Automatic Transition after shoot
    LaunchedEffect(capturedPhotosCount) {
        if (capturedPhotosCount >= selectedLayout.maxPhotos && capturedPhotos.isNotEmpty()) {
            // Give a little delay to user able to see last photo preview
            delay(500)
            // Call all transition function, throw all photo to Pre-Edit page
            onTransitionToPreEdit(capturedPhotos)
        }
    }

    // UI Interface
    if (hasCameraPermission) {
        // If it has a camera permission, show the bridge AndroidView for CameraX
        // === Header (Black colored) ===
        Column(
           modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        ) {
            Row(
               modifier = Modifier.fillMaxWidth().weight(0.15f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Cross X button to return home
                NeoIconButton(
                    onClick = { onCloseCamera() },
                    modifier = Modifier.padding(start = 16.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
                }
                // Photo preview with total count (moved here from the shutter row)
                CapturedPhotoPreview(
                    lastPhoto = capturedPhotos.lastOrNull(),
                    count = capturedPhotosCount,
                    onClick = { showGalleryOverlay = true }
                )
                // Timer Indicator
                Text(
                    text = if (timerSetting == 0) "Timer Off" else "${timerSetting}s",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (timerSetting > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(end = 16.dp)
                        .neoSurface(
                            RoundedCornerShape(12.dp),
                            if (timerSetting > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            // Timer Circle = 0,3,5,10,0
                            timerSetting = when (timerSetting) {
                                0 -> 3
                                3 -> 5
                                5 -> 10
                                else -> 0
                            }
                        }
                )
            }
            // === Middle (MAIN CAMERA WITH FILTER) ===
            // State untuk Filter aktif & Slide untuk menggeser
            var currentFilterIndex by remember { mutableIntStateOf(0) }
            val filters = PhotoFilter.entries
            val activeFilter = filters[currentFilterIndex]
            var dragOffset by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .background(Color.Black)
                    .border(NeoBorderWidth, MaterialTheme.colorScheme.outline)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragOffset < -50f) {
                                    // Left Slide -> Next Filter
                                    currentFilterIndex = (currentFilterIndex + 1) % filters.size
                                } else if (dragOffset > 50f) {
                                    // Right Slide -> Previous Filter
                                    currentFilterIndex = if (currentFilterIndex > 0) currentFilterIndex - 1 else filters.size - 1
                                }
                                dragOffset = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                dragOffset += dragAmount
                            }
                        )
                    }
            ) {
                // Hasil frame yang sudah diproses filter piksel (Lo-Res, Handheld, Zoom Blur)
                var pixelPreviewFrame by remember { mutableStateOf<Bitmap?>(null) }
                val filterState = rememberUpdatedState(activeFilter)
                val filterBusyState = rememberUpdatedState(isApplyingFilter)
                val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
                DisposableEffect(Unit) {
                    onDispose { analysisExecutor.shutdown() }
                }

                val previewView = remember {
                    // TextureView bisa diberi color filter lewat layer (GPU), SurfaceView tidak
                    PreviewView(context).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                }

                // Bind CameraProvider hanya dengan Preview & ImageCapture (tanpa analyzer per frame)
                LaunchedEffect(lensFacing){
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()

                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }

                        // Resolusi kecil agar proses filter piksel per frame tetap ringan
                        val imageAnalysis = ImageAnalysis.Builder()
                            .setTargetResolution(Size(240, 320))
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                            .build()

                        imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            val filter = filterState.value
                            try {
                                if (filter.isPixelEffect() && !filterBusyState.value) {
                                    imageProxy.toBitmapCustom()?.let { frame ->
                                        val processed = applyFilter(frame, filter)
                                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                                            pixelPreviewFrame = processed
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e("FilterAnalyzer", "Error processing camera frame", e)
                            } finally {
                                imageProxy.close()
                            }
                        }

                        val cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()

                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture, imageAnalysis)
                        } catch (exc: Exception) {
                            Log.e("CameraX", "Failed To Open Camera", exc)
                        }
                    }, ContextCompat.getMainExecutor(context))
                }

                // Filter warna diterapkan sebagai color filter layer di GPU, sama dengan hasil foto
                // Scale -1 membatalkan mirror otomatis CameraX pada kamera depan
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { previewView },
                    update = { view ->
                        view.scaleX = if (lensFacing == CameraSelector.LENS_FACING_FRONT) -1f else 1f
                        val pixelEffect = activeFilter.isPixelEffect()
                        view.visibility = if (pixelEffect) View.INVISIBLE else View.VISIBLE
                        if (activeFilter == PhotoFilter.NORMAL || pixelEffect) {
                            view.setLayerType(View.LAYER_TYPE_NONE, null)
                        } else {
                            view.setLayerType(View.LAYER_TYPE_HARDWARE, Paint().apply {
                                colorFilter = ColorMatrixColorFilter(activeFilter.toColorMatrix())
                            })
                        }
                    }
                )
                if (activeFilter.isPixelEffect()) {
                    pixelPreviewFrame?.let { frame ->
                        Image(
                            bitmap = frame.asImageBitmap(),
                            contentDescription = "Filtered Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                if (currentCountdown != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentCountdown.toString(),
                            fontSize = 150.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }

                // Black/White flash effect after shoot
                if (isFlashing) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.White))
                }

                // ========== WHITE PADDING SLIDE FILTER INDICATOR ==========
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 16.dp)
                        .neoSurface(RoundedCornerShape(12.dp), MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "<- Slide For Filter (${activeFilter.filterName})",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            // FOOTER, Shutter Button at the top of the layer, Grid Frame and Preview after shoot
            Box(
                modifier = Modifier.fillMaxWidth().weight(0.2f)
            ) {
               // LEFT: LAYOUT STRIP CHOOSER
                var isLayoutMenuExpended by remember { mutableStateOf(false) }
                Column(modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NeoIconButton(
                        onClick = { isLayoutMenuExpanded = true }
                    ) {
                        Icon(Icons.Default.GridView,
                            contentDescription = "Layout",
                            tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        text = selectedLayout.title,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    DropdownMenu(expanded = isLayoutMenuExpanded,
                        onDismissRequest = { isLayoutMenuExpanded = false },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                        StripLayout.entries.forEach { layout ->
                            DropdownMenuItem(
                                text = { Text(layout.title, color = MaterialTheme.colorScheme.onSurface) },
                                onClick = { selectedLayout = layout;
                                    capturedPhotos = emptyList();
                                    isLayoutMenuExpanded = false }
                            )
                        }
                    }
                }
                // Shutter Button & Continuous Mode
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val modeContentColor = if (isContinuousMode) NeoInk else MaterialTheme.colorScheme.onSurface
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .neoSurface(
                                RoundedCornerShape(50.dp),
                                if (isContinuousMode) NeoLime else MaterialTheme.colorScheme.surface
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .clickable { isContinuousMode = !isContinuousMode }
                    ) {
                        // Icon mode
                        Icon(
                            imageVector = if (isContinuousMode) Icons.Default.Autorenew else Icons.Default.TouchApp,
                            contentDescription = "Mode",
                            tint = modeContentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        // Text of the icon mode
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = if (isContinuousMode) "Continuous Shoot" else "Manual Shoot",
                            color = modeContentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp)
                    }
                    // Progress Indicator (Example : 0/4)
                    Text(
                        text = "$capturedPhotosCount / ${selectedLayout.maxPhotos}",
                        color = NeoInk,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(bottom = 10.dp)
                            .neoSurface(RoundedCornerShape(8.dp), MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .neoSurface(
                                CircleShape,
                                if (capturedPhotosCount >= selectedLayout.maxPhotos || isShootingProcess) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.secondary
                            )
                            .clip(CircleShape)
                            .clickable(enabled = capturedPhotosCount < selectedLayout.maxPhotos && currentCountdown == null && !isShootingProcess) {
                                coroutineScope.launch {
                                    isShootingProcess = true

                                    // Continuous logic loop: Loop as much as untaken photo
                                    val loopCount = if (isContinuousMode) (selectedLayout.maxPhotos - capturedPhotosCount) else 1

                                    for (i in 1..loopCount) {
                                        // Timer
                                        if (timerSetting > 0) {
                                            for (t in timerSetting downTo 1) { currentCountdown = t; delay(1000) }
                                            currentCountdown = null
                                        }
                                        // Flash & Shoot
                                        isFlashing = true
                                        val uri = capturedPhotoSuspend(imageCapture, context)
                                        if (uri != null) {
                                            isApplyingFilter = true
                                            try {
                                                withContext(Dispatchers.IO) { applyFilterToSavedPhoto(context, uri, activeFilter) }
                                            } finally {
                                                isApplyingFilter = false
                                            }
                                            capturedPhotos = capturedPhotos + uri
                                        }

                                        delay(500)
                                        isFlashing = false

                                        // Delay 1 sec between photo on Continuous
                                        if (i < loopCount) delay(1000)
                                    }
                                    isShootingProcess = false
                                }
                            }
                    )
                }
                // Flip Camera Button (Right at the shutter, swapped with the preview)
                NeoIconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT)
                            CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 24.dp),
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    size = 56.dp
                ) {
                    Icon(Icons.Default.FlipCameraIos, contentDescription = "Flip Camera", tint = NeoInk)
                }
            }
        }
    } else {
        // If it isn't allowed, show the error message
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("This App requires camera permission to process Photo strip!", color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(16.dp))
            NeoButton(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                Text("Give Access", fontWeight = FontWeight.Bold)
            }
        }
    }
    // TEMPORARY OVERLAY GALLERY (CLICKABLE PREVIEW)
    if (showGalleryOverlay) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .systemBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Back button to close overlay
                NeoIconButton(
                    onClick = { showGalleryOverlay = false },
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
                Text(
                    text = "Photo Result",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                // Show the photo
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(capturedPhotos) { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Saved Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxHeight(0.6f)
                                .aspectRatio(3f/4f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(NeoBorderWidth, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }
    }
}

// Circular preview of the last captured photo, wrapped in a black ring and padding, with the total count badge
@Composable
fun CapturedPhotoPreview(lastPhoto: Uri?, count: Int, onClick: () -> Unit) {
    Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .neoSurface(CircleShape, MaterialTheme.colorScheme.surface)
                .padding(4.dp)
                .clip(CircleShape)
                .clickable(enabled = lastPhoto != null, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (lastPhoto != null) {
                AsyncImage(
                    model = lastPhoto,
                    contentDescription = "Preview Photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            } else {
                Icon(
                    Icons.Default.PhotoCamera,
                    contentDescription = "No photo yet",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                .neoSurface(CircleShape, MaterialTheme.colorScheme.primary, shadow = false),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = NeoInk,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

// SUSPEND FUNCTION FOR CAMERA
// Change asynchronous function to waited function (suspend)
suspend fun capturedPhotoSuspend(imageCapture: ImageCapture, context: Context): Uri? =
    suspendCancellableCoroutine { continuation ->
        // Make file name based on time
        val name = SimpleDateFormat(
            "yyyy-MM-dd-HH-mm-ss-SSS",
            Locale.US
        ).format(System.currentTimeMillis())

        // Initiate PrefsManager to check autosave option
        val prefsManager = PrefsManager(context)
        val outputOptions: ImageCapture.OutputFileOptions

        if (prefsManager.isAutoSaveEnabled()) {
            // If autosave is active, save to public gallery via mediastore
            // Configure the storage using the Modern Android Standard (Media store)
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MyStrip")
                }
            }
            // Output Option
            outputOptions = ImageCapture.OutputFileOptions.Builder(
                context.contentResolver,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            ).build()
        } else {
            // If autosave is inactive, save to internal cache
            val cacheFile = File(context.cacheDir, "temp_mystrip_$name.jpg")
            outputOptions = ImageCapture.OutputFileOptions.Builder(cacheFile).build()
        }

        // Shoot Execution
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    // Take brought Uri
                    var savedUri = outputFileResults.savedUri
                    val cacheFile = File(context.cacheDir, "temp_mystrip_$name.jpg")

                    // If through internal cache, usually savedUri valued null
                    if (savedUri == null) {
                        // Direct convert
                        savedUri = Uri.fromFile(cacheFile)
                    }
                    // Show the preview picture
                    continuation.resume(savedUri)
                }
                override fun onError(exception: ImageCaptureException) {
                    Log.e("CameraX", "Failed to save the picture: ${exception.message}", exception)
                    Toast.makeText(context, "Failed to take a photo!", Toast.LENGTH_SHORT).show()
                    continuation.resumeWithException(exception) // Continue the loop
                }
            }
        )
    }



