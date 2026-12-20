package com.stockyui.studio.lab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.engine.StudioState
import com.stockyui.studio.lab.data.LabRepository
import com.stockyui.studio.lab.domain.LabModule
import com.stockyui.studio.lab.ui.*

@Composable
fun StockCreatorLabScreen(
    studioState: StudioState,
    onPickPhoto: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenExport: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) { LabRepository(context) }
    val labState = remember(repository) { LabState(repository) }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LabColors.Bg)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        labState.toastMessage?.let { msg ->
            LabCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, color = LabColors.Success, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { labState.clearToast() }) {
                        Text("OK", color = LabColors.Cyan, fontSize = 11.sp)
                    }
                }
            }
        }

        when (labState.activeModule) {
            LabModule.HUB -> LabHubScreen(
                labState = labState,
                onOpenModule = { labState.openModule(it) }
            )
            LabModule.GALLERY -> InspirationGalleryScreen(
                labState = labState,
                onBack = { labState.goHome() }
            )
            LabModule.GENERATOR -> IdeaGeneratorScreen(
                labState = labState,
                onBack = { labState.goHome() }
            )
            LabModule.SERIES -> SeriesBuilderScreen(
                labState = labState,
                onOpenInEditor = onOpenEditor,
                onBack = { labState.goHome() }
            )
            LabModule.ACADEMY -> StockAcademyScreen(
                labState = labState,
                onBack = { labState.goHome() }
            )
            LabModule.TOOLS -> CreatorToolsScreen(
                labState = labState,
                studioState = studioState,
                onOpenExport = onOpenExport,
                onBack = { labState.goHome() }
            )
            LabModule.ANALYZER -> QualityAnalyzerScreen(
                studioState = studioState,
                onPickPhoto = onPickPhoto,
                onOpenInEditor = onOpenEditor,
                onBack = { labState.goHome() }
            )
            LabModule.PORTFOLIO -> PortfolioProgressScreen(
                labState = labState,
                onOpenSeries = { projectId -> labState.selectProject(projectId, openSeries = true) },
                onBack = { labState.goHome() }
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}
