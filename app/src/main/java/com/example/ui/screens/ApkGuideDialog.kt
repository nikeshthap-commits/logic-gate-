package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLogicColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun ApkExportGuideDialog(
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val logicColors = LocalLogicColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = logicColors.signalHigh.copy(alpha = 0.16f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Android,
                            contentDescription = null,
                            tint = logicColors.signalHigh,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Download APK Guide",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Build & Install on Android Devices",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Info banner explaining why it's not in the Code tree
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Note: In AI Studio, compiled output directories (build/) are hidden from the Code section tree to prevent source clutter. Use the methods below to export the APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Tabs for Methods
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("AI Studio Export", style = MaterialTheme.typography.labelMedium) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("GitHub CI", style = MaterialTheme.typography.labelMedium) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Local Build", style = MaterialTheme.typography.labelMedium) }
                    )
                }

                when (selectedTab) {
                    0 -> AiStudioMethodContent()
                    1 -> GitHubCiMethodContent()
                    2 -> LocalBuildMethodContent()
                }

                HorizontalDivider()

                // Phone Installation Steps
                Text(
                    text = "Installing APK on Your Phone",
                    style = MaterialTheme.typography.titleSmall
                )
                InstallationStepsList()
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("apk_guide_close_button")
            ) {
                Text("Got It")
            }
        }
    )
}

@Composable
private fun AiStudioMethodContent() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Method 1: Direct AI Studio Export (Recommended)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        StepItem(
            stepNumber = "1",
            title = "Open Project Settings Menu",
            description = "In the top AI Studio navigation bar or header toolbar, click the Settings (gear icon) menu."
        )

        StepItem(
            stepNumber = "2",
            title = "Select 'Export APK / AAB'",
            description = "Under the export/build options, click on 'Export APK' or 'Generate APK'. AI Studio compiles and packages the current application code."
        )

        StepItem(
            stepNumber = "3",
            title = "Save 'app-debug.apk'",
            description = "Your browser will download the compiled APK file (or a ZIP containing the APK) directly to your downloads folder."
        )

        StepItem(
            stepNumber = "4",
            title = "Transfer to Android Phone",
            description = "Send the downloaded .apk to your phone via USB cable, Google Drive, Bluetooth, or messaging app."
        )
    }
}

@Composable
private fun GitHubCiMethodContent() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Method 2: Automated GitHub Actions CI",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "This repository includes a pre-configured GitHub Actions workflow (.github/workflows/build-debug-apk.yml) that builds and tests the APK on every push.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        StepItem(
            stepNumber = "1",
            title = "Push to GitHub",
            description = "Use the GitHub button in AI Studio or git push to sync the code to your GitHub repository."
        )

        StepItem(
            stepNumber = "2",
            title = "Open GitHub 'Actions' Tab",
            description = "In your repository on GitHub.com, click the 'Actions' tab at the top. The 'Build Debug APK' workflow runs automatically."
        )

        StepItem(
            stepNumber = "3",
            title = "Download Artifact",
            description = "Click on the latest completed workflow run. At the bottom under 'Artifacts', click 'GateLab-debug-apk' to download the ready-to-install APK."
        )
    }
}

@Composable
private fun LocalBuildMethodContent() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Method 3: Build in Android Studio / Terminal",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        StepItem(
            stepNumber = "1",
            title = "Export Project as ZIP",
            description = "From AI Studio Settings, choose 'Export as ZIP' and extract it on your computer."
        )

        StepItem(
            stepNumber = "2",
            title = "Restore Keystore & Build",
            description = "Open the project folder in terminal or Android Studio and run:"
        )

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = "# Terminal (macOS/Linux):\nbase64 -d debug.keystore.base64 > debug.keystore\n./gradlew :app:assembleDebug\n\n# Android Studio:\nBuild -> Build Bundle(s) / APK(s) -> Build APK(s)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        StepItem(
            stepNumber = "3",
            title = "Locate APK Output",
            description = "Your fresh APK will be placed at:\napp/build/outputs/apk/debug/app-debug.apk"
        )
    }
}

@Composable
private fun InstallationStepsList() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        InstallationStepItem(
            icon = Icons.Filled.InstallMobile,
            text = "1. Open the .apk file on your Android device (from Downloads or File Manager)."
        )
        InstallationStepItem(
            icon = Icons.Filled.Warning,
            text = "2. If prompted 'Blocked by Play Protect' or 'Install unknown apps', tap 'Settings' and toggle 'Allow from this source', or tap 'Install anyway'."
        )
        InstallationStepItem(
            icon = Icons.Filled.Android,
            text = "3. Tap 'Install'. GateLab will install and appear on your home screen with its custom icon."
        )
    }
}

@Composable
private fun StepItem(
    stepNumber: String,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InstallationStepItem(
    icon: ImageVector,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(16.dp)
                .padding(top = 2.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
