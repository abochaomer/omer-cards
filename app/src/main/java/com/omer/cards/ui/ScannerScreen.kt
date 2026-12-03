package com.omer.cards.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.omer.cards.i18n.LocalAppStrings
import com.omer.cards.qr.QrEngine
import java.util.concurrent.Executors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScannerScreen() {
    val s = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraActive by remember { mutableStateOf(false) }
    var decodedText by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) cameraActive = true
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            val result = bmp?.let { QrEngine.decodeFromBitmap(it) }
            if (result != null) {
                decodedText = result
                cameraActive = false
            } else {
                Toast.makeText(context, s.noQrFoundInImage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(s.scannerTitle, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
            Text(s.scannerSub, fontSize = 13.sp, color = cs.onSurfaceVariant)
        }

        Button(
            onClick = {
                galleryPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.scanFromGalleryBtn, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = {
                if (cameraActive) {
                    cameraActive = false
                } else if (hasCameraPermission) {
                    cameraActive = true
                } else {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, cs.outline),
            contentPadding = PaddingValues(vertical = 13.dp)
        ) {
            Icon(
                if (cameraActive) Icons.Default.StopCircle else Icons.Default.CameraAlt,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (cameraActive) s.stopCameraBtn else s.startCameraBtn,
                color = cs.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (cameraActive && hasCameraPermission) {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, cs.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                LiveCameraPreview(
                    onResult = { text ->
                        decodedText = text
                        cameraActive = false
                    }
                )
            }
        }

        decodedText?.let { text ->
            val isUrl = text.startsWith("http://") || text.startsWith("https://")
            val isVCard = text.contains("BEGIN:VCARD", ignoreCase = true)

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, cs.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(s.scannedResultTitle, fontWeight = FontWeight.Bold, color = cs.primary)
                    Text(text, fontSize = 14.sp, color = cs.onSurface)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("QR", text))
                                Toast.makeText(context, s.copiedMsg, Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.copyTextBtn, fontSize = 13.sp)
                        }

                        if (isUrl) {
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(text)))
                                    }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.openLinkBtn, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (isVCard) {
                            Button(
                                onClick = { launchInsertContactFromVCard(context, text) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.saveContactBtn, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCameraPreview(onResult: (String) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val analyzer = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(executor) { imageProxy ->
                                try {
                                    val plane = imageProxy.planes.firstOrNull()
                                    if (plane != null) {
                                        val w = imageProxy.width
                                        val h = imageProxy.height
                                        val rowStride = plane.rowStride
                                        val pixelStride = plane.pixelStride
                                        val buffer = plane.buffer
                                        buffer.rewind()
                                        val yuv = ByteArray(w * h)
                                        if (rowStride == w && pixelStride == 1) {
                                            buffer.get(yuv, 0, yuv.size.coerceAtMost(buffer.remaining()))
                                        } else {
                                            val rowBuf = ByteArray(rowStride)
                                            for (row in 0 until h) {
                                                val toRead = rowStride.coerceAtMost(buffer.remaining())
                                                if (toRead <= 0) break
                                                buffer.get(rowBuf, 0, toRead)
                                                for (col in 0 until w) {
                                                    val srcIdx = col * pixelStride
                                                    if (srcIdx < toRead) {
                                                        yuv[row * w + col] = rowBuf[srcIdx]
                                                    }
                                                }
                                            }
                                        }
                                        val decoded = QrEngine.decodeFromYuv(yuv, w, h)
                                        if (decoded != null) {
                                            previewView.post { onResult(decoded) }
                                        }
                                    }
                                } catch (_: Exception) {
                                } finally {
                                    imageProxy.close()
                                }
                            }
                        }

                    runCatching {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analyzer
                        )
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }
        )
    }
}

private fun launchInsertContactFromVCard(context: Context, vcard: String) {
    val lines = vcard.lines()
    fun extract(prefix: String): String =
        lines.firstOrNull { it.uppercase().startsWith(prefix) }?.substringAfter(":")?.trim().orEmpty()

    val fn = extract("FN:")
    val org = extract("ORG:")
    val title = extract("TITLE:")
    val tel = lines.firstOrNull { it.uppercase().startsWith("TEL") }?.substringAfter(":")?.trim().orEmpty()
    val email = lines.firstOrNull { it.uppercase().startsWith("EMAIL") }?.substringAfter(":")?.trim().orEmpty()

    val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
        type = ContactsContract.RawContacts.CONTENT_TYPE
        if (fn.isNotBlank()) putExtra(ContactsContract.Intents.Insert.NAME, fn)
        if (org.isNotBlank()) putExtra(ContactsContract.Intents.Insert.COMPANY, org)
        if (title.isNotBlank()) putExtra(ContactsContract.Intents.Insert.JOB_TITLE, title)
        if (tel.isNotBlank()) putExtra(ContactsContract.Intents.Insert.PHONE, tel)
        if (email.isNotBlank()) putExtra(ContactsContract.Intents.Insert.EMAIL, email)
    }
    runCatching { context.startActivity(intent) }
}
