package asia.ownbangdream.yunoseek.ui.screens.migration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.navigation.Routes

@Composable
fun MigrationScreen(
    navController: NavHostController,
    vm: MigrationViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tokenInput by remember { mutableStateOf("") }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            when (state.step) {
                MigrationStep.WELCOME -> {
                    Text(t("welcome"), style = MaterialTheme.typography.headlineMedium)
                    Text(t("migrationWelcomeDesc"), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { vm.nextStep() }) { Text(t("next")) }
                    TextButton(onClick = {
                        vm.skip()
                        navController.navigate(Routes.CHAT) { popUpTo(Routes.MIGRATION) { inclusive = true } }
                    }) { Text(t("skip")) }
                }
                MigrationStep.GUIDE -> {
                    Text(t("migrationGuideTitle"), style = MaterialTheme.typography.titleLarge)
                    Text(t("migrationGuideDesc"), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { vm.nextStep() }) { Text(t("next")) }
                    TextButton(onClick = {
                        vm.skip()
                        navController.navigate(Routes.CHAT) { popUpTo(Routes.MIGRATION) { inclusive = true } }
                    }) { Text(t("skip")) }
                }
                MigrationStep.INPUT -> {
                    Text(t("restoreFromHandoff"), style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text(t("handoffPlaceholder")) },
                        singleLine = true
                    )
                    when (val r = state.migrationResult) {
                        MigrationResult.LOADING -> CircularProgressIndicator()
                        is MigrationResult.Error -> Text(r.message, color = MaterialTheme.colorScheme.error)
                        MigrationResult.SUCCESS -> {
                            Text(t("restoreSuccess"), color = MaterialTheme.colorScheme.primary)
                        }
                        MigrationResult.IDLE -> {}
                    }
                    Button(
                        onClick = { vm.migrate(tokenInput) },
                        enabled = state.migrationResult !is MigrationResult.LOADING
                    ) { Text(t("restoreFromHandoff")) }
                    TextButton(onClick = {
                        vm.skip()
                        navController.navigate(Routes.CHAT) { popUpTo(Routes.MIGRATION) { inclusive = true } }
                    }) { Text(t("skip")) }
                }
            }
        }
    }
}
