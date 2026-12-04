package com.dadeyar.studio.ui.screens.motion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.motion.util.JalaliCalendar
import com.dadeyar.studio.motion.util.JalaliDate
import com.dadeyar.studio.motion.util.JalaliDateTime

@Composable
fun JalaliDateTimePickerDialog(
    initial: JalaliDateTime,
    onDismiss: () -> Unit,
    onConfirm: (JalaliDateTime) -> Unit
) {
    val today = remember { JalaliCalendar.nowTehran().date }
    var viewYear by remember { mutableIntStateOf(initial.date.year) }
    var viewMonth by remember { mutableIntStateOf(initial.date.month) }
    var selectedDate by remember { mutableStateOf(initial.date) }
    var hour by remember { mutableIntStateOf(initial.hour) }
    var minute by remember { mutableIntStateOf(initial.minute) }

    val daysInMonth = JalaliCalendar.daysInMonth(viewYear, viewMonth)
    val firstDayOffset = JalaliDate(viewYear, viewMonth, 1).dayOfWeekIndex()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        title = {
            Column {
                Text("انتخاب تاریخ شمسی و ساعت انتشار", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text(
                    "منطقه زمانی: تهران (Asia/Tehran)",
                    color = Color(0xFF67E8F9),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (viewMonth == 1) {
                            viewMonth = 12; viewYear -= 1
                        } else {
                            viewMonth -= 1
                        }
                    }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "ماه قبل", tint = Color.White)
                    }

                    Text(
                        "${JalaliDate.MONTH_NAMES_FA[viewMonth - 1]} ${JalaliCalendar.toPersianDigits(viewYear.toString())}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )

                    IconButton(onClick = {
                        if (viewMonth == 12) {
                            viewMonth = 1; viewYear += 1
                        } else {
                            viewMonth += 1
                        }
                    }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "ماه بعد", tint = Color.White)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    JalaliDate.DAY_SHORT_FA.forEach { d ->
                        Text(
                            text = d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                val totalCells = firstDayOffset + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (c in 0 until 7) {
                                val cellIdx = r * 7 + c
                                val dayNum = cellIdx - firstDayOffset + 1
                                if (dayNum in 1..daysInMonth) {
                                    val cellDate = JalaliDate(viewYear, viewMonth, dayNum)
                                    val isSelected = cellDate == selectedDate
                                    val isToday = cellDate == today
                                    val isPast = cellDate < today
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1.1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> Color(0xFF06B6D4)
                                                    isToday -> Color(0xFF1E293B)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable(enabled = !isPast) { selectedDate = cellDate },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = JalaliCalendar.toPersianDigits(dayNum.toString()),
                                            color = when {
                                                isPast -> Color(0xFF475569)
                                                isSelected -> Color(0xFF04141A)
                                                isToday -> Color(0xFF67E8F9)
                                                else -> Color.White
                                            },
                                            fontWeight = if (isSelected || isToday) FontWeight.Black else FontWeight.Normal,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimeStepper(
                            label = "دقیقه",
                            value = minute,
                            onDec = { minute = (minute + 55) % 60 },
                            onInc = { minute = (minute + 5) % 60 }
                        )
                        Text(":", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF67E8F9))
                        TimeStepper(
                            label = "ساعت",
                            value = hour,
                            onDec = { hour = (hour + 23) % 24 },
                            onInc = { hour = (hour + 1) % 24 }
                        )
                    }
                }

                Text(
                    text = JalaliDateTime(selectedDate, hour, minute).formatFullTehran(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF34D399)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(JalaliDateTime(selectedDate, hour, minute)) }) {
                Text("تأیید زمان انتشار ✓", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun TimeStepper(label: String, value: Int, onDec: () -> Unit, onInc: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDec) {
                Icon(Icons.Rounded.Remove, contentDescription = null, tint = Color.White)
            }
            Text(
                JalaliCalendar.toPersianDigits(String.format("%02d", value)),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.width(38.dp),
                textAlign = TextAlign.Center
            )
            IconButton(onClick = onInc) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
            }
        }
    }
}
