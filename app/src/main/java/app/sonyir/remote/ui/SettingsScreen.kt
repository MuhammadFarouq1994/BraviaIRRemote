package app.sonyir.remote.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sonyir.remote.ir.SonyCommand
import app.sonyir.remote.ir.SonyCommandRepository

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: RemoteViewModel, onBack: () -> Unit, onOpenTest: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val log by vm.diagnostics.collectAsStateWithLifecycle()
    val cap = vm.capability

    Scaffold(
        containerColor = RemoteColors.Background,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = RemoteColors.Background),
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { SectionLabel("Sony IR profile") }
            items(SonyCommandRepository.profiles, key = { it.id }) { p ->
                SettingsCard(Modifier.clickable { vm.selectProfile(p.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = settings.profileId == p.id, onClick = { vm.selectProfile(p.id) })
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.SemiBold)
                            Text(p.description, color = RemoteColors.Muted, fontSize = 13.sp)
                        }
                    }
                }
            }
            item {
                TextButton(onClick = onOpenTest) { Text("Not sure which profile? Run the guided IR test") }
            }

            item { SectionLabel("Behaviour") }
            item {
                SettingsCard {
                    SwitchRow("Haptic feedback", "Vibrate on every key press", settings.haptics, vm::setHaptics)
                    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = Color(0x14FFFFFF))
                    SwitchRow(
                        "Long-press repeat", "Hold volume, channel, arrows or rewind/forward to keep sending",
                        settings.longPressRepeat, vm::setLongPressRepeat,
                    )
                }
            }

            item { SectionLabel("Remote layout") }
            item {
                SettingsCard {
                    settings.sectionOrder.forEach { s ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = s !in settings.hiddenSections,
                                onCheckedChange = { vm.setSectionVisible(s, it) },
                            )
                            Text(s.label, Modifier.weight(1f))
                            IconButton(onClick = { vm.moveSection(s, -1) }) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move ${s.label} up")
                            }
                            IconButton(onClick = { vm.moveSection(s, 1) }) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move ${s.label} down")
                            }
                        }
                    }
                }
            }

            item { SectionLabel("Favorites") }
            item {
                SettingsCard {
                    Text("Chosen keys appear in a Favorites row on the remote.", color = RemoteColors.Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SonyCommand.entries.forEach { c ->
                            FilterChip(
                                selected = c in settings.favorites,
                                onClick = { vm.toggleFavorite(c) },
                                label = { Text(c.label) },
                            )
                        }
                    }
                }
            }

            item { SectionLabel("Hardware") }
            item {
                SettingsCard {
                    InfoRow("IR feature declared by phone", yesNo(cap.featureDeclared))
                    InfoRow("ConsumerIrManager available", yesNo(cap.serviceAvailable))
                    InfoRow("IR emitter present", yesNo(cap.hasEmitter))
                    InfoRow("Carrier frequencies", cap.describeRanges())
                    InfoRow("40 kHz (Sony) supported", yesNo(cap.supportsCarrier(40_000)))
                    cap.error?.let { InfoRow("Error", it) }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onOpenTest, modifier = Modifier.fillMaxWidth()) { Text("Open IR test mode") }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Transmission log", Modifier.weight(1f))
                    TextButton(onClick = vm::clearDiagnostics) { Text("Clear") }
                }
            }
            item {
                Text(
                    "“Sent” means Android accepted the burst and fired the IR LED. It cannot tell whether " +
                        "the TV received or understood it — only the TV's reaction confirms that.",
                    color = RemoteColors.Muted, fontSize = 12.sp,
                )
            }
            if (log.isEmpty()) {
                item { Text("No transmissions yet.", color = RemoteColors.Muted, fontSize = 13.sp) }
            }
            items(log) { e ->
                SettingsCard {
                    Text(
                        "${e.time}  ${e.command.label}",
                        fontWeight = FontWeight.SemiBold,
                        color = if (e.ok) Color.White else RemoteColors.Power,
                    )
                    Text(e.outcome, fontSize = 13.sp, color = if (e.ok) RemoteColors.Good else RemoteColors.Power)
                    Text(
                        "${e.code} · ${e.frames} frames · ${e.patternLength} timings · ${e.profileName}",
                        fontSize = 12.sp, color = RemoteColors.Muted, fontFamily = FontFamily.Monospace,
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

private fun yesNo(b: Boolean) = if (b) "Yes" else "No"

@Composable
fun SettingsCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = RemoteColors.Surface),
    ) {
        Column(Modifier.padding(14.dp)) { content() }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = RemoteColors.Muted, fontSize = 13.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, Modifier.weight(1f), color = RemoteColors.Muted, fontSize = 14.sp)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
