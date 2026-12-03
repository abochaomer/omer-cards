package com.omer.cards.ui

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omer.cards.export.CardRenderer
import com.omer.cards.export.ExportHelper
import com.omer.cards.i18n.LocalAppStrings
import com.omer.cards.model.BusinessCard
import com.omer.cards.model.CardQrTarget
import com.omer.cards.model.CardTemplate
import com.omer.cards.model.CardThemePreset
import com.omer.cards.model.QrDotStyle
import com.omer.cards.qr.QrEngine
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsScreen(
    cards: List<BusinessCard>,
    onUpdateCards: (List<BusinessCard>) -> Unit,
    onCopyAvatar: (Uri, String) -> String?,
    onRotateAvatar: (String?, String) -> String?
) {
    val s = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    var selectedIndex by remember(cards.size) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, (cards.size - 1).coerceAtLeast(0))
    val activeCard = cards.getOrNull(safeIndex) ?: return

    var showEditor by remember { mutableStateOf(false) }
    var showPresentDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val renderedBitmap = remember(activeCard, s.isArabic) {
        CardRenderer.renderBusinessCardBitmap(activeCard, s)
    }

    fun updateActive(transform: (BusinessCard) -> BusinessCard) {
        val updated = cards.toMutableList()
        updated[safeIndex] = transform(activeCard)
        onUpdateCards(updated)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Minimal Card Tabs Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            cards.forEachIndexed { idx, item ->
                val title = item.cardTitle.ifBlank {
                    item.fullName.ifBlank { "${s.cardDefaultTitle} ${idx + 1}" }
                }
                val isSelected = idx == safeIndex
                Surface(
                    onClick = { selectedIndex = idx },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) cs.primary else cs.surface,
                    border = if (isSelected) null else BorderStroke(1.dp, cs.outline)
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }

            Surface(
                onClick = {
                    val fresh = BusinessCard(
                        id = UUID.randomUUID().toString(),
                        theme = CardThemePreset.LINKEDIN_LIGHT
                    )
                    val next = cards + fresh
                    onUpdateCards(next)
                    selectedIndex = next.lastIndex
                    showEditor = true
                },
                shape = RoundedCornerShape(999.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outline)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = s.newCardBtn, tint = cs.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.newCardBtn, fontSize = 13.sp, color = cs.primary, fontWeight = FontWeight.Medium)
                }
            }
        }

        // 2. Hero Card Showcase
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showPresentDialog = true },
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f))
        ) {
            Image(
                bitmap = renderedBitmap.asImageBitmap(),
                contentDescription = activeCard.fullName.ifBlank { s.appTitle },
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (activeCard.isEmptyCard()) {
            Text(
                text = s.emptyCardBannerHint,
                fontSize = 13.sp,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 3. Clean Unified Style Strip (Color Dots + Single-Line Layout Selector)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surface),
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Color circles row (clean, zero text clutter)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CardThemePreset.entries.forEach { preset ->
                        val active = activeCard.theme == preset
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(preset.bannerStart), Color(preset.accent))
                                    )
                                )
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) cs.onSurface else cs.outline,
                                    shape = CircleShape
                                )
                                .clickable { updateActive { it.copy(theme = preset) } },
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = s.themeName(preset),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Clean 3-segment layout selector (never wraps onto two lines)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CardTemplate.entries.forEach { tpl ->
                        val selected = activeCard.template == tpl
                        Surface(
                            onClick = { updateActive { it.copy(template = tpl) } },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) cs.surface else Color.Transparent,
                            shadowElevation = if (selected) 1.dp else 0.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = s.templateName(tpl),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) cs.primary else cs.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Single Clear Primary CTA Button
        Button(
            onClick = { showEditor = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.editCardBtn, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        // 5. Compact 4-Icon Action Dock (Present · Share · Save · More)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surface),
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionDockButton(
                    icon = Icons.Default.QrCode2,
                    label = s.presentShort,
                    onClick = { showPresentDialog = true },
                    modifier = Modifier.weight(1f)
                )
                ActionDockButton(
                    icon = Icons.Default.Share,
                    label = s.shareShort,
                    onClick = { ExportHelper.shareBitmap(context, renderedBitmap, s.shareShort) },
                    modifier = Modifier.weight(1f)
                )
                ActionDockButton(
                    icon = Icons.Default.Download,
                    label = s.saveShort,
                    onClick = {
                        if (ExportHelper.saveBitmapToGallery(context, renderedBitmap, "BusinessCard")) {
                            Toast.makeText(context, s.savedToGalleryMsg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    ActionDockButton(
                        icon = Icons.Default.MoreHoriz,
                        label = s.moreShort,
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(s.shareVcfBtn) },
                            leadingIcon = { Icon(Icons.Default.ContactPage, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                ExportHelper.shareVcf(context, activeCard, s.shareVcfBtn)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(s.duplicateCardBtn) },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                val copy = activeCard.copy(
                                    id = UUID.randomUUID().toString(),
                                    cardTitle = if (activeCard.cardTitle.isNotBlank()) "${activeCard.cardTitle} (2)" else ""
                                )
                                val next = cards + copy
                                onUpdateCards(next)
                                selectedIndex = next.lastIndex
                            }
                        )
                        if (cards.size > 1) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(s.deleteCardBtn, color = Color(0xFFDC2626)) },
                                leadingIcon = {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = Color(0xFFDC2626))
                                },
                                onClick = {
                                    showMoreMenu = false
                                    val next = cards.filterIndexed { i, _ -> i != safeIndex }
                                    selectedIndex = (safeIndex - 1).coerceAtLeast(0)
                                    onUpdateCards(next)
                                    Toast.makeText(context, s.deleteConfirmMsg, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    if (showEditor) {
        CardEditorBottomSheet(
            card = activeCard,
            onCardChange = { changed -> updateActive { changed } },
            onPickAvatar = { uri ->
                val savedPath = onCopyAvatar(uri, activeCard.id)
                if (savedPath != null) {
                    updateActive { it.copy(avatarPath = savedPath) }
                }
            },
            onRotateAvatar = {
                val rotatedPath = onRotateAvatar(activeCard.avatarPath, activeCard.id)
                if (rotatedPath != null) {
                    updateActive { it.copy(avatarPath = rotatedPath) }
                }
            },
            onDismiss = { showEditor = false }
        )
    }

    if (showPresentDialog) {
        PresentCardDialog(
            card = activeCard,
            onDismiss = { showPresentDialog = false }
        )
    }
}

@Composable
private fun ActionDockButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = cs.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, color = cs.onSurface, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CardEditorBottomSheet(
    card: BusinessCard,
    onCardChange: (BusinessCard) -> Unit,
    onPickAvatar: (Uri) -> Unit,
    onRotateAvatar: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editorTab by remember { mutableIntStateOf(0) }

    val avatarBmp = remember(card.avatarPath) { CardRenderer.loadAvatarBitmap(card.avatarPath) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onPickAvatar(uri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.editCardBtn, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(s.saveChanges, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Clean 3-tab organization inside editor
            TabRow(
                selectedTabIndex = editorTab,
                containerColor = cs.surfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)),
                divider = {}
            ) {
                listOf(s.tabProfile, s.tabContacts, s.tabDesignQr).forEachIndexed { index, title ->
                    Tab(
                        selected = editorTab == index,
                        onClick = { editorTab = index },
                        text = {
                            Text(
                                title,
                                fontWeight = if (editorTab == index) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (editorTab) {
                    0 -> {
                        // Photo preview + Choose + Rotate 90° + Remove
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(cs.primaryContainer)
                                        .border(2.dp, cs.primary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (avatarBmp != null) {
                                        Image(
                                            bitmap = avatarBmp.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = card.initials(s.isArabic),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
                                            color = cs.onPrimaryContainer
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(s.pickPhotoBtn, fontSize = 13.sp)
                                    }

                                    if (!card.avatarPath.isNullOrBlank()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = onRotateAvatar,
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(s.rotatePhotoBtn, fontSize = 12.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { onCardChange(card.copy(avatarPath = null)) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(s.removePhotoBtn, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        EditorField(s.lblFullName, card.fullName) { onCardChange(card.copy(fullName = it)) }
                        EditorField(s.lblJobTitle, card.jobTitle) { onCardChange(card.copy(jobTitle = it)) }
                        EditorField(s.lblCompany, card.company) { onCardChange(card.copy(company = it)) }
                        EditorField(s.lblLocation, card.location) { onCardChange(card.copy(location = it)) }
                        EditorField(s.lblBio, card.headlineBio, singleLine = false) { onCardChange(card.copy(headlineBio = it)) }
                        EditorField(s.lblCardName, card.cardTitle) { onCardChange(card.copy(cardTitle = it)) }
                    }

                    1 -> {
                        EditorField(s.lblPhone, card.phone) { onCardChange(card.copy(phone = it)) }
                        EditorField(s.lblWhatsapp, card.whatsapp) { onCardChange(card.copy(whatsapp = it)) }
                        EditorField(s.lblEmail, card.email) { onCardChange(card.copy(email = it)) }
                        EditorField(s.lblLinkedin, card.linkedin) { onCardChange(card.copy(linkedin = it)) }
                        EditorField(s.lblWebsite, card.website) { onCardChange(card.copy(website = it)) }
                    }

                    else -> {
                        SectionHeader(s.lblTemplate)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CardTemplate.entries.forEach { tpl ->
                                FilterChip(
                                    selected = card.template == tpl,
                                    onClick = { onCardChange(card.copy(template = tpl)) },
                                    label = { Text(s.templateName(tpl), fontSize = 13.sp) }
                                )
                            }
                        }

                        SectionHeader(s.lblTheme)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CardThemePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = card.theme == preset,
                                    onClick = { onCardChange(card.copy(theme = preset)) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(Color(preset.bannerStart))
                                        )
                                    },
                                    label = { Text(s.themeName(preset), fontSize = 12.sp) }
                                )
                            }
                        }

                        SectionHeader(s.lblQrTarget)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CardQrTarget.entries.forEach { target ->
                                FilterChip(
                                    selected = card.qrTarget == target,
                                    onClick = { onCardChange(card.copy(qrTarget = target)) },
                                    label = { Text(s.qrTargetName(target), fontSize = 12.sp) }
                                )
                            }
                        }

                        SectionHeader(s.lblQrStyle)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QrDotStyle.entries.forEach { ds ->
                                FilterChip(
                                    selected = card.qrDotStyle == ds,
                                    onClick = { onCardChange(card.copy(qrDotStyle = ds)) },
                                    label = { Text(s.dotStyleName(ds), fontSize = 12.sp) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.lblCenterBadge, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Switch(
                                checked = card.centerBadgeInQr,
                                onCheckedChange = { onCardChange(card.copy(centerBadgeInQr = it)) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun PresentCardDialog(
    card: BusinessCard,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val prevBrightness = window?.attributes?.screenBrightness ?: -1f
        window?.attributes = window?.attributes?.apply { screenBrightness = 1.0f }
        onDispose {
            window?.attributes = window?.attributes?.apply { screenBrightness = prevBrightness }
        }
    }

    val avatarBmp = remember(card.avatarPath) { CardRenderer.loadAvatarBitmap(card.avatarPath) }
    val initials = card.initials(s.isArabic)
    val largeQr = remember(card, avatarBmp, s.isArabic) {
        QrEngine.renderQrBitmap(
            content = card.buildQrPayload(),
            sizePx = 860,
            fgColor = card.theme.qrFg.toInt(),
            bgColor = 0xFFFFFFFF.toInt(),
            dotStyle = card.qrDotStyle,
            centerAvatar = if (card.centerBadgeInQr) avatarBmp else null,
            centerInitials = if (card.centerBadgeInQr && avatarBmp == null) initials else null,
            accentColor = card.theme.accent.toInt()
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = s.closeBtn, tint = cs.onBackground)
                    }
                }

                Text(
                    text = card.fullName.ifBlank { s.sampleName },
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                val subtitle = listOf(card.jobTitle, card.company).filter { it.isNotBlank() }.joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 15.sp,
                        color = cs.primary
                    )
                }

                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier.size(300.dp)
                ) {
                    Image(
                        bitmap = largeQr.asImageBitmap(),
                        contentDescription = s.scanToConnect,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    )
                }

                Text(
                    text = s.qrCaptionForTarget(card.qrTarget),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary
                )
                Text(
                    text = s.presentModeHint,
                    fontSize = 13.sp,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cs.outline)
                ) {
                    Text(s.closeBtn)
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
fun EditorField(
    label: String,
    value: String,
    singleLine: Boolean = true,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 13.sp) },
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 3,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
