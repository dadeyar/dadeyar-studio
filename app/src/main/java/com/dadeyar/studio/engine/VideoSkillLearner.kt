package com.dadeyar.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.data.VoiceMood
import com.dadeyar.studio.motion.model.CommentCtaConfig
import com.dadeyar.studio.motion.model.CustomMusicRecipe
import com.dadeyar.studio.motion.model.CustomThemeSpec
import com.dadeyar.studio.motion.model.LearnedVideoSkill
import com.dadeyar.studio.motion.model.MotionBackgroundPattern
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionEasingStyle
import com.dadeyar.studio.motion.model.MotionEntranceDirection
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.MotionShapeMotif
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.motion.model.SkillMotionProfile
import com.dadeyar.studio.motion.model.SkillTemplateBlueprint
import com.dadeyar.studio.motion.model.SkillTemplateSlot
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.StudioAiWorkflows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Extracts visual palette, framing/cuts, audio tempo/energy, speech transcript, and scene
 * structure from a user-supplied video/motion graphic, producing a dual-part [LearnedVideoSkill]:
 * 1) Theme ([CustomThemeSpec] + [CustomMusicRecipe])
 * 2) Template Blueprint ([SkillTemplateBlueprint])
 */
class VideoSkillLearner(
    private val aiService: AiProviderService,
    private val workflows: StudioAiWorkflows = StudioAiWorkflows(aiService)
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    data class PixelPaletteStats(
        val width: Int,
        val height: Int,
        val durationSec: Float,
        val aspectRatio: AspectRatio,
        val isLight: Boolean,
        val bgTop: Long,
        val bgMid: Long,
        val bgBottom: Long,
        val accentPrimary: Long,
        val accentSecondary: Long,
        val cardBg: Long,
        val textPrimary: Long,
        val textSecondary: Long,
        val cutDynamicsScore: Float,
        val motionFlowScore: Float = cutDynamicsScore
    )

    suspend fun learnSkillFromVideo(
        context: Context,
        videoUri: Uri,
        videoDisplayName: String,
        customSkillName: String,
        settings: AppSettings,
        workDir: File,
        persistSourceVideoTo: File? = null,
        persistAudioMusicTo: File? = null,
        persistVisualBadgeTo: File? = null,
        onProgress: (Float, String) -> Unit
    ): Result<LearnedVideoSkill> = withContext(Dispatchers.IO) {
        workDir.mkdirs()
        val tempVid = File(workDir, "skill_src_${System.currentTimeMillis()}.mp4")
        val tempWav = File(workDir, "skill_aud_${System.currentTimeMillis()}.wav")
        try {
            onProgress(0.08f, "کپی و بررسی مشخصات ویدئوی نمونه...")
            ProductImageEnhancer.copyUriToFile(context, videoUri, tempVid).getOrElse {
                return@withContext Result.failure(IllegalArgumentException("خواندن فایل ویدئوی نمونه ناموفق بود."))
            }
            if (persistSourceVideoTo != null && tempVid.exists() && tempVid.length() > 0L) {
                runCatching {
                    persistSourceVideoTo.parentFile?.mkdirs()
                    tempVid.copyTo(persistSourceVideoTo, overwrite = true)
                }
            }

            onProgress(0.22f, "استخراج ۷ فریم کلیدی، تحلیل حرکت، اشکال و پالت رنگی...")
            val (frameParts, stats) = extractFramesAndStats(tempVid, saveRepresentativeBadgeTo = persistVisualBadgeTo)

            onProgress(0.45f, "جداسازی و کپی موسیقی و تحلیل ریتم صوت...")
            var audioRmsSummary = "بدون صوت فعال یا ویدئوی صامت"
            var estimatedBpm = 104.0
            var transcript = ""
            var copiedRealMusicFile: File? = null
            val decRes = AudioDecoder.decodeFileToMono44100Wav(tempVid, tempWav)
            if (decRes.isSuccess && tempWav.exists() && tempWav.length() > 44) {
                val wavStats = WavUtils.analyzeWavAudio(tempWav)
                if (wavStats != null && wavStats.isAudible) {
                    if (persistAudioMusicTo != null) {
                        runCatching {
                            persistAudioMusicTo.parentFile?.mkdirs()
                            tempWav.copyTo(persistAudioMusicTo, overwrite = true)
                            if (persistAudioMusicTo.exists() && persistAudioMusicTo.length() > 128L) {
                                copiedRealMusicFile = persistAudioMusicTo
                            }
                        }
                    }
                    val energyLabel = when {
                        wavStats.rms > 4200 -> "پرانرژی و کوبنده"
                        wavStats.rms > 1600 -> "متعادل و شفاف"
                        else -> "آرام و ملایم"
                    }
                    estimatedBpm = when {
                        wavStats.rms > 4200 && wavStats.activeRatio > 0.6 -> 118.0
                        wavStats.rms < 1500 -> 84.0
                        else -> 102.0
                    }
                    audioRmsSummary = "انرژی صوت: $energyLabel (${wavStats.durationSec.roundToInt()}ثانیه، تراکم ${(wavStats.activeRatio * 100).roundToInt()}%)" +
                        if (copiedRealMusicFile != null) " • موسیقی کپی‌شده در مخزن ✅" else ""
                    if (settings.aiApiKey.isNotBlank()) {
                        onProgress(0.58f, "تبدیل گفتار ویدئوی نمونه به متن برای تحلیل سبک روایت...")
                        transcript = workflows.transcribeAudio(
                            settings = settings,
                            wavFile16k = tempWav,
                            addPersianDiacritics = false
                        ).getOrDefault("")
                    }
                }
            }

            val skillNameBase = customSkillName.trim().ifBlank {
                videoDisplayName.substringBeforeLast('.').ifBlank { "مهارت استخراج‌شده" }
            }

            val baseSkill = if (settings.aiApiKey.isBlank() || frameParts.isEmpty()) {
                onProgress(0.86f, "ساخت مهارت با موتور تحلیل آفلاین حرکت، اشکال و صوت...")
                buildOfflineFallbackSkill(
                    skillName = skillNameBase,
                    videoName = videoDisplayName,
                    stats = stats,
                    audioSummary = audioRmsSummary,
                    transcript = transcript,
                    bpm = estimatedBpm
                )
            } else {
                onProgress(0.76f, "در حال یادگیری عمیق انیمیشن، هویت بصری، اشکال و تم با AI...")
                val prompt = buildSkillLearningPrompt(
                    skillName = skillNameBase,
                    videoName = videoDisplayName,
                    stats = stats,
                    audioSummary = audioRmsSummary,
                    transcript = transcript,
                    estimatedBpm = estimatedBpm
                )
                val aiRes = aiService.generateMultimodalParts(
                    settings = settings,
                    prompt = prompt,
                    mediaParts = frameParts,
                    temperature = 0.25f
                )

                onProgress(0.92f, "ساختاردهی تم، قالب، پروفایل انیمیشن و موسیقی...")
                aiRes.fold(
                    onSuccess = { raw ->
                        parseAiLearnedSkill(
                            rawJson = raw,
                            fallbackSkillName = skillNameBase,
                            videoName = videoDisplayName,
                            stats = stats,
                            audioSummary = audioRmsSummary,
                            transcript = transcript,
                            estimatedBpm = estimatedBpm
                        )
                    },
                    onFailure = {
                        buildOfflineFallbackSkill(
                            skillName = skillNameBase,
                            videoName = videoDisplayName,
                            stats = stats,
                            audioSummary = audioRmsSummary,
                            transcript = transcript,
                            bpm = estimatedBpm
                        )
                    }
                )
            }

            val savedVideoPath = persistSourceVideoTo
                ?.takeIf { it.exists() && it.length() > 0L }
                ?.absolutePath
                .orEmpty()
            val savedEmblemPath = persistVisualBadgeTo
                ?.takeIf { it.exists() && it.length() > 64L }
                ?.absolutePath
                .orEmpty()
            val updatedMusic = baseSkill.musicRecipe?.let { mr ->
                if (copiedRealMusicFile != null) {
                    mr.copy(
                        id = persistAudioMusicTo?.nameWithoutExtension ?: mr.id,
                        titleFa = "موسیقی استخراج‌شده از «${baseSkill.nameFa}»",
                        moodTagFa = "کپی مستقیم صوت ویدئو",
                        wavFilePath = copiedRealMusicFile!!.absolutePath,
                        isCopiedFromVideo = true
                    )
                } else {
                    mr
                }
            }
            val syncedMotionProfile = (baseSkill.themeSpec.motionProfile
                ?: baseSkill.templateBlueprint.motionProfile
                ?: SkillMotionProfile()).copy(extractedEmblemPath = savedEmblemPath)

            val finalSkill = baseSkill.copy(
                sourceVideoLocalPath = savedVideoPath,
                musicRecipe = updatedMusic,
                themeSpec = baseSkill.themeSpec.copy(motionProfile = syncedMotionProfile),
                templateBlueprint = baseSkill.templateBlueprint.copy(motionProfile = syncedMotionProfile)
            )
            onProgress(1.0f, "مهارت عمیق + انیمیشن + موسیقی با موفقیت ذخیره شد ✅")
            Result.success(finalSkill)
        } finally {
            tempVid.delete()
            tempWav.delete()
        }
    }

    private fun extractFramesAndStats(
        videoFile: File,
        saveRepresentativeBadgeTo: File? = null
    ): Pair<List<Pair<String, String>>, PixelPaletteStats> {
        val mmr = MediaMetadataRetriever()
        var width = 1080
        var height = 1920
        var durMs = 8000L
        val frames = mutableListOf<Bitmap>()
        val encoded = mutableListOf<Pair<String, String>>()
        try {
            mmr.setDataSource(videoFile.absolutePath)
            width = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()?.coerceAtLeast(1) ?: 1080
            height = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()?.coerceAtLeast(1) ?: 1920
            val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rot == 90 || rot == 270) {
                val tmp = width; width = height; height = tmp
            }
            durMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.coerceAtLeast(1000L) ?: 8000L

            val marks = listOf(0.06f, 0.20f, 0.34f, 0.48f, 0.62f, 0.78f, 0.90f)
            marks.forEach { frac ->
                val bmp = mmr.getFrameAtTime((durMs * frac).toLong() * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (bmp != null) {
                    val scaled = scaleBitmapMax(bmp, 480)
                    frames.add(scaled)
                    val baos = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 76, baos)
                    encoded.add("image/jpeg" to Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP))
                    if (scaled !== bmp) bmp.recycle()
                }
            }
            if (saveRepresentativeBadgeTo != null && frames.isNotEmpty()) {
                runCatching {
                    val rep = frames[frames.size / 2]
                    val emblem = scaleBitmapMax(rep, 220)
                    saveRepresentativeBadgeTo.parentFile?.mkdirs()
                    FileOutputStream(saveRepresentativeBadgeTo).use { fos ->
                        emblem.compress(Bitmap.CompressFormat.PNG, 92, fos)
                    }
                    if (emblem !== rep) emblem.recycle()
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { mmr.release() }
        }

        val stats = analyzePixelColorsAndMotion(frames, width, height, durMs / 1000f)
        frames.forEach { it.recycle() }
        return encoded to stats
    }

    private fun scaleBitmapMax(bmp: Bitmap, maxDim: Int): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val longest = maxOf(w, h)
        if (longest <= maxDim) return bmp
        val s = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(bmp, (w * s).roundToInt().coerceAtLeast(1), (h * s).roundToInt().coerceAtLeast(1), true)
    }

    private fun analyzePixelColorsAndMotion(
        frames: List<Bitmap>,
        width: Int,
        height: Int,
        durationSec: Float
    ): PixelPaletteStats {
        val ratio = if (width > height) AspectRatio.LANDSCAPE_16_9 else AspectRatio.PORTRAIT_9_16
        if (frames.isEmpty()) {
            return PixelPaletteStats(
                width = width, height = height, durationSec = durationSec, aspectRatio = ratio,
                isLight = false, bgTop = 0xFF10182F, bgMid = 0xFF090F20, bgBottom = 0xFF040711,
                accentPrimary = 0xFF22D3EE, accentSecondary = 0xFFF472B6, cardBg = 0xDC0F172A,
                textPrimary = 0xFFFFFFFF, textSecondary = 0xFFCBD5E1, cutDynamicsScore = 0.5f
            )
        }

        var sumR = 0L; var sumG = 0L; var sumB = 0L; var count = 0L
        var bestAccent1 = 0xFF22D3EE.toInt(); var bestSat1 = -1f
        var bestAccent2 = 0xFFF472B6.toInt(); var bestSat2 = -1f
        val hsv = FloatArray(3)
        val frameAvgs = mutableListOf<Int>()

        frames.forEach { bmp ->
            var fR = 0L; var fG = 0L; var fB = 0L; var fN = 0L
            val stepX = (bmp.width / 24).coerceAtLeast(1)
            val stepY = (bmp.height / 24).coerceAtLeast(1)
            var y = 0
            while (y < bmp.height) {
                var x = 0
                while (x < bmp.width) {
                    val c = bmp.getPixel(x, y)
                    val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)
                    sumR += r; sumG += g; sumB += b; count++
                    fR += r; fG += g; fB += b; fN++
                    Color.RGBToHSV(r, g, b, hsv)
                    val satScore = hsv[1] * (if (hsv[2] in 0.25f..0.95f) 1f else 0.3f)
                    if (satScore > bestSat1) {
                        bestSat2 = bestSat1
                        bestAccent2 = bestAccent1
                        bestSat1 = satScore
                        bestAccent1 = c
                    } else if (satScore > bestSat2 && abs(Color.red(c) - Color.red(bestAccent1)) + abs(Color.green(c) - Color.green(bestAccent1)) > 75) {
                        bestSat2 = satScore
                        bestAccent2 = c
                    }
                    x += stepX
                }
                y += stepY
            }
            if (fN > 0) frameAvgs.add(((fR / fN + fG / fN + fB / fN) / 3).toInt())
        }

        val avgR = (sumR / count.coerceAtLeast(1)).toInt()
        val avgG = (sumG / count.coerceAtLeast(1)).toInt()
        val avgB = (sumB / count.coerceAtLeast(1)).toInt()
        val avgLum = (0.299f * avgR + 0.587f * avgG + 0.114f * avgB) / 255f
        val isLight = avgLum > 0.56f

        val bgMidColor = Color.rgb(
            if (isLight) (avgR * 0.35f + 245 * 0.65f).toInt() else (avgR * 0.35f + 10).toInt().coerceIn(5, 38),
            if (isLight) (avgG * 0.35f + 245 * 0.65f).toInt() else (avgG * 0.35f + 14).toInt().coerceIn(8, 42),
            if (isLight) (avgB * 0.35f + 245 * 0.65f).toInt() else (avgB * 0.35f + 24).toInt().coerceIn(14, 58)
        )
        val bgTopColor = Color.rgb(
            (Color.red(bgMidColor) * (if (isLight) 1.03f else 1.25f)).toInt().coerceIn(0, 255),
            (Color.green(bgMidColor) * (if (isLight) 1.03f else 1.25f)).toInt().coerceIn(0, 255),
            (Color.blue(bgMidColor) * (if (isLight) 1.03f else 1.25f)).toInt().coerceIn(0, 255)
        )
        val bgBottomColor = Color.rgb(
            (Color.red(bgMidColor) * (if (isLight) 0.92f else 0.65f)).toInt().coerceIn(0, 255),
            (Color.green(bgMidColor) * (if (isLight) 0.92f else 0.65f)).toInt().coerceIn(0, 255),
            (Color.blue(bgMidColor) * (if (isLight) 0.92f else 0.65f)).toInt().coerceIn(0, 255)
        )

        val diffSum = frameAvgs.zipWithNext { a, b -> abs(a - b) }.sum()
        val cutDynamics = (diffSum / (frameAvgs.size.coerceAtLeast(1) * 34f)).coerceIn(0f, 1f)
        // Compute spatial pixel change between adjacent keyframes to capture smooth motion as well as hard cuts
        val motionFlow = if (frames.size >= 2) {
            var deltaAccum = 0L
            var deltaCount = 0L
            for (k in 0 until frames.lastIndex) {
                val a = frames[k]
                val b = frames[k + 1]
                val sw = minOf(a.width, b.width)
                val sh = minOf(a.height, b.height)
                val sx = (sw / 16).coerceAtLeast(1)
                val sy = (sh / 16).coerceAtLeast(1)
                var yy = 0
                while (yy < sh) {
                    var xx = 0
                    while (xx < sw) {
                        val ca = a.getPixel(xx, yy)
                        val cb = b.getPixel(xx, yy)
                        deltaAccum += abs(Color.red(ca) - Color.red(cb)) +
                            abs(Color.green(ca) - Color.green(cb)) +
                            abs(Color.blue(ca) - Color.blue(cb))
                        deltaCount++
                        xx += sx
                    }
                    yy += sy
                }
            }
            val meanDelta = deltaAccum.toFloat() / deltaCount.coerceAtLeast(1).toFloat()
            (meanDelta / 160f).coerceIn(0.05f, 1f)
        } else {
            cutDynamics
        }

        return PixelPaletteStats(
            width = width,
            height = height,
            durationSec = durationSec.coerceAtLeast(3f),
            aspectRatio = ratio,
            isLight = isLight,
            bgTop = 0xFF000000L or (bgTopColor.toLong() and 0xFFFFFFL),
            bgMid = 0xFF000000L or (bgMidColor.toLong() and 0xFFFFFFL),
            bgBottom = 0xFF000000L or (bgBottomColor.toLong() and 0xFFFFFFL),
            accentPrimary = if (bestSat1 > 0.25f) (0xFF000000L or (bestAccent1.toLong() and 0xFFFFFFL)) else 0xFF22D3EEL,
            accentSecondary = if (bestSat2 > 0.2f) (0xFF000000L or (bestAccent2.toLong() and 0xFFFFFFL)) else 0xFFF472B6L,
            cardBg = if (isLight) 0xF2FFFFFFL else 0xDC0F172AL,
            textPrimary = if (isLight) 0xFF0F172AL else 0xFFFFFFFFL,
            textSecondary = if (isLight) 0xFF475569L else 0xFFCBD5E1L,
            cutDynamicsScore = cutDynamics,
            motionFlowScore = motionFlow
        )
    }

    private fun buildSkillLearningPrompt(
        skillName: String,
        videoName: String,
        stats: PixelPaletteStats,
        audioSummary: String,
        transcript: String,
        estimatedBpm: Double
    ): String {
        val tplList = SceneTemplate.entries.joinToString(", ") { it.name }
        val patList = MotionBackgroundPattern.entries.joinToString(", ") { it.name }
        val trList = SceneTransitionStyle.entries.joinToString(", ") { it.name }
        val bgmList = MotionBgmStyle.entries.joinToString(", ") { it.name }
        val bgHex = "#" + (stats.bgMid and 0xFFFFFFL).toString(16).padStart(6, '0')
        val ac1Hex = "#" + (stats.accentPrimary and 0xFFFFFFL).toString(16).padStart(6, '0')
        val ac2Hex = "#" + (stats.accentSecondary and 0xFFFFFFL).toString(16).padStart(6, '0')

        return """
            You are a Senior Motion Graphics Director & Style Architect. Analyze the video frames + metadata below and extract a reusable **Skill** cleanly separated into TWO distinct parts:
            1) THEME (`themeSpec`): visual look, colors, background pattern, typography/subtitle aesthetic, audio/voice mood & music energy.
            2) TEMPLATE (`templateBlueprint`): structural flow, scene roles, mapping each scene to our native `SceneTemplate` enum, transitions, and pacing duration.

            Metadata measured locally from video "$videoName" (skill name "$skillName"):
            - Resolution: ${stats.width}x${stats.height} (${stats.aspectRatio.name}), duration: ${"%.1f".format(stats.durationSec)}s
            - Pixel palette detected: bg=$bgHex, accent1=$ac1Hex, accent2=$ac2Hex, isLight=${stats.isLight}, cutDynamics=${"%.2f".format(stats.cutDynamicsScore)}, motionFlow=${"%.2f".format(stats.motionFlowScore)}
            - Audio metrics: $audioSummary (approx BPM: ${estimatedBpm.roundToInt()})
            - Spoken transcript excerpt: ${transcript.take(600).ifBlank { "(none detected)" }}

            Output ONLY valid JSON matching this exact schema (pay close attention to animation physics, shapes, motion logic, and character/subject identity in frames):
            {
              "nameFa": "نام فارسی گویا برای مهارت",
              "sourceSummaryFa": "خلاصه دو خطی از حس‌وحال، تدوین، رنگ‌بندی و نوع ویدئوی نمونه",
              "visualAnalysisFa": "تحلیل تایپوگرافی، نور، قاب‌بندی، زیرنویس و حرکت دوربین",
              "audioMusicAnalysisFa": "تحلیل ریتم صداگذاری، تمپو، انرژی و موسیقی پس‌زمینه",
              "motionProfile": {
                "easingStyle": "SMOOTH_CINEMATIC | SNAP_BOUNCE | SPRING_POP | LINEAR_TECH",
                "entranceDirection": "BOTTOM_RISE | RIGHT_SLIDE | LEFT_SLIDE | CENTER_ZOOM",
                "shapeMotif": "ROUNDED_GLASS | HEXAGON_TECH | NEON_RINGS | EDITORIAL_LINES",
                "kineticTempo": 1.05,
                "cornerRadiusPx": 26,
                "identityDescriptionFa": "هویت شخصیت، کاراکتر، سبک مجری یا محصول محوری دیده‌شده در فریم‌ها",
                "visualElementsFa": "اشکال، آیکون‌ها، لیبل‌ها، افکت نور و المان‌های بصری تکرارشونده",
                "presentationLogicFa": "منطق ارائه مطلب و ساختار تدوین از قلاب تا نتیجه‌گیری",
                "animationNotesFa": "توضیح دقیق حس حرکت، شتاب ورود/خروج و جنس انیمیشن اجزا"
              },
              "themeSpec": {
                "titleFa": "نام تم (مثلاً تم سینمایی گرم یا نئون پرشتاب)",
                "styleBadgeFa": "برچسب کوتاه ۲ کلمه‌ای تم",
                "bgTopHex": "#RRGGBB",
                "bgMidHex": "#RRGGBB",
                "bgBottomHex": "#RRGGBB",
                "accentPrimaryHex": "#RRGGBB",
                "accentSecondaryHex": "#RRGGBB",
                "isLight": false,
                "pattern": "one enum from [$patList]",
                "subtitleStyleTagFa": "سبک زیرنویس (مثلاً بولد کپسولی وسط پایین)",
                "typographyNoteFa": "نکته تایپوگرافی و سلسله‌مراتب فونت",
                "colorSummaryFa": "خلاصه هارمونی رنگی تم"
              },
              "templateBlueprint": {
                "nameFa": "نام قالب ساختاری (مثلاً قالب قلاب ۳ ثانیه‌ای + مقایسه + CTA)",
                "pacingSummaryFa": "شرح ریتم و ساختار برش سکانس‌ها",
                "transitionStyle": "one enum from [$trList]",
                "preferredSubtitleStyleFa": "تنظیم زیرنویس ویدئو",
                "preferredVoiceGender": "FEMALE | MALE",
                "preferredMood": "LUXURY | EXCITED | FRIENDLY | OFFICIAL",
                "preferredBgmStyle": "one enum from [$bgmList]",
                "avgShotDurationSec": 4.5,
                "slots": [
                  {
                    "roleNameFa": "نقش سکانس (مثلاً قلاب آغازین، معرفی مزیت، اثبات/آمار، جمع‌بندی)",
                    "template": "exact enum from [$tplList]",
                    "headlineHintFa": "الگوی تیتر پیشنهادی فارسی",
                    "subheadlineHintFa": "الگوی زیرتیتر",
                    "narrationPacingHintFa": "لحن و طول جمله فارسی مناسب این اسلات",
                    "recommendedDurationSec": 4.5,
                    "subtitlePlacementTag": "پایین مرکز"
                  }
                ]
              },
              "musicRecipe": {
                "titleFa": "نام موسیقی اختصاصی الهام‌گرفته از ویدئو",
                "moodTagFa": "حال‌وهوای موسیقی",
                "scaleName": "Minor | Major | Hijaz | Dorian",
                "bpm": 108,
                "drumEnergy": 0.22,
                "padWarmth": 0.24
              }
            }
            Produce 4 to 6 structured slots in `templateBlueprint.slots`. Keep all Persian descriptions strictly fluent Iranian Tehrani Persian with zero Arabic harakat clutter.
        """.trimIndent()
    }

    private fun parseAiLearnedSkill(
        rawJson: String,
        fallbackSkillName: String,
        videoName: String,
        stats: PixelPaletteStats,
        audioSummary: String,
        transcript: String,
        estimatedBpm: Double
    ): LearnedVideoSkill {
        val fallback = buildOfflineFallbackSkill(fallbackSkillName, videoName, stats, audioSummary, transcript, estimatedBpm)
        return runCatching {
            val cleaned = extractJsonObject(rawJson)
            val root = json.parseToJsonElement(cleaned).jsonObject

            val tObj = root["themeSpec"]?.jsonObject
            val isLight = tObj?.get("isLight")?.jsonPrimitive?.booleanOrNull ?: stats.isLight
            val bgTop = parseHexLong(tObj?.get("bgTopHex")?.jsonPrimitive?.contentOrNull) ?: stats.bgTop
            val bgMid = parseHexLong(tObj?.get("bgMidHex")?.jsonPrimitive?.contentOrNull) ?: stats.bgMid
            val bgBottom = parseHexLong(tObj?.get("bgBottomHex")?.jsonPrimitive?.contentOrNull) ?: stats.bgBottom
            val ac1 = parseHexLong(tObj?.get("accentPrimaryHex")?.jsonPrimitive?.contentOrNull) ?: stats.accentPrimary
            val ac2 = parseHexLong(tObj?.get("accentSecondaryHex")?.jsonPrimitive?.contentOrNull) ?: stats.accentSecondary
            val pattern = runCatching {
                MotionBackgroundPattern.valueOf(tObj?.get("pattern")?.jsonPrimitive?.contentOrNull.orEmpty().trim().uppercase())
            }.getOrDefault(if (isLight) MotionBackgroundPattern.MINIMAL_CLEAN else MotionBackgroundPattern.CYBER_GRID)

            val mProfileObj = root["motionProfile"]?.jsonObject
            val fbProfile = fallback.themeSpec.motionProfile ?: SkillMotionProfile()
            val motionProfile = SkillMotionProfile(
                easingStyle = runCatching {
                    MotionEasingStyle.valueOf(mProfileObj?.get("easingStyle")?.jsonPrimitive?.contentOrNull.orEmpty().trim().uppercase())
                }.getOrDefault(fbProfile.easingStyle),
                entranceDirection = runCatching {
                    MotionEntranceDirection.valueOf(mProfileObj?.get("entranceDirection")?.jsonPrimitive?.contentOrNull.orEmpty().trim().uppercase())
                }.getOrDefault(fbProfile.entranceDirection),
                shapeMotif = runCatching {
                    MotionShapeMotif.valueOf(mProfileObj?.get("shapeMotif")?.jsonPrimitive?.contentOrNull.orEmpty().trim().uppercase())
                }.getOrDefault(fbProfile.shapeMotif),
                kineticTempo = mProfileObj?.get("kineticTempo")?.jsonPrimitive?.floatOrNull?.coerceIn(0.65f, 1.45f)
                    ?: fbProfile.kineticTempo,
                cornerRadiusPx = mProfileObj?.get("cornerRadiusPx")?.jsonPrimitive?.floatOrNull?.coerceIn(8f, 44f)
                    ?: fbProfile.cornerRadiusPx,
                identityDescriptionFa = mProfileObj?.get("identityDescriptionFa")?.jsonPrimitive?.contentOrNull?.ifBlank { null }
                    ?: fbProfile.identityDescriptionFa,
                visualElementsFa = mProfileObj?.get("visualElementsFa")?.jsonPrimitive?.contentOrNull?.ifBlank { null }
                    ?: fbProfile.visualElementsFa,
                presentationLogicFa = mProfileObj?.get("presentationLogicFa")?.jsonPrimitive?.contentOrNull?.ifBlank { null }
                    ?: fbProfile.presentationLogicFa,
                animationNotesFa = mProfileObj?.get("animationNotesFa")?.jsonPrimitive?.contentOrNull?.ifBlank { null }
                    ?: fbProfile.animationNotesFa
            )

            val themeSpec = CustomThemeSpec(
                titleFa = tObj?.get("titleFa")?.jsonPrimitive?.contentOrNull?.ifBlank { null }
                    ?: "تم $fallbackSkillName",
                styleBadgeFa = tObj?.get("styleBadgeFa")?.jsonPrimitive?.contentOrNull?.ifBlank { null }
                    ?: (if (isLight) "روشن الهام‌گرفته" else "سینمایی الهام‌گرفته"),
                bgTop = bgTop,
                bgMid = bgMid,
                bgBottom = bgBottom,
                orb1 = ac1,
                orb2 = ac2,
                accentPrimary = ac1,
                accentSecondary = ac2,
                cardBg = if (isLight) 0xF4FFFFFFL else 0xDC0F172AL,
                textPrimary = if (isLight) 0xFF0F172AL else 0xFFFFFFFFL,
                textSecondary = if (isLight) 0xFF475569L else 0xFFCBD5E1L,
                isLight = isLight,
                pattern = pattern,
                subtitleStyleTagFa = tObj?.get("subtitleStyleTagFa")?.jsonPrimitive?.contentOrNull ?: "کادر زیرنویس خوانا",
                typographyNoteFa = tObj?.get("typographyNoteFa")?.jsonPrimitive?.contentOrNull ?: "تیتر درشت و متمایز فارسی",
                colorSummaryFa = tObj?.get("colorSummaryFa")?.jsonPrimitive?.contentOrNull ?: "",
                motionProfile = motionProfile
            )

            val bObj = root["templateBlueprint"]?.jsonObject
            val slots = bObj?.get("slots")?.jsonArray?.mapIndexedNotNull { idx, elem ->
                val o = elem.jsonObject
                val tpl = runCatching {
                    SceneTemplate.valueOf(o["template"]?.jsonPrimitive?.contentOrNull.orEmpty().trim().uppercase())
                }.getOrDefault(SceneTemplate.HERO_LOGO)
                SkillTemplateSlot(
                    orderIndex = idx,
                    roleNameFa = o["roleNameFa"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: "بخش ${idx + 1}",
                    template = tpl,
                    headlineHintFa = o["headlineHintFa"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    subheadlineHintFa = o["subheadlineHintFa"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    narrationPacingHintFa = o["narrationPacingHintFa"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    recommendedDurationSec = o["recommendedDurationSec"]?.jsonPrimitive?.floatOrNull?.coerceIn(2.5f, 16f) ?: 4.5f,
                    subtitlePlacementTag = o["subtitlePlacementTag"]?.jsonPrimitive?.contentOrNull ?: "پایین مرکز"
                )
            }.orEmpty().ifEmpty { fallback.templateBlueprint.slots }

            val transition = runCatching {
                SceneTransitionStyle.valueOf(bObj?.get("transitionStyle")?.jsonPrimitive?.contentOrNull.orEmpty().trim().uppercase())
            }.getOrDefault(fallback.templateBlueprint.transitionStyle)
            val voiceGender = runCatching {
                VoiceGender.valueOf(bObj?.get("preferredVoiceGender")?.jsonPrimitive?.contentOrNull.orEmpty().trim().uppercase())
            }.getOrDefault(VoiceGender.FEMALE)
            val mood = runCatching {
                VoiceMood.valueOf(bObj?.get("preferredMood")?.jsonPrimitive?.contentOrNull.orEmpty().trim().uppercase())
            }.getOrDefault(VoiceMood.EXCITED)
            val bgm = runCatching {
                MotionBgmStyle.valueOf(bObj?.get("preferredBgmStyle")?.jsonPrimitive?.contentOrNull.orEmpty().trim().uppercase())
            }.getOrDefault(MotionBgmStyle.UPBEAT_REELS)

            val blueprint = SkillTemplateBlueprint(
                nameFa = bObj?.get("nameFa")?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: "قالب $fallbackSkillName",
                pacingSummaryFa = bObj?.get("pacingSummaryFa")?.jsonPrimitive?.contentOrNull ?: fallback.templateBlueprint.pacingSummaryFa,
                transitionStyle = transition,
                aspectRatio = stats.aspectRatio,
                preferredSubtitleStyleFa = bObj?.get("preferredSubtitleStyleFa")?.jsonPrimitive?.contentOrNull ?: "زیرنویس ریتمیک دوخطی",
                preferredVoiceGender = voiceGender,
                preferredMood = mood,
                preferredBgmStyle = bgm,
                avgShotDurationSec = bObj?.get("avgShotDurationSec")?.jsonPrimitive?.floatOrNull?.coerceIn(2.5f, 15f)
                    ?: (slots.map { it.recommendedDurationSec }.average().toFloat().takeIf { !it.isNaN() } ?: 4.5f),
                motionProfile = motionProfile,
                slots = slots
            )

            val mObj = root["musicRecipe"]?.jsonObject
            val musicBpm = mObj?.get("bpm")?.jsonPrimitive?.doubleOrNull?.coerceIn(60.0, 150.0) ?: estimatedBpm
            val scale = mObj?.get("scaleName")?.jsonPrimitive?.contentOrNull ?: "Minor"
            val chordsAndArps = defaultChordsAndArpForScale(scale)
            val musicRecipe = CustomMusicRecipe(
                titleFa = mObj?.get("titleFa")?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: "موسیقی الهام‌گرفته از $fallbackSkillName",
                moodTagFa = mObj?.get("moodTagFa")?.jsonPrimitive?.contentOrNull ?: mood.titleFa,
                scaleName = scale,
                bpm = musicBpm,
                chordFrequencies = chordsAndArps.first,
                arpFrequencies = chordsAndArps.second,
                drumEnergy = mObj?.get("drumEnergy")?.jsonPrimitive?.floatOrNull?.coerceIn(0f, 0.38f) ?: 0.20f,
                padWarmth = mObj?.get("padWarmth")?.jsonPrimitive?.floatOrNull?.coerceIn(0.08f, 0.40f) ?: 0.24f
            )

            LearnedVideoSkill(
                nameFa = root["nameFa"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: fallbackSkillName,
                sourceVideoName = videoName,
                sourceSummaryFa = root["sourceSummaryFa"]?.jsonPrimitive?.contentOrNull ?: fallback.sourceSummaryFa,
                visualAnalysisFa = root["visualAnalysisFa"]?.jsonPrimitive?.contentOrNull ?: fallback.visualAnalysisFa,
                audioMusicAnalysisFa = root["audioMusicAnalysisFa"]?.jsonPrimitive?.contentOrNull ?: audioSummary,
                themeSpec = themeSpec,
                templateBlueprint = blueprint,
                musicRecipe = musicRecipe
            )
        }.getOrDefault(fallback)
    }

    private fun buildOfflineFallbackSkill(
        skillName: String,
        videoName: String,
        stats: PixelPaletteStats,
        audioSummary: String,
        transcript: String,
        bpm: Double
    ): LearnedVideoSkill {
        val pattern = when {
            stats.isLight && stats.cutDynamicsScore > 0.6f -> MotionBackgroundPattern.AQUA_DOTS
            stats.isLight -> MotionBackgroundPattern.EDITORIAL_FRAME
            stats.cutDynamicsScore > 0.6f -> MotionBackgroundPattern.CYBER_GRID
            else -> MotionBackgroundPattern.CINEMA_SPOTLIGHT
        }
        val motionScore = (stats.cutDynamicsScore * 0.55f + stats.motionFlowScore * 0.45f).coerceIn(0f, 1f)
        val easing = when {
            motionScore > 0.65f -> MotionEasingStyle.SPRING_POP
            motionScore > 0.42f -> MotionEasingStyle.SNAP_BOUNCE
            stats.isLight -> MotionEasingStyle.SMOOTH_CINEMATIC
            else -> MotionEasingStyle.LINEAR_TECH
        }
        val entrance = when {
            stats.aspectRatio == AspectRatio.PORTRAIT_9_16 && motionScore > 0.5f -> MotionEntranceDirection.BOTTOM_RISE
            stats.isLight -> MotionEntranceDirection.RIGHT_SLIDE
            motionScore > 0.6f -> MotionEntranceDirection.CENTER_ZOOM
            else -> MotionEntranceDirection.LEFT_SLIDE
        }
        val shapeMotif = when (pattern) {
            MotionBackgroundPattern.CYBER_GRID -> MotionShapeMotif.HEXAGON_TECH
            MotionBackgroundPattern.CINEMA_SPOTLIGHT -> MotionShapeMotif.NEON_RINGS
            MotionBackgroundPattern.EDITORIAL_FRAME -> MotionShapeMotif.EDITORIAL_LINES
            else -> MotionShapeMotif.ROUNDED_GLASS
        }
        val offlineMotionProfile = SkillMotionProfile(
            easingStyle = easing,
            entranceDirection = entrance,
            shapeMotif = shapeMotif,
            kineticTempo = (0.85f + motionScore * 0.45f).coerceIn(0.8f, 1.32f),
            cornerRadiusPx = if (shapeMotif == MotionShapeMotif.HEXAGON_TECH) 14f else 28f,
            identityDescriptionFa = "هویت بصری استخراج‌شده از ویدئوی «$videoName» (پالت ${if (stats.isLight) "روشن" else "تیره"} و قاب ${stats.aspectRatio.labelFa})",
            visualElementsFa = "ترکیب ${shapeMotif.titleFa} همراه با پالت رنگ اکسان و کارت‌های برجسته",
            presentationLogicFa = "شروع با قلاب پرشتاب، سپس معرفی هویت، نمایش مزیت‌های کلیدی و جمع‌بندی",
            animationNotesFa = "منحنی ${easing.titleFa} با ${entrance.titleFa} و تمپوی ${(motionScore * 100).roundToInt()}٪"
        )
        val themeSpec = CustomThemeSpec(
            titleFa = "تم $skillName",
            styleBadgeFa = if (stats.isLight) "پالت روشن استخراج‌شده" else "پالت تیره استخراج‌شده",
            bgTop = stats.bgTop,
            bgMid = stats.bgMid,
            bgBottom = stats.bgBottom,
            orb1 = stats.accentPrimary,
            orb2 = stats.accentSecondary,
            accentPrimary = stats.accentPrimary,
            accentSecondary = stats.accentSecondary,
            cardBg = stats.cardBg,
            textPrimary = stats.textPrimary,
            textSecondary = stats.textSecondary,
            isLight = stats.isLight,
            pattern = pattern,
            subtitleStyleTagFa = "کادر زیرنویس خوانا با حاشیه کنتراست",
            colorSummaryFa = "پالت استخراج‌شده مستقیم از فریم‌های ویدئوی نمونه ($videoName)",
            motionProfile = offlineMotionProfile
        )
        val transition = if (stats.cutDynamicsScore > 0.55f) SceneTransitionStyle.ZOOM_PUSH else SceneTransitionStyle.CROSS_FADE
        val avgDur = (stats.durationSec / 4f).coerceIn(3.5f, 8.0f)
        val slots = listOf(
            SkillTemplateSlot(0, "قلاب آغازین", SceneTemplate.KINETIC_BIG_HOOK, "شروع قدرتمند", "جلب توجه ۳ ثانیه اول", "کوتاه و پرانرژی", avgDur * 0.85f),
            SkillTemplateSlot(1, "معرفی موضوع / برند", SceneTemplate.HERO_LOGO, "معرفی اصلی", "ارائه ایده کلیدی", "شفاف و صمیمی", avgDur),
            SkillTemplateSlot(2, "نمایش مزیت و نکات", SceneTemplate.FEATURE_GRID, "نکات و ویژگی‌های کلیدی", "جزئیات کاربردی", "شماره‌دار و روشن", avgDur * 1.1f),
            SkillTemplateSlot(3, "دعوت به اقدام (CTA)", SceneTemplate.BOLD_CTA, "فراخوان نهایی", "قدم بعدی مخاطب", "ترغیب‌کننده و مستقیم", avgDur * 0.9f)
        )
        val blueprint = SkillTemplateBlueprint(
            nameFa = "قالب $skillName",
            pacingSummaryFa = "چیدمان ۴ بخشی متناسب با ریتم ویدئوی ${"%.1f".format(stats.durationSec)} ثانیه‌ای",
            transitionStyle = transition,
            aspectRatio = stats.aspectRatio,
            preferredVoiceGender = VoiceGender.FEMALE,
            preferredMood = if (bpm > 105.0) VoiceMood.EXCITED else VoiceMood.FRIENDLY,
            preferredBgmStyle = if (bpm > 105.0) MotionBgmStyle.UPBEAT_REELS else MotionBgmStyle.CALM_EDU,
            avgShotDurationSec = avgDur,
            motionProfile = offlineMotionProfile,
            slots = slots
        )
        val scale = if (stats.isLight) "Major" else "Minor"
        val (chords, arps) = defaultChordsAndArpForScale(scale)
        val music = CustomMusicRecipe(
            titleFa = "موسیقی الهام‌گرفته از $skillName",
            moodTagFa = blueprint.preferredMood.titleFa,
            scaleName = scale,
            bpm = bpm,
            chordFrequencies = chords,
            arpFrequencies = arps
        )
        return LearnedVideoSkill(
            nameFa = skillName,
            sourceVideoName = videoName,
            sourceSummaryFa = buildString {
                append("استخراج ساختار بصری و صوتی از «$videoName»")
                if (transcript.isNotBlank()) append(" • گفتار: ${transcript.take(90)}")
            },
            visualAnalysisFa = "نسبت ${stats.aspectRatio.labelFa} • پس‌زمینه ${if (stats.isLight) "روشن" else "تیره"} • شاخص تحرک ${(stats.cutDynamicsScore * 100).roundToInt()}٪",
            audioMusicAnalysisFa = audioSummary,
            themeSpec = themeSpec,
            templateBlueprint = blueprint,
            musicRecipe = music
        )
    }

    private fun parseHexLong(raw: String?): Long? {
        val hex = raw?.trim()?.removePrefix("#")?.removePrefix("0x")?.removePrefix("0X") ?: return null
        if (hex.length != 6 && hex.length != 8) return null
        val rgb = hex.toLongOrNull(16) ?: return null
        return if (hex.length == 6) 0xFF000000L or rgb else rgb
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val match = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE).find(trimmed)
        val stripped = (match?.groupValues?.getOrNull(1) ?: trimmed).trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        return if (start in 0 until end) stripped.substring(start, end + 1) else stripped
    }

    companion object {
        fun defaultChordsAndArpForScale(scale: String): Pair<List<List<Double>>, List<List<Double>>> {
            return when (scale.lowercase().trim()) {
                "major" -> listOf(
                    listOf(261.63, 329.63, 392.00, 493.88),
                    listOf(220.00, 261.63, 329.63, 392.00),
                    listOf(174.61, 220.00, 261.63, 329.63),
                    listOf(196.00, 246.94, 293.66, 392.00)
                ) to listOf(
                    listOf(523.25, 659.25, 783.99, 659.25),
                    listOf(440.00, 523.25, 659.25, 523.25),
                    listOf(349.23, 440.00, 523.25, 440.00),
                    listOf(392.00, 493.88, 587.33, 493.88)
                )
                "hijaz", "persian", "isfahan" -> listOf(
                    listOf(220.00, 233.08, 277.18, 329.63),
                    listOf(196.00, 233.08, 293.66, 392.00),
                    listOf(174.61, 220.00, 261.63, 349.23),
                    listOf(164.81, 207.65, 246.94, 329.63)
                ) to listOf(
                    listOf(440.00, 466.16, 554.37, 659.25),
                    listOf(392.00, 466.16, 587.33, 466.16),
                    listOf(349.23, 440.00, 523.25, 440.00),
                    listOf(329.63, 415.30, 493.88, 440.00)
                )
                "dorian" -> listOf(
                    listOf(146.83, 220.00, 261.63, 329.63),
                    listOf(196.00, 246.94, 293.66, 349.23),
                    listOf(174.61, 220.00, 261.63, 329.63),
                    listOf(164.81, 196.00, 246.94, 329.63)
                ) to listOf(
                    listOf(293.66, 440.00, 523.25, 440.00),
                    listOf(392.00, 493.88, 587.33, 493.88),
                    listOf(349.23, 440.00, 523.25, 440.00),
                    listOf(329.63, 392.00, 493.88, 392.00)
                )
                else -> listOf(
                    listOf(220.00, 261.63, 329.63, 392.00),
                    listOf(174.61, 220.00, 261.63, 329.63),
                    listOf(196.00, 246.94, 293.66, 392.00),
                    listOf(164.81, 196.00, 246.94, 329.63)
                ) to listOf(
                    listOf(440.00, 523.25, 659.25, 523.25),
                    listOf(349.23, 440.00, 523.25, 440.00),
                    listOf(392.00, 493.88, 587.33, 493.88),
                    listOf(329.63, 392.00, 493.88, 392.00)
                )
            }
        }

        fun createMotionProjectFromSkill(
            skill: LearnedVideoSkill,
            applyTheme: Boolean,
            applyTemplate: Boolean
        ): MotionProject {
            val blueprint = skill.templateBlueprint
            val scenes = if (applyTemplate) {
                blueprint.slots.mapIndexed { idx, slot ->
                    MotionSceneItem(
                        id = UUID.randomUUID().toString(),
                        orderIndex = idx,
                        template = slot.template,
                        headline = slot.headlineHintFa.ifBlank { slot.roleNameFa },
                        subheadline = slot.subheadlineHintFa,
                        narrationText = slot.narrationPacingHintFa,
                        captions = listOfNotNull(slot.headlineHintFa.takeIf { it.isNotBlank() }),
                        cards = listOf(
                            MotionSceneCardItem(title = slot.roleNameFa, subtitle = slot.subheadlineHintFa.ifBlank { skill.nameFa }, iconText = "✨")
                        ),
                        durationSec = slot.recommendedDurationSec.coerceIn(3f, 15f)
                    )
                }
            } else {
                emptyList()
            }

            return MotionProject(
                title = "پروژه با مهارت «${skill.nameFa}»",
                topic = skill.sourceSummaryFa,
                aspectRatio = blueprint.aspectRatio,
                customTheme = if (applyTheme) skill.themeSpec else null,
                appliedSkillId = skill.id,
                appliedMotionProfile = skill.themeSpec.motionProfile ?: skill.templateBlueprint.motionProfile,
                customMusicRecipe = if (applyTheme) skill.musicRecipe else null,
                requestedSceneCount = scenes.size.coerceIn(2, 15),
                transitionStyle = if (applyTemplate) blueprint.transitionStyle else SceneTransitionStyle.CROSS_FADE,
                bgmStyle = if (applyTheme) blueprint.preferredBgmStyle else MotionBgmStyle.NONE,
                showCaptions = true,
                showHeaderPill = false,
                headerLabel = "",
                voiceSource = MotionVoiceSource.EDGE_TTS_IRANIAN,
                scenes = scenes,
                commentCta = CommentCtaConfig(enabled = false, keyword = "", headline = "", messageTemplate = "")
            )
        }
    }
}
