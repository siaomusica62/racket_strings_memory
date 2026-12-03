package io.github.siaomusica62.racketstrings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.siaomusica62.racketstrings.data.AppDatabase
import io.github.siaomusica62.racketstrings.data.Backup
import io.github.siaomusica62.racketstrings.data.StringJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class JobsViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).stringJobDao()

    val jobs: StateFlow<List<StringJob>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(job: StringJob) {
        viewModelScope.launch { dao.upsert(job) }
    }

    fun delete(job: StringJob) {
        viewModelScope.launch { dao.delete(job) }
    }

    suspend fun exportJson(): String = Backup.toJson(dao.getAll())

    /** 復元した件数を返す。形式が不正なら例外 */
    suspend fun importJson(text: String): Int {
        val list = Backup.fromJson(text)
        dao.replaceAll(list)
        return list.size
    }
}
