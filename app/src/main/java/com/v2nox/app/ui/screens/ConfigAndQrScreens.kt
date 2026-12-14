package com.v2nox.app.ui.screens
import com.v2nox.app.FloatingDockContentPadding

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.v2nox.app.RawConfigParser
import com.v2nox.app.ServerConfig
import com.v2nox.app.ServerLinkParser
import com.v2nox.app.isSubscriptionUrl
import com.v2nox.app.ui.components.SolaceEmptyState
import com.v2nox.app.ui.components.SolaceErrorBanner
import com.v2nox.app.ui.components.SolaceMediumFlexibleTopAppBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ConfigEditorScreen(
    config: ServerConfig,
    onSave: (ServerConfig) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val isRawJsonMode = config.rawUrl == null && (config.fullConfigJson != null || config.outboundJson != null)
    var name by rememberSaveable(config.id) { mutableStateOf(config.name) }
    var payload by remember(config.id) {
        mutableStateOf(config.rawUrl ?: config.fullConfigJson ?: config.outboundJson.orEmpty())
    }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        ) {
            SolaceMediumFlexibleTopAppBar(
                title = "Редактор профиля",
                subtitle = config.protocol.uppercase(),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = FloatingDockContentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it; error = null },
                                label = { Text("Название профиля") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = payload,
                                onValueChange = { payload = it; error = null },
                                label = { Text(if (isRawJsonMode) "JSON-конфигурация" else "Ссылка подключения") },
                                minLines = 5,
                                maxLines = 12,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                isError = error != null,
                                supportingText = { error?.let { Text(it) } },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Solace Config", payload))
                                scope.launch { snackbar.showSnackbar("Конфигурация скопирована") }
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Копировать")
                        }
                        Button(
                            onClick = {
                                val trimmedName = name.trim()
                                if (trimmedName.isEmpty()) {
                                    error = "Введите название профиля"
                                    return@Button
                                }
                                if (payload.length > com.v2nox.app.SubscriptionFetcher.MAX_BODY_BYTES) {
                                    error = "Слишком большая конфигурация"
                                    return@Button
                                }
                                if (isRawJsonMode) {
                                    val parsed = runCatching { RawConfigParser.parse(payload) }.getOrNull()
                                    if (parsed != null && parsed.isNotEmpty()) {
                                        val first = parsed.first()
                                        onSave(
                                            config.copy(
                                                name = trimmedName,
                                                address = first.address,
                                                port = first.port,
                                                protocol = first.protocol,
                                                security = first.security,
                                                outboundJson = first.outboundJson,
                                                fullConfigJson = first.fullConfigJson,
                                            ),
                                        )
                                        onBack()
                                    } else {
                                        val validJson = runCatching { org.json.JSONObject(payload) }.isSuccess
                                        if (!validJson) {
                                            error = "Некорректный JSON конфигурации"
                                        } else {
                                            val updated = if (config.fullConfigJson != null) {
                                                config.copy(name = trimmedName, fullConfigJson = payload)
                                            } else {
                                                config.copy(name = trimmedName, outboundJson = payload)
                                            }
                                            onSave(updated)
                                            onBack()
                                        }
                                    }
                                } else {
                                    runCatching { ServerLinkParser.parse(payload) }
                                        .onSuccess { parsed ->
                                            onSave(
                                                config.copy(
                                                    name = trimmedName,
                                                    address = parsed.address,
                                                    port = parsed.port,
                                                    rawUrl = parsed.rawUrl,
                                                    security = parsed.security,
                                                    protocol = parsed.protocol,
                                                ),
                                            )
                                            onBack()
                                        }
                                        .onFailure {
                                            error = it.message ?: "Некорректная ссылка конфигурации"
                                        }
                                }
                            },
                            modifier = Modifier.weight(1.2f).height(52.dp),
                        ) {
                            Icon(Icons.Rounded.Save, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Сохранить")
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = FloatingDockContentPadding),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun QrDisplayScreen(
    config: ServerConfig,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val shareContent = remember(config) {
        config.rawUrl ?: config.fullConfigJson ?: config.outboundJson.orEmpty()
    }
    var qrBitmap by remember(shareContent) { mutableStateOf<Bitmap?>(null) }
    var qrError by remember(shareContent) { mutableStateOf<String?>(null) }

    LaunchedEffect(shareContent) {
        if (shareContent.isBlank()) {
            qrError = "Нет данных профиля для генерации QR-кода"
            return@LaunchedEffect
        }
        qrBitmap = withContext(Dispatchers.Default) {
            runCatching {
                val matrix = QRCodeWriter().encode(shareContent, BarcodeFormat.QR_CODE, 720, 720)
                val bmp = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
                for (x in 0 until matrix.width) {
                    for (y in 0 until matrix.height) {
                        bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
                    }
                }
                bmp
            }.getOrNull()
        }
        if (qrBitmap == null) {
            qrError = "Конфигурация слишком объёмная для одного QR-кода"
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            SolaceMediumFlexibleTopAppBar(
                title = config.name,
                subtitle = "${config.protocol} · ${config.address}:${config.port}",
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = FloatingDockContentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (qrBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.White)
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    bitmap = qrBitmap!!.asImageBitmap(),
                                    contentDescription = "QR-код профиля ${config.name}",
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        } else if (qrError != null) {
                            Icon(Icons.Rounded.QrCode2, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(qrError!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText(config.name, shareContent))
                                    scope.launch { snackbar.showSnackbar("Скопировано в буфер обмена") }
                                },
                                modifier = Modifier.weight(1f).height(50.dp),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Копировать")
                            }
                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareContent)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Поделиться профилем"))
                                },
                                modifier = Modifier.weight(1f).height(50.dp),
                            ) {
                                Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Поделиться")
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = FloatingDockContentPadding),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun QrScannerScreen(
    onScanned: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var scanError by remember { mutableStateOf<String?>(null) }
    var handledResult by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        if (!granted) scanError = "Разрешение камеры не предоставлено. Можно выбрать скриншот с QR-кодом из галереи."
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                } ?: error("Не удалось открыть изображение")
            }.onSuccess { bmp ->
                val decoded = decodeQrFromBitmap(bmp)
                if (decoded != null) {
                    handledResult = true
                    onScanned(decoded)
                } else {
                    scanError = "На выбранном изображении не обнаружен QR-код"
                }
            }.onFailure {
                scanError = "Не удалось прочитать изображение"
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(modifier.fillMaxSize()) {
        SolaceMediumFlexibleTopAppBar(
            title = "Сканер QR",
            subtitle = "Наведите камеру на QR-код сервера или подписки",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            scanError?.let { msg ->
                SolaceErrorBanner(
                    message = msg,
                    onDismiss = { scanError = null },
                    modifier = Modifier.widthIn(max = 520.dp),
                )
            }

            if (hasCameraPermission) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        CameraQrPreview(
                            onCodeDetected = { raw ->
                                if (!handledResult) {
                                    handledResult = true
                                    onScanned(raw)
                                }
                            },
                            onCameraError = { scanError = it },
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Subtle tonal targeting guide
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(220.dp)
                                .align(Alignment.Center),
                        ) {}
                    }
                }
            } else {
                SolaceEmptyState(
                    icon = Icons.Rounded.QrCodeScanner,
                    shapePolygon = MaterialShapes.Cookie9Sided,
                    title = "Доступ к камере",
                    description = "Разрешите доступ к камере для сканирования или выберите картинку с QR-кодом из галереи.",
                    primaryActionLabel = "Разрешить камеру",
                    onPrimaryAction = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    Icon(Icons.Rounded.Image, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Из галереи")
                }
                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val text = cm.primaryClip?.let { clip ->
                            if (clip.itemCount > 0) clip.getItemAt(0).coerceToText(context)?.toString() else null
                        }
                        if (text.isNullOrBlank()) {
                            scanError = "Буфер обмена пуст"
                        } else if (isSubscriptionUrl(text) || runCatching { ServerLinkParser.parse(text) }.isSuccess || runCatching { RawConfigParser.parse(text) }.getOrNull() != null) {
                            onScanned(text)
                        } else {
                            scanError = "В буфере нет корректной конфигурации или ссылки"
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    Icon(Icons.Rounded.ContentPaste, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Из буфера")
                }
            }
        }
    }
}

