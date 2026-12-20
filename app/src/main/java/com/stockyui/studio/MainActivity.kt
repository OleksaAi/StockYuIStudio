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
                        runCatch
