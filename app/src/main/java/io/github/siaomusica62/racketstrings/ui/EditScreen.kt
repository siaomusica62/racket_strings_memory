package io.github.siaomusica62.racketstrings.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.siaomusica62.racketstrings.data.StringJob

private const val DAY_MILLIS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    existing: StringJob?,
    template: StringJob?,
    allJobs: List<StringJob>,
    racketImages: Map<String, String>,
    onPickImage: suspend (Uri) -> String,
    onSave: (job: StringJob, newImageFile: String?) -> Unit,
    onDelete: (StringJob) -> Unit,
    onBack: () -> Unit,
) {
    // 既存の記録を編集するときはその内容、新規なら直近の記録を下書きにする
    val base = existing ?: template
    val key = existing?.id ?: -1L

    var racket by rememberSaveable(key) { mutableStateOf(base?.racket.orEmpty()) }
    var mainString by rememberSaveable(key) { mutableStateOf(base?.mainString.orEmpty()) }
    var mainGauge by rememberSaveable(key) { mutableStateOf(base?.mainGauge.orEmpty()) }
    var crossString by rememberSaveable(key) { mutableStateOf(base?.crossString.orEmpty()) }
    var crossGauge by rememberSaveable(key) { mutableStateOf(base?.crossGauge.orEmpty()) }
    var mainTension by rememberSaveable(key) { mutableStateOf(formatTension(base?.mainTension)) }
    var crossTension by rememberSaveable(key) { mutableStateOf(formatTension(base?.crossTension)) }
    var shop by rememberSaveable(key) { mutableStateOf(base?.shop.orEmpty()) }
    // 以下は新規作成時には引き継がない項目
    var strungDate by rememberSaveable(key) { mutableStateOf(existing?.strungDate ?: todayEpochDay()) }
    var endDate by rememberSaveable(key) { mutableStateOf(existing?.endDate) }
    var rating by rememberSaveable(key) { mutableIntStateOf(existing?.rating ?: 0) }
    var notes by rememberSaveable(key) { mutableStateOf(existing?.notes.orEmpty()) }

    // 今回選んだ新しい画像(保存するまでラケットには反映しない)
    var newImageFile by rememberSaveable(key) { mutableStateOf<String?>(null) }
    var imageError by rememberSaveable { mutableStateOf(false) }

    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { onPickImage(uri) }
                    .onSuccess {
                        newImageFile = it
                        imageError = false
                    }
                    .onFailure { imageError = true }
            }
        }
    }

    // 最近使った順のラケット一覧(画像だけ登録されているものも含む)
    val knownRackets = (allJobs.map { it.racket } + racketImages.keys)
        .filter { it.isNotBlank() }
        .distinct()

    val canSave = racket.isNotBlank() && mainString.isNotBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "新しい記録" else "記録の編集") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "削除")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (existing == null && template != null) {
                Text(
                    "前回の記録(${template.racket})の内容を入れてあります。変わったところだけ直してください。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionTitle("ラケット")
            if (knownRackets.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(knownRackets) { name ->
                        RacketOption(
                            name = name,
                            imageFile = racketImages[name],
                            selected = name == racket.trim(),
                            onClick = {
                                racket = name
                                newImageFile = null
                            },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = racket,
                onValueChange = { racket = it },
                label = {
                    Text(if (knownRackets.isEmpty()) "ラケット名 *" else "ラケット名 *(新しいラケットは入力)")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (racket.isNotBlank()) {
                val currentImage = newImageFile ?: racketImages[racket.trim()]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RacketThumb(name = racket, imageFile = currentImage, size = 56.dp)
                    OutlinedButton(onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }) {
                        Text(if (currentImage == null) "画像を設定" else "画像を変更")
                    }
                }
                if (imageError) {
                    Text(
                        "画像を読み込めませんでした。別の画像を選んでください。",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            SectionTitle("メイン(縦)")
            OutlinedTextField(
                value = mainString,
                onValueChange = { mainString = it },
                label = { Text("ガット *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Suggestions(allJobs.flatMap { listOf(it.mainString, it.crossString) }, current = mainString) {
                mainString = it
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = mainGauge,
                    onValueChange = { mainGauge = it },
                    label = { Text("ゲージ") },
                    placeholder = { Text("1.25") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = mainTension,
                    onValueChange = { mainTension = it },
                    label = { Text("テンション(lbs)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = mainTension.isNotBlank() && mainTension.toDoubleOrNull() == null,
                    modifier = Modifier.weight(1f),
                )
            }

            SectionTitle("クロス(横)")
            OutlinedTextField(
                value = crossString,
                onValueChange = { crossString = it },
                label = { Text("ガット(空欄ならメインと同じ)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Suggestions(allJobs.flatMap { listOf(it.mainString, it.crossString) }, current = crossString) {
                crossString = it
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = crossGauge,
                    onValueChange = { crossGauge = it },
                    label = { Text("ゲージ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = crossTension,
                    onValueChange = { crossTension = it },
                    label = { Text("テンション(lbs)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = crossTension.isNotBlank() && crossTension.toDoubleOrNull() == null,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider()

            DateField("張った日", strungDate, onChange = { strungDate = it })
            Row(verticalAlignment = Alignment.CenterVertically) {
                DateField(
                    "切れた/交換した日",
                    endDate,
                    onChange = { endDate = it },
                    modifier = Modifier.weight(1f),
                )
                if (endDate != null) {
                    TextButton(onClick = { endDate = null }) { Text("クリア") }
                }
            }

            OutlinedTextField(
                value = shop,
                onValueChange = { shop = it },
                label = { Text("張ったお店") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Suggestions(allJobs.map { it.shop }, current = shop) { shop = it }

            SectionTitle("評価")
            Row {
                (1..5).forEach { n ->
                    IconButton(onClick = { rating = if (rating == n) 0 else n }) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "$n",
                            tint = if (n <= rating) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("メモ(打感、ボールの飛び、ホールド感など)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    onSave(
                        StringJob(
                            id = existing?.id ?: 0,
                            racket = racket.trim(),
                            mainString = mainString.trim(),
                            mainGauge = mainGauge.trim(),
                            crossString = crossString.trim(),
                            crossGauge = crossGauge.trim(),
                            mainTension = mainTension.toDoubleOrNull(),
                            crossTension = crossTension.toDoubleOrNull(),
                            strungDate = strungDate,
                            shop = shop.trim(),
                            rating = rating,
                            notes = notes.trim(),
                            endDate = endDate,
                        ),
                        newImageFile,
                    )
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("保存")
            }
        }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("この記録を削除しますか？") },
            text = { Text("${existing.racket} / ${formatDate(existing.strungDate)}") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(existing)
                }) { Text("削除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("キャンセル") }
            },
        )
    }
}

@Composable
private fun RacketOption(
    name: String,
    imageFile: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(76.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RacketThumb(name = name, imageFile = imageFile, size = 64.dp, selected = selected)
        Text(
            name,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

/** 過去に入力した値を候補として表示する */
@Composable
private fun Suggestions(values: List<String>, current: String, onPick: (String) -> Unit) {
    val candidates = values
        .filter { it.isNotBlank() && it != current }
        .groupingBy { it }.eachCount()
        .entries.sortedByDescending { it.value }
        .map { it.key }
        .filter { current.isBlank() || it.contains(current, ignoreCase = true) }
        .take(8)
    if (candidates.isEmpty()) return
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 0.dp),
    ) {
        items(candidates) { v ->
            AssistChip(onClick = { onPick(v) }, label = { Text(v) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
    label: String,
    epochDay: Long?,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, modifier = modifier) {
        Text("$label:${epochDay?.let(::formatDate) ?: "未設定"}")
    }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (epochDay ?: todayEpochDay()) * DAY_MILLIS
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(it / DAY_MILLIS) }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text("キャンセル") }
            },
        ) {
            DatePicker(state = state)
        }
    }
}
