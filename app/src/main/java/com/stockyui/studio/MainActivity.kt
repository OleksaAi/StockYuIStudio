package com.stockyui.studio

import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.stockyui.studio.engine.StudioState
import com.stockyui.studio.ui.screens.AnalyzeScreen
import com.stockyui.studio.ui.screens.ExportScreen
import com.stockyui.studio.ui.screens.GimpScreen
import com.stockyui.studio.ui.screens.HomeScreen
import com.stockyui.studio.ui.screens.InspireScreen
import com.stockyui.studio.ui.screens.LionChatScreen
import com.stockyui.studio.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StockYuITheme {
                val context = LocalContext.current
                val studioState = remember { StudioState() }
                var currentTab by remember { mutableStateOf("home") }

                val pickPhotoLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri: Uri? ->
                    if (uri != null) {
                        runCatching {
                            val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                val src = ImageDecoder.createSource(context.contentResolver, uri)
                                ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                                    decoder.isMutableRequired = true
                                }
                            } else {
                                @Suppress("DEPRECATION")
                                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                            }
                            val name = uri.lastPathSegment ?: "stock_photo"
                            studioState.setNewPhoto(bmp, name)
                        }.onFailure {
                            studioState.statusMessage = "Не вдалося відкрити фото: ${it.message}"
                        }
                    }
                }

                val metadataPhotoLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri: Uri? ->
                    if (uri != null) {
                        runCatching {
                            val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                val src = ImageDecoder.createSource(context.contentResolver, uri)
                                ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                                    decoder.isMutableRequired = true
                                }
                            } else {
                                @Suppress("DEPRECATION")
                                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                            }
                            val name = uri.lastPathSegment ?: "metadata_photo"
                            studioState.setMetadataPhoto(bmp, name)
                        }.onFailure {
                            studioState.statusMessage = "Не вдалося відкрити фото для метаданих: ${it.message}"
                        }
                    }
                }

                Scaffold(
                    containerColor = ForestBg,
                    bottomBar = {
                        NavigationBar(containerColor = Color(0xFF0F221C)) {
                            val tabs = listOf(
                                Triple("home", "Меню", Icons.Default.GridView),
                                Triple("analyze", "Аналіз", Icons.Default.Visibility),
                                Triple("gimp", "GIMP", Icons.Default.Tune),
                                Triple("inspire", "Ідеї", Icons.Default.AutoAwesome),
                                Triple("export", "Стоки", Icons.Default.CloudUpload),
                            )
                            tabs.forEach { (id, label, icon) ->
                                NavigationBarItem(
                                    selected = currentTab == id,
                                    onClick = { currentTab = id },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        when (currentTab) {
                            "home" -> HomeScreen(onNavigate = { currentTab = it })
                            "analyze" -> AnalyzeScreen(
                                state = studioState,
                                onPickPhoto = { pickPhotoLauncher.launch("image/*") },
                                onGoGimp = { currentTab = "gimp" }
                            )
                            "gimp" -> GimpScreen(
                                state = studioState,
                                onPickPhoto = { pickPhotoLauncher.launch("image/*") }
                            )
                            "inspire" -> InspireScreen()
                            "lion" -> LionChatScreen(state = studioState, onBack = { currentTab = "home" })
                            "export" -> ExportScreen(
                                state = studioState,
                                onPickMetadataPhoto = { metadataPhotoLauncher.launch("image/*") }
                            )
                        }
                    }
                }
            }
        }
    }
}
