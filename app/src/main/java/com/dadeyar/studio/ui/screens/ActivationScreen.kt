package com.dadeyar.studio.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dadeyar.studio.R
import com.dadeyar.studio.security.ActivationOutcome
import com.dadeyar.studio.security.LicenseStatus
import kotlinx.coroutines.launch

@Composable
fun ActivationScreen(
    deviceId: String,
    currentStatus: LicenseStatus,
    onSubmitCode: (String) -> ActivationOutcome
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var codeInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val statusBanner = when (currentStatus) {
        is LicenseStatus.Expired -> "اعتبار لایسنس (${currentStatus.duration.titleFa}) این دستگاه به پایان رسیده است. لطفاً کد تمدید دریافت کنید."
        is LicenseStatus.ClockTampered -> "تغییر غیرعادی ساعت دستگاه تشخیص داده شد. لطفاً ساعت دستگاه را اصلاح کرده یا کد جدید وارد کنید."
        else -> "این نسخه برای جلوگیری از کپی‌رایت به همین دستگاه قفل شده است. کد یک‌بارمصرف را از داده‌یار آتنتیکیتور وارد کنید."
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.splash_brand_logo),
                        contentDescription = "داده‌یار استادیو",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("فعال‌سازی داده‌یار استادیو", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (currentStatus is LicenseStatus.Unactivated) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            Color(0xFFFBBF24)
                        },
                        textAlign = TextAlign.Center
                    )

                    // Device ID Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0B1E36), RoundedCornerShape(16.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "شناسه یکتای این دستگاه (Device ID):",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = deviceId,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 26.sp,
                                    letterSpacing = 2.sp,
                                    color = Color.White
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = {
                                    clipboard.setText(AnnotatedString(deviceId))
                                    scope.launch { snackbarHostState.showSnackbar("شناسه دستگاه کپی شد.") }
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("کپی شناسه")
                                }
                                OutlinedButton(onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "شناسه دستگاه داده‌یار استادیو:\n$deviceId")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "ارسال شناسه دستگاه"))
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("ارسال به آتنتیکیتور")
                                }
                            }
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(10)
                                codeInput = buildString {
                                    digits.forEachIndexed { idx, c ->
                                        if (idx == 2 || idx == 6) append('-')
                                        append(c)
                                    }
                                }
                                errorMessage = null
                            },
                            label = { Text("کد یک‌بارمصرف فعال‌سازی (PN-XXXX-XXXX)") },
                            placeholder = { Text("11-4829-1053") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            trailingIcon = {
                                IconButton(onClick = {
                                    val clip = clipboard.getText()?.text.orEmpty()
                                    val digits = clip.filter { it.isDigit() }.take(10)
                                    if (digits.isNotEmpty()) {
                                        codeInput = buildString {
                                            digits.forEachIndexed { idx, c ->
                                                if (idx == 2 || idx == 6) append('-')
                                                append(c)
                                            }
                                        }
                                        errorMessage = null
                                    }
                                }) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = "چسباندن")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = {
                            when (val res = onSubmitCode(codeInput)) {
                                is ActivationOutcome.Failure -> errorMessage = res.messageFa
                                is ActivationOutcome.Success -> Unit
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color(0xFF04141F))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "تایید و فعال‌سازی برنامه",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF04141F)
                        )
                    }
                }
            }
        }
    }
}
