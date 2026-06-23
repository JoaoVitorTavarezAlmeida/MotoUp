package com.example.motoup.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.motoup.R
import com.example.motoup.dao.CategoryDao
import com.example.motoup.dao.TransactionDao
import com.example.motoup.database.MotoUpDatabase
import com.example.motoup.model.CategoryEntity
import com.example.motoup.model.QuickAmountButton
import com.example.motoup.model.QuickAmountType
import com.example.motoup.model.TransactionEntity
import com.example.motoup.model.TransactionType
import com.example.motoup.ocr.OcrCaptureActivity
import com.example.motoup.ocr.OcrCaptureCoordinator
import com.example.motoup.ocr.OcrSettingsManager
import com.example.motoup.ocr.OcrValueParser
import com.example.motoup.ocr.PendingOcrSuggestionRepository
import com.example.motoup.ocr.ScreenCaptureService
import com.example.motoup.ui.format.formatMoney
import java.util.Calendar
import kotlin.math.roundToInt

class StreetModeOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private var formView: View? = null
    private var bubbleX: Int? = null
    private var bubbleY: Int? = null
    private var isShuttingDown = false
    private var waitingForOcr = false

    private val ocrReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != OcrCaptureActivity.ACTION_OCR_RESULT) return
            waitingForOcr = false
            val success = intent.getBooleanExtra(OcrCaptureActivity.EXTRA_SUCCESS, false)
            val rawText = intent.getStringExtra(OcrCaptureActivity.EXTRA_RAW_TEXT).orEmpty()
            val error = intent.getStringExtra(OcrCaptureActivity.EXTRA_ERROR)
            val selectedValueCents = intent.getLongExtra(OcrCaptureActivity.EXTRA_VALUE_CENTS, 0L)
            if (success) {
                if (rawText.isBlank()) {
                    Log.d("MotoUpOCR", "OCR sem texto reconhecido")
                    showOcrConfirmation(rawText, null, "Nao consegui ler texto nessa area. Ajuste a area OCR ou tente novamente.")
                    return
                }
                val parsed = if (selectedValueCents > 0L) {
                    com.example.motoup.ocr.ParsedMoneyResult(
                        success = true,
                        valueInCents = selectedValueCents,
                        formattedValue = formatMoney(selectedValueCents),
                        rawText = rawText,
                        confidence = 0.95f,
                    )
                } else {
                    OcrValueParser.parseRideValue(rawText)
                }
                Log.d("MotoUpOCR", "valor detectado: ${parsed.formattedValue ?: parsed.reason}")
                showOcrConfirmation(
                    rawText,
                    parsed.valueInCents,
                    if (parsed.success) null else "Texto encontrado, mas nenhum valor foi identificado. Voce pode editar manualmente.",
                )
            } else {
                Log.e("MotoUpOCR", "erro de OCR: $error")
                showOcrConfirmation(rawText, null, error ?: "Nao consegui capturar a tela. Tente novamente.")
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        registerOcrReceiver()
        startForeground(NOTIFICATION_ID, buildNotification())
        if (Settings.canDrawOverlays(this)) {
            showBubble()
        } else {
            stopSelf()
        }
    }

    override fun onDestroy() {
        isShuttingDown = true
        removeForm()
        removeBubble()
        runCatching { unregisterReceiver(ocrReceiver) }
        super.onDestroy()
    }

    private fun showBubble() {
        if (bubbleView != null) return
        val colors = streetColors()
        val button = Button(this).apply {
            text = "+"
            textSize = 24f
            setTextColor(Color.WHITE)
            alpha = 0.78f
            minWidth = 0
            minHeight = 0
            includeFontPadding = false
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(colors.primary)
            }
        }
        val params = overlayParams(width = dp(56), height = dp(56)).apply {
            gravity = Gravity.TOP or Gravity.START
            x = bubbleX ?: (resources.displayMetrics.widthPixels - dp(72))
            y = bubbleY ?: dp(220)
            flags = overlayFlags(focusable = false)
        }
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false
        button.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    button.alpha = 1f
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    bubbleX = params.x
                    bubbleY = params.y
                    runCatching {
                        windowManager.updateViewLayout(button, params)
                    }.onFailure {
                        stopSelf()
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) showForm()
                    button.alpha = 0.78f
                    true
                }
                else -> false
            }
        }
        if (addOverlayView(button, params)) {
            bubbleView = button
        }
    }

    private fun showForm() {
        if (formView != null) return
        PendingOcrSuggestionRepository(this).getPendingSuggestion()?.let { pending ->
            removeBubble()
            showOcrConfirmation(pending.rawOcrText, pending.detectedValueInCents, "Valor detectado: ${pending.formattedValue}")
            return
        }
        removeBubble()
        val colors = streetColors()
        val prefs = getSharedPreferences("motoup_preferences", Context.MODE_PRIVATE)
        val allowExpenses = prefs.getBoolean("street_mode_allow_expenses", false)
        val showQuickButtons = prefs.getBoolean("quick_buttons_show_in_street", true)
        val quickButtons = if (showQuickButtons) loadQuickButtons().take(8) else emptyList()
        var selectedType = TransactionType.INCOME
        var categoryOptions = loadStreetCategories(selectedType)
        var selectedCategory = categoryOptions.firstOrNull()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(12))
            alpha = 0f
            background = roundedDrawable(colors.card, dp(22), colors.border, 1)
        }
        val title = TextView(this).apply {
            text = "Modo Rua"
            textSize = 20f
            setTextColor(colors.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val amountInput = EditText(this).apply {
            hint = "R$ 12,90"
            textSize = 26f
            setTextColor(colors.textPrimary)
            setHintTextColor(colors.textSecondary)
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = roundedDrawable(colors.cardSecondary, dp(14), colors.border, 1)
        }
        amountInput.addTextChangedListener(MoneyMachineTextWatcher(amountInput))
        val typeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val typeChips = mutableListOf<TextView>()
        val goalStats = buildGoalStatsView(colors)
        val categoryLabel = TextView(this).apply {
            text = "Categoria"
            textSize = 13f
            setTextColor(colors.textSecondary)
        }
        val categoryButton = Button(this).apply {
            textSize = 14f
            setTextColor(colors.textPrimary)
            background = roundedDrawable(colors.cardSecondary, dp(16), colors.border, 1)
        }
        val quickRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val quickScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(quickRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        fun updateTitle() {
            title.text = if (selectedType == TransactionType.INCOME) "Nova entrada" else "Nova saida"
        }
        fun updateTypeChips() {
            typeChips.forEach { chip ->
                val selected = chip.tag == selectedType
                chip.setTextColor(if (selected) colors.onPrimary else colors.textSecondary)
                chip.background = roundedDrawable(
                    color = if (selected) colors.primary else colors.cardSecondary,
                    radius = dp(18),
                    strokeColor = if (selected) colors.primary else colors.border,
                    strokeWidth = 1,
                )
            }
        }
        fun updateCategoryButton() {
            categoryButton.text = "Categoria: ${selectedCategory?.name ?: "Selecionar"}"
        }
        categoryButton.setOnClickListener {
            val menu = PopupMenu(this, categoryButton)
            categoryOptions.forEach { category ->
                menu.menu.add(category.name).setOnMenuItemClickListener {
                        selectedCategory = category
                    updateCategoryButton()
                    true
                }
            }
            menu.show()
        }
        fun rebuildQuickButtons() {
            quickRow.removeAllViews()
            quickButtons.filter { it.type.accepts(selectedType) }.take(6).forEach { quick ->
                val button = TextView(this).apply {
                    text = formatMoney(quick.amountCents)
                    textSize = 13f
                    gravity = Gravity.CENTER
                    setTextColor(colors.textSecondary)
                    setPadding(dp(12), dp(8), dp(12), dp(8))
                    background = roundedDrawable(colors.cardSecondary, dp(18), colors.border, 1)
                    setOnClickListener {
                        val current = amountInput.currentMoneyCents()
                        amountInput.setMoneyMachineCents(current + quick.amountCents)
                    }
                }
                quickRow.addView(button, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).withMargins(end = dp(8)))
            }
        }
        if (allowExpenses) {
            listOf(TransactionType.INCOME, TransactionType.EXPENSE).forEach { option ->
                val chip = TextView(this).apply {
                    text = option.label
                    tag = option
                    textSize = 13f
                    gravity = Gravity.CENTER
                    setPadding(dp(10), dp(7), dp(10), dp(7))
                    setOnClickListener {
                        selectedType = option
                        categoryOptions = loadStreetCategories(selectedType)
                        selectedCategory = categoryOptions.firstOrNull()
                        updateTitle()
                        updateTypeChips()
                        updateCategoryButton()
                        rebuildQuickButtons()
                    }
                }
                typeChips += chip
                typeRow.addView(chip, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).withMargins(end = dp(6)))
            }
            updateTypeChips()
        }
        updateCategoryButton()
        rebuildQuickButtons()
        updateTitle()
        val saveButton = Button(this).apply {
            text = "Salvar"
            textSize = 16f
            setTextColor(colors.onPrimary)
            background = roundedDrawable(colors.primary, dp(16))
        }
        val closeButton = TextView(this).apply {
            text = "Fechar"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(colors.textSecondary)
            setPadding(dp(8), dp(10), dp(8), dp(6))
        }
        val readScreenButton = Button(this).apply {
            text = "Ler tela"
            textSize = 15f
            setTextColor(colors.textPrimary)
            background = roundedDrawable(colors.cardSecondary, dp(16), colors.border, 1)
        }

        container.addView(title, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        if (allowExpenses) container.addView(typeRow, LinearLayout.LayoutParams.WRAP_CONTENT.withTopMargin(dp(10)))
        container.addView(amountInput, dp(58).withTopMargin(dp(12)))
        if (quickButtons.isNotEmpty()) container.addView(quickScroll, matchWidthWrapContentWithTopMargin(dp(10)))
        goalStats?.let { container.addView(it, matchWidthWrapContentWithTopMargin(dp(10))) }
        container.addView(categoryLabel, LinearLayout.LayoutParams.WRAP_CONTENT.withTopMargin(dp(12)))
        container.addView(categoryButton, dp(48).withTopMargin(dp(6)))
        container.addView(readScreenButton, dp(48).withTopMargin(dp(12)))
        container.addView(saveButton, dp(52).withTopMargin(dp(14)))
        container.addView(closeButton, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

        saveButton.setOnClickListener {
            val cents = amountInput.currentMoneyCents()
            if (cents <= 0L) {
                Toast.makeText(this, "Informe um valor valido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val category = selectedCategory
            if (category == null) {
                Toast.makeText(this, "Escolha uma categoria", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            saveStreetTransaction(selectedType, cents, category)
            Toast.makeText(this, "${selectedType.label} registrada", Toast.LENGTH_SHORT).show()
            hideKeyboard(amountInput)
            refreshGoalStats(goalStats, colors)
            removeForm(animated = true)
        }
        closeButton.setOnClickListener {
            hideKeyboard(amountInput)
            removeForm(animated = true)
        }
        readScreenButton.setOnClickListener {
            hideKeyboard(amountInput)
            startOcrFlow()
        }

        val params = overlayParams(width = dp(292), height = WindowManager.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP or Gravity.START
            x = resources.displayMetrics.widthPixels - dp(310)
            y = dp(180)
            flags = overlayFlags(focusable = true)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        if (!addOverlayView(container, params)) {
            showBubble()
            return
        }
        formView = container
        container.animate().alpha(1f).setDuration(140L).start()
        amountInput.post {
            amountInput.requestFocus()
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                .showSoftInput(amountInput, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun showOcrConfirmation(rawText: String, initialCents: Long?, reason: String?) {
        removeBubble()
        removeForm()
        val colors = streetColors()
        val category = loadStreetCategories(TransactionType.INCOME).firstOrNull()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(12))
            alpha = 0f
            background = roundedDrawable(colors.card, dp(22), colors.border, 1)
        }
        val title = TextView(this).apply {
            text = if (initialCents != null) "Valor detectado" else "Nao consegui detectar o valor"
            textSize = 19f
            setTextColor(colors.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val amountInput = EditText(this).apply {
            hint = "R$ 12,90"
            textSize = 24f
            setTextColor(colors.textPrimary)
            setHintTextColor(colors.textSecondary)
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = roundedDrawable(colors.cardSecondary, dp(14), colors.border, 1)
            addTextChangedListener(MoneyMachineTextWatcher(this))
            initialCents?.let { setMoneyMachineCents(it) }
        }
        val rawTextView = TextView(this).apply {
            text = "Texto reconhecido:\n${rawText.ifBlank { reason ?: "Sem texto reconhecido" }}"
            textSize = 12f
            setTextColor(colors.textSecondary)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = roundedDrawable(colors.cardSecondary, dp(12), colors.border, 1)
        }
        val saveButton = Button(this).apply {
            text = "Salvar"
            textSize = 16f
            setTextColor(colors.onPrimary)
            background = roundedDrawable(colors.primary, dp(16))
        }
        val retryButton = Button(this).apply {
            text = "Tentar novamente"
            textSize = 14f
            setTextColor(colors.textPrimary)
            background = roundedDrawable(colors.cardSecondary, dp(16), colors.border, 1)
        }
        val configButton = Button(this).apply {
            text = "Configurar area OCR"
            textSize = 14f
            setTextColor(colors.textPrimary)
            background = roundedDrawable(colors.cardSecondary, dp(16), colors.border, 1)
        }
        val cancelButton = TextView(this).apply {
            text = "Cancelar"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(colors.textSecondary)
            setPadding(dp(8), dp(10), dp(8), dp(6))
        }
        container.addView(title, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        reason?.let {
            container.addView(TextView(this).apply {
                text = it
                textSize = 13f
                setTextColor(colors.textSecondary)
            }, matchWidthWrapContentWithTopMargin(dp(8)))
        }
        container.addView(amountInput, dp(58).withTopMargin(dp(12)))
        container.addView(rawTextView, matchWidthWrapContentWithTopMargin(dp(10)))
        container.addView(saveButton, dp(52).withTopMargin(dp(12)))
        container.addView(retryButton, dp(48).withTopMargin(dp(8)))
        if (initialCents == null) container.addView(configButton, dp(48).withTopMargin(dp(8)))
        container.addView(cancelButton, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

        saveButton.setOnClickListener {
            val cents = amountInput.currentMoneyCents()
            if (cents <= 0L) {
                Toast.makeText(this, "Informe um valor valido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val selectedCategory = category
            if (selectedCategory == null) {
                Toast.makeText(this, "Nenhuma categoria de entrada encontrada", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            saveStreetTransaction(TransactionType.INCOME, cents, selectedCategory, "Registro via OCR - Modo Rua")
            PendingOcrSuggestionRepository(this).clearPendingSuggestion()
            Log.d("MotoUpOCR", "Sugestao salva")
            Log.d("MotoUpOCR", "lancamento salvo: ${formatMoney(cents)}")
            Toast.makeText(this, "Entrada registrada", Toast.LENGTH_SHORT).show()
            hideKeyboard(amountInput)
            removeForm(animated = true)
        }
        retryButton.setOnClickListener {
            PendingOcrSuggestionRepository(this).clearPendingSuggestion()
            hideKeyboard(amountInput)
            startOcrFlow()
        }
        configButton.setOnClickListener {
            hideKeyboard(amountInput)
            Log.d("MotoUpOCR", "abrindo configuracao de area OCR")
            removeForm(animated = true)
            startActivity(Intent(this, com.example.motoup.MainActivity::class.java).apply {
                action = com.example.motoup.MainActivity.ACTION_OPEN_OCR_SETTINGS
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
        }
        cancelButton.setOnClickListener {
            PendingOcrSuggestionRepository(this).clearPendingSuggestion()
            Log.d("MotoUpOCR", "leitura cancelada")
            hideKeyboard(amountInput)
            removeForm(animated = true)
        }

        val params = overlayParams(width = dp(312), height = WindowManager.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP or Gravity.START
            x = resources.displayMetrics.widthPixels - dp(330)
            y = dp(150)
            flags = overlayFlags(focusable = true)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        if (addOverlayView(container, params)) {
            formView = container
            container.animate().alpha(1f).setDuration(140L).start()
            amountInput.post { amountInput.requestFocus() }
        } else {
            showBubble()
        }
    }

    private fun startOcrFlow() {
        Log.d("MotoUpOCR", "Ler tela acionado")
        if (!OcrSettingsManager(this).isManualOcrEnabled()) {
            Toast.makeText(this, "OCR manual desativado nas configuracoes", Toast.LENGTH_SHORT).show()
            return
        }
        showPrivacyNoticeIfNeeded()
        waitingForOcr = true
        removeFormForOcr()
        removeBubble()
        val hasActiveSession = ScreenCaptureService.isSessionActive()
        Log.d("MotoUpOCR", "Sessao MediaProjection ativa: $hasActiveSession")
        Log.d("MotoUpOCR", "Popup fechado, aguardando captura")
        OcrCaptureCoordinator.triggerFromManualStreetMode(this)
    }

    private fun showPrivacyNoticeIfNeeded() {
        val prefs = getSharedPreferences("motoup_preferences", Context.MODE_PRIVATE)
        if (prefs.getBoolean("ocr_privacy_notice_seen", false)) return
        Toast.makeText(
            this,
            "A leitura de tela captura apenas uma imagem quando voce toca em Ler tela. Confirme os dados antes de salvar.",
            Toast.LENGTH_LONG,
        ).show()
        prefs.edit().putBoolean("ocr_privacy_notice_seen", true).apply()
    }

    private fun saveStreetTransaction(
        type: TransactionType,
        amountCents: Long,
        category: CategoryEntity,
        description: String = "Modo Rua",
    ) {
        val db = MotoUpDatabase(applicationContext).writableDatabase
        db.beginTransaction()
        try {
            TransactionDao(db).insert(
                TransactionEntity(
                    type = type,
                    categoryId = category.id,
                    categoryName = category.name,
                    amountCents = amountCents,
                    description = description,
                    createdAtMillis = System.currentTimeMillis(),
                    countsForDailyGoal = type == TransactionType.INCOME,
                )
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            db.close()
        }
    }

    private fun loadStreetCategories(type: TransactionType): List<CategoryEntity> {
        val prefs = getSharedPreferences("motoup_preferences", Context.MODE_PRIVATE)
        val visibleIds = loadLongSet(
            prefs.getString(
                if (type == TransactionType.INCOME) "street_mode_income_categories" else "street_mode_expense_categories",
                null,
            )
        )
        val defaultId = prefs.getLong(
            if (type == TransactionType.INCOME) "street_mode_default_income_category" else "street_mode_default_expense_category",
            0L,
        )
        val db = MotoUpDatabase(applicationContext).writableDatabase
        db.beginTransaction()
        return try {
            val dao = CategoryDao(db)
            var categories = dao.getByType(type)
            if (categories.isEmpty()) {
                dao.insert(CategoryEntity(name = if (type == TransactionType.INCOME) "Corrida" else "Outros", type = type))
                categories = dao.getByType(type)
            }
            if (visibleIds.isNotEmpty()) {
                categories = categories.filter { it.id in visibleIds }.ifEmpty { categories }
            }
            if (defaultId > 0L) {
                categories = categories.sortedBy { if (it.id == defaultId) 0 else 1 }
            }
            db.setTransactionSuccessful()
            categories
        } finally {
            db.endTransaction()
            db.close()
        }
    }

    private fun loadQuickButtons(): List<QuickAmountButton> {
        val prefs = getSharedPreferences("motoup_preferences", Context.MODE_PRIVATE)
        val stored = prefs.getString("quick_buttons", null)
        return stored?.split("|")
            ?.mapNotNull { item ->
                val parts = item.split(":")
                val cents = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val type = parts.getOrNull(1)?.let { storedType ->
                    QuickAmountType.entries.firstOrNull { it.name == storedType }
                } ?: QuickAmountType.BOTH
                QuickAmountButton(cents, type)
            }
            ?.filter { it.amountCents > 0L }
            ?.ifEmpty { null }
            ?: listOf(5_00L, 10_00L, 15_00L, 20_00L, 50_00L).map { QuickAmountButton(it) }
    }

    private fun loadLongSet(stored: String?): Set<Long> =
        stored?.split(",")?.mapNotNull { it.toLongOrNull() }?.toSet().orEmpty()

    private fun registerOcrReceiver() {
        val filter = IntentFilter(OcrCaptureActivity.ACTION_OCR_RESULT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(ocrReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(ocrReceiver, filter)
        }
    }

    private fun buildGoalStatsView(colors: StreetColors): LinearLayout? {
        val prefs = getSharedPreferences("motoup_preferences", Context.MODE_PRIVATE)
        val showProgressBar = prefs.getBoolean("street_mode_show_goal_progress_bar", true)
        val showGoalValue = prefs.getBoolean("street_mode_show_goal_value", true)
        if (!showProgressBar && !showGoalValue) return null

        val stats = loadDailyGoalStats() ?: return null
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            tag = GoalStatsTag
        }

        if (showProgressBar) {
            container.addView(goalProgressSection(colors, stats), matchWidthWrapContentWithTopMargin(0))
        }

        if (showGoalValue) {
            val topMargin = if (showProgressBar) dp(6) else 0
            container.addView(goalValueText(colors, stats), matchWidthWrapContentWithTopMargin(topMargin))
        }

        return container
    }

    private fun refreshGoalStats(statsView: LinearLayout?, colors: StreetColors) {
        val view = statsView ?: return
        val parent = view.parent as? LinearLayout ?: return
        val index = parent.indexOfChild(view)
        if (index < 0) return
        val updated = buildGoalStatsView(colors)
        parent.removeView(view)
        updated?.let {
            parent.addView(it, index, matchWidthWrapContentWithTopMargin(dp(10)))
        }
    }

    private fun goalValueText(colors: StreetColors, stats: DailyGoalStats): TextView =
        TextView(this).apply {
            text = "${formatMoney(stats.todayIncomeCents)} de ${formatMoney(stats.targetCents)}"
            textSize = 13f
            setTextColor(colors.textSecondary)
        }

    private fun goalProgressSection(colors: StreetColors, stats: DailyGoalStats): LinearLayout {
        val progress = stats.progress.coerceIn(0f, 1f)
        val percentage = (progress * 100).roundToInt()
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val label = TextView(this).apply {
            text = "Meta do dia"
            textSize = 13f
            setTextColor(colors.textSecondary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val track = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = roundedDrawable(colors.cardSecondary, dp(999), colors.border, 1)
        }
        val fill = View(this).apply {
            background = roundedDrawable(colors.primary, dp(999))
        }
        val empty = View(this)
        val percentageText = TextView(this).apply {
            text = "$percentage%"
            textSize = 13f
            gravity = Gravity.END
            setTextColor(colors.textSecondary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(8), 0, 0, 0)
        }
        track.addView(fill, LinearLayout.LayoutParams(0, dp(8), progress))
        track.addView(empty, LinearLayout.LayoutParams(0, dp(8), 1f - progress))
        row.addView(track, LinearLayout.LayoutParams(0, dp(8), 1f))
        row.addView(percentageText, LinearLayout.LayoutParams(dp(44), LinearLayout.LayoutParams.WRAP_CONTENT).withMargins())
        section.addView(label, matchWidthWrapContentWithTopMargin(0))
        section.addView(row, matchWidthWrapContentWithTopMargin(dp(6)))
        return section
    }

    private fun loadDailyGoalStats(): DailyGoalStats? {
        val prefs = getSharedPreferences("motoup_preferences", Context.MODE_PRIVATE)
        val dailyGoalEnabled = prefs.getBoolean("daily_goal_enabled", true)
        val targetCents = prefs.getLong("daily_goal_cents", 0L)
        if (!dailyGoalEnabled || targetCents <= 0L) return null

        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val db = MotoUpDatabase(applicationContext).writableDatabase
        return try {
            val todayIncomeCents = TransactionDao(db).getIncomeBetween(
                startMillis = start.timeInMillis,
                endMillis = end.timeInMillis,
                onlyDailyGoal = false,
            )
            DailyGoalStats(
                todayIncomeCents = todayIncomeCents,
                targetCents = targetCents,
                progress = todayIncomeCents.toFloat() / targetCents.toFloat(),
            )
        } finally {
            db.close()
        }
    }

    private fun overlayParams(width: Int, height: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width,
            height,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            overlayFlags(focusable = false),
            PixelFormat.TRANSLUCENT,
        )

    private fun addOverlayView(view: View, params: WindowManager.LayoutParams): Boolean {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return false
        }
        return runCatching {
            windowManager.addView(view, params)
        }.onFailure {
            Toast.makeText(this, "Permissao de sobreposicao nao permitida", Toast.LENGTH_SHORT).show()
            stopSelf()
        }.isSuccess
    }

    private fun overlayFlags(focusable: Boolean): Int =
        if (focusable) {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        }

    private fun buildNotification(): android.app.Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Modo Rua", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_home_dashboard)
            .setContentTitle("MotoUp Modo Rua")
            .setContentText("Botao rapido de corrida ativo")
            .setOngoing(true)
            .build()
    }

    private fun removeBubble() {
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        bubbleView = null
    }

    private fun removeForm(animated: Boolean = false) {
        val view = formView ?: return
        formView = null
        if (animated) {
            view.animate()
                .alpha(0f)
                .setDuration(120L)
                .withEndAction {
                    runCatching { windowManager.removeView(view) }
                    if (!isShuttingDown && !waitingForOcr) showBubble()
                }
                .start()
            return
        }
        runCatching { windowManager.removeView(view) }
        if (!isShuttingDown && !waitingForOcr) showBubble()
    }

    private fun removeFormForOcr() {
        val view = formView
        formView = null
        view?.let { runCatching { windowManager.removeView(it) } }
    }

    private fun hideKeyboard(view: View) {
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(view.windowToken, 0)
    }

    private class MoneyMachineTextWatcher(private val input: EditText) : TextWatcher {
        private var editing = false

        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

        override fun afterTextChanged(s: Editable?) {
            if (editing) return
            val digits = s?.toString().orEmpty().filter(Char::isDigit).trimStart('0').ifBlank { "0" }
            val cents = digits.toLongOrNull() ?: 0L
            editing = true
            input.setText(formatMoney(cents))
            input.setSelection(input.text.length)
            editing = false
        }
    }

    private fun EditText.currentMoneyCents(): Long =
        text.toString().filter(Char::isDigit).toLongOrNull() ?: 0L

    private fun EditText.setMoneyMachineCents(cents: Long) {
        setText(formatMoney(cents.coerceAtLeast(0L)))
        setSelection(text.length)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun roundedDrawable(color: Int, radius: Int, strokeColor: Int? = null, strokeWidth: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius.toFloat()
            setColor(color)
            if (strokeColor != null && strokeWidth > 0) setStroke(strokeWidth, strokeColor)
        }

    private fun LinearLayout.LayoutParams.withMargins(end: Int = 0): LinearLayout.LayoutParams =
        apply { setMargins(0, 0, end, 0) }

    private fun Int.withTopMargin(top: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, this).apply { setMargins(0, top, 0, 0) }

    private fun matchWidthWrapContentWithTopMargin(top: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply { setMargins(0, top, 0, 0) }

    private fun streetColors(): StreetColors {
        val prefs = getSharedPreferences("motoup_preferences", Context.MODE_PRIVATE)
        return when (prefs.getString("theme_mode", "DARK")) {
            "LIGHT" -> StreetColors(
                card = Color.rgb(255, 255, 255),
                cardSecondary = Color.rgb(241, 245, 249),
                primary = Color.rgb(37, 99, 235),
                textPrimary = Color.rgb(17, 24, 39),
                textSecondary = Color.rgb(75, 85, 99),
                border = Color.rgb(203, 213, 225),
                onPrimary = Color.WHITE,
            )
            "MOTOUP" -> StreetColors(
                card = Color.rgb(39, 39, 42),
                cardSecondary = Color.rgb(63, 63, 70),
                primary = Color.rgb(249, 115, 22),
                textPrimary = Color.rgb(250, 250, 250),
                textSecondary = Color.rgb(212, 212, 216),
                border = Color.rgb(82, 82, 91),
                onPrimary = Color.WHITE,
            )
            else -> StreetColors(
                card = Color.rgb(30, 30, 30),
                cardSecondary = Color.rgb(37, 37, 37),
                primary = Color.rgb(245, 158, 11),
                textPrimary = Color.WHITE,
                textSecondary = Color.rgb(209, 213, 219),
                border = Color.rgb(55, 65, 81),
                onPrimary = Color.rgb(26, 18, 0),
            )
        }
    }

    private data class StreetColors(
        val card: Int,
        val cardSecondary: Int,
        val primary: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val border: Int,
        val onPrimary: Int,
    )

    private data class DailyGoalStats(
        val todayIncomeCents: Long,
        val targetCents: Long,
        val progress: Float,
    )

    private object GoalStatsTag

    companion object {
        private const val CHANNEL_ID = "street_mode"
        private const val NOTIFICATION_ID = 42

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, StreetModeOverlayService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, StreetModeOverlayService::class.java)) }
        }
    }
}
