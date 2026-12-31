package com.y7ji.keyboard

import android.content.ClipDescription
import android.content.Context
import android.content.ClipboardManager
import android.inputmethodservice.InputMethodService
import android.os.Vibrator
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class KeyboardImeService : InputMethodService() {
    private val languages = listOf(
        "العربية", "English", "Türkçe", "Français", "فارسی",
        "Español",
    )
    private var languageIndex = 0
    private var panel = Panel.LETTERS
    private var shifted = false
    private var root: LinearLayout? = null

    private enum class Panel { LETTERS, DECORATIONS, SYMBOLS, FAVORITES, CLIPBOARD }

    override fun onCreate() {
        super.onCreate()
        languageIndex = getSharedPreferences("y7ji_keyboard_settings", MODE_PRIVATE)
            .getInt("language_index", 0)
            .coerceIn(languages.indices)
    }

    override fun onCreateInputView(): View = buildKeyboard()

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        panel = Panel.LETTERS
        shifted = false
        render()
    }

    private fun buildKeyboard(): View {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(5), dp(4), dp(6))
        }
        render()
        return root!!
    }

    private fun render() {
        val container = root ?: return
        val theme = KeyboardPrefs.theme(this)
        container.removeAllViews()
        container.setBackgroundColor(theme.background)

        val toolbar = row(container)
        addTool(toolbar, "🌐 ${languages[languageIndex]}") {
            languageIndex = (languageIndex + 1) % languages.size
            getSharedPreferences("y7ji_keyboard_settings", MODE_PRIVATE)
                .edit().putInt("language_index", languageIndex).apply()
            shifted = false
            render()
        }
        addTool(toolbar, "⌨") { panel = Panel.LETTERS; render() }
        addTool(toolbar, "✨") { panel = Panel.DECORATIONS; render() }
        addTool(toolbar, "☺") { panel = Panel.SYMBOLS; render() }
        if (isPasswordField()) {
            addTool(toolbar, "🔒") {
                android.widget.Toast.makeText(
                    this,
                    "الحافظة والعبارات المفضلة مخفية في حقول كلمات المرور.",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        } else {
            addTool(toolbar, "★") { panel = Panel.FAVORITES; render() }
            addTool(toolbar, "📋") { panel = Panel.CLIPBOARD; render() }
        }
        addTool(toolbar, "◐") {
            KeyboardPrefs.cycleTheme(this)
            render()
        }

        when (panel) {
            Panel.LETTERS -> renderLetters(container)
            Panel.DECORATIONS -> renderDecorations(container)
            Panel.SYMBOLS -> renderSymbols(container)
            Panel.FAVORITES -> renderFavorites(container)
            Panel.CLIPBOARD -> renderClipboard(container)
        }
    }

    private fun renderLetters(container: LinearLayout) {
        rowsForLanguage().forEach { keyRow ->
            val keyboardRow = row(container)
            if (languages[languageIndex] == "العربية" || languages[languageIndex] == "فارسی") {
                keyboardRow.layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            keyRow.split(" ").forEach { character ->
                val shown = if (shifted && supportsCase()) uppercase(character) else character
                addKey(keyboardRow, shown) { onCharacter(character) }
            }
        }

        val controls = row(container)
        if (supportsCase()) {
            addTool(controls, if (shifted) "⬆" else "⇧") {
                shifted = !shifted
                render()
            }
        } else {
            addKey(controls, "؟") { commitText("؟") }
        }
        addTool(controls, "?123") { panel = Panel.SYMBOLS; render() }
        addKey(controls, ",") { commitText(",") }
        addTool(controls, "مسافة") { onSpace() }
        addKey(controls, ".") { commitText(".") }
        addTool(controls, deleteLabel()) { onDelete() }
        addTool(controls, actionLabel()) { onAction() }
    }

    private fun renderDecorations(container: LinearLayout) {
        val hint = TextView(this).apply {
            text = "اكتب كلمة أو حدّد نصًا، ثم اختر نمطًا لتطبيقه ✨"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(KeyboardPrefs.theme(this@KeyboardImeService).accent)
            setPadding(dp(4), dp(8), dp(4), dp(8))
        }
        container.addView(hint)

        TextStyles.styles.chunked(4).forEach { styles ->
            val styleRow = row(container)
            styles.forEach { style ->
                addTool(styleRow, style.title) { transformPreviousWord(style.transform) }
            }
        }
        val keys = row(container)
        addTool(keys, "حروف") { panel = Panel.LETTERS; render() }
        addTool(keys, "رموز") { panel = Panel.SYMBOLS; render() }
        addTool(keys, "مسافة") { onSpace() }
        addTool(keys, deleteLabel()) { onDelete() }
    }

    private fun renderSymbols(container: LinearLayout) {
        val digits = row(container)
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
            .forEach { digit -> addKey(digits, digit) { commitText(digit) } }

        val punctuation = row(container)
        listOf("@", "#", "\$", "%", "&", "-", "+", "(", ")", "/")
            .forEach { symbol -> addKey(punctuation, symbol) { commitText(symbol) } }

        listOf(
            listOf("😀", "😂", "🥰", "😍", "😊", "😎", "😭", "🔥"),
            listOf("✨", "🌸", "🌙", "⭐", "💜", "🖤", "🤍", "💫"),
            listOf("♡", "♥", "♪", "✓", "→", "★", "∞", "☾"),
            listOf("حروف", "مسافة", "⌫", actionLabel()),
        ).forEachIndexed { index, symbols ->
            val symbolRow = row(container)
            symbols.forEach { symbol ->
                when {
                    symbol == "حروف" -> addTool(symbolRow, symbol) {
                        panel = Panel.LETTERS
                        render()
                    }
                    symbol == "مسافة" -> addTool(symbolRow, symbol) { onSpace() }
                    symbol == "⌫" -> addTool(symbolRow, symbol) { onDelete() }
                    index == 3 && symbol == actionLabel() -> addTool(symbolRow, symbol) { onAction() }
                    else -> addKey(symbolRow, symbol) { commitText(symbol) }
                }
            }
        }
    }

    private fun renderFavorites(container: LinearLayout) {
        val favorites = KeyboardPrefs.favorites(this)
        if (favorites.isEmpty()) {
            container.addView(TextView(this).apply {
                text = "أضف عباراتك المفضلة من تطبيق Y7JI KEYBOARD."
                gravity = Gravity.CENTER
                setTextColor(KeyboardPrefs.theme(this@KeyboardImeService).text)
                setPadding(0, dp(20), 0, dp(20))
            })
        }
        favorites.chunked(3).forEach { phrases ->
            val favoriteRow = row(container)
            phrases.forEach { phrase ->
                addTool(favoriteRow, phrase) { commitText(phrase) }
            }
        }
        val controls = row(container)
        addTool(controls, "حروف") { panel = Panel.LETTERS; render() }
        addTool(controls, "مسافة") { onSpace() }
        addTool(controls, deleteLabel()) { onDelete() }
    }

    private fun renderClipboard(container: LinearLayout) {
        if (isPasswordField()) {
            container.addView(TextView(this).apply {
                text = "الحافظة غير متاحة في حقول كلمات المرور."
                gravity = Gravity.CENTER
                setTextColor(KeyboardPrefs.theme(this@KeyboardImeService).text)
                setPadding(0, dp(18), 0, dp(18))
            })
            return
        }

        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        val hasPlainText = clipboard.primaryClipDescription
            ?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true
        val clipboardText = if (hasPlainText && clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
        } else {
            ""
        }

        if (clipboardText.isBlank()) {
            container.addView(TextView(this).apply {
                this.text = "لا يوجد نص في الحافظة."
                gravity = Gravity.CENTER
                setTextColor(KeyboardPrefs.theme(this@KeyboardImeService).text)
                setPadding(0, dp(18), 0, dp(18))
            })
        } else {
            container.addView(TextView(this).apply {
                this.text = "اضغط على النص لإدراجه. لا تحفظ اللوحة محتوى الحافظة."
                gravity = Gravity.CENTER
                setTextColor(KeyboardPrefs.theme(this@KeyboardImeService).text)
                setPadding(dp(4), dp(8), dp(4), dp(8))
            })
            val preview = clipboardText.take(55) + if (clipboardText.length > 55) "…" else ""
            val clipboardRow = row(container)
            addTool(clipboardRow, preview) { commitText(clipboardText) }
        }

        val controls = row(container)
        addTool(controls, "حروف") { panel = Panel.LETTERS; render() }
        addTool(controls, "مسافة") { onSpace() }
        addTool(controls, deleteLabel()) { onDelete() }
    }

    private fun rowsForLanguage(): List<String> = when (languages[languageIndex]) {
        "العربية" -> listOf(
            "ض ص ث ق ف غ ع ه خ ح ج د",
            "ش س ي ب ل ا ت ن م ك ط",
            "ئ ء ؤ ر لا ى ة و ز ظ",
        )
        "فارسی" -> listOf(
            "ض ص ث ق ف غ ع ه خ ح ج چ",
            "ش س ی ب ل ا ت ن م ک گ",
            "ظ ط ز ر ذ د پ و ژ آ",
        )
        else -> when (languages[languageIndex]) {
            "Türkçe" -> listOf("q w e r t y u ı o p ğ ü", "a s d f g h j k l ş i", "z x c v b n m ö ç")
            "Français" -> listOf("a z e r t y u i o p", "q s d f g h j k l m", "w x c v b n m é è à ç")
            "Español" -> listOf("q w e r t y u i o p", "a s d f g h j k l ñ", "z x c v b n m á é í ó ú")
            else -> listOf("q w e r t y u i o p", "a s d f g h j k l", "z x c v b n m")
        }
    }

    private fun onCharacter(character: String) {
        val output = if (shifted && supportsCase()) uppercase(character) else character
        commitText(output)
        if (shifted) {
            shifted = false
            render()
        }
    }

    private fun onSpace() {
        commitText(" ")
    }

    private fun onDelete() {
        clickFeedback()
        val connection = currentInputConnection ?: return
        val selected = connection.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            connection.commitText("", 1)
        } else {
            val beforeCursor = connection.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            val deleteLength = if (
                beforeCursor.length >= 2 &&
                Character.isSurrogatePair(beforeCursor[beforeCursor.length - 2], beforeCursor.last())
            ) 2 else 1
            connection.deleteSurroundingText(deleteLength, 0)
        }
    }

    private fun onAction() {
        val info = currentInputEditorInfo
        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            currentInputConnection?.performEditorAction(action)
        } else {
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    private fun transformPreviousWord(transform: (String) -> String) {
        val connection = currentInputConnection ?: return
        val selected = connection.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
            connection.commitText(transform(selected), 1)
            return
        }

        val beforeCursor = connection.getTextBeforeCursor(500, 0)?.toString().orEmpty()
        val word = beforeCursor.takeLastWhile { !it.isWhitespace() }
        if (word.isEmpty()) {
            android.widget.Toast.makeText(this, "اكتب كلمة أولًا أو حدّد النص", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        connection.deleteSurroundingText(word.length, 0)
        connection.commitText(transform(word), 1)
    }

    private fun commitText(text: String) {
        clickFeedback()
        currentInputConnection?.commitText(text, 1)
    }

    private fun supportsCase(): Boolean =
        languages[languageIndex] !in setOf("العربية", "فارسی")

    private fun isPasswordField(): Boolean {
        val inputType = currentInputEditorInfo?.inputType ?: return false
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (inputClass) {
            InputType.TYPE_CLASS_TEXT -> variation in setOf(
                InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            )
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    private fun uppercase(character: String): String {
        val locale = when (languages[languageIndex]) {
            "Türkçe" -> Locale.forLanguageTag("tr")
            "Français" -> Locale.FRENCH
            "Español" -> Locale.forLanguageTag("es")
            else -> Locale.ENGLISH
        }
        return character.uppercase(locale)
    }

    private fun actionLabel(): String = when (
        currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
    ) {
        EditorInfo.IME_ACTION_GO -> "اذهب"
        EditorInfo.IME_ACTION_SEARCH -> "بحث"
        EditorInfo.IME_ACTION_SEND -> "إرسال"
        EditorInfo.IME_ACTION_NEXT -> "التالي"
        else -> "تم"
    }

    private fun deleteLabel() = "⌫"

    private fun row(container: LinearLayout): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            container.addView(
                this,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(48),
                ),
            )
        }

    private fun addKey(row: LinearLayout, label: String, onClick: () -> Unit) {
        val theme = KeyboardPrefs.theme(this)
        val button = Button(this).apply {
            text = label
            textSize = if (label.length > 1) 15f else 20f
            setTextColor(theme.text)
            setBackgroundColor(theme.key)
            contentDescription = label
            setOnClickListener { onClick() }
            setPadding(dp(2), 0, dp(2), 0)
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
        }
        row.addView(button, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
            setMargins(dp(2), dp(2), dp(2), dp(2))
        })
    }

    private fun addTool(row: LinearLayout, label: String, onClick: () -> Unit) {
        val theme = KeyboardPrefs.theme(this)
        val button = Button(this).apply {
            text = label
            textSize = 13f
            setTextColor(theme.accent)
            setBackgroundColor(theme.key)
            contentDescription = label
            setOnClickListener { onClick() }
            setPadding(dp(2), 0, dp(2), 0)
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
        }
        row.addView(button, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
            setMargins(dp(2), dp(2), dp(2), dp(2))
        })
    }

    private fun clickFeedback() {
        if (!KeyboardPrefs.vibrationEnabled(this)) return
        @Suppress("DEPRECATION")
        (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).vibrate(12)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
