package com.dadeyar.studio.motion.engine

import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionTimeline
import com.dadeyar.studio.timeline.SubtitleTimingEngine
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Pure JSON payload serializer bridging MotionProject + audio-synced MotionTimeline
 * to the offline HTML/CSS/SVG Motion Engine V2 bundle (`assets/motion_v2/engine.html`).
 */
object MotionV2PayloadBuilder {

    fun buildPayloadJson(
        project: MotionProject,
        timeline: MotionTimeline
    ): String {
        val root = buildJsonObject {
            put("title", project.title)
            put("headerLabel", project.headerLabel)
            put("showHeaderPill", project.showHeaderPill)
            put("showCaptions", project.showCaptions)
            put("isLandscape", project.aspectRatio == AspectRatio.LANDSCAPE_16_9)
            put("defaultStyle", project.v2Style.name)
            put("autoMixStyles", project.v2AutoMixStyles)
            put("rawVideoDim", project.rawVideoDim.toDouble())
            put("totalDurationSec", timeline.totalDurationSec.coerceAtLeast(1f).toDouble())
            put(
                "entries",
                buildJsonArray {
                    for (entry in timeline.entries) {
                        val sc = entry.scene
                        val vDur = (entry.voiceEndSec - entry.startSec)
                            .coerceAtLeast(sc.durationSec)
                            .coerceAtLeast(0.8f)
                        val wordCues = SubtitleTimingEngine.buildCompactWordCues(
                            rawCaptions = sc.captions,
                            fallbackNarration = sc.narrationText,
                            sceneDurationSec = vDur,
                            startOffsetSec = sc.voiceStartOffsetSec.coerceAtLeast(0f),
                            endMarginSec = 0.08f,
                            maxWordsPerCue = 5
                        )
                        add(
                            buildJsonObject {
                                put("id", sc.id)
                                put("orderIndex", sc.orderIndex)
                                put("startSec", entry.startSec.toDouble())
                                put("endSec", entry.endSec.toDouble())
                                put("template", sc.template.name)
                                put("headline", sc.headline)
                                put("subheadline", sc.subheadline)
                                put("narration", sc.narrationText)
                                put("highlightWord", sc.highlightWord)
                                put("sfxCue", sc.sfxCue)
                                val styleName = sc.v2Style?.name
                                if (styleName != null) put("v2Style", styleName) else put("v2Style", JsonNull)
                                put("v2Layout", sc.v2Layout.name)
                                put("timeLabel", sc.timeLabel)
                                put(
                                    "cards",
                                    buildJsonArray {
                                        sc.cards.forEach { c ->
                                            add(
                                                buildJsonObject {
                                                    put("title", c.title)
                                                    put("subtitle", c.subtitle)
                                                    put("badge", c.badge)
                                                }
                                            )
                                        }
                                    }
                                )
                                put(
                                    "cues",
                                    buildJsonArray {
                                        wordCues.forEach { cue ->
                                            add(
                                                buildJsonObject {
                                                    put("text", cue.text)
                                                    put("startSec", cue.startSec.toDouble())
                                                    put("endSec", cue.endSec.toDouble())
                                                    put(
                                                        "words",
                                                        buildJsonArray {
                                                            cue.words.forEach { w ->
                                                                add(
                                                                    buildJsonObject {
                                                                        put("text", w.text)
                                                                        put("startSec", w.startSec.toDouble())
                                                                        put("endSec", w.endSec.toDouble())
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        )
                    }
                }
            )
        }
        return root.toString()
    }
}
