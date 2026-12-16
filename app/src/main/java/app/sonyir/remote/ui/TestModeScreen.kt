package app.sonyir.remote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import app.sonyir.remote.ir.SonyIRProtocol

private data class CheckItem(val command: SonyCommand, val instruction: String, val hold: Boolean = false)

private val CHECKLIST = listOf(
    CheckItem(SonyCommand.VOLUME_UP, "Tap once. The TV's volume should go up by one step."),
    CheckItem(SonyCommand.VOLUME_DOWN, "Tap once. The volume should go down by one step."),
    CheckItem(SonyCommand.MUTE, "Tap to mute, tap again to unmute."),
    CheckItem(SonyCommand.HOME, "The home screen should open."),
    CheckItem(SonyCommand.DOWN, "The highlight should move down."),
    CheckItem(SonyCommand.UP, "The highlight should move up."),
    CheckItem(SonyCommand.RIGHT, "The highlight should move right."),
    CheckItem(SonyCommand.LEFT, "The highlight should move left."),
    CheckItem(SonyCommand.OK, "The highlighted item should open."),
    CheckItem(SonyCommand.BACK, "The TV should go back one screen."),
    CheckItem(SonyCommand.INPUT, "The input/source list should appear."),
    CheckItem(SonyCommand.VOLUME_UP, "HOLD this key for 2 seconds. The volume should keep rising while held, then stop when you let go.", hold = true),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestModeScreen(vm: RemoteViewModel, onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(
        containerColor = RemoteColors.Background,
        topBar = {
            TopAppBar(
                title = { Text("IR test mode") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = RemoteColors.Background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TabButton("Guided test", tab == 0) { tab = 0 }
                TabButton("Every button", tab == 1) { tab = 1 }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "A successful send only means the phone emitted the signal. Watch the TV to confirm it reacted.",
                color = RemoteColors.Warn, fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            if (tab == 0) GuidedTest(vm) else ButtonList(vm)
        }
    }
}

@Composable
private fun TabButton(text: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) Button(onClick = onClick) { Text(text) } else OutlinedButton(onClick = onClick) { Text(text) }
}

@Composable
private fun GuidedTest(vm: RemoteViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val cap = vm.capability
    val profiles = SonyCommandRepository.profiles
    var step by remember { mutableIntStateOf(0) }
    var profileIndex by remember { mutableIntStateOf(0) }
    val results = remember { mutableStateMapOf<Int, Boolean>() }
    val handler = KeyHandler(vm::keyDown, vm::keyUp, settings.haptics)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (step) {
            0 -> item {
                SettingsCard {
                    Text("Step 1 · Hardware check", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    InfoRow("IR emitter", if (cap.hasEmitter) "Found" else "Not found")
                    InfoRow("Carrier ranges", cap.describeRanges())
                    InfoRow("40 kHz supported", if (cap.supportsCarrier(40_000)) "Yes" else "No")
                    Spacer(Modifier.height(10.dp))
                    if (cap.canTransmit) {
                        Button(onClick = { step = 1 }, Modifier.fillMaxWidth()) { Text("Next: find the right profile") }
                    } else {
                        Text("This phone has no usable IR emitter, so it cannot control the TV.", color = RemoteColors.Power)
                    }
                }
            }

            1 -> item {
                val p = profiles[profileIndex]
                SettingsCard {
                    Text("Step 2 · Find the profile (${profileIndex + 1} of ${profiles.size})", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Stand 1–3 m from the TV and point the TOP EDGE of the phone (where the IR LED is) at the TV. " +
                            "Tap the button and watch the TV.",
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(p.name, fontWeight = FontWeight.SemiBold)
                    Text(p.description, color = RemoteColors.Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { vm.sendOnce(SonyCommand.POWER, p) },
                        Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = RemoteColors.Power),
                    ) { Text("Send POWER with this profile") }
                    status?.let { Text(it, color = RemoteColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
                    Spacer(Modifier.height(10.dp))
                    Text("Did the TV turn on or off?", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                        Button(onClick = { vm.selectProfile(p.id); step = 2 }, Modifier.weight(1f)) { Text("Yes") }
                        OutlinedButton(
                            onClick = { if (profileIndex < profiles.lastIndex) profileIndex++ else step = 99 },
                            Modifier.weight(1f),
                        ) { Text("No") }
                    }
                }
            }

            2 -> {
                item {
                    SettingsCard {
                        Text("Step 3 · Button checklist", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            "Profile saved: ${SonyCommandRepository.profile(settings.profileId).name}. " +
                                "Press each key, then mark whether the TV did the right thing.",
                            color = RemoteColors.Muted, fontSize = 13.sp,
                        )
                        val passed = results.values.count { it }
                        val failed = results.values.count { !it }
                        Text("Passed $passed · Failed $failed · Left ${CHECKLIST.size - results.size}", fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                items(CHECKLIST.size) { i ->
                    val item = CHECKLIST[i]
                    SettingsCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.command.label + if (item.hold) " (long-press)" else "", fontWeight = FontWeight.SemiBold)
                                Text(item.instruction, color = RemoteColors.Muted, fontSize = 13.sp)
                            }
                            Spacer(Modifier.size(10.dp))
                            CommandKey(item.command, handler, Modifier.size(64.dp, 52.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                            ResultButton("✓ Worked", results[i] == true, RemoteColors.Good, Modifier.weight(1f)) { results[i] = true }
                            ResultButton("✗ No reaction", results[i] == false, RemoteColors.Power, Modifier.weight(1f)) { results[i] = false }
                        }
                    }
                }
                item {
                    OutlinedButton(onClick = { results.clear(); profileIndex = 0; step = 0 }, Modifier.fillMaxWidth()) { Text("Start over") }
                }
            }

            else -> item {
                SettingsCard {
                    Text("No profile made the TV react", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = RemoteColors.Power)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "1. Camera check: open another phone's camera (the front camera often works best), point this phone's top edge at it " +
                            "and send POWER. A faint purple flash means the blaster fires; no flash means it does not.\n" +
                            "2. Aim the top edge straight at the TV's lower-front sensor from 1–2 m, with nothing in between.\n" +
                            "3. Make sure the TV is plugged in (standby light on).\n" +
                            "4. Some phones need a firmware update before third-party IR apps work; compare with the phone maker's own remote app.",
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { profileIndex = 0; step = 1 }, Modifier.fillMaxWidth()) { Text("Try the profiles again") }
                }
            }
        }
    }
}

@Composable
private fun ResultButton(text: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, modifier, colors = ButtonDefaults.buttonColors(containerColor = color)) { Text(text, color = Color.Black) }
    } else {
        OutlinedButton(onClick = onClick, modifier) { Text(text) }
    }
}

@Composable
private fun ButtonList(vm: RemoteViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val profile = SonyCommandRepository.profile(settings.profileId)
    val handler = KeyHandler(vm::keyDown, vm::keyUp, settings.haptics)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SonyCommand.entries.filter { it in profile.codes }) { c ->
            val code = profile.codes.getValue(c)
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.label, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${code.hex} · ${code.bits}-bit · cmd ${SonyIRProtocol.command(code)} · dev 0x" +
                                SonyIRProtocol.device(code).toString(16).uppercase(),
                            fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = RemoteColors.Muted,
                        )
                    }
                    IconButton(onClick = { vm.toggleFavorite(c) }) {
                        Icon(
                            if (c in settings.favorites) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = "Favorite",
                            tint = if (c in settings.favorites) RemoteColors.Warn else RemoteColors.Muted,
                        )
                    }
                    CommandKey(c, handler, Modifier.size(64.dp, 48.dp), shape = RoundedCornerShape(14.dp), fontSize = 12.sp)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
