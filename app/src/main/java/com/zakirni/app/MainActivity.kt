package com.zakirni.app

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private val Ink = Color(0xFF20352A)
private val Forest = Color(0xFF426B52)
private val Canvas = Color(0xFFF6F8F4)
private val SoftGreen = Color(0xFFE8EFE7)
private val Muted = Color(0xFF718075)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = ZakirniDatabase.get(applicationContext).reminderDao()
        lifecycleScope.launch {
            dao.getPendingReminders().forEach { ReminderScheduler.schedule(this@MainActivity, it) }
        }
        setContent { ZakirniApp(dao) }
    }
}

private enum class ReminderFilter { Today, Upcoming, Done }

@Composable
private fun ZakirniApp(dao: ReminderDao) {
    val context = LocalContext.current
    val reminders by dao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val coroutineScope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var dueAt by remember { mutableLongStateOf(nextHour()) }
    var filter by remember { mutableStateOf(ReminderFilter.Today) }
    val todayLabel = remember {
        SimpleDateFormat("EEEE, MMMM d", preferredLocale(context)).format(Date())
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    val speechInput = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.let { title = it }
        }
    }
    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) launchSpeechInput(context, speechInput)
    }
    val exactAlarmSettings = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            if (alarmManager.canScheduleExactAlarms()) {
                reminders.forEach { ReminderScheduler.schedule(context, it) }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val startOfTomorrow = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val visibleReminders = remember(reminders.toList(), filter, startOfTomorrow) {
        reminders.filter { reminder ->
            when (filter) {
                ReminderFilter.Today -> !reminder.isDone && reminder.dueAt < startOfTomorrow
                ReminderFilter.Upcoming -> !reminder.isDone && reminder.dueAt >= startOfTomorrow
                ReminderFilter.Done -> reminder.isDone
            }
        }.sortedWith(compareBy<Reminder> { it.isDone }.thenBy { it.dueAt })
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Forest,
            onPrimary = Color.White,
            background = Canvas,
            surface = Color.White,
            onSurface = Ink,
            secondary = SoftGreen,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Canvas)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            color = Canvas,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 20.dp,
                    vertical = 18.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = stringResource(R.string.greeting),
                            style = MaterialTheme.typography.titleMedium,
                            color = Forest,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.today_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Ink,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = todayLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted,
                        )
                        Text(
                            text = stringResource(R.string.today_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted,
                        )
                    }
                }

                item {
                    NewReminderCard(
                        title = title,
                        onTitleChange = { title = it },
                        dueAt = dueAt,
                        onDateTimeClick = {
                            showDateTimePicker(context, dueAt) { dueAt = it }
                        },
                        onVoiceClick = {
                            if (
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                launchSpeechInput(context, speechInput)
                            } else {
                                microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onAdd = {
                            val cleanTitle = title.trim()
                            if (cleanTitle.isNotEmpty() && dueAt > System.currentTimeMillis()) {
                                val reminder = Reminder(title = cleanTitle, dueAt = dueAt)
                                coroutineScope.launch { dao.upsert(reminder) }
                                ReminderScheduler.schedule(context, reminder)
                                title = ""
                                dueAt = nextHour()
                                if (
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                    !context.getSystemService(AlarmManager::class.java)
                                        .canScheduleExactAlarms()
                                ) {
                                    exactAlarmSettings.launch(
                                        Intent(
                                            android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                            Uri.parse("package:${context.packageName}"),
                                        ),
                                    )
                                }
                            } else if (cleanTitle.isEmpty()) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.reminder_hint),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.select_time),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            stringResource(R.string.your_reminders),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReminderFilter.entries.forEach { option ->
                                FilterChip(
                                    selected = filter == option,
                                    onClick = { filter = option },
                                    label = {
                                        Text(
                                            when (option) {
                                                ReminderFilter.Today -> stringResource(R.string.today_filter)
                                                ReminderFilter.Upcoming -> stringResource(R.string.upcoming_filter)
                                                ReminderFilter.Done -> stringResource(R.string.done_filter)
                                            },
                                        )
                                    },
                                )
                            }
                        }
                    }
                }

                if (visibleReminders.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.empty_reminders),
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = Muted,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                } else {
                    items(visibleReminders, key = { it.id }) { reminder ->
                        ReminderRow(
                            reminder = reminder,
                            onToggle = { checked ->
                                coroutineScope.launch {
                                    dao.setCompleted(reminder.id, checked)
                                }
                                if (checked) ReminderScheduler.cancel(context, reminder)
                                else ReminderScheduler.schedule(context, reminder.copy(isDone = false))
                            },
                            onDelete = {
                                ReminderScheduler.cancel(context, reminder)
                                coroutineScope.launch { dao.delete(reminder.id) }
                            },
                        )
                    }
                }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun NewReminderCard(
    title: String,
    onTitleChange: (String) -> Unit,
    dueAt: Long,
    onDateTimeClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onAdd: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Text(
                stringResource(R.string.new_reminder),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Ink,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(stringResource(R.string.reminder_hint)) },
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 2,
                )
                IconButton(
                    onClick = onVoiceClick,
                    modifier = Modifier
                        .size(48.dp)
                        .background(SoftGreen, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.voice_input),
                        tint = Forest,
                    )
                }
            }
            Button(
                onClick = onDateTimeClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoftGreen,
                    contentColor = Forest,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                Text(
                    text = "${stringResource(R.string.date_time)} · ${
                        SimpleDateFormat("EEE, MMM d · h:mm a", preferredLocale(LocalContext.current))
                            .format(Date(dueAt))
                    }",
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Button(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(stringResource(R.string.add_reminder), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ReminderRow(
    reminder: Reminder,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = reminder.isDone, onCheckedChange = onToggle)
            Column(
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (reminder.isDone) Muted else Ink,
                    textDecoration = if (reminder.isDone) TextDecoration.LineThrough else null,
                    fontWeight = FontWeight.Medium,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = Muted,
                    )
                    Text(
                        text = SimpleDateFormat(
                            "EEE, MMM d · h:mm a",
                            preferredLocale(LocalContext.current),
                        ).format(Date(reminder.dueAt)),
                        modifier = Modifier.padding(start = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = Muted,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.delete_reminder),
                    tint = Muted,
                )
            }
        }
    }
}

