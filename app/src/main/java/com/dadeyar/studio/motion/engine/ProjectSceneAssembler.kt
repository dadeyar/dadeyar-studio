package com.dadeyar.studio.motion.engine

import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.SceneTemplate

object ProjectSceneAssembler {

    const val CTA_SCENE_ID = "__comment_cta__"
    const val BRAND_OUTRO_SCENE_ID = "__brand_outro__"

    fun assembleRenderScenes(project: MotionProject, brandOutro: BrandOutroConfig): List<MotionSceneItem> {
        val result = project.scenes.toMutableList()
        val baseCount = result.size

        if (project.commentCta.enabled) {
            val resolved = project.commentCta.resolvedMessage()
            result.add(
                MotionSceneItem(
                    id = CTA_SCENE_ID,
                    orderIndex = baseCount,
                    template = SceneTemplate.COMMENT_KEYWORD_PULSE,
                    headline = project.commentCta.headline.ifBlank { "می‌خوای لینک و آموزشش رو بفرستم؟" },
                    subheadline = project.commentCta.keyword.trim().ifBlank { "ربات" },
                    narrationText = resolved,
                    captions = listOf(resolved),
                    audioFileName = project.commentCta.audioFileName,
                    durationSec = project.commentCta.durationSec.coerceIn(2.5f, 12.0f)
                )
            )
        }

        if (brandOutro.enabled) {
            val tagCap = brandOutro.tagline.trim().takeIf { it.isNotEmpty() }?.let { listOf(it) } ?: emptyList()
            result.add(
                MotionSceneItem(
                    id = BRAND_OUTRO_SCENE_ID,
                    orderIndex = result.size,
                    template = SceneTemplate.OUTRO_BRAND_SIGN_OFF,
                    headline = brandOutro.brandTitle.ifBlank { "راهکار های داده یار" },
                    subheadline = brandOutro.pageHandle.ifBlank { "www.dadeyarsolutions.ir" },
                    narrationText = brandOutro.voiceText,
                    captions = tagCap,
                    durationSec = brandOutro.durationSec.coerceIn(2.0f, 10.0f)
                )
            )
        }

        return result
    }
}
