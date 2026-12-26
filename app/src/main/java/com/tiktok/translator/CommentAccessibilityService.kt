
package com.tiktok.translator

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions

class CommentAccessibilityService : AccessibilityService() {

    private var translator: Translator? = null
    private var modelReady = false
    private var windowManager: WindowManager? = null
    private var overlay: TextView? = null

    private val handler = Handler(Looper.getMainLooper())

    private val scanTask = Runnable {
        scanScreen()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()

        windowManager =
            getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.CHINESE)
            .build()

        translator = Translation.getClient(options)

        translator?.downloadModelIfNeeded(
            DownloadConditions.Builder().build()
        )?.addOnSuccessListener {
            modelReady = true
            scanScreen()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        handler.removeCallbacks(scanTask)
        handler.postDelayed(scanTask, 800)
    }

    private fun scanScreen() {
        if (!modelReady) return

        val root = rootInActiveWindow ?: return
        val comments = mutableListOf<String>()

        collectText(root, comments)

        if (comments.isEmpty()) return

        translateComments(comments)
    }

    private fun collectText(
        node: AccessibilityNodeInfo?,
        result: MutableList<String>
    ) {
        if (node == null || result.size >= 6) return

        val text = node.text?.toString()?.trim()

        if (!text.isNullOrEmpty()
            && text.length >= 2
            && text.length <= 300
            && text.any { it in 'A'..'Z' || it in 'a'..'z' }
            && !result.contains(text)
        ) {
            result.add(text)
        }

        for (i in 0 until node.childCount) {
            if (result.size >= 6) break
            collectText(node.getChild(i), result)
        }
    }

    private fun translateComments(texts: List<String>) {
        val currentTranslator = translator ?: return
        val output = StringBuilder()

        fun translateNext(index: Int) {
            if (index >= texts.size) {
                showTranslation(output.toString())
                return
            }

            val original = texts[index]

            currentTranslator.translate(original)
                .addOnSuccessListener { translated ->
                    output.append("原文：")
                        .append(original)
                        .append("\n中文：")
                        .append(translated)
                        .append("\n\n")

                    translateNext(index + 1)
                }
                .addOnFailureListener {
                    translateNext(index + 1)
                }
        }

        translateNext(0)
    }

    private fun showTranslation(content: String) {
        if (content.isBlank()) return

        if (overlay == null) {
            overlay = TextView(this).apply {
                setTextColor(Color.WHITE)
                textSize = 15f
                setPadding(24, 20, 24, 20)
                setBackgroundColor(Color.rgb(35, 35, 35))
            }
        }

        overlay?.text = content

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.BOTTOM
        params.y = 100

        try {
            if (overlay?.parent == null) {
                windowManager?.addView(overlay, params)
            } else {
                windowManager?.updateViewLayout(overlay, params)
            }
        } catch (_: Exception) {
        }
    }

    override fun onInterrupt() {
    }

    override fun onDestroy() {
        handler.removeCallbacks(scanTask)

        try {
            if (overlay?.parent != null) {
                windowManager?.removeView(overlay)
            }
        } catch (_: Exception) {
        }

        translator?.close()
        super.onDestroy()
    }
}
