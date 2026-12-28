package com.example.autoadskipper

import android.content.res.Configuration
import org.json.JSONArray
import org.json.JSONObject

data class RegionTemplate(
    val id: String,
    val fileName: String,
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    var intervalSeconds: Int = 2,
    var similarityPercent: Int = 80,
    val orientation: Int = Configuration.ORIENTATION_UNDEFINED
) {
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("id", id)
            put("fileName", fileName)
            put("x", x)
            put("y", y)
            put("width", width)
            put("height", height)
            put("intervalSeconds", intervalSeconds.coerceIn(1, 10))
            put("similarityPercent", similarityPercent.coerceIn(50, 99))
            put("orientation", orientation)
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): RegionTemplate {
            return RegionTemplate(
                id = obj.getString("id"),
                fileName = obj.getString("fileName"),
                x = obj.getInt("x"),
                y = obj.getInt("y"),
                width = obj.getInt("width"),
                height = obj.getInt("height"),
                intervalSeconds = obj.optInt("intervalSeconds", 2).coerceIn(1, 10),
                similarityPercent = obj.optInt("similarityPercent", 80).coerceIn(50, 99),
                orientation = obj.optInt("orientation", Configuration.ORIENTATION_UNDEFINED)
            )
        }

        fun listToJsonString(list: List<RegionTemplate>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJsonString(json: String?): MutableList<RegionTemplate> {
            val result = mutableListOf<RegionTemplate>()
            if (json.isNullOrBlank()) return result
            try {
                val arr = JSONArray(json)
                for (i in 0 until arr.length()) {
                    result.add(fromJson(arr.getJSONObject(i)))
                }
            } catch (_: Exception) {
            }
            return result
        }
    }
}
