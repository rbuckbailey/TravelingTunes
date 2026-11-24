package com.travelingtunes.app.core.media

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object AutoHintLogger {

    private const val MAX_EVENTS = 100
    private const val CACHE_FILE_NAME = "auto_hint_diagnostics.json"

    private val lock = Any()
    private val events = mutableListOf<AutoHintDiagnosticEvent>()
    private val _hintEventsFlow = MutableStateFlow<List<AutoHintDiagnosticEvent>>(emptyList())
    val hintEventsFlow: StateFlow<List<AutoHintDiagnosticEvent>> = _hintEventsFlow.asStateFlow()

    @Volatile
    private var sessionStartMs: Long = System.currentTimeMillis()

    @Volatile
    private var eventSequenceCounter: Long = 1L

    fun resetSession() {
        synchronized(lock) {
            sessionStartMs = System.currentTimeMillis()
        }
    }

    fun logHintEvent(
        context: Context?,
        controllerPkg: String,
        rawHintsMap: Map<String, String>,
        extractedSizeHintPx: Int,
        extractedMapsSuggestions: Boolean,
        displayWidth: Int,
        displayHeight: Int,
        resolvedPanelType: AutoPanelType,
        resolvedSafeZoneRatio: Float,
        resolvedAlignment: ArtAlignmentPosition,
        decisionReason: String,
        generatedArtUri: String? = null
    ): AutoHintDiagnosticEvent {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            val isInitial = events.isEmpty() || (now - (events.lastOrNull()?.timestampMs ?: 0L)) > 300000L
            if (isInitial) {
                sessionStartMs = now
            }

            // Update duration on preceding event
            events.lastOrNull()?.let { prev ->
                if (prev.durationMs == null) {
                    prev.durationMs = (now - prev.timestampMs).coerceAtLeast(0L)
                }
            }

            val relativeOffset = (now - sessionStartMs).coerceAtLeast(0L)
            val event = AutoHintDiagnosticEvent(
                id = eventSequenceCounter++,
                isSessionInitial = isInitial,
                timestampMs = now,
                relativeOffsetMs = relativeOffset,
                durationMs = null,
                controllerPkg = controllerPkg,
                rawHintsMap = rawHintsMap,
                extractedSizeHintPx = extractedSizeHintPx,
                extractedMapsSuggestions = extractedMapsSuggestions,
                displayWidth = displayWidth,
                displayHeight = displayHeight,
                resolvedPanelType = resolvedPanelType,
                resolvedSafeZoneRatio = resolvedSafeZoneRatio,
                resolvedAlignment = resolvedAlignment,
                decisionReason = decisionReason,
                generatedArtUri = generatedArtUri
            )

            events.add(event)
            while (events.size > MAX_EVENTS) {
                events.removeAt(0)
            }

            val currentSnapshot = events.toList()
            _hintEventsFlow.value = currentSnapshot

            context?.let { ctx ->
                saveToCache(ctx, currentSnapshot)
            }

            return event
        }
    }

    fun exportToMarkdownTableReport(): String {
        val list = synchronized(lock) { events.toList() }
        if (list.isEmpty()) {
            return "No Android Auto screen hint events recorded yet."
        }

        val sb = StringBuilder()
        sb.appendLine("# Android Auto Screen Hint Diagnostic Log Report")
        sb.appendLine("Session Start Time: ${java.util.Date(sessionStartMs)}")
        sb.appendLine("Total Events Captured: ${list.size}")
        sb.appendLine()
        sb.appendLine("| Rel Time | Duration | Controller | Size Hint | Maps Flag | Resolved Format & Scale | Rationale |")
        sb.appendLine("|---|---|---|---|---|---|---|")

        for (e in list) {
            val relTimeStr = "+%02d:%02d.%03ds".format(
                (e.relativeOffsetMs / 60000),
                ((e.relativeOffsetMs % 60000) / 1000),
                (e.relativeOffsetMs % 1000)
            ) + if (e.isSessionInitial) " *(Initial)*" else ""

            val durationStr = e.durationMs?.let { d ->
                "%.1fs".format(d / 1000.0)
            } ?: "Active"

            val sizeHintStr = if (e.extractedSizeHintPx > 0) "${e.extractedSizeHintPx}px" else "None"
            val ratioPercent = (e.resolvedSafeZoneRatio * 100).toInt()
            val formatStr = "${e.resolvedPanelType.name} (**${ratioPercent}%**, ${e.resolvedAlignment.name})"

            sb.appendLine("| `$relTimeStr` | `$durationStr` | `${e.controllerPkg}` | `$sizeHintStr` | `${e.extractedMapsSuggestions}` | `$formatStr` | ${e.decisionReason} |")
        }

        sb.appendLine()
        sb.appendLine("## Raw Bundle Key Details")
        for (e in list) {
            sb.appendLine("### Event #${e.id} [Offset: +${e.relativeOffsetMs}ms, Pkg: ${e.controllerPkg}]")
            if (e.rawHintsMap.isEmpty()) {
                sb.appendLine("*(No raw bundle keys passed)*")
            } else {
                sb.appendLine("```")
                e.rawHintsMap.forEach { (k, v) ->
                    sb.appendLine("$k = $v")
                }
                sb.appendLine("```")
            }
            if (!e.generatedArtUri.isNullOrBlank()) {
                sb.appendLine("Piped Art URI: `${e.generatedArtUri}`")
            }
            sb.appendLine()
        }

        return sb.toString()
    }

    fun exportToJsonReport(): String {
        val list = synchronized(lock) { events.toList() }
        val array = JSONArray()
        for (e in list) {
            val obj = JSONObject()
            obj.put("id", e.id)
            obj.put("isSessionInitial", e.isSessionInitial)
            obj.put("timestampMs", e.timestampMs)
            obj.put("relativeOffsetMs", e.relativeOffsetMs)
            obj.put("durationMs", e.durationMs ?: -1L)
            obj.put("controllerPkg", e.controllerPkg)
            obj.put("extractedSizeHintPx", e.extractedSizeHintPx)
            obj.put("extractedMapsSuggestions", e.extractedMapsSuggestions)
            obj.put("displayWidth", e.displayWidth)
            obj.put("displayHeight", e.displayHeight)
            obj.put("resolvedPanelType", e.resolvedPanelType.name)
            obj.put("resolvedSafeZoneRatio", e.resolvedSafeZoneRatio)
            obj.put("resolvedAlignment", e.resolvedAlignment.name)
            obj.put("decisionReason", e.decisionReason)
            obj.put("generatedArtUri", e.generatedArtUri ?: "")

            val rawJson = JSONObject()
            e.rawHintsMap.forEach { (k, v) -> rawJson.put(k, v) }
            obj.put("rawHintsMap", rawJson)

            array.put(obj)
        }
        return array.toString(2)
    }

    fun clearLogs(context: Context?) {
        synchronized(lock) {
            events.clear()
            eventSequenceCounter = 1L
            sessionStartMs = System.currentTimeMillis()
            _hintEventsFlow.value = emptyList()
            context?.let { ctx ->
                try {
                    val file = File(ctx.cacheDir, CACHE_FILE_NAME)
                    if (file.exists()) file.delete()
                } catch (_: Exception) {}
            }
        }
    }

    private fun saveToCache(context: Context, currentEvents: List<AutoHintDiagnosticEvent>) {
        try {
            val file = File(context.cacheDir, CACHE_FILE_NAME)
            val json = exportToJsonReport()
            file.writeText(json)
        } catch (_: Exception) {}
    }

    fun initFromCache(context: Context) {
        synchronized(lock) {
            if (events.isNotEmpty()) return
            try {
                val file = File(context.cacheDir, CACHE_FILE_NAME)
                if (!file.exists()) return
                val text = file.readText()
                if (text.isBlank()) return
                val array = JSONArray(text)
                val loaded = mutableListOf<AutoHintDiagnosticEvent>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val rawMap = mutableMapOf<String, String>()
                    val rawObj = obj.optJSONObject("rawHintsMap")
                    rawObj?.keys()?.forEach { k ->
                        rawMap[k] = rawObj.optString(k, "")
                    }

                    val panelTypeName = obj.optString("resolvedPanelType", AutoPanelType.SMALL_PORTRAIT_MAPS.name)
                    val panelType = try { AutoPanelType.valueOf(panelTypeName) } catch (_: Exception) { AutoPanelType.SMALL_PORTRAIT_MAPS }

                    val alignName = obj.optString("resolvedAlignment", ArtAlignmentPosition.BOTTOM_CENTER.name)
                    val align = try { ArtAlignmentPosition.valueOf(alignName) } catch (_: Exception) { ArtAlignmentPosition.BOTTOM_CENTER }

                    val durationVal = obj.optLong("durationMs", -1L)
                    val event = AutoHintDiagnosticEvent(
                        id = obj.optLong("id", i.toLong() + 1L),
                        isSessionInitial = obj.optBoolean("isSessionInitial", i == 0),
                        timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
                        relativeOffsetMs = obj.optLong("relativeOffsetMs", 0L),
                        durationMs = if (durationVal >= 0L) durationVal else null,
                        controllerPkg = obj.optString("controllerPkg", ""),
                        rawHintsMap = rawMap,
                        extractedSizeHintPx = obj.optInt("extractedSizeHintPx", -1),
                        extractedMapsSuggestions = obj.optBoolean("extractedMapsSuggestions", false),
                        displayWidth = obj.optInt("displayWidth", 0),
                        displayHeight = obj.optInt("displayHeight", 0),
                        resolvedPanelType = panelType,
                        resolvedSafeZoneRatio = obj.optDouble("resolvedSafeZoneRatio", 0.63).toFloat(),
                        resolvedAlignment = align,
                        decisionReason = obj.optString("decisionReason", ""),
                        generatedArtUri = obj.optString("generatedArtUri", "").takeIf { it.isNotBlank() }
                    )
                    loaded.add(event)
                }
                events.clear()
                events.addAll(loaded)
                eventSequenceCounter = (events.maxOfOrNull { it.id } ?: 0L) + 1L
                _hintEventsFlow.value = events.toList()
            } catch (_: Exception) {}
        }
    }
}
