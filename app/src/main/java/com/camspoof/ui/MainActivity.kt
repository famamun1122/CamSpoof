package com.camspoof.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.camspoof.camera.VirtualCameraService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CamSpoofApp() }
    }
}

@Composable
fun CamSpoofApp() {
    val context = LocalContext.current
    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var selectedMediaType by remember { mutableStateOf("") }
    var selectedTargetApp by remember { mutableStateOf("") }
    var removeDetection by remember { mutableStateOf(false) }
    var removeBiometric by remember { mutableStateOf(false) }
    var randomDeviceId by remember { mutableStateOf(false) }
    var isInjecting by remember { mutableStateOf(false) }

    val photoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { selectedMediaUri = it; selectedMediaType = "photo" } }

    val videoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { selectedMediaUri = it; selectedMediaType = "video" } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("CamSpoof", color = Color(0xFF00FF88),
                fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(
                if (selectedMediaUri != null) "✓ ${selectedMediaType.uppercase()} selected"
                else "No media selected",
                color = Color.Gray, fontSize = 13.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { photoLauncher.launch("image/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1A2E)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("📷 Add Photo", color = Color.White) }
                Button(
                    onClick = { videoLauncher.launch("video/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1A2E)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("🎥 Add Video", color = Color.White) }
            }
            Divider(color = Color(0xFF222222))
            Text("Target App", color = Color(0xFF00FF88), fontSize = 14.sp)
            val apps = listOf(
                "com.whatsapp" to "WhatsApp",
                "us.zoom.videomeetings" to "Zoom",
                "com.google.android.apps.meetings" to "Google Meet",
                "com.instagram.android" to "Instagram",
                "com.snapchat.android" to "Snapchat"
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                apps.forEach { (pkg, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (selectedTargetApp == pkg) Color(0xFF1A3A2E)
                                else Color(0xFF111111),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedTargetApp == pkg,
                            onClick = { selectedTargetApp = pkg },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = Color(0xFF00FF88))
                        )
                        Text(name, color = Color.White, fontSize = 14.sp)
                    }
                }
            }
            Divider(color = Color(0xFF222222))
            Text("Options", color = Color(0xFF00FF88), fontSize = 14.sp)
            SpoofToggle("🛡 Remove Detection", removeDetection) { removeDetection = it }
            SpoofToggle("👆 Remove Biometric", removeBiometric) { removeBiometric = it }
            SpoofToggle("🔀 Random Device ID", randomDeviceId) { randomDeviceId = it }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (selectedMediaUri != null && selectedTargetApp.isNotEmpty()) {
                        if (!Settings.canDrawOverlays(context)) {
                            context.startActivity(Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            ))
                            return@Button
                        }
                        isInjecting = !isInjecting
                        val serviceIntent = Intent(context, VirtualCameraService::class.java).apply {
                            putExtra("media_uri", selectedMediaUri.toString())
                            putExtra("media_type", selectedMediaType)
                            putExtra("target_app", selectedTargetApp)
                            putExtra("remove_detection", removeDetection)
                            putExtra("remove_biometric", removeBiometric)
                            putExtra("random_device_id", randomDeviceId)
                        }
                        if (isInjecting) {
                            context.startForegroundService(serviceIntent)
                            context.startService(
                                Intent(context, OverlayService::class.java).apply {
                                    putExtra("media_type", selectedMediaType)
                                    putExtra("media_uri", selectedMediaUri.toString())
                                }
                            )
                        } else {
                            context.stopService(serviceIntent)
                            context.stopService(Intent(context, OverlayService::class.java))
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isInjecting) Color(0xFFFF4444) else Color(0xFF00FF88)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(
                    if (isInjecting) "⏹ Stop Inject" else "⚡ Inject",
                    color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SpoofToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF111111), RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 14.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF00FF88),
                checkedTrackColor = Color(0xFF1A3A2E)
            )
        )
    }
}
