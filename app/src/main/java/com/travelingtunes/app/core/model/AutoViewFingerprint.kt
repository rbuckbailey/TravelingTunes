package com.travelingtunes.app.core.model

import org.json.JSONObject

data class AutoViewFingerprint(
    val sizeHintPx: Int = -1,
    val width: Int = 0,
    val height: Int = 0,
    val hasMapsSuggestions: Boolean = false,
    val panelType: String = "",
    val customRatio: Float = 0.63f,
    val capturedTimestampMs: Long = System.currentTimeMillis()
) {
    fun toJson(): String {
        val obj = JSONObject()
        obj.put("sizeHintPx", sizeHintPx)
        obj.put("width", width)
        obj.put("height", height)
        obj.put("hasMapsSuggestions", hasMapsSuggestions)
        obj.put("panelType", panelType)
        obj.put("customRatio", customRatio.toDouble())
        obj.put("capturedTimestampMs", capturedTimestampMs)
        return obj.toString()
    }

    companion object {
        fun fromJson(jsonStr: String?): AutoViewFingerprint? {
            if (jsonStr.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(jsonStr)
                AutoViewFingerprint(
                    sizeHintPx = obj.optInt("sizeHintPx", -1),
                    width = obj.optInt("width", 0),
                    height = obj.optInt("height", 0),
                    hasMapsSuggestions = obj.optBoolean("hasMapsSuggestions", false),
                    panelType = obj.optString("panelType", ""),
                    customRatio = obj.optDouble("customRatio", 0.63).toFloat(),
                    capturedTimestampMs = obj.optLong("capturedTimestampMs", System.currentTimeMillis())
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
