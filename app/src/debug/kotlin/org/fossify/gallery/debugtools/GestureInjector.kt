package org.fossify.gallery.debugtools

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.MotionEvent
import java.lang.ref.WeakReference

/**
 * Debug builds only. Replays a two-finger pinch on the resumed activity, through its normal touch
 * dispatch, so pinch-zoom can be tested over adb (shell cannot inject multi-touch on this device):
 * adb shell am broadcast -n org.fossify.gallery.debug/org.fossify.gallery.debugtools.PinchReceiver \
 *   --ef cx 636 --ef cy 1500 --ef from 700 --ef to 250
 * (from > to pinches fingers together, from < to spreads them; coordinates in window pixels.)
 */
class PinchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val activity = ResumedActivityTracker.current
        if (activity == null) {
            Log.w(TAG, "no resumed activity")
            return
        }
        val cx = intent.getFloatExtra("cx", 0f)
        val cy = intent.getFloatExtra("cy", 0f)
        val from = intent.getFloatExtra("from", 600f)
        val to = intent.getFloatExtra("to", 200f)
        val steps = intent.getIntExtra("steps", 12)
        Handler(Looper.getMainLooper()).post { pinch(activity, cx, cy, from, to, steps) }
    }

    private fun pinch(activity: Activity, cx: Float, cy: Float, from: Float, to: Float, steps: Int) {
        val root = activity.window.decorView
        val downTime = SystemClock.uptimeMillis()
        var time = downTime
        val props = Array(2) { MotionEvent.PointerProperties().apply { id = it; toolType = MotionEvent.TOOL_TYPE_FINGER } }
        fun coords(distance: Float) = Array(2) { i ->
            MotionEvent.PointerCoords().apply {
                x = cx + (if (i == 0) -distance else distance) / 2
                y = cy
                pressure = 1f
                size = 1f
            }
        }

        fun send(action: Int, count: Int, distance: Float) {
            val event = MotionEvent.obtain(downTime, time, action, count, props, coords(distance), 0, 0, 1f, 1f, 0, 0, 0, 0)
            root.dispatchTouchEvent(event)
            event.recycle()
            time += 16
        }

        send(MotionEvent.ACTION_DOWN, 1, from)
        send(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), 2, from)
        for (i in 1..steps) {
            send(MotionEvent.ACTION_MOVE, 2, from + (to - from) * i / steps)
        }
        send(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), 2, to)
        send(MotionEvent.ACTION_UP, 1, to)
        Log.i(TAG, "pinch done on ${activity.javaClass.simpleName} from=$from to=$to")
    }

    companion object {
        private const val TAG = "PinchReceiver"
    }
}

/** Keeps a weak reference to the resumed activity; installed by [ResumedActivityTracker.Installer]. */
object ResumedActivityTracker : Application.ActivityLifecycleCallbacks {
    private var ref: WeakReference<Activity>? = null
    val current get() = ref?.get()

    override fun onActivityResumed(activity: Activity) {
        ref = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) {
        if (ref?.get() === activity) ref = null
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}

    /** Registers the tracker at process start, without touching release code. */
    class Installer : ContentProvider() {
        override fun onCreate(): Boolean {
            (context?.applicationContext as? Application)?.registerActivityLifecycleCallbacks(ResumedActivityTracker)
            return true
        }

        override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
        override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
    }
}
