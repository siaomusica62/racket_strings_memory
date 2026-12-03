package io.github.siaomusica62.racketstrings.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.siaomusica62.racketstrings.JobsViewModel
import io.github.siaomusica62.racketstrings.data.StringJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    jobs: List<StringJob>,
    racketImages: Map<String, String>,
    vm: JobsViewModel,
    onAdd: () -> Unit,
    onOpen: (StringJob) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var menuOpen by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val message = runCatching {
                val text = vm.exportJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(text.toByteArray(Charsets.UTF_8))
                    } ?: error("ファイルを開けませんでした")
                }
            }.fold(
                onSuccess = { "バックアップを保存しました" },
                onFailure = { "保存に失敗しました: ${it.message}" },
            )
            snackbar.showSnackbar(message)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> pendingImport = uri }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ガット張り記録") },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "メニュー")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("バックアップを保存") },
                                onClick = {
                                    menuOpen = false
                                    exportLauncher.launch("gut-records-${LocalDate.now()}.json")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("バックアップから復元") },
                                onClick = {
                                    menuOpen = false
                                    importLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = "記録を追加")
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val rackets = jobs.map { it.racket }.distinct()
        val shown = if (filter == null) jobs else jobs.filter { it.racket == filter }

        Column(Modifier.padding(padding).fillMaxSize()) {
            if (rackets.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = filter == null,
                            onClick = { filter = null },
                            label = { Text("すべて") },
                        )
                    }
                    items(rackets) { r ->
                        FilterChip(
                            selected = filter == r,
                            onClick = { filter = if (filter == r) null else r },
                            label = { Text(r) },
                        )
                    }
                }
            }

            if (shown.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "まだ記録がありません。\n右下の ＋ から追加できます。",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shown, key = { it.id }) { job ->
                        JobCard(job, racketImages[job.racket], onClick = { onOpen(job) })
                    }
                }
            }
        }
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("バックアップから復元") },
            text = { Text("今ある記録はすべて、バックアップの内容に置き換わります。よろしいですか？") },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    scope.launch {
                        val message = runCatching {
                            val text = withContext(Dispatchers.IO) {
                                context.contentResolver.openInputStream(uri)?.use {
                                    it.readBytes().toString(Charsets.UTF_8)
                                } ?: error("ファイルを開けませんでした")
                            }
                            vm.importJson(text)
                        }.fold(
                            onSuccess = { "${it}件の記録を復元しました" },
                            onFailure = { "復元に失敗しました(ファイルの形式を確認してください)" },
                        )
                        snackbar.showSnackbar(message)
                    }
                }) { Text("復元する") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("キャンセル") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JobCard(job: StringJob, imageFile: String?, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RacketThumb(name = job.racket, imageFile = imageFile, size = 64.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    job.racket,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    gutNames(job),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subLine(job),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 単張りならガット名だけ、ハイブリッドなら「メイン / クロス」 */
private fun gutNames(job: StringJob): String =
    if (job.crossString.isBlank() || job.crossString == job.mainString) {
        job.mainString
    } else {
        "${job.mainString} / ${job.crossString}"
    }

/** 張った日・テンション・評価・使用日数をまとめた補足行 */
private fun subLine(job: StringJob): String {
    val parts = mutableListOf(formatDate(job.strungDate))
    val main = job.mainTension
    val cross = job.crossTension
    if (main != null) {
        parts += if (cross != null && cross != main) {
            "${formatTension(main)}/${formatTension(cross)} lbs"
        } else {
            "${formatTension(main)} lbs"
        }
    }
    if (job.rating > 0) parts += "★".repeat(job.rating)
    parts += usageText(job)
    return parts.joinToString(" · ")
}

private fun usageText(job: StringJob): String {
    val end = job.endDate
    return if (end != null) {
        "${end - job.strungDate}日で交換"
    } else {
        "使用${todayEpochDay() - job.strungDate}日目"
    }
}