@Composable
private fun CameraQrPreview(
    onCodeDetected: (String) -> Unit,
    onCameraError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reader = remember { MultiFormatReader() }
    val textureView = remember { TextureView(context) }

    DisposableEffect(context) {
        val thread = HandlerThread("SolaceQrCamera").apply { start() }
        val handler = Handler(thread.looper)
        val mainHandler = Handler(context.mainLooper)
        var cameraDevice: CameraDevice? = null
        var captureSession: CameraCaptureSession? = null
        var imageReader: ImageReader? = null
        var decoding = false

        fun startCamera(surfaceTexture: SurfaceTexture) {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: manager.cameraIdList.firstOrNull()
            if (cameraId == null) {
                mainHandler.post { onCameraError("Камера на устройстве не найдена") }
                return
            }

            val readerWidth = 640
            val readerHeight = 480
            surfaceTexture.setDefaultBufferSize(readerWidth, readerHeight)
            val previewSurface = Surface(surfaceTexture)
            val ir = ImageReader.newInstance(readerWidth, readerHeight, ImageFormat.YUV_420_888, 2)
            imageReader = ir

            ir.setOnImageAvailableListener({ r ->
                val image = r.acquireLatestImage() ?: return@setOnImageAvailableListener
                if (decoding) {
                    image.close()
                    return@setOnImageAvailableListener
                }
                decoding = true
                try {
                    val plane = image.planes[0]
                    val buffer = plane.buffer
                    val rowStride = plane.rowStride
                    val data = ByteArray(buffer.remaining())
                    buffer.get(data)
                    val source = PlanarYUVLuminanceSource(
                        data,
                        rowStride,
                        image.height,
                        0,
                        0,
                        image.width.coerceAtMost(rowStride),
                        image.height,
                        false,
                    )
                    val result = runCatching {
                        reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
                    }.getOrNull()
                    reader.reset()
                    if (result != null && result.text.isNotBlank()) {
                        mainHandler.post { onCodeDetected(result.text) }
                    }
                } finally {
                    image.close()
                    decoding = false
                }
            }, handler)

            try {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                    return
                }
                manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        cameraDevice = camera
                        val targets = listOf(previewSurface, ir.surface)
                        @Suppress("DEPRECATION")
                        camera.createCaptureSession(targets, object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: CameraCaptureSession) {
                                captureSession = session
                                val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                    addTarget(previewSurface)
                                    addTarget(ir.surface)
                                    set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                                }.build()
                                runCatching { session.setRepeatingRequest(req, null, handler) }
                            }

                            override fun onConfigureFailed(session: CameraCaptureSession) {
                                mainHandler.post { onCameraError("Не удалось запустить превью камеры") }
                            }
                        }, handler)
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        camera.close()
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        camera.close()
                        mainHandler.post { onCameraError("Ошибка камеры ($error)") }
                    }
                }, handler)
            } catch (e: SecurityException) {
                mainHandler.post { onCameraError("Нет разрешения на использование камеры") }
            }
        }

        if (textureView.isAvailable) {
            textureView.surfaceTexture?.let(::startCamera)
        } else {
            textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                    startCamera(surface)
                }
                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}
                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true
                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
            }
        }

        onDispose {
            runCatching { captureSession?.close() }
            runCatching { cameraDevice?.close() }
            runCatching { imageReader?.close() }
            thread.quitSafely()
        }
    }

    AndroidView(
        factory = { textureView },
        modifier = modifier,
    )
}

private fun decodeQrFromBitmap(bitmap: Bitmap): String? {
    val width = bitmap.width
    val height = bitmap.height
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val source = RGBLuminanceSource(width, height, pixels)
    val reader = MultiFormatReader()
    return runCatching { reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text }.getOrNull()
}
