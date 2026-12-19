package com.stockyui.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.stockyui.studio.ui.screens.HomeScreen
import com.stockyui.studio.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StockYuITheme {
                var currentTab by remember { mutableStateOf("home") }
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
                            else -> ModulePlaceholder(currentTab)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModulePlaceholder(tab: String) {
    val label = when (tab) {
        "analyze" -> "Аналіз якості (QualityInspector.kt + автовиправлення)"
        "gimp" -> "GIMP Studio (BackgroundRemover.kt ONNX + ПК Wi-Fi місток)"
        "inspire" -> "Авторське натхнення (шпаргалки + 10 домашніх ніш)"
        "export" -> "Стоки / SFTP (UltraExportEngine.kt + SftpUploader.kt)"
        else -> tab
    }
    Box(
        modifier = Modifier.fillMaxSize().background(ForestBg).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard)) {
            Text(label, modifier = Modifier.padding(20.dp), color = CreamText)
        }
    }
}
