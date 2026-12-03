package io.github.siaomusica62.racketstrings

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.siaomusica62.racketstrings.ui.EditScreen
import io.github.siaomusica62.racketstrings.ui.ListScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                App()
            }
        }
    }
}

private sealed interface Screen {
    data object List : Screen
    /** id が null なら新規作成 */
    data class Edit(val id: Long?) : Screen
}

@Composable
private fun App(vm: JobsViewModel = viewModel()) {
    var screen by remember { mutableStateOf<Screen>(Screen.List) }
    val jobs by vm.jobs.collectAsStateWithLifecycle()
    val racketImages by vm.racketImages.collectAsStateWithLifecycle()

    when (val s = screen) {
        Screen.List -> ListScreen(
            jobs = jobs,
            racketImages = racketImages,
            vm = vm,
            onAdd = { screen = Screen.Edit(null) },
            onOpen = { screen = Screen.Edit(it.id) },
        )

        is Screen.Edit -> {
            BackHandler { screen = Screen.List }
            val existing = s.id?.let { id -> jobs.firstOrNull { it.id == id } }
            EditScreen(
                existing = existing,
                // 新規作成時は直近の記録を下書きとして引き継ぐ
                template = if (s.id == null) jobs.firstOrNull() else null,
                allJobs = jobs,
                racketImages = racketImages,
                onPickImage = { uri -> vm.importImage(uri) },
                onSave = { job, newImage ->
                    vm.save(job, newImage)
                    screen = Screen.List
                },
                onDelete = {
                    vm.delete(it)
                    screen = Screen.List
                },
                onBack = { screen = Screen.List },
            )
        }
    }
}

@Composable
private fun AppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colors, content = content)
}
