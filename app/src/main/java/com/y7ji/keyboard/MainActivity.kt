package com.y7ji.keyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private val horizontalPadding = 20

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    private fun render() {
        val theme = KeyboardPrefs.theme(this)
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(horizontalPadding), dp(24), dp(horizontalPadding), dp(24))
            setBackgroundColor(theme.background)
        }
        val scroll = ScrollView(this).apply {
            addView(page)
            setFillViewport(true)
        }

        page.addView(TextView(this).apply {
            text = "Y7JI KEYBOARD ⌨️"
            textSize = 26f
            setTextColor(theme.accent)
            gravity = Gravity.CENTER
        }, matchWidth())

        page.addView(TextView(this).apply {
            text = "لوحة كتابة وزخرفة تعمل على جهازك. لا تجمع كلماتك ولا تتصل بالإنترنت."
            textSize = 16f
            setTextColor(theme.text)
            setPadding(0, dp(12), 0, dp(18))
        }, matchWidth())

        page.addView(actionButton("١. تفعيل لوحة المفاتيح", theme.accent) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }, matchWidth())

        page.addView(actionButton("٢. اختيار Y7JI KEYBOARD", theme.accent) {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .showInputMethodPicker()
        }, matchWidth())

        page.addView(sectionTitle("المظهر"), matchWidth())
        page.addView(actionButton("تغيير اللون: ${theme.label}", theme.accent) {
            KeyboardPrefs.cycleTheme(this)
            render()
        }, matchWidth())

        val vibration = Switch(this).apply {
            text = "اهتزاز خفيف عند لمس الأزرار"
            setTextColor(theme.text)
            isChecked = KeyboardPrefs.vibrationEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                KeyboardPrefs.setVibrationEnabled(this@MainActivity, checked)
            }
        }
        page.addView(vibration, matchWidth())

        page.addView(sectionTitle("عباراتك المفضلة"), matchWidth())
        val phraseInput = EditText(this).apply {
            hint = "اكتب عبارة لإضافتها إلى الكيبورد"
            textSize = 16f
            setTextColor(theme.text)
            setHintTextColor(theme.text)
            minLines = 1
            maxLines = 3
            setSingleLine(false)
        }
        page.addView(phraseInput, matchWidth())
        page.addView(actionButton("إضافة العبارة", theme.accent) {
            val phrase = phraseInput.text.toString().trim()
            if (phrase.isNotEmpty()) {
                KeyboardPrefs.addFavorite(this, phrase)
                render()
            }
        }, matchWidth())

        KeyboardPrefs.favorites(this).forEach { phrase ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(TextView(this).apply {
                text = phrase
                textSize = 15f
                setTextColor(theme.text)
            }, LinearLayout.LayoutParams(0, dp(48), 1f))
            row.addView(actionButton("حذف", theme.accent) {
                KeyboardPrefs.removeFavorite(this, phrase)
                render()
            })
            page.addView(row, matchWidth())
        }

        page.addView(sectionTitle("اللغات"), matchWidth())
        page.addView(TextView(this).apply {
            text = "العربية، الإنجليزية، التركية، الفرنسية، الفارسية، والإسبانية. يمكن التبديل بينها من زر 🌐 في لوحة المفاتيح."
            textSize = 15f
            setTextColor(theme.text)
        }, matchWidth())

        page.addView(sectionTitle("الخصوصية"), matchWidth())
        page.addView(TextView(this).apply {
            text = "لا تطلب اللوحة إذن الإنترنت، ولا تحفظ النصوص التي تكتبها. تحفظ العبارات التي تضيفها بنفسك وإعدادات المظهر محليًا على الجهاز. قد تعرض بعض التطبيقات تحذيرًا عامًا عند تفعيل أي لوحة مفاتيح خارجية."
            textSize = 15f
            setTextColor(theme.text)
        }, matchWidth())

        setContentView(scroll)
    }

    private fun sectionTitle(title: String) = TextView(this).apply {
        text = title
        textSize = 19f
        setTextColor(KeyboardPrefs.theme(this@MainActivity).text)
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(0, 22, 0, 8)
    }

    private fun actionButton(title: String, color: Int, onClick: () -> Unit) =
        Button(this).apply {
            text = title
            setTextColor(color)
            setOnClickListener { onClick() }
        }

    private fun matchWidth() =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
}
