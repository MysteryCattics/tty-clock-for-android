package com.mishamysterycat.tty_clock

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.mishamysterycat.tty_clock.ui.theme.TtyclockTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

data class TtyClockSettings(
    val showSeconds: Boolean = false,
    val screensaver: Boolean = false,
    val showBox: Boolean = false,
    val center: Boolean = true,
    val colorIndex: Int = 2, // Default green
    val bold: Boolean = false,
    val is12h: Boolean = false,
    val utc: Boolean = false,
    val rebound: Boolean = false,
    val dateFormat: String = "dd/MM/yyyy",
    val hideDate: Boolean = false,
    val blink: Boolean = false,
    val delayMs: Long = 1000L,
    val nsDelay: Long = 0L,
    val clockSize: Float = 14f,
    val notQuitOnKeypress: Boolean = false,
    val verticalModeScale: Float = 10f,
    val horizontalModeScale: Float = 15f
)

val terminalColors = listOf(
    Color.Black, Color.Red, Color.Green, Color.Yellow,
    Color.Blue, Color.Magenta, Color.Cyan, Color.White
)

val terminalBoldColors = listOf(
    Color.Gray, Color(0xFFFF5555), Color(0xFF55FF55), Color(0xFFFFFF55),
    Color(0xFF5555FF), Color(0xFFFF55FF), Color(0xFF55FFFF), Color.White
)

val digitPatterns = listOf(
    listOf(1, 1, 1, 1, 0, 1, 1, 0, 1, 1, 0, 1, 1, 1, 1), // 0
    listOf(0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1), // 1
    listOf(1, 1, 1, 0, 0, 1, 1, 1, 1, 1, 0, 0, 1, 1, 1), // 2
    listOf(1, 1, 1, 0, 0, 1, 1, 1, 1, 0, 0, 1, 1, 1, 1), // 3
    listOf(1, 0, 1, 1, 0, 1, 1, 1, 1, 0, 0, 1, 0, 0, 1), // 4
    listOf(1, 1, 1, 1, 0, 0, 1, 1, 1, 0, 0, 1, 1, 1, 1), // 5
    listOf(1, 1, 1, 1, 0, 0, 1, 1, 1, 1, 0, 1, 1, 1, 1), // 6
    listOf(1, 1, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1), // 7
    listOf(1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 0, 1, 1, 1, 1), // 8
    listOf(1, 1, 1, 1, 0, 1, 1, 1, 1, 0, 0, 1, 1, 1, 1)  // 9
)
val colonPattern = listOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        var isChecking = true
        splashScreen.setKeepOnScreenCondition { isChecking }

        lifecycleScope.launch {
            delay(2000)
            isChecking = false
        }

        enableEdgeToEdge()
        setContent {
            TtyclockTheme {
                val context = LocalContext.current
                var showClock by remember { mutableStateOf(false) }
                var settings by remember { 
                    mutableStateOf(loadSettings(context)) 
                }

                LaunchedEffect(settings) {
                    saveSettings(context, settings)
                }

                LaunchedEffect(showClock) {
                    val window = (context as? Activity)?.window ?: return@LaunchedEffect
                    val controller = WindowInsetsControllerCompat(window, window.decorView)
                    if (showClock) {
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    } else {
                        controller.show(WindowInsetsCompat.Type.systemBars())
                    }
                }

                if (!showClock) {
                    SettingsScreen(
                        settings = settings,
                        onSettingsChange = { settings = it },
                        onStartClock = { showClock = true }
                    )
                } else {
                    ClockScreen(
                        settings = settings,
                        onBack = { showClock = false }
                    )
                }
            }
        }
    }
}

