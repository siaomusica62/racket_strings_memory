package io.github.siaomusica62.racketstrings.data

import org.json.JSONArray
import org.json.JSONObject

/** 記録を JSON ファイルに書き出し/読み込みするための変換 */
object Backup {
    private const val VERSION = 1

    fun toJson(jobs: List<StringJob>): String {
        val array = JSONArray()
        jobs.forEach { j ->
            array.put(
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
        return JSONObject()
            .put("app", "racket_strings_memory")
            .put("version", VERSION)
            .put("jobs", array)
            .toString(2)
    }

    /** 不正なファイルなら例外を投げる */
    fun fromJson(text: String): List<StringJob> {
        val root = JSONObject(text)
        val array = root.getJSONArray("jobs")
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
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
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? =
        if (isNull(key)) null else optDouble(key).takeUnless { it.isNaN() }
}
