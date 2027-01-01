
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
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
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

    private var translationPanel: LinearLayout? = null
    private var resultText: TextView? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var manuallyClosed = false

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
        }?.addOnFailureListener {
            modelReady = false
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        handler.removeCallbacks(scanTask)
        handler.postDelayed(scanTask, 800)
    }

    private fun scanScreen() {
        if (!modelReady || manuallyClosed) return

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
                    output.append("英文原文：")
                        .append(original)
                        .append("\n中文翻译：")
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

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun showTranslation(content: String) {
        if (content.isBlank() || manuallyClosed) return

        if (translationPanel == null) {
            createTranslationPanel()
        }

        resultText?.text = content

        try {
            val panel = translationPanel ?: return
            val params = panelParams ?: return

            if (!panel.isAttachedToWindow) {
                windowManager?.addView(panel, params)
            } else {
                panel.visibility = View.VISIBLE
                windowManager?.updateViewLayout(panel, params)
            }
        } catch (_: Exception) {
        }
    }

    private fun createTranslationPanel() {

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(12))
            setBackgroundColor(Color.argb(215, 35, 35, 35))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "英文原文 + 中文翻译 · 按住可拖动"
            textSize = 13f
            setTextColor(Color.WHITE)

            layoutParams = LinearLayout.LayoutParams(
                0,
                dp(42),
                1f
            )
        }

        val closeButton = Button(this).apply {
            text = "×"
            textSize = 22f
            setTextColor(Color.WHITE)
            minWidth = dp(42)
            minimumWidth = dp(42)
            minHeight = dp(42)
            minimumHeight = dp(42)

            setOnClickListener {
                manuallyClosed = true

                try {
                    val panel = translationPanel

                    if (panel != null && panel.isAttachedToWindow) {
                        windowManager?.removeView(panel)
                    }
                } catch (_: Exception) {
                }
            }
        }

        header.addView(title)
        header.addView(closeButton)

        val text = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, dp(8), 0, 0)
        }

        container.addView(header)
        container.addView(text)

        val screenWidth = resources.displayMetrics.widthPixels

        val params = WindowManager.LayoutParams(
            (screenWidth * 0.85f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = dp(12)
        params.y = dp(160)

        var lastX = 0f
        var lastY = 0f

        header.setOnTouchListener { _, event ->

            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    lastX = event.rawX
                    lastY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {

                    params.x = (
                        params.x + event.rawX - lastX
                    ).toInt().coerceAtLeast(0)

                    params.y = (
                        params.y + event.rawY - lastY
                    ).toInt().coerceAtLeast(0)

                    lastX = event.rawX
                    lastY = event.rawY

                    try {
                        if (container.isAttachedToWindow) {
                            windowManager?.updateViewLayout(
                                container,
                                params
                            )
                        }
                    } catch (_: Exception) {
                    }

                    true
                }

                else -> true
            }
        }

        translationPanel = container
        resultText = text
        panelParams = params
    }

    override fun onInterrupt() {
    }

    override fun onDestroy() {
        handler.removeCallbacks(scanTask)

        try {
            val panel = translationPanel

            if (panel != null && panel.isAttachedToWindow) {
                windowManager?.removeView(panel)
            }
        } catch (_: Exception) {
        }

        translator?.close()

        super.onDestroy()
    }
}
