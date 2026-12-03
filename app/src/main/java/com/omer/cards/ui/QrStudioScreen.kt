package com.omer.cards.ui

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omer.cards.export.CardRenderer
import com.omer.cards.export.ExportHelper
import com.omer.cards.i18n.LocalAppStrings
import com.omer.cards.model.QrColorPalette
import com.omer.cards.model.QrDotStyle
import com.omer.cards.model.QrKind
import com.omer.cards.model.SavedQrItem
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrStudioScreen(
    history: List<SavedQrItem>,
    onUpdateHistory: (List<SavedQrItem>) -> Unit
) {
    val s = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    var kind by remember { mutableStateOf(QrKind.URL) }
    var dotStyle by remember { mutableStateOf(QrDotStyle.ROUNDED) }
    var palette by remember { mutableStateOf(QrColorPalette.CLASSIC_BLACK) }
    var caption by remember { mutableStateOf("") }

    var urlInput by remember { mutableStateOf("") }
    var waPhone by remember { mutableStateOf("") }
    var waMsg by remember { mutableStateOf("") }
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPass by remember { mutableStateOf("") }
    var wifiOpen by remember { mutableStateOf(false) }
    var wifiHidden by remember { mutableStateOf(false) }
    var vcName by remember { mutableStateOf("") }
    var vcPhone by remember { mutableStateOf("") }
    var vcCompany by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf("") }
    var lng by remember { mutableStateOf("") }
    var emailTo by remember { mutableStateOf("") }
    var emailSub by remember { mutableStateOf("") }
    var freeText by remember { mutableStateOf("") }

    val payload: String = remember(
        kind, urlInput, waPhone, waMsg, wifiSsid, wifiPass, wifiOpen, wifiHidden,
        vcName, vcPhone, vcCompany, lat, lng, emailTo, emailSub, freeText
    ) {
        when (kind) {
            QrKind.URL -> urlInput.trim().let {
                if (it.isBlank() || it == "https://") "" else if (it.startsWith("http")) it else "https://$it"
            }
            QrKind.WHATSAPP -> {
                val digits = waPhone.filter { it.isDigit() }
                if (digits.isEmpty()) "" else {
                    val base = "https://wa.me/$digits"
                    if (waMsg.isBlank()) base else "$base?text=${Uri.encode(waMsg)}"
                }
            }
            QrKind.WIFI -> {
                if (wifiSsid.isBlank()) "" else {
                    val auth = if (wifiOpen || wifiPass.isBlank()) "nopass" else "WPA"
                    val h = if (wifiHidden) "true" else "false"
                    "WIFI:T:$auth;S:${escapeWifi(wifiSsid)};P:${escapeWifi(wifiPass)};H:$h;;"
                }
            }
            QrKind.VCARD_QUICK -> {
                if (vcName.isBlank() && vcPhone.isBlank()) "" else buildString {
                    appendLine("BEGIN:VCARD")
                    appendLine("VERSION:3.0")
                    appendLine("FN:${vcName.ifBlank { vcPhone }}")
                    if (vcCompany.isNotBlank()) appendLine("ORG:$vcCompany")
                    if (vcPhone.isNotBlank()) appendLine("TEL;TYPE=CELL:$vcPhone")
                    append("END:VCARD")
                }
            }
            QrKind.LOCATION -> {
                if (lat.isBlank() || lng.isBlank()) "" else "https://maps.google.com/?q=${lat.trim()},${lng.trim()}"
            }
            QrKind.EMAIL -> {
                if (emailTo.isBlank()) "" else "mailto:${emailTo.trim()}?subject=${Uri.encode(emailSub)}"
            }
            QrKind.TEXT -> freeText.trim()
        }
    }

    val posterBitmap = remember(payload, caption, dotStyle, palette) {
        if (payload.isBlank()) null
        else CardRenderer.renderCustomQrPoster(payload, caption, dotStyle, palette)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(s.studioTitle, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
            Text(s.studioSub, fontSize = 13.sp, color = cs.onSurfaceVariant)
        }

        // QR Kind Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QrKind.entries.forEach { item ->
                FilterChip(
                    selected = kind == item,
                    onClick = { kind = item },
                    label = { Text(s.qrKindName(item), fontSize = 13.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cs.primary,
                        selectedLabelColor = cs.onPrimary
                    )
                )
            }
        }

        // Dynamic Inputs Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surface),
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (kind) {
                    QrKind.URL -> EditorField(s.fldUrl, urlInput) { urlInput = it }
                    QrKind.WHATSAPP -> {
                        EditorField(s.fldWaPhone, waPhone) { waPhone = it }
                        EditorField(s.fldWaMessage, waMsg) { waMsg = it }
                    }
                    QrKind.WIFI -> {
                        EditorField(s.fldWifiSsid, wifiSsid) { wifiSsid = it }
                        if (!wifiOpen) {
                            EditorField(s.fldWifiPassword, wifiPass) { wifiPass = it }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.fldWifiOpen, fontSize = 13.sp)
                            Switch(checked = wifiOpen, onCheckedChange = { wifiOpen = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.fldWifiHidden, fontSize = 13.sp)
                            Switch(checked = wifiHidden, onCheckedChange = { wifiHidden = it })
                        }
                    }
                    QrKind.VCARD_QUICK -> {
                        EditorField(s.lblFullName, vcName) { vcName = it }
                        EditorField(s.lblPhone, vcPhone) { vcPhone = it }
                        EditorField(s.lblCompany, vcCompany) { vcCompany = it }
                    }
                    QrKind.LOCATION -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) { EditorField(s.fldLat, lat) { lat = it } }
                            Box(Modifier.weight(1f)) { EditorField(s.fldLng, lng) { lng = it } }
                        }
                    }
                    QrKind.EMAIL -> {
                        EditorField(s.fldEmailTo, emailTo) { emailTo = it }
                        EditorField(s.fldEmailSubject, emailSub) { emailSub = it }
                    }
                    QrKind.TEXT -> EditorField(s.fldFreeText, freeText, singleLine = false) { freeText = it }
                }

                EditorField(s.lblQrCaption, caption) { caption = it }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QrDotStyle.entries.forEach { st ->
                            FilterChip(
                                selected = dotStyle == st,
                                onClick = { dotStyle = st },
                                label = { Text(s.dotStyleName(st), fontSize = 12.sp) }
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    QrColorPalette.entries.forEach { pal ->
                        val active = palette == pal
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(pal.bg))
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) cs.primary else cs.outline,
                                    shape = CircleShape
                                )
                                .clickable { palette = pal },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(pal.fg))
                            )
                        }
                    }
                }
            }
        }

        // Live QR Preview & Actions
        if (posterBitmap != null) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, cs.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Image(
                        bitmap = posterBitmap.asImageBitmap(),
                        contentDescription = caption.ifBlank { s.studioTitle },
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, cs.outline, RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { ExportHelper.shareBitmap(context, posterBitmap, s.shareShort) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.shareShort, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                if (ExportHelper.saveBitmapToGallery(context, posterBitmap, "CustomQR")) {
                                    Toast.makeText(context, s.savedToGalleryMsg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.saveShort, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val item = SavedQrItem(
                                    id = UUID.randomUUID().toString(),
                                    kind = kind,
                                    label = caption.ifBlank { s.qrKindName(kind) },
                                    payload = payload,
                                    dotStyle = dotStyle,
                                    palette = palette,
                                    createdAt = System.currentTimeMillis()
                                )
                                onUpdateHistory(listOf(item) + history)
                                Toast.makeText(context, s.savedHistoryMsg, Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.saveToHistoryBtn, fontSize = 13.sp)
                        }
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, cs.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.emptyQrPrompt,
                    color = cs.onSurfaceVariant,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }

        if (history.isNotEmpty()) {
            Text(s.savedHistoryTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
            history.forEach { saved ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.surface),
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(saved.label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = cs.onSurface)
                            Text(
                                saved.payload.replace("\n", " ").take(55),
                                color = cs.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                val bmp = CardRenderer.renderCustomQrPoster(
                                    saved.payload,
                                    saved.label,
                                    saved.dotStyle,
                                    saved.palette
                                )
                                ExportHelper.shareBitmap(context, bmp, saved.label)
                            }) {
                                Icon(Icons.Default.Share, contentDescription = s.shareShort, tint = cs.primary)
                            }
                            IconButton(onClick = {
                                onUpdateHistory(history.filterNot { it.id == saved.id })
                            }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = s.deleteCardBtn, tint = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

private fun escapeWifi(raw: String): String =
    raw.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(":", "\\:")
