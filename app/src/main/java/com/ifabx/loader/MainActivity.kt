package com.ifabx.loader

import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.DataOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null

    private var espEnabled = false
    private var aimbotEnabled = false
    private var aimbotFov = 120
    private var aimbotSmooth = 25

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0B0B0D"))
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "ifabx"
            setTextColor(Color.WHITE)
            textSize = 28f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }

        val statusText = TextView(this).apply {
            text = "Root: проверка..."
            setTextColor(Color.LTGRAY)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }

        val permButton = Button(this).apply {
            text = "Разрешить поверх других окон"
            setOnClickListener { openOverlaySettings() }
        }

        val loadButton = Button(this).apply {
            text = "LOAD"
            setOnClickListener { startLoaderSequence(statusText) }
        }

        root.addView(title)
        root.addView(statusText)
        root.addView(permButton)
        root.addView(loadButton)
        setContentView(root)

        val hasRoot = checkRootAccess()
        statusText.text = if (hasRoot) "Temp Root: активен (su доступен)" else "Temp Root: нет доступа su"
    }

    override fun onResume() {
        super.onResume()
        if (!canDrawOverlays()) {
            openOverlaySettings()
        }
    }

    private fun canDrawOverlays(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    private fun openOverlaySettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }

    private fun startLoaderSequence(statusText: TextView) {
        if (!canDrawOverlays()) {
            openOverlaySettings()
            return
        }

        val rootOk = runRootCommand("id")
        statusText.text = if (rootOk) "Контур активен. Запуск Standoff 2..." else "Внимание: su не ответил. Запуск..."

        showFloatingMenu()
        launchTargetGame("com.axlebolt.standoff2")
    }

    private fun launchTargetGame(packageName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "Пакет $packageName не найден", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkRootAccess(): Boolean = runRootCommand("echo root_ok")

    private fun runRootCommand(command: String): Boolean {
        return try {
            val process = Runtime.getRuntime().exec("su")
            val os = DataOutputStream(process.outputStream)
            os.writeBytes("$command\nexit\n")
            os.flush()
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (_: Exception) {
            false
        }
    }

    private fun showFloatingMenu() {
        if (overlayView != null) return

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val menuShape = GradientDrawable().apply {
            setColor(Color.BLACK)
            cornerRadius = 36f
            setStroke(4, Color.WHITE)
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = menuShape
            setPadding(32, 28, 32, 28)
        }

        val header = TextView(this).apply {
            text = "ifabx"
            setTextColor(Color.WHITE)
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 16)
        }

        val espSwitch = Switch(this).apply {
            text = "ESP противников"
            setTextColor(Color.WHITE)
            isChecked = espEnabled
            setOnCheckedChangeListener { _, isChecked ->
                espEnabled = isChecked
                applyCheatState()
            }
        }

        val aimbotSwitch = Switch(this).apply {
            text = "Aimbot"
            setTextColor(Color.WHITE)
            isChecked = aimbotEnabled
            setOnCheckedChangeListener { _, isChecked ->
                aimbotEnabled = isChecked
                applyCheatState()
            }
        }

        val fovLabel = TextView(this).apply {
            text = "Aimbot FOV: $aimbotFov"
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(0, 14, 0, 4)
        }

        val fovSeek = SeekBar(this).apply {
            max = 360
            progress = aimbotFov
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    aimbotFov = progress.coerceAtLeast(10)
                    fovLabel.text = "Aimbot FOV: $aimbotFov"
                    applyCheatState()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }

        val smoothLabel = TextView(this).apply {
            text = "Aimbot Smooth: $aimbotSmooth%"
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(0, 10, 0, 4)
        }

        val smoothSeek = SeekBar(this).apply {
            max = 100
            progress = aimbotSmooth
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    aimbotSmooth = progress.coerceAtLeast(1)
                    smoothLabel.text = "Aimbot Smooth: $aimbotSmooth%"
                    applyCheatState()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }

        val hideBtn = Button(this).apply {
            text = "Скрыть"
            setOnClickListener { removeFloatingMenu() }
        }

        panel.addView(header)
        panel.addView(espSwitch)
        panel.addView(aimbotSwitch)
        panel.addView(fovLabel)
        panel.addView(fovSeek)
        panel.addView(smoothLabel)
        panel.addView(smoothSeek)
        panel.addView(hideBtn)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            620,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80
            y = 160
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(panel, params)
                    true
                }
                else -> false
            }
        }

        overlayView = panel
        windowManager.addView(panel, params)
    }

    private fun removeFloatingMenu() {
        overlayView?.let {
            windowManager.removeView(it)
            overlayView = null
        }
    }

    private fun applyCheatState() {
        // Подключение состояния (espEnabled, aimbotEnabled, aimbotFov, aimbotSmooth) к обработчику узла.
    }

    override fun onDestroy() {
        removeFloatingMenu()
        super.onDestroy()
    }
}