fun saveSettings(context: Context, settings: TtyClockSettings) {
    val prefs = context.getSharedPreferences("tty_clock_prefs", Context.MODE_PRIVATE)
    prefs.edit().apply {
        putBoolean("showSeconds", settings.showSeconds)
        putBoolean("screensaver", settings.screensaver)
        putBoolean("showBox", settings.showBox)
        putBoolean("center", settings.center)
        putInt("colorIndex", settings.colorIndex)
        putBoolean("bold", settings.bold)
        putBoolean("is12h", settings.is12h)
        putBoolean("utc", settings.utc)
        putBoolean("rebound", settings.rebound)
        putString("dateFormat", settings.dateFormat)
        putBoolean("hideDate", settings.hideDate)
        putBoolean("blink", settings.blink)
        putLong("delayMs", settings.delayMs)
        putLong("nsDelay", settings.nsDelay)
        putFloat("clockSize", settings.clockSize)
        putBoolean("notQuitOnKeypress", settings.notQuitOnKeypress)
        putFloat("verticalModeScale", settings.verticalModeScale)
        putFloat("horizontalModeScale", settings.horizontalModeScale)
        apply()
    }
}

fun loadSettings(context: Context): TtyClockSettings {
    val prefs = context.getSharedPreferences("tty_clock_prefs", Context.MODE_PRIVATE)
    return TtyClockSettings(
        showSeconds = prefs.getBoolean("showSeconds", false),
        screensaver = prefs.getBoolean("screensaver", false),
        showBox = prefs.getBoolean("showBox", false),
        center = prefs.getBoolean("center", true),
        colorIndex = prefs.getInt("colorIndex", 2),
        bold = prefs.getBoolean("bold", false),
        is12h = prefs.getBoolean("is12h", false),
        utc = prefs.getBoolean("utc", false),
        rebound = prefs.getBoolean("rebound", false),
        dateFormat = prefs.getString("dateFormat", "dd/MM/yyyy") ?: "dd/MM/yyyy",
        hideDate = prefs.getBoolean("hideDate", false),
        blink = prefs.getBoolean("blink", false),
        delayMs = prefs.getLong("delayMs", 1000L),
        nsDelay = prefs.getLong("nsDelay", 0L),
        clockSize = prefs.getFloat("clockSize", 14f),
        notQuitOnKeypress = prefs.getBoolean("notQuitOnKeypress", false),
        verticalModeScale = prefs.getFloat("verticalModeScale", 10f),
        horizontalModeScale = prefs.getFloat("horizontalModeScale", 15f)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: TtyClockSettings,
    onSettingsChange: (TtyClockSettings) -> Unit,
    onStartClock: () -> Unit
) {
    var showInfo by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.settings_title)) })
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item { SettingHeader(stringResource(R.string.header_display)) }
                item { ToggleOption(stringResource(R.string.option_seconds), settings.showSeconds) { onSettingsChange(settings.copy(showSeconds = it)) } }
                item { ToggleOption(stringResource(R.string.option_screensaver), settings.screensaver) { onSettingsChange(settings.copy(screensaver = it)) } }
                item { ToggleOption(stringResource(R.string.option_box), settings.showBox) { onSettingsChange(settings.copy(showBox = it)) } }
                item { ToggleOption(stringResource(R.string.option_center), settings.center) { onSettingsChange(settings.copy(center = it)) } }
                item { ToggleOption(stringResource(R.string.option_rebound), settings.rebound) { onSettingsChange(settings.copy(rebound = it)) } }
                item { ToggleOption(stringResource(R.string.option_hide_date), settings.hideDate) { onSettingsChange(settings.copy(hideDate = it)) } }
                item { ToggleOption(stringResource(R.string.option_blink), settings.blink) { onSettingsChange(settings.copy(blink = it)) } }
                
                item { SettingHeader(stringResource(R.string.header_color)) }
                item { ColorPicker(stringResource(R.string.label_color), settings.colorIndex) { onSettingsChange(settings.copy(colorIndex = it)) } }
                item { ToggleOption(stringResource(R.string.option_bold), settings.bold) { onSettingsChange(settings.copy(bold = it)) } }
                
                item { SettingHeader(stringResource(R.string.header_time_date)) }
                item { ToggleOption(stringResource(R.string.option_12h), settings.is12h) { onSettingsChange(settings.copy(is12h = it)) } }
                item { ToggleOption(stringResource(R.string.option_utc), settings.utc) { onSettingsChange(settings.copy(utc = it)) } }
                item {
                    TextField(
                        value = settings.dateFormat,
                        onValueChange = { onSettingsChange(settings.copy(dateFormat = it)) },
                        label = { Text(stringResource(R.string.label_date_format)) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                }
                
                item { SettingHeader(stringResource(R.string.header_behavior)) }
                item { ToggleOption(stringResource(R.string.option_not_quit), settings.notQuitOnKeypress) { onSettingsChange(settings.copy(notQuitOnKeypress = it)) } }
                
                item { SettingHeader(stringResource(R.string.header_scale)) }
                item {
                    Text(stringResource(R.string.label_vertical_scale), style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = settings.verticalModeScale,
                        onValueChange = { onSettingsChange(settings.copy(verticalModeScale = it)) },
                        valueRange = 5f..40f
                    )
                    Text("${settings.verticalModeScale.toInt()}", style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text(stringResource(R.string.label_horizontal_scale), style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = settings.horizontalModeScale,
                        onValueChange = { onSettingsChange(settings.copy(horizontalModeScale = it)) },
                        valueRange = 5f..40f
                    )
                    Text("${settings.horizontalModeScale.toInt()}", style = MaterialTheme.typography.bodySmall)
                }

                item {
                    Text(stringResource(R.string.label_clock_size), style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = settings.clockSize,
                        onValueChange = { onSettingsChange(settings.copy(clockSize = it)) },
                        valueRange = 5f..40f
                    )
                    Text("${settings.clockSize.toInt()}", style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text(stringResource(R.string.label_delay_ms), style = MaterialTheme.typography.labelMedium)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        TextField(
                            value = settings.delayMs.toString(),
                            onValueChange = { onSettingsChange(settings.copy(delayMs = it.toLongOrNull() ?: 0L)) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("ms") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedButton(onClick = { onSettingsChange(settings.copy(delayMs = 1000L)) }) {
                            Text(stringResource(R.string.btn_reset))
                        }
                    }
                    Slider(
                        value = settings.delayMs.toFloat().coerceIn(100f, 5000f),
                        onValueChange = { onSettingsChange(settings.copy(delayMs = it.toLong())) },
                        valueRange = 100f..5000f
                    )
                }
                item {
                    Text(stringResource(R.string.label_delay_ns), style = MaterialTheme.typography.labelMedium)
                    TextField(
                        value = settings.nsDelay.toString(),
                        onValueChange = { onSettingsChange(settings.copy(nsDelay = it.toLongOrNull() ?: 0L)) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        singleLine = true,
                        label = { Text("ns") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Slider(
                        value = settings.nsDelay.toFloat().coerceIn(0f, 1_000_000_000f),
                        onValueChange = { onSettingsChange(settings.copy(nsDelay = it.toLong())) },
                        valueRange = 0f..1_000_000_000f
                    )
                }

                item {
                    Spacer(Modifier.height(100.dp))
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                tonalElevation = 8.dp,
                shadowElevation = 16.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showInfo = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.btn_info))
                    }
                    Button(
                        onClick = onStartClock,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.btn_start_clock))
                    }
                }
            }
        }
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text(stringResource(R.string.dialog_title)) },
            text = { 
                Column {
                    Text(stringResource(R.string.dialog_copyright))
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.dialog_description))
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text(stringResource(R.string.dialog_close)) }
            }
        )
    }
}

