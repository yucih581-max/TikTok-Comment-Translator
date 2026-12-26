
package com.tiktok.translator

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.util.Log

class CommentAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(
        event: AccessibilityEvent?
    ) {
        if (event == null) return

        val texts = event.text
        for (text in texts) {
            Log.d(
                "TikTokTranslator",
                text.toString()
            )
        }
    }

    override fun onInterrupt() {
        Log.d("TikTokTranslator", "Service interrupted")
    }
}
