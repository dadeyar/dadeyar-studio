package com.dadeyar.studio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.VoiceMood

/**
 * Shared, strictly separated voice & tone selector across Auto-Dub, Voice Clone,
 * Commercial Studio, and Motion Studio:
 * - Engine 1 (Microsoft Edge-TTS): shows ONLY real `fa-IR-DilaraNeural` / `fa-IR-FaridNeural` voices.
 * - Engine 2 (Google Gemini Audio): shows ALL 6 native Gemini voices + 4 emotional tone moods (`VoiceMood`).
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
                "گویندگان رسمی مایکروسافت فقط شامل «دلارا» و «فرید» هستند و لحن چندگانه ندارند (برای تغییر لحن و ۶ صدای متنوع، موتور گوگل Gemini Audio را انتخاب کنید).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text("انتخاب گوینده بومی گوگل (Gemini Audio):", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GeminiVoice.entries.forEach { gv ->
                    FilterChip(
                        selected = selectedGeminiVoice == gv,
                        onClick = { onGeminiVoiceSelected(gv) },
                        label = { Text(gv.titleFa) }
                    )
                }
            }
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
