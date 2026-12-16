package app.sonyir.remote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sonyir.remote.data.RemoteSection
import app.sonyir.remote.ir.SonyCommand
import app.sonyir.remote.ir.SonyCommandRepository

@Composable
fun RemoteScreen(vm: RemoteViewModel, onOpenSettings: () -> Unit, onOpenTest: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val profile = SonyCommandRepository.profile(settings.profileId)
    val handler = remember(settings.haptics) { KeyHandler(vm::keyDown, vm::keyUp, settings.haptics) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(RemoteColors.Background)
            .safeDrawingPadding(),
    ) {
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize()) {
            // ---- top: power · status · test · settings ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CommandKey(
                    SonyCommand.POWER, handler, Modifier.size(58.dp),
                    container = RemoteColors.Power, pressedContainer = RemoteColors.PowerPressed,
                    shape = CircleShape, fontSize = 24.sp,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("BRAVIA", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    val carrier = vm.capability.carrierFor(profile.carrierHz)
                    Text(
                        "IR ready · ${carrier / 1000.0} kHz · ${profile.name}",
                        color = RemoteColors.Good, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onOpenTest) { Icon(Icons.Filled.Build, contentDescription = "IR test mode", tint = RemoteColors.Muted) }
                IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = RemoteColors.Muted) }
            }
            Text(
                status ?: "Point the top edge of the phone at the TV",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                color = RemoteColors.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))

            val sections = settings.visibleSections
            if (landscape) {
                val leftSet = setOf(RemoteSection.NAVIGATION, RemoteSection.CONTROLS)
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    SectionColumn(Modifier.weight(1f)) {
                        sections.filter { it in leftSet }.forEach { RemoteSectionBlock(it, handler, settings.favorites) }
                    }
                    SectionColumn(Modifier.weight(1f)) {
                        sections.filterNot { it in leftSet }.forEach { RemoteSectionBlock(it, handler, settings.favorites) }
                    }
                }
            } else {
                SectionColumn(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                ) {
                    sections.forEach { RemoteSectionBlock(it, handler, settings.favorites) }
                }
            }
        }
    }
}

@Composable
private fun SectionColumn(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(4.dp))
        content()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RemoteSectionBlock(section: RemoteSection, h: KeyHandler, favorites: List<SonyCommand>) {
    when (section) {
        RemoteSection.FAVORITES -> if (favorites.isNotEmpty()) {
            Block("Favorites") { KeyGrid(favorites, h, columns = 4) }
        }
        RemoteSection.NAVIGATION -> DPad(h)
        RemoteSection.CONTROLS -> Block(null) {
            KeyRow(listOf(SonyCommand.HOME, SonyCommand.BACK, SonyCommand.OPTIONS, SonyCommand.INPUT), h)
        }
        RemoteSection.VOLUME -> Block("Volume · Channel") { VolumeBlock(h) }
        RemoteSection.MEDIA -> Block("Media") {
            KeyRow(listOf(SonyCommand.REWIND, SonyCommand.PLAY_PAUSE, SonyCommand.STOP, SonyCommand.FAST_FORWARD), h)
        }
        RemoteSection.INPUTS -> Block("Inputs") {
            KeyRow(listOf(SonyCommand.HDMI_1, SonyCommand.HDMI_2, SonyCommand.HDMI_3, SonyCommand.HDMI_4), h, height = 48)
        }
        RemoteSection.NUMBERS -> Block("Numbers") {
            KeyGrid(
                listOf(
                    SonyCommand.DIGIT_1, SonyCommand.DIGIT_2, SonyCommand.DIGIT_3,
                    SonyCommand.DIGIT_4, SonyCommand.DIGIT_5, SonyCommand.DIGIT_6,
                    SonyCommand.DIGIT_7, SonyCommand.DIGIT_8, SonyCommand.DIGIT_9,
                    SonyCommand.INFO, SonyCommand.DIGIT_0, SonyCommand.GUIDE,
                ),
                h, columns = 3,
            )
        }
    }
}

@Composable
private fun Block(title: String?, content: @Composable () -> Unit) {
    Column(
        Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (title != null) SectionLabel(title, Modifier.padding(start = 4.dp))
        content()
    }
}

@Composable
private fun KeyRow(commands: List<SonyCommand>, h: KeyHandler, height: Int = 54) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        commands.forEach { c ->
            CommandKey(
                c, h,
                Modifier
                    .weight(1f)
                    .height(height.dp),
                fontSize = if (c.glyph.length > 5) 12.sp else 14.sp,
            )
        }
    }
}

@Composable
private fun KeyGrid(commands: List<SonyCommand>, h: KeyHandler, columns: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        commands.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { c ->
                    CommandKey(
                        c, h,
                        Modifier
                            .weight(1f)
                            .height(52.dp),
                        fontSize = if (c.glyph.length > 5) 12.sp else 16.sp,
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun VolumeBlock(h: KeyHandler) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Rocker(SonyCommand.VOLUME_UP, SonyCommand.VOLUME_DOWN, "VOL", h, Modifier.weight(1f))
        CommandKey(
            SonyCommand.MUTE, h,
            Modifier
                .weight(1f)
                .height(56.dp),
        )
        Rocker(SonyCommand.CHANNEL_UP, SonyCommand.CHANNEL_DOWN, "CH", h, Modifier.weight(1f))
    }
}

@Composable
private fun Rocker(up: SonyCommand, down: SonyCommand, title: String, h: KeyHandler, modifier: Modifier) {
    Column(
        modifier
            .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(24.dp))
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CommandKey(up, h, Modifier.fillMaxWidth().height(58.dp), label = "+", fontSize = 24.sp, shape = RoundedCornerShape(20.dp))
        Text(title, color = RemoteColors.Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp))
        CommandKey(down, h, Modifier.fillMaxWidth().height(58.dp), label = "−", fontSize = 24.sp, shape = RoundedCornerShape(20.dp))
    }
}

@Composable
private fun DPad(h: KeyHandler) {
    Box(
        Modifier
            .size(240.dp)
            .border(1.dp, Color(0x22FFFFFF), CircleShape)
            .padding(6.dp)
            .background(RemoteColors.Key, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val arrow = Modifier.size(72.dp)
        CommandKey(SonyCommand.UP, h, arrow.align(Alignment.TopCenter), container = Color.Transparent, shape = CircleShape, fontSize = 20.sp)
        CommandKey(SonyCommand.DOWN, h, arrow.align(Alignment.BottomCenter), container = Color.Transparent, shape = CircleShape, fontSize = 20.sp)
        CommandKey(SonyCommand.LEFT, h, arrow.align(Alignment.CenterStart), container = Color.Transparent, shape = CircleShape, fontSize = 20.sp)
        CommandKey(SonyCommand.RIGHT, h, arrow.align(Alignment.CenterEnd), container = Color.Transparent, shape = CircleShape, fontSize = 20.sp)
        CommandKey(
            SonyCommand.OK, h, Modifier.size(96.dp),
            container = RemoteColors.Accent, pressedContainer = RemoteColors.AccentPressed,
            shape = CircleShape, fontSize = 20.sp,
        )
    }
}
