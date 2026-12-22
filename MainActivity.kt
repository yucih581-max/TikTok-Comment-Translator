
package com.tiktok.translator

import android.app.Activity
import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions

class MainActivity : Activity() {

    private var translator: Translator? = null
    private lateinit var input: EditText
    private lateinit var original: TextView
    private lateinit var translated: TextView
    private lateinit var status: TextView
    private lateinit var translateButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        val title = TextView(this).apply {
            text = "TikTok 评论翻译器"
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
        }

        status = TextView(this).apply {
            text = "等待输入评论"
            textSize = 14f
        }

        input = EditText(this).apply {
            hint = "粘贴外语评论..."
            minLines = 3
            gravity = Gravity.TOP
        }

        translateButton = Button(this).apply {
            text = "翻译成中文"
            setOnClickListener { translateText() }
        }

        original = TextView(this).apply {
            textSize = 16f
        }

        translated = TextView(this).apply {
            textSize = 18f
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(input)
        layout.addView(translateButton)
        layout.addView(TextView(this).apply {
            text = "原文"
            textSize = 18f
        })
        layout.addView(original)
        layout.addView(TextView(this).apply {
            text = "中文翻译"
            textSize = 18f
        })
        layout.addView(translated)

        setContentView(ScrollView(this).apply {
            addView(layout)
        })

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.CHINESE)
            .build()

        translator = Translation.getClient(options)
    }

    private fun translateText() {
        val text = input.text.toString().trim()

        if (text.isEmpty()) {
            Toast.makeText(this, "请先输入评论", Toast.LENGTH_SHORT).show()
            return
        }

        original.text = text
        translated.text = ""
        status.text = "正在准备翻译模型..."
        translateButton.isEnabled = false

        translator?.downloadModelIfNeeded(
            DownloadConditions.Builder().build()
        )?.addOnSuccessListener {

            status.text = "正在翻译..."

            translator?.translate(text)
                ?.addOnSuccessListener { result ->
                    translated.text = result
                    status.text = "翻译完成"
                    translateButton.isEnabled = true
                }
                ?.addOnFailureListener { error ->
                    status.text = "翻译失败：" + error.message
                    translateButton.isEnabled = true
                }

        }?.addOnFailureListener { error ->
            status.text = "模型下载失败：" + error.message
            translateButton.isEnabled = true
        }
    }

    override fun onDestroy() {
        translator?.close()
        super.onDestroy()
    }
}