@Composable
fun SettingHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    )
}

@Composable
fun ToggleOption(label: String, value: Boolean, onValueChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onValueChange(!value) }
            .padding(vertical = 2.dp)
    ) {
        Checkbox(checked = value, onCheckedChange = onValueChange)
        Text(label, modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ColorPicker(label: String, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            terminalColors.forEachIndexed { index, color ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(if (index == 0) Color.DarkGray else color)
                        .border(
                            width = if (selectedIndex == index) 3.dp else 1.dp,
                            color = if (selectedIndex == index) Color.White else Color.Gray
                        )
                        .clickable { onSelect(index) }
                )
            }
        }
    }
}

@Composable
fun TtyDigit(pattern: List<Int>, color: Color, size: Float) {
    Canvas(modifier = Modifier.size((3 * size).dp, (5 * size).dp)) {
        val charWidth = (size / 2).dp.toPx()
        val charHeight = size.dp.toPx()

        for (i in 0 until 30) {
            val logicIndex = i / 2
            if (pattern[logicIndex] == 1) {
                val x = i % 6
                val y = i / 6

                drawRect(
                    color = color,
                    topLeft = Offset(x * charWidth, y * charHeight),
                    size = Size(charWidth + 0.5f, charHeight + 0.5f)
                )
            }
        }
    }
}

