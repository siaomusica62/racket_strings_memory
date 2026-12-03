package io.github.siaomusica62.racketstrings.data

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/** バックアップに含めるラケット画像(画像の中身そのもの) */
class RacketBackup(val name: String, val image: ByteArray?)

class BackupData(val jobs: List<StringJob>, val rackets: List<RacketBackup>)

/** 記録とラケット画像を JSON ファイルに書き出し/読み込みするための変換 */
object Backup {
    private const val VERSION = 2

    fun toJson(data: BackupData): String {
        val jobs = JSONArray()
        data.jobs.forEach { j ->
            jobs.put(
                JSONObject()
                    .put("racket", j.racket)
                    .put("mainString", j.mainString)
                    .put("mainGauge", j.mainGauge)
                    .put("crossString", j.crossString)
                    .put("crossGauge", j.crossGauge)
                    .put("mainTension", j.mainTension ?: JSONObject.NULL)
                    .put("crossTension", j.crossTension ?: JSONObject.NULL)
                    .put("strungDate", j.strungDate)
                    .put("shop", j.shop)
                    .put("rating", j.rating)
                    .put("notes", j.notes)
                    .put("endDate", j.endDate ?: JSONObject.NULL)
            )
        }
        val rackets = JSONArray()
        data.rackets.forEach { r ->
            rackets.put(
                JSONObject()
                    .put("name", r.name)
                    .put(
                        "image",
                        r.image?.let { Base64.encodeToString(it, Base64.NO_WRAP) } ?: JSONObject.NULL,
                    )
            )
        }
        return JSONObject()
            .put("app", "racket_strings_memory")
            .put("version", VERSION)
            .put("jobs", jobs)
            .put("rackets", rackets)
            .toString(2)
    }

    /** 不正なファイルなら例外を投げる。画像のない古い形式(version 1)も読める */
    fun fromJson(text: String): BackupData {
        val root = JSONObject(text)
        val jobsArray = root.getJSONArray("jobs")
        val jobs = (0 until jobsArray.length()).map { i ->
            val o = jobsArray.getJSONObject(i)
            StringJob(
                racket = o.getString("racket"),
                mainString = o.getString("mainString"),
                mainGauge = o.optString("mainGauge"),
                crossString = o.optString("crossString"),
                crossGauge = o.optString("crossGauge"),
                mainTension = o.optDoubleOrNull("mainTension"),
                crossTension = o.optDoubleOrNull("crossTension"),
                strungDate = o.getLong("strungDate"),
                shop = o.optString("shop"),
                rating = o.optInt("rating", 0),
                notes = o.optString("notes"),
                endDate = if (o.isNull("endDate")) null else o.optLong("endDate"),
            )
        }
        val racketsArray = root.optJSONArray("rackets") ?: JSONArray()
        val rackets = (0 until racketsArray.length()).map { i ->
            val o = racketsArray.getJSONObject(i)
            RacketBackup(
                name = o.getString("name"),
                image = if (o.isNull("image")) null else Base64.decode(o.getString("image"), Base64.NO_WRAP),
            )
        }
        return BackupData(jobs, rackets)
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? =
        if (isNull(key)) null else optDouble(key).takeUnless { it.isNaN() }
}
