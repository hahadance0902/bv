package dev.aaa1115910.bv.util

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Window
import kotlin.math.abs
import kotlin.math.max

/**
 * 遊戲搖桿（Gamepad / Joystick）全局支援：
 * - 攔截搖桿與十字鍵帽（Hat Switch）事件並轉換為單次 DPAD 事件，避免系統重複發送導致一次移動兩格
 * - 支援實體 D-Pad 與類比搖桿長壓連續發送方向鍵
 * - 支援右類比搖桿與類比扳機（L2/R2）快轉/倒轉與音量控制
 * - 支援搖桿 A / B 鍵對應確認（DPAD_CENTER）與返回（BACK）
 */
object GamepadController : Application.ActivityLifecycleCallbacks {
    private const val STICK_DEADZONE = 0.5f
    private const val INITIAL_REPEAT_DELAY_MS = 350L
    private const val REPEAT_INTERVAL_MS = 130L
    private const val HARDWARE_DPAD_SUPPRESS_HAT_MS = 400L

    fun install(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        val window = activity.window ?: return
        val originalCallback = window.callback ?: return
        if (originalCallback !is GamepadWindowCallback) {
            window.callback = GamepadWindowCallback(originalCallback)
        }
    }

    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityResumed(activity: Activity) {}

    override fun onActivityPaused(activity: Activity) {
        (activity.window?.callback as? GamepadWindowCallback)?.resetState()
    }

    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {
        (activity.window?.callback as? GamepadWindowCallback)?.resetState()
    }

    private class GamepadWindowCallback(
        private val originalCallback: Window.Callback
    ) : Window.Callback by originalCallback {

        private val handler = Handler(Looper.getMainLooper())

        private var currentStickDpadKeyCode: Int = 0
        private var stickDpadRepeatCount: Int = 0
        private val stickDpadRepeatRunnable = object : Runnable {
            override fun run() {
                if (currentStickDpadKeyCode != 0) {
                    stickDpadRepeatCount++
                    dispatchSyntheticKey(KeyEvent.ACTION_DOWN, currentStickDpadKeyCode, stickDpadRepeatCount)
                    handler.postDelayed(this, REPEAT_INTERVAL_MS)
                }
            }
        }

        private var currentHardwareDpadKeyCode: Int = 0
        private var hardwareDpadRepeatCount: Int = 0
        private var lastHardwareDpadTime: Long = 0L
        private val hardwareDpadRepeatRunnable = object : Runnable {
            override fun run() {
                if (currentHardwareDpadKeyCode != 0) {
                    hardwareDpadRepeatCount++
                    dispatchSyntheticKey(KeyEvent.ACTION_DOWN, currentHardwareDpadKeyCode, hardwareDpadRepeatCount)
                    handler.postDelayed(this, REPEAT_INTERVAL_MS)
                }
            }
        }

        private var currentSecondaryKeyCode: Int = 0
        private var secondaryRepeatCount: Int = 0
        private val secondaryRepeatRunnable = object : Runnable {
            override fun run() {
                if (currentSecondaryKeyCode != 0) {
                    secondaryRepeatCount++
                    dispatchSyntheticKey(KeyEvent.ACTION_DOWN, currentSecondaryKeyCode, secondaryRepeatCount)
                    handler.postDelayed(this, REPEAT_INTERVAL_MS)
                }
            }
        }

        fun resetState() {
            handler.removeCallbacks(stickDpadRepeatRunnable)
            handler.removeCallbacks(hardwareDpadRepeatRunnable)
            handler.removeCallbacks(secondaryRepeatRunnable)
            currentStickDpadKeyCode = 0
            stickDpadRepeatCount = 0
            currentHardwareDpadKeyCode = 0
            hardwareDpadRepeatCount = 0
            currentSecondaryKeyCode = 0
            secondaryRepeatCount = 0
        }

        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            // 對實體 D-Pad 提供長壓連續發送（部分藍牙手把不會自動送出 repeatCount > 0）
            val isDpadKey = event.keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT

            if (isDpadKey && event.deviceId != -1) {
                lastHardwareDpadTime = SystemClock.uptimeMillis()
                when (event.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (event.repeatCount == 0) {
                            handler.removeCallbacks(hardwareDpadRepeatRunnable)
                            currentHardwareDpadKeyCode = event.keyCode
                            hardwareDpadRepeatCount = 0
                            handler.postDelayed(hardwareDpadRepeatRunnable, INITIAL_REPEAT_DELAY_MS)
                        } else {
                            // 若硬體本身已有連續觸發，取消軟體連發避免重複
                            handler.removeCallbacks(hardwareDpadRepeatRunnable)
                        }
                    }
                    KeyEvent.ACTION_UP -> {
                        if (event.keyCode == currentHardwareDpadKeyCode) {
                            handler.removeCallbacks(hardwareDpadRepeatRunnable)
                            currentHardwareDpadKeyCode = 0
                            hardwareDpadRepeatCount = 0
                        }
                    }
                }
            }

