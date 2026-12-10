package com.dadeyar.studio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.data.VoiceMood

/**
 * Shared gender-first picker for Google Gemini Native Audio voices so users first select
 * Female/Male (`زن` / `مرد`) and only see characters matching that gender.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiGenderAndVoiceSelector(
    selectedGeminiVoice: GeminiVoice,
    onGeminiVoiceSelected: (GeminiVoice) -> Unit,
    voiceSectionLabel: String = "انتخاب شخصیت گوینده:"
) {
    var selectedGender by remember(selectedGeminiVoice.gender) { mutableStateOf(selectedGeminiVoice.gender) }
    val matchingVoices = remember(selectedGender) {
        GeminiVoice.entries.filter { it.gender == selectedGender }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("جنسیت گوینده بومی گوگل:", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            VoiceGender.entries.forEach { gender ->
                val count = GeminiVoice.entries.count { it.gender == gender }
                val genderLabel = if (gender == VoiceGender.FEMALE) "خانم (زن • $count شخصیت)" else "آقا (مرد • $count شخصیت)"
                FilterChip(
                    selected = selectedGender == gender,
                    onClick = {
                        selectedGender = gender
                        if (selectedGeminiVoice.gender != gender) {
                            GeminiVoice.entries.firstOrNull { it.gender == gender }?.let(onGeminiVoiceSelected)
                        }
                    },
                    label = { Text(genderLabel) }
                )
            }
        }
        Text(voiceSectionLabel, style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            matchingVoices.forEach { gv ->
                FilterChip(
                    selected = selectedGeminiVoice == gv,
                    onClick = { onGeminiVoiceSelected(gv) },
                    label = { Text(gv.titleFa) }
                )
            }
        }
    }
}

/**
 * Shared, strictly separated voice & tone selector across Auto-Dub, Voice Clone,
 * Commercial Studio, Motion Studio, and Agent Studio:
 * - Engine 1 (Microsoft Edge-TTS): shows ONLY real `fa-IR-DilaraNeural` / `fa-IR-FaridNeural` voices.
 * - Engine 2 (Google Gemini Audio): lets user choose Female/Male gender first and filters Gemini characters accordingly + 4 moods.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TtsEngineAndVoiceSelector(
    showEngineToggle: Boolean,
    selectedEngine: AiTtsMode,
    onEngineSelected: (AiTtsMode) -> Unit,
    selectedEdgeVoice: EdgePersianVoice,
    onEdgeVoiceSelected: (EdgePersianVoice) -> Unit,
    selectedGeminiVoice: GeminiVoice,
    onGeminiVoiceSelected: (GeminiVoice) -> Unit,
    selectedMood: VoiceMood,
    onMoodSelected: (VoiceMood) -> Unit,
    geminiFallbackToEdgeEnabled: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showEngineToggle) {
            Text("انتخاب موتور گوینده فارسی:", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = selectedEngine == AiTtsMode.EDGE_TTS,
                    onClick = { onEngineSelected(AiTtsMode.EDGE_TTS) },
                    label = { Text("مایکروسافت Edge-TTS (دلارا / فرید)") }
                )
                FilterChip(
                    selected = selectedEngine == AiTtsMode.GEMINI_AUDIO,
                    onClick = { onEngineSelected(AiTtsMode.GEMINI_AUDIO) },
                    label = { Text("گوگل Gemini Audio (۶ گوینده با لحن)") }
                )
            }
        }

        if (selectedEngine == AiTtsMode.EDGE_TTS) {
            Text("صدای گوینده مایکروسافت (Edge-TTS ایران):", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EdgePersianVoice.entries.forEach { ev ->
                    FilterChip(
                        selected = selectedEdgeVoice == ev,
                        onClick = { onEdgeVoiceSelected(ev) },
                        label = { Text(ev.titleFa) }
                    )
                }
            }
            Text(
                "گویندگان رسمی مایکروسافت فقط شامل «دلارا» و «فرید» هستند و لحن چندگانه ندارند (برای تغییر لحن و انتخاب شخصیت زن/مرد گوگل، موتور گوگل Gemini Audio را انتخاب کنید).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            GeminiGenderAndVoiceSelector(
                selectedGeminiVoice = selectedGeminiVoice,
                onGeminiVoiceSelected = onGeminiVoiceSelected,
                voiceSectionLabel = "انتخاب گوینده بومی گوگل (Gemini Audio):"
            )
            Text("لحن و حس بیان (فقط مخصوص Gemini Audio):", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                VoiceMood.entries.forEach { mood ->
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { onMoodSelected(mood) },
                        label = { Text(mood.titleFa) }
                    )
                }
            }
            if (geminiFallbackToEdgeEnabled) {
                Text(
                    "در صورت در دسترس نبودن مدل صوتی جمنای روی گیت‌وی، سیستم به‌صورت خودکار از Edge-TTS (دلارا/فرید) استفاده و نتیجه را به شما اطلاع می‌دهد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
