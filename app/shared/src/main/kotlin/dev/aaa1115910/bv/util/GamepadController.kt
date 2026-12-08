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
 * - 將左類比搖桿與十字鍵帽（Hat Switch）轉換為標準 DPAD 方向鍵事件，支援長按連發
 * - 將右類比搖桿與類比扳機（L2/R2）轉換為快轉/倒轉與音量控制事件
 * - 將搖桿 A / B 鍵對應為確認（DPAD_CENTER）與返回（BACK）
 */
object GamepadController : Application.ActivityLifecycleCallbacks {
    private const val STICK_DEADZONE = 0.5f
    private const val INITIAL_REPEAT_DELAY_MS = 350L
    private const val REPEAT_INTERVAL_MS = 150L

    fun install(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        val window = activity.window ?: return
        val originalCallback = window.callback ?: return
        if (originalCallback !is GamepadWindowCallback) {
            window.callback = GamepadWindowCallback(activity, originalCallback)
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
        private val activity: Activity,
        private val originalCallback: Window.Callback
    ) : Window.Callback by originalCallback {

        private val handler = Handler(Looper.getMainLooper())

        private var currentDpadKeyCode: Int = 0
        private var dpadRepeatCount: Int = 0
        private val dpadRepeatRunnable = object : Runnable {
            override fun run() {
                if (currentDpadKeyCode != 0) {
                    dpadRepeatCount++
                    dispatchSyntheticKey(KeyEvent.ACTION_DOWN, currentDpadKeyCode, dpadRepeatCount)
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
            handler.removeCallbacks(dpadRepeatRunnable)
            handler.removeCallbacks(secondaryRepeatRunnable)
            currentDpadKeyCode = 0
            dpadRepeatCount = 0
            currentSecondaryKeyCode = 0
            secondaryRepeatCount = 0
        }

        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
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

            if (isJoystickOrGamepad && event.action == MotionEvent.ACTION_MOVE) {
                val newDpadKeyCode = resolveDpadKeyCode(event)
                if (newDpadKeyCode != currentDpadKeyCode) {
                    handler.removeCallbacks(dpadRepeatRunnable)
                    if (currentDpadKeyCode != 0) {
                        dispatchSyntheticKey(KeyEvent.ACTION_UP, currentDpadKeyCode, 0)
                    }
                    currentDpadKeyCode = newDpadKeyCode
                    dpadRepeatCount = 0
                    if (newDpadKeyCode != 0) {
                        dispatchSyntheticKey(KeyEvent.ACTION_DOWN, newDpadKeyCode, 0)
                        handler.postDelayed(dpadRepeatRunnable, INITIAL_REPEAT_DELAY_MS)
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

                if (newDpadKeyCode != 0 || newSecondaryKeyCode != 0) {
                    return true
                }
            }

            return originalCallback.dispatchGenericMotionEvent(event)
        }

        private fun resolveDpadKeyCode(event: MotionEvent): Int {
            val axisX = getCenteredAxis(event, MotionEvent.AXIS_X)
            val axisY = getCenteredAxis(event, MotionEvent.AXIS_Y)
            val hatX = getCenteredAxis(event, MotionEvent.AXIS_HAT_X)
            val hatY = getCenteredAxis(event, MotionEvent.AXIS_HAT_Y)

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
            activity.window?.decorView?.dispatchKeyEvent(syntheticEvent)
        }
    }
}