            val mappedKeyCode = when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_A -> KeyEvent.KEYCODE_DPAD_CENTER
                KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BACK
                else -> 0
            }

            if (mappedKeyCode != 0) {
                val mappedEvent = KeyEvent(
                    event.downTime,
                    event.eventTime,
                    event.action,
                    mappedKeyCode,
                    event.repeatCount,
                    event.metaState,
                    event.deviceId,
                    event.scanCode,
                    event.flags,
                    event.source
                )
                return originalCallback.dispatchKeyEvent(mappedEvent)
            }

            return originalCallback.dispatchKeyEvent(event)
        }

        override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
            val isJoystickOrGamepad =
                (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
                    (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD

            if (isJoystickOrGamepad) {
                if (event.action == MotionEvent.ACTION_MOVE) {
                    val newDpadKeyCode = resolveDpadKeyCode(event)
                    if (newDpadKeyCode != currentStickDpadKeyCode) {
                        handler.removeCallbacks(stickDpadRepeatRunnable)
                        if (currentStickDpadKeyCode != 0) {
                            dispatchSyntheticKey(KeyEvent.ACTION_UP, currentStickDpadKeyCode, 0)
                        }
                        currentStickDpadKeyCode = newDpadKeyCode
                        stickDpadRepeatCount = 0
                        if (newDpadKeyCode != 0) {
                            dispatchSyntheticKey(KeyEvent.ACTION_DOWN, newDpadKeyCode, 0)
                            handler.postDelayed(stickDpadRepeatRunnable, INITIAL_REPEAT_DELAY_MS)
                        }
                    }

                    val newSecondaryKeyCode = resolveSecondaryKeyCode(event)
                    if (newSecondaryKeyCode != currentSecondaryKeyCode) {
                        handler.removeCallbacks(secondaryRepeatRunnable)
                        if (currentSecondaryKeyCode != 0) {
                            dispatchSyntheticKey(KeyEvent.ACTION_UP, currentSecondaryKeyCode, 0)
                        }
                        currentSecondaryKeyCode = newSecondaryKeyCode
                        secondaryRepeatCount = 0
                        if (newSecondaryKeyCode != 0) {
                            dispatchSyntheticKey(KeyEvent.ACTION_DOWN, newSecondaryKeyCode, 0)
                            handler.postDelayed(secondaryRepeatRunnable, INITIAL_REPEAT_DELAY_MS)
                        }
                    }
                }
                // 一律消費搖桿 GenericMotionEvent，防止系統 ViewRootImpl 再次合成重複的 DPAD 按鍵
                return true
            }

            return originalCallback.dispatchGenericMotionEvent(event)
        }

        private fun resolveDpadKeyCode(event: MotionEvent): Int {
            val axisX = getCenteredAxis(event, MotionEvent.AXIS_X)
            val axisY = getCenteredAxis(event, MotionEvent.AXIS_Y)

            // 若剛收到實體 D-Pad 按鍵，暫時忽略 Hat Switch 以免同一個十字鍵雙重觸發
            val suppressHat = SystemClock.uptimeMillis() - lastHardwareDpadTime < HARDWARE_DPAD_SUPPRESS_HAT_MS
            val hatX = if (suppressHat) 0f else getCenteredAxis(event, MotionEvent.AXIS_HAT_X)
            val hatY = if (suppressHat) 0f else getCenteredAxis(event, MotionEvent.AXIS_HAT_Y)

            val x = if (abs(hatX) > abs(axisX)) hatX else axisX
            val y = if (abs(hatY) > abs(axisY)) hatY else axisY

            if (abs(x) < STICK_DEADZONE && abs(y) < STICK_DEADZONE) return 0

            return if (abs(x) >= abs(y)) {
                if (x < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
            } else {
                if (y < 0) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN
            }
        }

        private fun resolveSecondaryKeyCode(event: MotionEvent): Int {
            val lTrigger = max(
                event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_BRAKE)
            )
            val rTrigger = max(
                event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_GAS)
            )
            if (lTrigger >= STICK_DEADZONE && lTrigger > rTrigger) {
                return KeyEvent.KEYCODE_MEDIA_REWIND
            }
            if (rTrigger >= STICK_DEADZONE && rTrigger > lTrigger) {
                return KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
            }

            val rightX = getCenteredAxis(event, MotionEvent.AXIS_Z)
            val rightY = getCenteredAxis(event, MotionEvent.AXIS_RZ)
            if (abs(rightX) < STICK_DEADZONE && abs(rightY) < STICK_DEADZONE) return 0

            return if (abs(rightX) >= abs(rightY)) {
                if (rightX < 0) KeyEvent.KEYCODE_MEDIA_REWIND else KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
            } else {
                if (rightY < 0) KeyEvent.KEYCODE_VOLUME_UP else KeyEvent.KEYCODE_VOLUME_DOWN
            }
        }

        private fun getCenteredAxis(event: MotionEvent, axis: Int): Float {
            val range = event.device?.getMotionRange(axis, event.source) ?: return 0f
            val value = event.getAxisValue(axis)
            val flat = max(range.flat, 0.15f)
            return if (abs(value) > flat) value else 0f
        }

        private fun dispatchSyntheticKey(action: Int, keyCode: Int, repeatCount: Int) {
            val now = SystemClock.uptimeMillis()
            val syntheticEvent = KeyEvent(
                now,
                now,
                action,
                keyCode,
                repeatCount,
                0,
                -1,
                0,
                KeyEvent.FLAG_FROM_SYSTEM,
                InputDevice.SOURCE_DPAD
            )
            originalCallback.dispatchKeyEvent(syntheticEvent)
        }
    }
}
