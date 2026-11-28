package org.fossify.gallery.debugtools

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log

/**
 * Debug builds only: plays "another app" asking this app for media, and logs what comes back.
 * adb shell am start -n org.fossify.gallery.debug/org.fossify.gallery.debugtools.PickTestActivity \
 *   --es action android.intent.action.GET_CONTENT --es type image/\* [--ez multiple true]
 * then: adb logcat -s PickTest
 */
class PickTestActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val request = Intent(intent.getStringExtra("action") ?: Intent.ACTION_GET_CONTENT).apply {
            type = intent.getStringExtra("type") ?: "image/*"
            setPackage(packageName)
            if (action == Intent.ACTION_GET_CONTENT) addCategory(Intent.CATEGORY_OPENABLE)
            if (intent.getBooleanExtra("multiple", false)) putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        Log.i(TAG, "request $request")
        @Suppress("DEPRECATION")
        startActivityForResult(request, 1)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val clip = data?.clipData
        val clipUris = (0 until (clip?.itemCount ?: 0)).joinToString { clip!!.getItemAt(it).uri.toString() }
        Log.i(TAG, "result code=$resultCode data=${data?.data} type=${data?.type} clip=[$clipUris] flags=${data?.flags}")
        finish()
    }

    companion object {
        private const val TAG = "PickTest"
    }
}
