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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FamilyIdentityEntity
import com.example.family.FaceScanOutcome
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCrimsonAlarm
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import java.io.File

@Composable
fun JarvisFamilyGuardScreen(
    alarmGuardArmed: Boolean,
    identities: List<FamilyIdentityEntity>,
    lastOutcome: FaceScanOutcome?,
    onToggleAlarmGuard: (Boolean) -> Unit,
    onEnrollMember: (photo: Bitmap, fullName: String, age: Int, relationship: String, callAs: String) -> Unit,
    onDeleteMember: (String) -> Unit,
    onEvaluateFaceFrame: (Bitmap) -> Unit,
    onSilenceAlarm: () -> Unit,
    onPermissionUpdated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var enrollPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var ageText by rememberSaveable { mutableStateOf("") }
    var relationship by rememberSaveable { mutableStateOf("Mother") }
    var callAs by rememberSaveable { mutableStateOf("") }

    val enrollCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) enrollPhoto = bmp
    }

    val enrollPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let { enrollPhoto = it }
        }
    }

    val verifyPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let(onEvaluateFaceFrame)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (lastOutcome is FaceScanOutcome.UnknownIntruder && lastOutcome.alarmTriggered) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisCrimsonAlarm.copy(alpha = 0.22f)),
                    border = BorderStroke(2.dp, JarvisCrimsonAlarm),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("family_intruder_alarm_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JarvisHologramOrb(size = 64.dp, activeGold = true, alertRed = true)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = "Intruder alert", tint = JarvisCrimsonAlarm)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("UNRECOGNIZED PERSON ALERT", style = MaterialTheme.typography.titleMedium, color = JarvisCrimsonAlarm, fontWeight = FontWeight.Bold)
                        }
                        Text(lastOutcome.reason, style = MaterialTheme.typography.bodySmall, color = JarvisTextPrimary)
                        Button(
                            onClick = onSilenceAlarm,
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisCrimsonAlarm, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("family_silence_alarm_button")
                        ) {
                            Icon(Icons.Filled.NotificationsOff, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Silence Security Alarm", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (lastOutcome is FaceScanOutcome.Matched) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisEmerald.copy(alpha = 0.16f)),
                    border = BorderStroke(1.dp, JarvisEmerald),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("family_matched_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = "Verified family", tint = JarvisEmerald)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Welcome home, ${lastOutcome.identity.callAs}!",
                                style = MaterialTheme.typography.titleMedium,
                                color = JarvisEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${lastOutcome.identity.fullName} (${lastOutcome.identity.relationship}) • ${lastOutcome.confidencePercent}% match • Alarm disarmed",
                                style = MaterialTheme.typography.bodySmall,
                                color = JarvisTextPrimary
                            )
                        }
                    }
                }
            }
        } else if (lastOutcome is FaceScanOutcome.UnknownIntruder) {
            item {
                Surface(
                    color = JarvisSurfaceElevated,
                    border = BorderStroke(1.dp, JarvisGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${lastOutcome.reason} (Standby mode — alarm muted)",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisGold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                border = BorderStroke(1.dp, if (alarmGuardArmed) JarvisGold else JarvisBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = if (alarmGuardArmed) JarvisGold else JarvisCyan)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (alarmGuardArmed) "Alarm Guard Mode: ARMED" else "Alarm Guard Mode: STANDBY",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (alarmGuardArmed) JarvisGold else JarvisTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Greets known family members warmly; triggers siren + log for unrecognized faces.",
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextMuted
                        )
                    }
                    Switch(
                        checked = alarmGuardArmed,
                        onCheckedChange = onToggleAlarmGuard,
                        modifier = Modifier.testTag("family_alarm_guard_toggle")
                    )
                }
            }
        }

        item {
            JarvisCameraCaptureCard(
                onCapturedBitmap = onEvaluateFaceFrame,
                onPermissionUpdated = onPermissionUpdated,
                captureButtonLabel = "Verify Live Identity Frame"
            )
        }

        item {
            OutlinedButton(
                onClick = { verifyPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                border = BorderStroke(1.dp, JarvisCyan),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("family_verify_gallery_button")
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = JarvisCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verify Identity from Photo", color = JarvisCyan)
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                border = BorderStroke(1.dp, JarvisBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = JarvisGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enroll Family / Known Person (5 Fields)", style = MaterialTheme.typography.titleMedium, color = JarvisTextPrimary)
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        enrollPhoto?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Selected enrollment portrait",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(CircleShape)
                            )
                        }
                        OutlinedButton(
                            onClick = { enrollCameraLauncher.launch(null) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("family_enroll_camera_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Camera")
                        }
                        OutlinedButton(
                            onClick = { enrollPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("family_enroll_photo_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Gallery")
                        }
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("family_fullname_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Age") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("family_age_input")
                        )
                        OutlinedTextField(
                            value = callAs,
                            onValueChange = { callAs = it },
                            label = { Text("Call As (e.g. Ammu, Boss)") },
                            singleLine = true,
                            modifier = Modifier.weight(2f).testTag("family_callas_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Mother", "Father", "Sibling", "Spouse").forEach { rel ->
                            FilterChip(
                                selected = relationship.equals(rel, true),
                                onClick = { relationship = rel },
                                label = { Text(rel) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = relationship,
                        onValueChange = { relationship = it },
                        label = { Text("Relationship") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("family_relationship_input")
                    )

                    val canEnroll = enrollPhoto != null && fullName.isNotBlank() &&
                        (ageText.toIntOrNull() ?: 0) > 0 && relationship.isNotBlank() && callAs.isNotBlank()

                    Button(
                        onClick = {
                            val bmp = enrollPhoto ?: return@Button
                            onEnrollMember(bmp, fullName, ageText.toIntOrNull() ?: 25, relationship, callAs)
                            enrollPhoto = null
                            fullName = ""
                            ageText = ""
                            callAs = ""
                        },
                        enabled = canEnroll,
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("family_enroll_button")
                    ) {
                        Text("Enroll Identity Offline + Cloud", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = JarvisCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Enrolled Known Directory (${identities.size})", style = MaterialTheme.typography.titleSmall, color = JarvisCyan)
            }
        }

        if (identities.isEmpty()) {
            item {
                Surface(
                    color = JarvisSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No family members enrolled yet. Add Photo, Full Name, Age, Relationship, and Call As above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextMuted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(identities, key = { it.id }) { member ->
                val thumb = remember(member.photoPath) {
                    runCatching {
                        if (File(member.photoPath).exists()) BitmapFactory.decodeFile(member.photoPath) else null
                    }.getOrNull()
                }
                Surface(
                    color = JarvisSurface,
                    border = BorderStroke(1.dp, JarvisBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = member.callAs,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(48.dp).clip(CircleShape)
                            )
                        } else {
                            JarvisHologramOrb(size = 44.dp, activeGold = true)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${member.callAs} • ${member.fullName}", style = MaterialTheme.typography.titleSmall, color = JarvisTextPrimary)
                            Text("${member.relationship} • Age ${member.age}", style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                        }
                        IconButton(
                            onClick = { onDeleteMember(member.id) },
                            modifier = Modifier.size(48.dp).testTag("family_delete_${member.id}")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove ${member.fullName}", tint = JarvisCrimsonAlarm)
                        }
                    }
                }
            }
        }
    }
}