private fun nextHour(): Long =
    Calendar.getInstance().apply {
        add(Calendar.HOUR_OF_DAY, 1)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun showDateTimePicker(
    context: Context,
    initialTime: Long,
    onPicked: (Long) -> Unit,
) {
    val initial = Calendar.getInstance().apply { timeInMillis = initialTime }
    DatePickerDialog(
        context,
        { _, year, month, day ->
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    val picked = Calendar.getInstance().apply {
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month)
                        set(Calendar.DAY_OF_MONTH, day)
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onPicked(picked.timeInMillis)
                },
                initial.get(Calendar.HOUR_OF_DAY),
                initial.get(Calendar.MINUTE),
                android.text.format.DateFormat.is24HourFormat(context),
            ).show()
        },
        initial.get(Calendar.YEAR),
        initial.get(Calendar.MONTH),
        initial.get(Calendar.DAY_OF_MONTH),
    ).show()
}

private fun preferredLocale(context: android.content.Context): Locale =
    context.resources.configuration.locales[0]

private fun launchSpeechInput(
    context: android.content.Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>? = null,
) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
        )
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE,
            context.resources.configuration.locales[0].toLanguageTag(),
        )
        putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.voice_input))
    }

    if (intent.resolveActivity(context.packageManager) == null) {
        Toast.makeText(context, context.getString(R.string.voice_input), Toast.LENGTH_SHORT).show()
    } else if (launcher != null) {
        launcher.launch(intent)
    } else {
        context.startActivity(intent)
    }
}
