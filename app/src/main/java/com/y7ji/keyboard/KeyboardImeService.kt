package com.y7ji.keyboard

import android.content.ClipDescription
import android.content.Context
import android.content.ClipboardManager
import android.content.res.ColorStateList
import android.inputmethodservice.InputMethodService
import android.os.Vibrator
import android.text.InputType
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView
import android.view.animation.OvershootInterpolator
import java.util.Locale

class KeyboardImeService : InputMethodService() {
    private val languages = listOf(
        "العربية", "English", "Türkçe", "Français", "فارسی",
        "Español",
    )
    private var languageIndex = 0
    private var panel = Panel.LETTERS
    private var shifted = false
    private var root: NeonKeyboardLayout? = null
    private var keyboardHost: LinearLayout? = null

    private enum class Panel { LETTERS, DECORATIONS, SYMBOLS, EMOJI, FAVORITES, CLIPBOARD }
    private var emojiCategory = "الحديثة"

    private val emojiCategories = linkedMapOf(
        "الحديثة" to emptyList(),
        "المفضلة" to emptyList(),
        "وجوه" to listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
            "😊", "😇", "🙂", "🙃", "😉", "😍", "🥰", "😘",
            "😋", "😎", "🤩", "🥳", "😭", "😢", "😡", "🤔",
        ),
        "طبيعة" to listOf(
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼",
            "🐨", "🐯", "🦁", "🐮", "🐸", "🐵", "🐧", "🐦",
            "🌸", "🌹", "🌺", "🌻", "🌼", "🌷", "🌱", "🍀",
        ),
        "طعام" to listOf(
            "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇",
            "🍓", "🫐", "🍒", "🍑", "🥭", "🍍", "🥥", "🥝",
            "🍅", "🥑", "🍆", "🥕", "🌽", "🍕", "🍔", "🍰",
        ),
        "رموز" to listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "💔", "💕", "💞", "💖", "💘", "💝", "✨", "⭐",
            "🌙", "🔥", "🎉", "🎁", "⚽", "🏀", "🎵", "✅",
        ),
    )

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
        if (isPasswordField()) emojiCategory = "وجوه"
        render()
    }

    private fun buildKeyboard(): View {
        val keyboard = NeonKeyboardLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(10))
        }
        root = keyboard
        keyboardHost = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = keyboardGravity()
            addView(
                keyboard,
                LinearLayout.LayoutParams(keyboardWidth(), LinearLayout.LayoutParams.WRAP_CONTENT),
            )
        }
        render()
        return keyboardHost!!
    }

    private fun render() {
        val container = root ?: return
        val theme = KeyboardPrefs.theme(this)
        keyboardHost?.gravity = keyboardGravity()
        container.layoutParams = LinearLayout.LayoutParams(
            keyboardWidth(),
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        container.removeAllViews()

        val toolbar = row(container)
        addTool(toolbar, languages[languageIndex], strong = true) {
            languageIndex = (languageIndex + 1) % languages.size
            getSharedPreferences("y7ji_keyboard_settings", MODE_PRIVATE)
                .edit().putInt("language_index", languageIndex).apply()
            shifted = false
            render()
        }
        addTool(toolbar, "حروف", selected = panel == Panel.LETTERS) { panel = Panel.LETTERS; render() }
        addTool(toolbar, "زخرفة", selected = panel == Panel.DECORATIONS) { panel = Panel.DECORATIONS; render() }
        addTool(toolbar, "رموز", selected = panel == Panel.SYMBOLS) { panel = Panel.SYMBOLS; render() }
        addTool(toolbar, "إيموجي", selected = panel == Panel.EMOJI) { panel = Panel.EMOJI; render() }

        val extraTools = row(container)
        addTool(
            extraTools,
            "يد واحدة",
            selected = KeyboardPrefs.oneHandedEnabled(this),
        ) {
            KeyboardPrefs.setOneHandedEnabled(this, !KeyboardPrefs.oneHandedEnabled(this))
            render()
        }
        if (isPasswordField()) {
            addTool(extraTools, "الخصوصية") {
                android.widget.Toast.makeText(
                    this,
                    "الحافظة والعبارات المفضلة مخفية في حقول كلمات المرور.",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        } else {
            addTool(extraTools, "المفضلة", selected = panel == Panel.FAVORITES) { panel = Panel.FAVORITES; render() }
            addTool(extraTools, "الحافظة", selected = panel == Panel.CLIPBOARD) { panel = Panel.CLIPBOARD; render() }
        }
        addTool(extraTools, "تغيير اللون") {
            KeyboardPrefs.cycleTheme(this)
            render()
        }

        container.addView(TextView(this).apply {
            text = when (panel) {
                Panel.LETTERS -> "Y7JI  ·  اكتب بطريقتك"
                Panel.DECORATIONS -> "أنماط وزخارف قابلة للإدراج"
                Panel.SYMBOLS -> "أرقام وعلامات ورموز"
                Panel.EMOJI -> "اختر فئة الإيموجي"
                Panel.FAVORITES -> "عباراتك المحفوظة على جهازك"
                Panel.CLIPBOARD -> "إدراج آمن من الحافظة عند الطلب"
            }
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(theme.accent)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(2), dp(8), 0)
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(28),
        ))

        when (panel) {
            Panel.LETTERS -> renderLetters(container)
            Panel.DECORATIONS -> renderDecorations(container)
            Panel.SYMBOLS -> renderSymbols(container)
            Panel.EMOJI -> renderEmoji(container)
            Panel.FAVORITES -> renderFavorites(container)
            Panel.CLIPBOARD -> renderClipboard(container)
        }

        for (index in 1 until container.childCount) {
            val child = container.getChildAt(index)
            child.alpha = 0f
            child.translationY = dp(7).toFloat()
            child.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(180)
                .setStartDelay((index.coerceAtMost(5) * 18L))
                .setInterpolator(OvershootInterpolator(0.7f))
                .start()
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
                addKey(
                    keyboardRow,
                    shown,
                    alternatives = characterAlternatives(character),
                ) { onCharacter(character) }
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
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val hint = TextView(this).apply {
            text = "اكتب كلمة أو حدّد نصًا، ثم اختر نمطًا لتطبيقه"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(KeyboardPrefs.theme(this@KeyboardImeService).accent)
            setPadding(dp(4), dp(8), dp(4), dp(8))
        }
        content.addView(hint)

        TextStyles.styles.chunked(4).forEach { styles ->
            val styleRow = row(content)
            styles.forEach { style ->
                addTool(styleRow, style.title) { transformPreviousWord(style.transform) }
            }
        }
        container.addView(
            android.widget.ScrollView(this).apply {
                isVerticalScrollBarEnabled = false
                addView(content)
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(155),
            ),
        )
    }

    private fun renderSymbols(container: LinearLayout) {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val digits = row(content)
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
            .forEach { digit -> addKey(digits, digit) { commitText(digit) } }

        listOf(
            listOf("@", "#", "\$", "%", "&", "-", "+", "(", ")", "/"),
            listOf("!", "?", ":", ";", "'", "\"", "*", "=", "_", "\\"),
            listOf("[", "]", "{", "}", "<", ">", "٫", "٬", "٪", "…"),
        ).forEach { symbols ->
            val symbolRow = row(content)
            symbols.forEach { symbol -> addKey(symbolRow, symbol) { commitText(symbol) } }
        }
        container.addView(
            android.widget.ScrollView(this).apply {
                isVerticalScrollBarEnabled = false
                addView(content)
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(125),
            ),
        )

        val controls = row(container)
        addTool(controls, "حروف") { panel = Panel.LETTERS; render() }
        addTool(controls, "زخرفة") { panel = Panel.DECORATIONS; render() }
        addTool(controls, "مسافة") { onSpace() }
        addTool(controls, deleteLabel()) { onDelete() }
        addTool(controls, actionLabel()) { onAction() }
    }

    private fun renderEmoji(container: LinearLayout) {
        val categoryRow = row(container)
        emojiCategories.keys.filterNot { isPasswordField() && it == "المفضلة" }.forEach { category ->
            addTool(categoryRow, category, selected = emojiCategory == category) {
                emojiCategory = category
                render()
            }
        }

        val emojis = when (emojiCategory) {
            "الحديثة" -> KeyboardPrefs.recentEmoji(this)
            "المفضلة" -> KeyboardPrefs.favoriteEmoji(this)
            else -> emojiCategories[emojiCategory].orEmpty()
        }
        if (emojis.isEmpty()) {
            container.addView(TextView(this).apply {
                text = if (emojiCategory == "المفضلة") {
                    "اضغط مطولًا على أي إيموجي لإضافته إلى المفضلة."
                } else {
                    "ستظهر هنا الإيموجيات التي تستخدمها مؤخرًا."
                }
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(KeyboardPrefs.theme(this@KeyboardImeService).text)
                setPadding(dp(8), dp(10), dp(8), dp(10))
            })
        } else {
            emojis.take(20).chunked(10).forEach { emojiRowValues ->
                val emojiRow = row(container)
                emojiRowValues.forEach { emoji ->
                    addKey(emojiRow, emoji, onLongClick = {
                        if (isPasswordField()) {
                            android.widget.Toast.makeText(
                                this,
                                "لا تُحفظ الإيموجيات في حقول كلمات المرور.",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            val added = KeyboardPrefs.toggleFavoriteEmoji(this, emoji)
                            android.widget.Toast.makeText(
                                this,
                                if (added) "أُضيف إلى الإيموجي المفضلة" else "أُزيل من الإيموجي المفضلة",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                            render()
                        }
                    }) {
                        if (!isPasswordField()) KeyboardPrefs.rememberEmoji(this, emoji)
                        commitText(emoji)
                    }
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
                    dp(KeyboardPrefs.keyHeightDp(this@KeyboardImeService) + 5),
                ),
            )
        }

    private fun addKey(
        row: LinearLayout,
        label: String,
        alternatives: List<String> = characterAlternatives(label),
        onLongClick: ((View) -> Unit)? = null,
        onClick: () -> Unit,
    ) {
        val theme = KeyboardPrefs.theme(this)
        val button = TextView(this).apply {
            text = label
            textSize = when {
                label.length > 2 -> 14f
                label.codePointCount(0, label.length) > 1 -> 18f
                else -> 21f
            }
            setTextColor(theme.text)
            typeface = Typeface.create(
                if (label.length == 1) "sans-serif-medium" else "sans-serif",
                Typeface.NORMAL,
            )
            gravity = Gravity.CENTER
            contentDescription = label
            setPadding(dp(1), 0, dp(1), 0)
            background = keyBackground(theme, label.length > 2)
            elevation = dp(2).toFloat()
            setOnClickListener {
                animatePress()
                onClick()
            }
            if (alternatives.isNotEmpty() || onLongClick != null) {
                setOnLongClickListener {
                    if (onLongClick != null) onLongClick(it)
                    else showVariantPopup(it, alternatives)
                    true
                }
            }
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> view.animate().scaleX(0.93f).scaleY(0.91f)
                        .setDuration(80).start()
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.animate()
                        .scaleX(1f).scaleY(1f).setDuration(180)
                        .setInterpolator(OvershootInterpolator(2.2f)).start()
                }
                false
            }
        }
        row.addView(button, LinearLayout.LayoutParams(0, dp(KeyboardPrefs.keyHeightDp(this)), 1f).apply {
            setMargins(dp(3), dp(2), dp(3), dp(3))
        })
    }

    private fun characterAlternatives(character: String): List<String> {
        val variants = when (character) {
            "ا" -> listOf("أ", "إ", "آ", "ٱ")
            "أ", "إ", "آ", "ٱ" -> listOf("ا", "أ", "إ", "آ", "ٱ").filterNot { it == character }
            "ه" -> listOf("ة")
            "ة" -> listOf("ه")
            "ي" -> listOf("ى", "ئ")
            "ى" -> listOf("ي", "ئ")
            "و" -> listOf("ؤ")
            "ؤ" -> listOf("و")
            "ء" -> listOf("أ", "ؤ", "ئ")
            "ئ" -> listOf("ي", "ى", "ء")
            "ل" -> listOf("لا", "لأ", "لإ", "لآ")
            "c", "C" -> listOf("ç", "ć", "č", "Ç", "Ć", "Č")
            "a", "A" -> listOf("á", "à", "â", "ä", "ã", "å", "æ", "Á", "À", "Â", "Ä")
            "e", "E" -> listOf("é", "è", "ê", "ë", "É", "È", "Ê", "Ë")
            "i", "I" -> listOf("í", "ì", "î", "ï", "İ", "Í", "Ì", "Î", "Ï")
            "o", "O" -> listOf("ó", "ò", "ô", "ö", "õ", "ø", "Ó", "Ò", "Ô", "Ö")
            "u", "U" -> listOf("ú", "ù", "û", "ü", "Ú", "Ù", "Û", "Ü")
            "n", "N" -> listOf("ñ", "ń", "Ñ", "Ń")
            "s", "S" -> listOf("ş", "ś", "š", "Ş", "Ś", "Š")
            "g", "G" -> listOf("ğ", "ġ", "Ğ", "Ġ")
            else -> emptyList()
        }
        val isArabic = character.firstOrNull()?.code?.let { it in 0x0600..0x06FF } == true
        val diacritics = if (isArabic) listOf("َ", "ً", "ُ", "ٌ", "ِ", "ٍ", "ْ", "ّ") else emptyList()
        return (variants + diacritics).distinct()
    }

    private fun showVariantPopup(anchor: View, variants: List<String>) {
        if (variants.isEmpty()) return
        val theme = KeyboardPrefs.theme(this)
        val choices = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = GradientDrawable().apply {
                setColor(theme.background)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), theme.accent)
            }
        }
        val scroll = android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(choices)
        }
        val popup = PopupWindow(
            scroll,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(50),
            true,
        ).apply {
            elevation = dp(8).toFloat()
            isOutsideTouchable = true
        }
        val displayedVariants = if (shifted && supportsCase()) variants.map(::uppercase) else variants
        displayedVariants.forEach { variant ->
            choices.addView(TextView(this).apply {
                text = variant
                textSize = 23f
                gravity = Gravity.CENTER
                setTextColor(theme.text)
                setPadding(dp(10), 0, dp(10), 0)
                setOnClickListener {
                    commitText(variant)
                    if (shifted) shifted = false
                    popup.dismiss()
                    render()
                }
            }, LinearLayout.LayoutParams(dp(42), ViewGroup.LayoutParams.MATCH_PARENT))
        }
        popup.showAsDropDown(anchor, 0, -dp(56))
    }

    private fun addTool(
        row: LinearLayout,
        label: String,
        selected: Boolean = false,
        strong: Boolean = false,
        onClick: () -> Unit,
    ) {
        val theme = KeyboardPrefs.theme(this)
        val button = TextView(this).apply {
            text = label
            textSize = if (strong) 12f else 14f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(if (selected || strong) theme.accent else theme.text)
            gravity = Gravity.CENTER
            contentDescription = label
            setPadding(dp(3), 0, dp(3), 0)
            background = toolBackground(theme, selected, strong)
            elevation = if (selected) dp(3).toFloat() else dp(1).toFloat()
            setOnClickListener {
                animatePress()
                onClick()
            }
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> view.animate().scaleX(0.94f).scaleY(0.92f)
                        .setDuration(80).start()
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.animate()
                        .scaleX(1f).scaleY(1f).setDuration(190)
                        .setInterpolator(OvershootInterpolator(2.2f)).start()
                }
                false
            }
        }
        row.addView(button, LinearLayout.LayoutParams(0, dp(KeyboardPrefs.keyHeightDp(this)), 1f).apply {
            setMargins(dp(3), dp(2), dp(3), dp(3))
        })
    }

    private fun keyBackground(theme: KeyboardPrefs.Theme, utility: Boolean): RippleDrawable {
        val top = if (utility) mix(theme.key, theme.accent, 0.13f) else mix(theme.key, Color.WHITE, 0.11f)
        val base = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(top, theme.key, mix(theme.key, Color.BLACK, 0.12f)),
        ).apply {
            cornerRadius = dp(13).toFloat()
            setStroke(dp(1), theme.accent and 0x22FFFFFF.toInt())
        }
        return RippleDrawable(
            ColorStateList.valueOf(theme.accent and 0x66FFFFFF.toInt()),
            base,
            null,
        )
    }

    private fun toolBackground(
        theme: KeyboardPrefs.Theme,
        selected: Boolean,
        strong: Boolean,
    ): RippleDrawable {
        val baseColor = when {
            selected -> mix(theme.key, theme.accent, 0.36f)
            strong -> mix(theme.key, theme.accent, 0.16f)
            else -> mix(theme.background, Color.WHITE, 0.10f)
        }
        val base = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(mix(baseColor, Color.WHITE, 0.09f), baseColor),
        ).apply {
            cornerRadius = dp(15).toFloat()
            setStroke(
                dp(1),
                if (selected) theme.accent and 0xAAFFFFFF.toInt()
                else theme.accent and 0x33FFFFFF.toInt(),
            )
        }
        return RippleDrawable(
            ColorStateList.valueOf(theme.accent and 0x77FFFFFF.toInt()),
            base,
            null,
        )
    }

    private fun mix(first: Int, second: Int, amount: Float): Int {
        val ratio = amount.coerceIn(0f, 1f)
        fun channel(shift: Int): Int {
            val a = first shr shift and 0xFF
            val b = second shr shift and 0xFF
            return (a + (b - a) * ratio).toInt().coerceIn(0, 255)
        }
        return Color.argb(
            channel(24),
            channel(16),
            channel(8),
            channel(0),
        )
    }

    private fun TextView.animatePress() {
        animate().cancel()
        scaleX = 0.96f
        scaleY = 0.94f
        animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(260)
            .setInterpolator(OvershootInterpolator(2.8f))
            .start()
    }

    private fun clickFeedback() {
        if (!KeyboardPrefs.vibrationEnabled(this)) return
        @Suppress("DEPRECATION")
        (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).vibrate(12)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun keyboardWidth(): Int =
        if (KeyboardPrefs.oneHandedEnabled(this)) {
            (resources.displayMetrics.widthPixels * 0.78f).toInt()
        } else {
            LinearLayout.LayoutParams.MATCH_PARENT
        }

    private fun keyboardGravity(): Int =
        if (!KeyboardPrefs.oneHandedEnabled(this)) {
            Gravity.CENTER
        } else if (languages[languageIndex] == "العربية" || languages[languageIndex] == "فارسی") {
            Gravity.RIGHT
        } else {
            Gravity.LEFT
        }
}
