
package com.tiktok.translator

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(32, 32, 32, 32)

        val title = TextView(this)
        title.text = "TikTok 评论翻译器"
        title.textSize = 25f
        title.gravity = Gravity.CENTER

        val description = TextView(this)
        description.text = "原文 + 中文双语翻译\n\n第一版正在开发中"
        description.textSize = 18f
        description.gravity = Gravity.CENTER

        val button = Button(this)
        button.text = "打开无障碍设置"
        button.setOnClickListener {
            startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            )
        }

        layout.addView(title)
        layout.addView(description)
        layout.addView(button)

        setContentView(layout)
    }
}
