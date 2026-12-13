package com.example.curswork.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.curswork.ui.viewmodel.LightUiState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    uiState: LightUiState,
    onBackClick: () -> Unit,
    onSelectTargetDevice: (String) -> Unit,
    onDurationChanged: (Int) -> Unit,
    onStartTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    onCityNameChanged: (String) -> Unit,
    onRefreshSunSchedule: () -> Unit,
    onToggleAutoSunset: (Boolean) -> Unit,
    onTriggerSunsetDemo: () -> Unit
) {
    val totalSeconds = (uiState.timerDurationMinutes * 60).coerceAtLeast(1)
    val progress = (uiState.timerRemainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)

    val minutesPart = uiState.timerRemainingSeconds / 60
    val secondsPart = uiState.timerRemainingSeconds % 60
    val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", minutesPart, secondsPart)

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                title = { Text("Таймер та розклад", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Вибір цільової лампи для таймера
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Пристрій для автовимкнення:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.devices, key = { it.id }) { device ->
                        FilterChip(
                            selected = device.id == uiState.timerTargetDevice?.id,
                            onClick = { onSelectTargetDevice(device.id) },
                            enabled = !uiState.isTimerRunning,
                            label = { Text(device.name) }
                        )
                    }
                }
            }

            // Центральний циферблат зворотного відліку 15:00
            Box(
                modifier = Modifier.size(190.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(190.dp)) {
                    val strokeWidth = 12.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (uiState.isTimerRunning) "Відлік триває..." else "Готово до запуску",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Слайдер вибору часу та швидкі інтервали
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    listOf(1, 15, 30, 60).forEach { mins ->
                        FilterChip(
                            selected = uiState.timerDurationMinutes == mins,
                            onClick = { onDurationChanged(mins) },
                            enabled = !uiState.isTimerRunning,
                            label = { Text("$mins хв") }
                        )
                    }
                }

                Slider(
                    value = uiState.timerDurationMinutes.toFloat(),
                    onValueChange = { onDurationChanged(it.roundToInt()) },
                    valueRange = 1f..120f,
                    enabled = !uiState.isTimerRunning,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Кнопка «Запустити» / «Скасувати»
            Button(
                onClick = {
                    if (uiState.isTimerRunning) onCancelTimer() else onStartTimer()
                },
                enabled = uiState.timerTargetDevice != null,
                colors = if (uiState.isTimerRunning) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (uiState.isTimerRunning) "Скасувати" else "Запустити",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Блок реального API сходу й заходу сонця (OpenWeatherMap)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Автоматизація за заходом сонця",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.cityName,
                            onValueChange = onCityNameChanged,
                            label = { Text("Місто (англ.)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onRefreshSunSchedule,
                            enabled = !uiState.isLoadingSunSchedule
                        ) {
                            if (uiState.isLoadingSunSchedule) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "Оновити дані сонця")
                            }
                        }
                    }

                    uiState.sunSchedule?.let { schedule ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Схід: ${schedule.sunriseTimeFormatted}", fontWeight = FontWeight.Medium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.NightsStay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Захід: ${schedule.sunsetTimeFormatted}", fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    uiState.sunScheduleError?.let { errorMsg ->
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Вмикати світло після заходу",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = uiState.isAutoSunsetEnabled,
                            onCheckedChange = onToggleAutoSunset
                        )
                    }

                    uiState.sunsetAutomationStatus?.let { statusText ->
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    OutlinedButton(
                        onClick = onTriggerSunsetDemo,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Тест: імітувати настання заходу сонця")
                    }
                }
            }
        }
    }
}