@Composable
fun KeepScreenOn() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

@Composable
fun ClockScreen(settings: TtyClockSettings, onBack: () -> Unit) {
    KeepScreenOn()
    val context = LocalContext.current
    
    BackHandler {
        if (settings.notQuitOnKeypress) {

            onBack()

        } else {

            (context as? Activity)?.finish()
        }
    }
    
    var currentTime by remember { mutableStateOf(Date()) }
    var colonVisible by remember { mutableStateOf(true) }
    var contentSize by remember { mutableStateOf(IntSize.Zero) }
    
    val clockColor = if (settings.bold) terminalBoldColors[settings.colorIndex] else terminalColors[settings.colorIndex]
    val density = androidx.compose.ui.platform.LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!settings.notQuitOnKeypress) {
                    onBack()
                }
            }
    ) {
        val maxWidthPx = constraints.maxWidth.toFloat()
        val maxHeightPx = constraints.maxHeight.toFloat()
        
        var posX by remember { mutableFloatStateOf(0f) }
        var posY by remember { mutableFloatStateOf(0f) }
        var velX by remember { mutableFloatStateOf(1f) }
        var velY by remember { mutableFloatStateOf(1f) }

        LaunchedEffect(maxWidthPx, maxHeightPx, contentSize) {
            if (contentSize.width > 0 && posX == 0f && posY == 0f) {
                if (settings.center && !settings.screensaver) {
                    posX = (maxWidthPx - contentSize.width) / 2
                    posY = (maxHeightPx - contentSize.height) / 2
                } else {
                    posX = 50f
                    posY = 50f
                }
            }
        }

        var lastMinute by remember { mutableIntStateOf(-1) }

        LaunchedEffect(settings.delayMs, settings.blink, settings.screensaver, settings.rebound, contentSize) {
            while (true) {
                val cal = Calendar.getInstance()
                if (settings.utc) cal.timeZone = TimeZone.getTimeZone("UTC")
                currentTime = cal.time
                val currentMinute = cal.get(Calendar.MINUTE)
                colonVisible = if (settings.blink) !colonVisible else true

                if (settings.screensaver && !settings.rebound && contentSize.width > 0) {
                    if (currentMinute != lastMinute) {
                        lastMinute = currentMinute
                        val w = contentSize.width.toFloat()
                        val h = contentSize.height.toFloat()
                        val safeMaxX = (maxWidthPx - w).coerceAtLeast(0f)
                        val safeMaxY = (maxHeightPx - h).coerceAtLeast(0f)
                        posX = if (safeMaxX > 0) (0..safeMaxX.toInt()).random().toFloat() else 0f
                        posY = if (safeMaxY > 0) (0..safeMaxY.toInt()).random().toFloat() else 0f
                    }
                }
                
                delay(settings.delayMs + (settings.nsDelay / 1_000_000L))
            }
        }

        LaunchedEffect(settings.screensaver, settings.rebound, contentSize, maxWidthPx, maxHeightPx) {
            if (settings.screensaver && settings.rebound && contentSize.width > 0) {
                while (true) {
                    val w = contentSize.width.toFloat()
                    val h = contentSize.height.toFloat()
                    val speed = with(density) { (settings.clockSize / 8f).dp.toPx() } 

                    posX += velX * speed
                    posY += velY * speed

                    if (posX <= 0) {
                        posX = 0f
                        velX = 1f
                    } else if (posX >= maxWidthPx - w) {
                        posX = maxWidthPx - w
                        velX = -1f
                    }
                    
                    if (posY <= 0) {
                        posY = 0f
                        velY = 1f
                    } else if (posY >= maxHeightPx - h) {
                        posY = maxHeightPx - h
                        velY = -1f
                    }
                    delay(16)
                }
            }
        }

        val sdfTime = remember(settings.is12h, settings.showSeconds) {
            val p = if (settings.is12h) (if (settings.showSeconds) "hhmmss" else "hhmm")
                    else (if (settings.showSeconds) "HHmmss" else "HHmm")
            SimpleDateFormat(p, Locale.getDefault()).apply { if (settings.utc) timeZone = TimeZone.getTimeZone("UTC") }
        }
        val timeStr = sdfTime.format(currentTime)

        val isPortrait = maxHeightPx > maxWidthPx
        val size = if (isPortrait) settings.verticalModeScale else settings.horizontalModeScale

        val layoutModifier = if (settings.screensaver || !settings.center) {
            Modifier.offset { IntOffset(posX.toInt(), posY.toInt()) }
        } else {
            Modifier.align(Alignment.Center)
        }

        Column(
            modifier = layoutModifier.onSizeChanged { contentSize = it },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = if (settings.showBox) Modifier.border(2.dp, clockColor).padding((size * 1.1f).dp) else Modifier,
                verticalAlignment = Alignment.CenterVertically
            ) {
                timeStr.forEachIndexed { index, char ->
                    val digitIndex = char.toString().toIntOrNull()
                    if (digitIndex != null) {
                        TtyDigit(digitPatterns[digitIndex], clockColor, size)
                    }
                    
                    if ((index == 1 || (index == 3 && settings.showSeconds))) {
                        Spacer(Modifier.width((size * 1.4f).dp))
                        if (colonVisible) {
                            TtyDigit(colonPattern, clockColor, size)
                        } else {
                            Spacer(Modifier.width((size * 3f).dp))
                        }
                        Spacer(Modifier.width((size * 1.4f).dp))
                    } else if (index < timeStr.length - 1) {
                        Spacer(Modifier.width((size * 0.85f).dp))
                    }
                }
                
                if (settings.is12h) {
                    val amPm = SimpleDateFormat(stringResource(R.string.am_pm_format), Locale.getDefault()).apply { 
                        if (settings.utc) timeZone = TimeZone.getTimeZone("UTC")
                    }.format(currentTime)
                    Spacer(Modifier.width((size * 1.1f).dp))
                    Text(amPm, color = clockColor, fontFamily = FontFamily.Monospace, fontSize = (size * 1.7f).sp)
                }
            }
            
            if (!settings.hideDate) {
                Spacer(Modifier.height((size * 1.1f).dp))
                val dateStr = try {
                    SimpleDateFormat(settings.dateFormat, Locale.getDefault()).apply {
                        if (settings.utc) timeZone = TimeZone.getTimeZone("UTC")
                    }.format(currentTime)
                } catch (_: Exception) {
                    stringResource(R.string.invalid_format)
                }
                Text(
                    text = dateStr,
                    color = clockColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = (size * 1.7f).sp
                )
            }
        }
    }
}
