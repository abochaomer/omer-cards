package com.omer.cards

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.omer.cards.data.CardRepository
import com.omer.cards.i18n.ArabicStrings
import com.omer.cards.i18n.EnglishStrings
import com.omer.cards.i18n.LocalAppStrings
import com.omer.cards.model.AppUiTheme
import com.omer.cards.ui.BusinessCardMakerTheme
import com.omer.cards.ui.CardsScreen
import com.omer.cards.ui.QrStudioScreen
import com.omer.cards.ui.ScannerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(0, 0),
            navigationBarStyle = SystemBarStyle.auto(0, 0)
        )
        super.onCreate(savedInstanceState)

        val repo = CardRepository(applicationContext)

        setContent {
            BusinessCardMakerRoot(repo = repo)
        }
    }
}

@Composable
private fun BusinessCardMakerRoot(repo: CardRepository) {
    var lang by remember { mutableStateOf(repo.getLanguage()) }
    var uiTheme by remember { mutableStateOf(repo.getAppTheme()) }
    var cards by remember { mutableStateOf(repo.loadCards()) }
    var qrHistory by remember { mutableStateOf(repo.loadQrHistory()) }
    var currentTab by remember { mutableIntStateOf(0) }

    val strings = if (lang == "en") EnglishStrings else ArabicStrings
    val layoutDir = if (lang == "en") LayoutDirection.Ltr else LayoutDirection.Rtl

    val view = LocalView.current
    val context = LocalContext.current
    SideEffect {
        val window = (context as? Activity)?.window ?: return@SideEffect
        val lightIcons = uiTheme != AppUiTheme.NIGHT
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = lightIcons
            isAppearanceLightNavigationBars = lightIcons
        }
    }

    BusinessCardMakerTheme(uiTheme = uiTheme) {
        val cs = MaterialTheme.colorScheme

        CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalLayoutDirection provides layoutDir
        ) {
            Scaffold(
                containerColor = cs.background,
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cs.surface)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = cs.primaryContainer,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Badge,
                                            contentDescription = null,
                                            tint = cs.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = strings.appTitle,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 3-Theme Switcher Pill (Light -> Gray -> Night)
                                OutlinedButton(
                                    onClick = {
                                        val nextTheme = when (uiTheme) {
                                            AppUiTheme.LIGHT -> AppUiTheme.GRAY
                                            AppUiTheme.GRAY -> AppUiTheme.NIGHT
                                            AppUiTheme.NIGHT -> AppUiTheme.LIGHT
                                        }
                                        uiTheme = nextTheme
                                        repo.setAppTheme(nextTheme)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, cs.outline),
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    val themeIcon = when (uiTheme) {
                                        AppUiTheme.LIGHT -> Icons.Default.LightMode
                                        AppUiTheme.GRAY -> Icons.Default.Contrast
                                        AppUiTheme.NIGHT -> Icons.Default.DarkMode
                                    }
                                    Icon(
                                        themeIcon,
                                        contentDescription = strings.uiThemeName(uiTheme),
                                        tint = cs.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = strings.uiThemeName(uiTheme),
                                        color = cs.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                // Language Switcher Pill
                                OutlinedButton(
                                    onClick = {
                                        val next = if (lang == "ar") "en" else "ar"
                                        lang = next
                                        repo.setLanguage(next)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, cs.outline),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = strings.langToggleLabel,
                                        color = cs.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = cs.outline, thickness = 1.dp)
                    }
                },
                bottomBar = {
                    Column {
                        HorizontalDivider(color = cs.outline, thickness = 1.dp)
                        NavigationBar(
                            containerColor = cs.surface,
                            tonalElevation = 0.dp
                        ) {
                            NavigationBarItem(
                                selected = currentTab == 0,
                                onClick = { currentTab = 0 },
                                icon = { Icon(Icons.Default.Badge, contentDescription = strings.navCards) },
                                label = { Text(strings.navCards, fontWeight = FontWeight.Medium, fontSize = 12.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = cs.onPrimaryContainer,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer,
                                    unselectedIconColor = cs.onSurfaceVariant,
                                    unselectedTextColor = cs.onSurfaceVariant
                                )
                            )
                            NavigationBarItem(
                                selected = currentTab == 1,
                                onClick = { currentTab = 1 },
                                icon = { Icon(Icons.Default.QrCode2, contentDescription = strings.navQrStudio) },
                                label = { Text(strings.navQrStudio, fontWeight = FontWeight.Medium, fontSize = 12.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = cs.onPrimaryContainer,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer,
                                    unselectedIconColor = cs.onSurfaceVariant,
                                    unselectedTextColor = cs.onSurfaceVariant
                                )
                            )
                            NavigationBarItem(
                                selected = currentTab == 2,
                                onClick = { currentTab = 2 },
                                icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = strings.navScanner) },
                                label = { Text(strings.navScanner, fontSize = 12.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = cs.onPrimaryContainer,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer,
                                    unselectedIconColor = cs.onSurfaceVariant,
                                    unselectedTextColor = cs.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        0 -> CardsScreen(
                            cards = cards,
                            onUpdateCards = { updated ->
                                cards = updated
                                repo.saveCards(updated)
                            },
                            onCopyAvatar = { uri, cardId ->
                                repo.copyPickedAvatar(uri, cardId)
                            },
                            onRotateAvatar = { currentPath, cardId ->
                                repo.rotateAvatar90(currentPath, cardId)
                            }
                        )
                        1 -> QrStudioScreen(
                            history = qrHistory,
                            onUpdateHistory = { updated ->
                                qrHistory = updated
                                repo.saveQrHistory(updated)
                            }
                        )
                        else -> ScannerScreen()
                    }
                }
            }
        }
    }
}
