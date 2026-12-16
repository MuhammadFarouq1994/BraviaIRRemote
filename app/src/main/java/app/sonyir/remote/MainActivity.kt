package app.sonyir.remote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.sonyir.remote.ir.IrCapability
import app.sonyir.remote.ui.InfoRow
import app.sonyir.remote.ui.RemoteColors
import app.sonyir.remote.ui.RemoteScreen
import app.sonyir.remote.ui.RemoteTheme
import app.sonyir.remote.ui.RemoteViewModel
import app.sonyir.remote.ui.SettingsCard
import app.sonyir.remote.ui.SettingsScreen
import app.sonyir.remote.ui.TestModeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RemoteTheme { RemoteApp() } }
    }
}

private enum class Screen { REMOTE, SETTINGS, TEST }

@Composable
private fun RemoteApp(vm: RemoteViewModel = viewModel()) {
    var screen by rememberSaveable { mutableStateOf(Screen.REMOTE) }
    BackHandler(enabled = screen != Screen.REMOTE) { screen = Screen.REMOTE }

    when (screen) {
        Screen.REMOTE ->
            if (vm.capability.canTransmit) {
                RemoteScreen(vm, onOpenSettings = { screen = Screen.SETTINGS }, onOpenTest = { screen = Screen.TEST })
            } else {
                NoIrScreen(vm.capability, onDetails = { screen = Screen.SETTINGS })
            }
        Screen.SETTINGS -> SettingsScreen(vm, onBack = { screen = Screen.REMOTE }, onOpenTest = { screen = Screen.TEST })
        Screen.TEST -> TestModeScreen(vm, onBack = { screen = Screen.REMOTE })
    }
}

/** Shown instead of the remote when the phone cannot transmit IR. Nothing is simulated. */
@Composable
private fun NoIrScreen(cap: IrCapability, onDetails: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(RemoteColors.Background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("No infrared blaster", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = RemoteColors.Power)
        Text(
            "This phone does not report a usable IR emitter, so it cannot send signals to the TV. " +
                "The remote is hidden so it never looks like it is working when it is not.",
            fontSize = 15.sp,
        )
        SettingsCard {
            InfoRow("IR feature declared", if (cap.featureDeclared) "Yes" else "No")
            InfoRow("IR service available", if (cap.serviceAvailable) "Yes" else "No")
            InfoRow("IR emitter present", if (cap.hasEmitter) "Yes" else "No")
            cap.error?.let { InfoRow("Error", it) }
        }
        Text("What you can do", fontWeight = FontWeight.SemiBold)
        Text(
            "• Install this app on a phone with an IR blaster (common on Xiaomi, Redmi and POCO, and some Huawei and Honor models).\n" +
                "• Plug a USB keyboard or mouse into the TV to navigate its menus.\n" +
                "• Use the buttons on the TV itself for power, input and volume.",
            fontSize = 14.sp, color = RemoteColors.Muted,
        )
        Spacer(Modifier.height(4.dp))
        OutlinedButton(onClick = onDetails) { Text("Hardware details") }
    }
}
