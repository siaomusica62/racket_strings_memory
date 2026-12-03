package io.github.siaomusica62.racketstrings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import io.github.siaomusica62.racketstrings.data.AppDatabase
import io.github.siaomusica62.racketstrings.data.Backup
import io.github.siaomusica62.racketstrings.data.BackupData
import io.github.siaomusica62.racketstrings.data.Racket
import io.github.siaomusica62.racketstrings.data.RacketBackup
import io.github.siaomusica62.racketstrings.data.RacketImages
import io.github.siaomusica62.racketstrings.data.StringJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class JobsViewModel(private val app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val dao = db.stringJobDao()
    private val racketDao = db.racketDao()

    val jobs: StateFlow<List<StringJob>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** ラケット名 → 画像ファイル名 */
    val racketImages: StateFlow<Map<String, String>> = racketDao.observeAll()
        .map { list -> list.mapNotNull { r -> r.imageFile?.let { r.name to it } }.toMap() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    init {
        // 保存されずに残った画像ファイルを掃除する
        viewModelScope.launch(Dispatchers.IO) {
            val used = racketDao.getAll().mapNotNull { it.imageFile }.toSet()
            RacketImages.deleteUnused(app, used)
        }
    }

    /** newImageFile があれば、そのラケットの画像として登録する */
    fun save(job: StringJob, newImageFile: String?) {
        viewModelScope.launch {
            dao.upsert(job)
            if (newImageFile != null) {
                val old = racketDao.get(job.racket)?.imageFile
                racketDao.upsert(Racket(job.racket, newImageFile))
                if (old != null && old != newImageFile) {
                    withContext(Dispatchers.IO) { RacketImages.delete(app, old) }
                }
            }
        }
    }

    fun delete(job: StringJob) {
        viewModelScope.launch { dao.delete(job) }
    }

    /** 選んだ画像を縮小してアプリ内に保存し、ファイル名を返す */
    suspend fun importImage(uri: Uri): String = withContext(Dispatchers.IO) {
        RacketImages.importFromUri(app, uri)
    }

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val rackets = racketDao.getAll().map { r ->
            RacketBackup(r.name, r.imageFile?.let { RacketImages.readBytes(app, it) })
        }
        Backup.toJson(BackupData(dao.getAll(), rackets))
    }

    /** 復元した記録の件数を返す。形式が不正なら例外 */
    suspend fun importJson(text: String): Int = withContext(Dispatchers.IO) {
        val data = Backup.fromJson(text)
        val rackets = data.rackets.map { r ->
            Racket(r.name, r.image?.let { RacketImages.writeBytes(app, it) })
        }
        db.withTransaction {
            dao.replaceAll(data.jobs)
            racketDao.deleteAll()
            racketDao.insertAll(rackets)
        }
        RacketImages.deleteUnused(app, rackets.mapNotNull { it.imageFile }.toSet())
        data.jobs.size
    }
}
