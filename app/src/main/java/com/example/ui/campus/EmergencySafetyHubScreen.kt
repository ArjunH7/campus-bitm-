package com.example.ui.campus

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.RunCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.campus.CampusAnnouncementEntity
import com.example.data.campus.CampusBuildingEntity
import com.example.data.campus.CampusSeedData
import com.example.data.campus.EmergencyContactEntity
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PriorityUrgent
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusUnderReview

@Composable
fun EmergencySafetyHubScreen(
    buildings: List<CampusBuildingEntity>,
    contacts: List<EmergencyContactEntity>,
    announcements: List<CampusAnnouncementEntity>,
    onNavigateToNearestEmergency: (findMedical: Boolean) -> Unit,
    onNavigateToBuilding: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val medicalLocations = buildings.filter { it.isMedicalStation }
    val assemblyLocations = buildings.filter { it.isFireAssembly || it.isEmergencyExit }
    val safetyAlerts = announcements.filter { it.severity == "Emergency" || it.severity == "Alert" }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. One-Tap Emergency Navigation Banner
            item(key = "emergency_banner") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = PriorityUrgent.copy(alpha = 0.1f)),
                    border = BorderStroke(1.5.dp, PriorityUrgent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = PriorityUrgent, modifier = Modifier.size(28.dp))
                            Column {
                                Text("Emergency & Safety Hub", style = MaterialTheme.typography.headlineSmall, color = PriorityUrgent)
                                Text(
                                    "One-tap routing to verified campus exits, fire assembly zones, and medical bays.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${CampusSeedData.NATIONAL_SOS_NUMBER}"))
                                context.startActivity(dialIntent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PriorityUrgent, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("safety_national_sos_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("National Emergency SOS Quick-Dial (${CampusSeedData.NATIONAL_SOS_NUMBER})", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = { onNavigateToNearestEmergency(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("safety_navigate_nearest_exit_button")
                        ) {
                            Icon(Icons.Filled.RunCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Navigate to Nearest Emergency Exit", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = { onNavigateToNearestEmergency(true) },
                            border = BorderStroke(1.2.dp, PriorityUrgent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PriorityUrgent),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("safety_navigate_first_aid_button")
                        ) {
                            Icon(Icons.Filled.LocalHospital, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Navigate to Nearest First Aid / Medical Center", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 2. Active Safety Alerts
            item(key = "safety_alerts") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Live Campus Safety Alerts",
                            icon = Icons.Outlined.NotificationsActive
                        )
                        if (safetyAlerts.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusResolved.copy(alpha = 0.1f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "All clear — no active emergency safety advisories at this time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusResolved,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            safetyAlerts.forEach { alert ->
                                val tint = if (alert.severity == "Emergency") PriorityUrgent else StatusUnderReview
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tint.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("${alert.severity.uppercase()}: ${alert.title}", style = MaterialTheme.typography.titleSmall, color = tint)
                                        Text(alert.body, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Verified Campus Emergency Contacts
            item(key = "emergency_contacts") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Verified Emergency Contacts",
                            subtitle = "Official institutional helplines and emergency quick-dial numbers.",
                            icon = Icons.Filled.Call
                        )

                        contacts.forEach { c ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(c.label, style = MaterialTheme.typography.titleSmall)
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (c.isSamplePlaceholder) {
                                                    StatusUnderReview.copy(alpha = 0.16f)
                                                } else {
                                                    StatusResolved.copy(alpha = 0.15f)
                                                }
                                            ) {
                                                Text(
                                                    text = if (c.isSamplePlaceholder) "Sample" else "Verified",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (c.isSamplePlaceholder) StatusUnderReview else StatusResolved,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(c.roleDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${c.phoneNumber} • ${c.locationNote}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.phoneNumber}"))
                                            context.startActivity(dialIntent)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = "Dial ${c.label}", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. First-Aid & Medical Room Locations
            item(key = "medical_rooms") {
                SafetyLocationsCard(
                    title = "First-Aid & Medical Stations",
                    icon = Icons.Filled.LocalHospital,
                    locations = medicalLocations,
                    onNavigate = onNavigateToBuilding
                )
            }

            // 5. Fire Assembly Points & Evacuation Exits
            item(key = "fire_assembly") {
                SafetyLocationsCard(
                    title = "Fire Assembly Points & Emergency Exits",
                    icon = Icons.Filled.LocalFireDepartment,
                    locations = assemblyLocations,
                    onNavigate = onNavigateToBuilding
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Authorized Administrators can update verified emergency numbers and publish live safety advisories from the Admin → Campus Controls tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SafetyLocationsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    locations: List<CampusBuildingEntity>,
    onNavigate: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeader(title = title, icon = icon)
            locations.forEach { loc ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(loc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(loc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onNavigate(loc.id) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Route", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
