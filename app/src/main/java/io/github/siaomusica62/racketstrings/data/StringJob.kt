package io.github.siaomusica62.racketstrings.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * ガット張り1回分の記録。
 * 日付は LocalDate.toEpochDay() の値で保存する。
 */
@Entity(tableName = "string_jobs")
data class StringJob(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val racket: String,
    val mainString: String,
    val mainGauge: String = "",
    /** 空ならメインと同じ(単張り) */
    val crossString: String = "",
    val crossGauge: String = "",
    /** ポンド */
    val mainTension: Double? = null,
    val crossTension: Double? = null,
    val strungDate: Long,
    val shop: String = "",
    /** 0 = 未評価、1〜5 */
    val rating: Int = 0,
    val notes: String = "",
    /** ガットが切れた(または張り替えた)日。null なら使用中 */
    val endDate: Long? = null,
)
