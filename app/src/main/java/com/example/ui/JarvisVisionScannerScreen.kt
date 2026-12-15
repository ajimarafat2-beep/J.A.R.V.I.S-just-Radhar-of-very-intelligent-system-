package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.agent.ProductVisionUiState
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisBrightCyan
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary

@Composable
fun JarvisVisionScannerScreen(
    visionState: ProductVisionUiState,
    onScanBitmap: (bitmap: Bitmap, focusPrompt: String) -> Unit,
    onSpeakReport: (String) -> Unit,
    onPermissionUpdated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var focusPrompt by rememberSaveable { mutableStateOf("") }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let { bmp -> onScanBitmap(bmp, focusPrompt) }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                JarvisHologramOrb(size = 34.dp, activeGold = true)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Product, Label & Health Vision",
                        style = MaterialTheme.typography.titleMedium,
                        color = JarvisGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Scan packages, food ingredients, medicines, or objects for instant insights",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextMuted
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Estimate price & store",
                        "Check food allergens",
                        "Inspect medicine label"
                    ).forEach { preset ->
                        FilterChip(
                            selected = focusPrompt == preset,
                            onClick = { focusPrompt = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = focusPrompt,
                    onValueChange = { focusPrompt = it },
                    label = { Text("Optional scan focus (e.g. Safe for kids? / BDT price)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vision_focus_prompt_input")
                )
            }
        }

        item {
            JarvisCameraCaptureCard(
                onCapturedBitmap = { bmp -> onScanBitmap(bmp, focusPrompt) },
                onPermissionUpdated = onPermissionUpdated,
                captureButtonLabel = "Snap & Analyze Product"
            )
        }

        item {
            OutlinedButton(
                onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                border = BorderStroke(1.dp, JarvisBrightCyan),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("vision_pick_photo_button")
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = JarvisBrightCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Upload Product / Label Photo", color = JarvisBrightCyan, fontWeight = FontWeight.SemiBold)
            }
        }

        when (visionState) {
            is ProductVisionUiState.Idle -> {
                item {
                    Surface(
                        color = JarvisSurface,
                        border = BorderStroke(1.dp, JarvisBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Point camera at any grocery package, cosmetic, medicine bottle, or gadget to receive a 4-part structured report: Identity, Price Guidance, Ingredients/Materials, and Health & Safety Assessment.",
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            is ProductVisionUiState.Loading -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                        border = BorderStroke(1.dp, JarvisGold),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = JarvisGold, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Inspecting ingredients, safety, and market price…", color = JarvisGold)
                        }
                    }
                }
            }

            is ProductVisionUiState.Error -> {
                item {
                    Surface(
                        color = JarvisAlertRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, JarvisAlertRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(visionState.message, color = JarvisAlertRed, modifier = Modifier.padding(14.dp))
                    }
                }
            }

            is ProductVisionUiState.Success -> {
                val rep = visionState.report
                item {
                    val previewImg = remember(visionState.bitmap) { visionState.bitmap.asImageBitmap() }
                    Image(
                        bitmap = previewImg,
                        contentDescription = "Scanned product image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                item {
                    Button(
                        onClick = {
                            onSpeakReport("${rep.identityAndPurpose}. ${rep.priceAndStoreGuidance}. ${rep.healthAndSafetyAssessment}")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("vision_read_aloud_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Read Assessment Aloud", fontWeight = FontWeight.Bold)
                    }
                }

                item {
                    VisionSectionCard(Icons.Filled.Info, "1. Identity & Purpose", rep.identityAndPurpose, JarvisBrightCyan)
                }
                item {
                    VisionSectionCard(Icons.Filled.ShoppingBag, "2. Price & Store Guidance", rep.priceAndStoreGuidance, JarvisGold)
                }
                item {
                    VisionSectionCard(Icons.Filled.Science, "3. Ingredients / Materials", rep.ingredientsOrMaterials, JarvisCyan)
                }
                item {
                    VisionSectionCard(Icons.Filled.HealthAndSafety, "4. Health & Safety Assessment", rep.healthAndSafetyAssessment, JarvisEmerald)
                }
                item {
                    Surface(
                        color = JarvisSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = rep.disclaimer,
                            style = MaterialTheme.typography.labelSmall,
                            color = JarvisTextMuted,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisionSectionCard(
    icon: ImageVector,
    title: String,
    body: String,
    accent: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = JarvisSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold)
            }
            Text(body, style = MaterialTheme.typography.bodyMedium, color = JarvisTextPrimary)
        }
    }
}
