package com.example.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.res.ResourcesCompat
import com.example.MainActivity
import com.example.R
import com.example.SenszApplication
import com.example.data.AppPreferences
import com.example.data.GameIdEntity
import com.example.data.SenszContainer
import com.example.util.IdParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class OverlayService : Service() {

    companion object {
        const val ACTION_START = "com.example.overlay.ACTION_START"
        const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
        private const val CHANNEL_ID = "sensz_overlay_channel"
        private const val NOTIFICATION_ID = 7042

        fun start(context: Context) {
            val intent = Intent(context, OverlayService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, OverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private lateinit var container: SenszContainer
    private lateinit var windowManager: WindowManager
    private lateinit var layoutParams: WindowManager.LayoutParams

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var entries: List<GameIdEntity> = emptyList()
    private var prefs: AppPreferences = AppPreferences()
    private var currentPos: Int = 0
    private var isMinimized: Boolean = false
    private var isSearchOpen: Boolean = false
    private var isDraggingResize: Boolean = false
    private var lastLoadedLogoVersion: Long = -1L
    private var neonStep: Int = 0
    private var currentNeonColor: Int = IdParser.NEON_PALETTE_ARGB.first()

    // Fonts
    private var displayFont: Typeface? = null
    private var monoFont: Typeface? = null
    private var bodyFont: Typeface? = null

    // Views
    private var rootView: FrameLayout? = null
    private lateinit var bubbleContainer: FrameLayout
    private lateinit var bubbleLogoView: ImageView
    private lateinit var panelContainer: LinearLayout
    private lateinit var headerRow: LinearLayout
    private lateinit var smallLogoView: ImageView
    private lateinit var titleView: TextView
    private lateinit var minimizeBtn: TextView
    private lateinit var closeBtn: TextView
    private lateinit var indexView: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var idCard: LinearLayout
    private lateinit var idValueView: TextView
    private lateinit var idLabelView: TextView
    private lateinit var controlsRow: LinearLayout
    private lateinit var prevBtn: Button
    private lateinit var copyBtn: Button
    private lateinit var nextBtn: Button
    private lateinit var searchToggleBtn: Button
    private lateinit var searchBox: LinearLayout
    private lateinit var searchInput: EditText
    private lateinit var searchGoBtn: Button
    private lateinit var searchCancelBtn: TextView
    private lateinit var resizeGrip: TextView

    // Drawables
    private lateinit var bubbleBg: GradientDrawable
    private lateinit var panelBg: GradientDrawable
    private lateinit var idCardBg: GradientDrawable
    private lateinit var copyBtnBg: GradientDrawable
    private lateinit var navBtnBg: GradientDrawable
    private lateinit var searchBtnBg: GradientDrawable
    private lateinit var progressFillBg: GradientDrawable
    private var circularLogoBitmap: Bitmap? = null

    private val neonRunnable = object : Runnable {
        override fun run() {
            val nextColor = if (prefs.neonCycleEnabled) {
                IdParser.NEON_PALETTE_ARGB[neonStep++ % IdParser.NEON_PALETTE_ARGB.size]
            } else {
                IdParser.NEON_PALETTE_ARGB[prefs.neonColorIndex.coerceIn(0, IdParser.NEON_PALETTE_ARGB.lastIndex)]
            }
            applyNeonColor(nextColor)
            val delay = if (prefs.neonCycleEnabled) prefs.neonSpeedMs else 1000L
            mainHandler.postDelayed(this, delay)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        container = (application as SenszApplication).container
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        displayFont = runCatching { ResourcesCompat.getFont(this, R.font.space_grotesk) }.getOrNull()
        monoFont = runCatching { ResourcesCompat.getFont(this, R.font.jetbrains_mono) }.getOrNull()
        bodyFont = runCatching { ResourcesCompat.getFont(this, R.font.plus_jakarta_sans) }.getOrNull()

        createNotificationChannel()
        startForegroundSafely()

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, getString(R.string.permission_overlay_title), Toast.LENGTH_LONG).show()
            stopSelf()
            return
        }

        container.setOverlayRunning(true)
        buildOverlayView()
        observeState()
        mainHandler.post(neonRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun startForegroundSafely() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, OverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.notif_stop), stopIntent)
            .build()
    }

    private fun observeState() {
        serviceScope.launch {
            container.gameIdRepository.entriesFlow.collectLatest { list ->
                entries = list
                currentPos = IdParser.clampIndex(prefs.currentPos, entries.size)
                renderEntry()
            }
        }
        serviceScope.launch {
            container.preferencesRepository.preferencesFlow.collectLatest { updated ->
                val prevOpacity = prefs.panelOpacity
                val prevScale = prefs.overlayScale
                prefs = updated
                currentPos = IdParser.clampIndex(updated.currentPos, entries.size)

                if (updated.customLogoVersion != lastLoadedLogoVersion) {
                    reloadLogo()
                    lastLoadedLogoVersion = updated.customLogoVersion
                }
                if (!isDraggingResize && abs(prevScale - updated.overlayScale) > 0.005f) {
                    applyScale(updated.overlayScale)
                }
                if (abs(prevOpacity - updated.panelOpacity) > 0.005f) {
                    applyPanelSurfaceAlpha()
                }
                if (!updated.neonCycleEnabled) {
                    applyNeonColor(
                        IdParser.NEON_PALETTE_ARGB[updated.neonColorIndex.coerceIn(0, IdParser.NEON_PALETTE_ARGB.lastIndex)]
                    )
                }
                renderEntry()
            }
        }
    }

    private fun reloadLogo() {
        val old = circularLogoBitmap
        val newBmp = container.logoStorage.loadCircularLogoBitmap(192)
        circularLogoBitmap = newBmp
        if (rootView != null && newBmp != null) {
            bubbleLogoView.setImageBitmap(newBmp)
            smallLogoView.setImageBitmap(newBmp)
        }
        if (old != null && old != newBmp && !old.isRecycled) {
            old.recycle()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildOverlayView() {
        val density = resources.displayMetrics.density
        fun dp(v: Float): Int = (v * density).roundToInt()

        val root = FrameLayout(this)
        rootView = root

        // Drawables
        bubbleBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(panelColorWithAlpha())
            setStroke(dp(2.5f), currentNeonColor)
        }
        panelBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(18f).toFloat()
            setColor(panelColorWithAlpha())
            setStroke(dp(2f), currentNeonColor)
        }
        idCardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12f).toFloat()
            setColor(Color.parseColor("#CC161B2E"))
            setStroke(dp(1f), Color.parseColor("#3300E5FF"))
        }
        copyBtnBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10f).toFloat()
            setColor(Color.parseColor("#FF00E5FF"))
        }
        navBtnBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10f).toFloat()
            setColor(Color.parseColor("#FF1E253D"))
            setStroke(dp(1f), Color.parseColor("#33FFFFFF"))
        }
        searchBtnBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10f).toFloat()
            setColor(Color.parseColor("#FF151B30"))
            setStroke(dp(1f), Color.parseColor("#4400E5FF"))
        }
        progressFillBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(4f).toFloat()
            setColor(currentNeonColor)
        }

        // ===== BUBBLE (minimized state) =====
        bubbleContainer = FrameLayout(this).apply {
            background = bubbleBg
            setPadding(dp(4f), dp(4f), dp(4f), dp(4f))
            visibility = View.GONE
            elevation = dp(8f).toFloat()
        }
        bubbleLogoView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = getString(R.string.cd_brand_logo)
        }
        bubbleContainer.addView(
            bubbleLogoView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        root.addView(bubbleContainer, FrameLayout.LayoutParams(dp(58f), dp(58f)))

        // ===== EXPANDED PANEL =====
        panelContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panelBg
            setPadding(dp(10f), dp(8f), dp(10f), dp(6f))
            elevation = dp(10f).toFloat()
        }

        // Header row (draggable)
        headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        smallLogoView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = getString(R.string.cd_brand_logo)
        }
        headerRow.addView(smallLogoView, LinearLayout.LayoutParams(dp(26f), dp(26f)))

        titleView = TextView(this).apply {
            text = getString(R.string.brand_title)
            setTextColor(currentNeonColor)
            typeface = Typeface.create(displayFont, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8f), dp(2f), dp(4f), dp(2f))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            letterSpacing = 0.04f
        }
        headerRow.addView(titleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        minimizeBtn = TextView(this).apply {
            text = "—"
            setTextColor(Color.parseColor("#FFFFD600"))
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            minWidth = dp(34f)
            minHeight = dp(32f)
            contentDescription = getString(R.string.cd_minimize_overlay)
            setOnClickListener { setMinimized(true) }
        }
        headerRow.addView(minimizeBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#FFFF5252"))
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            minWidth = dp(34f)
            minHeight = dp(32f)
            contentDescription = getString(R.string.cd_close_overlay)
            setOnClickListener { stopSelf() }
        }
        headerRow.addView(closeBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        panelContainer.addView(
            headerRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Index counter + progress bar
        indexView = TextView(this).apply {
            text = "0 / 0"
            setTextColor(Color.parseColor("#FFB0BBD6"))
            typeface = monoFont ?: Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            gravity = Gravity.CENTER
            setPadding(0, dp(2f), 0, dp(3f))
        }
        panelContainer.addView(
            indexView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressDrawable = android.graphics.drawable.LayerDrawable(
                arrayOf(
                    GradientDrawable().apply {
                        cornerRadius = dp(4f).toFloat()
                        setColor(Color.parseColor("#2AFFFFFF"))
                    },
                    android.graphics.drawable.ClipDrawable(progressFillBg, Gravity.START, android.graphics.drawable.ClipDrawable.HORIZONTAL)
                )
            )
        }
        panelContainer.addView(
            progressBar,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3.5f)).apply {
                bottomMargin = dp(6f)
            }
        )

        // Active ID display card
        idCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = idCardBg
            setPadding(dp(8f), dp(8f), dp(8f), dp(8f))
        }
        idValueView = TextView(this).apply {
            text = "—"
            setTextColor(Color.parseColor("#FF00FF88"))
            typeface = Typeface.create(monoFont ?: Typeface.MONOSPACE, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        idLabelView = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#FF9BA8C7"))
            typeface = bodyFont ?: Typeface.SANS_SERIF
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(2f), 0, 0)
            visibility = View.GONE
        }
        idCard.addView(idValueView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        idCard.addView(idLabelView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        panelContainer.addView(
            idCard,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8f)
            }
        )

        // Main control buttons row (◀ | SALIN | ▶)
        controlsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        prevBtn = Button(this).apply {
            text = "◀"
            isAllCaps = false
            background = navBtnBg
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 0)
            minimumHeight = 0
            minimumWidth = 0
            contentDescription = getString(R.string.cd_prev_id)
            setOnClickListener { stepBy(-1) }
        }
        copyBtn = Button(this).apply {
            text = "SALIN"
            isAllCaps = true
            background = copyBtnBg
            setTextColor(Color.parseColor("#FF061018"))
            typeface = Typeface.create(displayFont, Typeface.BOLD)
            setPadding(0, 0, 0, 0)
            minimumHeight = 0
            minimumWidth = 0
            letterSpacing = 0.05f
            contentDescription = getString(R.string.cd_copy_id)
            setOnClickListener { copyCurrentEntry() }
        }
        nextBtn = Button(this).apply {
            text = "▶"
            isAllCaps = false
            background = navBtnBg.constantState?.newDrawable()?.mutate() ?: navBtnBg
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 0)
            minimumHeight = 0
            minimumWidth = 0
            contentDescription = getString(R.string.cd_next_id)
            setOnClickListener { stepBy(1) }
        }
        controlsRow.addView(
            prevBtn,
            LinearLayout.LayoutParams(0, dp(38f), 1f).apply { marginEnd = dp(5f) }
        )
        controlsRow.addView(
            copyBtn,
            LinearLayout.LayoutParams(0, dp(38f), 2f).apply { marginEnd = dp(5f) }
        )
        controlsRow.addView(
            nextBtn,
            LinearLayout.LayoutParams(0, dp(38f), 1f)
        )
        panelContainer.addView(
            controlsRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6f)
            }
        )

        // Search / Jump Toggle Button
        searchToggleBtn = Button(this).apply {
            text = getString(R.string.action_search_jump)
            isAllCaps = true
            background = searchBtnBg
            setTextColor(Color.parseColor("#FFDCE4F7"))
            typeface = Typeface.create(displayFont, Typeface.BOLD)
            setPadding(dp(4f), 0, dp(4f), 0)
            minimumHeight = 0
            minimumWidth = 0
            letterSpacing = 0.04f
            setOnClickListener { setSearchOpen(!isSearchOpen) }
        }
        panelContainer.addView(
            searchToggleBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34f))
        )

        // Inline Search / Jump Input Row (hidden until toggled)
        searchBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setPadding(0, dp(6f), 0, 0)
        }
        searchInput = EditText(this).apply {
            hint = "#no / ID / nama"
            setHintTextColor(Color.parseColor("#FF7A86A6"))
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = monoFont ?: Typeface.MONOSPACE
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = GradientDrawable().apply {
                cornerRadius = dp(8f).toFloat()
                setColor(Color.parseColor("#FF192038"))
                setStroke(dp(1f), Color.parseColor("#6600E5FF"))
            }
            setPadding(dp(8f), dp(5f), dp(8f), dp(5f))
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                    performSearch()
                    true
                } else {
                    false
                }
            }
        }
        searchGoBtn = Button(this).apply {
            text = "OK"
            background = GradientDrawable().apply {
                cornerRadius = dp(8f).toFloat()
                setColor(Color.parseColor("#FF00FF88"))
            }
            setTextColor(Color.parseColor("#FF061018"))
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(0, 0, 0, 0)
            minimumHeight = 0
            minimumWidth = 0
            setOnClickListener { performSearch() }
        }
        searchCancelBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#FFFF5252"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            minWidth = dp(28f)
            minHeight = dp(32f)
            setOnClickListener { setSearchOpen(false) }
        }
        searchBox.addView(searchInput, LinearLayout.LayoutParams(0, dp(34f), 1f).apply { marginEnd = dp(4f) })
        searchBox.addView(searchGoBtn, LinearLayout.LayoutParams(dp(40f), dp(34f)).apply { marginEnd = dp(2f) })
        searchBox.addView(searchCancelBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34f)))
        panelContainer.addView(
            searchBox,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Resize grip row (bottom-right)
        resizeGrip = TextView(this).apply {
            text = getString(R.string.overlay_resize_label)
            setTextColor(Color.parseColor("#FF8894B2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setPadding(dp(8f), dp(4f), dp(2f), dp(2f))
        }
        panelContainer.addView(
            resizeGrip,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        root.addView(
            panelContainer,
            FrameLayout.LayoutParams(dp(236f), ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.overlayX
            y = prefs.overlayY
        }

        attachDragListener(headerRow, null)
        attachDragListener(bubbleContainer) { setMinimized(false) }
        attachResizeListener(resizeGrip, density)

        reloadLogo()
        applyScale(prefs.overlayScale)
        renderEntry()

        runCatching {
            windowManager.addView(root, layoutParams)
        }.onFailure {
            Toast.makeText(this, getString(R.string.permission_overlay_title), Toast.LENGTH_LONG).show()
            stopSelf()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachDragListener(view: View, onTap: (() -> Unit)?) {
        var downX = 0f
        var downY = 0f
        var startWinX = 0
        var startWinY = 0
        var isDragging = false

        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startWinX = layoutParams.x
                    startWinY = layoutParams.y
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (abs(dx) > 10f || abs(dy) > 10f) isDragging = true
                    if (isDragging) {
                        val metrics = resources.displayMetrics
                        val viewW = (rootView?.width ?: 0).coerceAtLeast(100)
                        val viewH = (rootView?.height ?: 0).coerceAtLeast(100)
                        layoutParams.x = (startWinX + dx.roundToInt()).coerceIn(0, (metrics.widthPixels - viewW / 3).coerceAtLeast(0))
                        layoutParams.y = (startWinY + dy.roundToInt()).coerceIn(0, (metrics.heightPixels - viewH / 3).coerceAtLeast(0))
                        runCatching { windowManager.updateViewLayout(rootView, layoutParams) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        onTap?.invoke()
                    } else {
                        val newX = layoutParams.x
                        val newY = layoutParams.y
                        serviceScope.launch {
                            container.preferencesRepository.setOverlayPosition(newX, newY)
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachResizeListener(view: View, density: Float) {
        var startX = 0f
        var startY = 0f
        var startScale = 1f

        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    startScale = prefs.overlayScale
                    isDraggingResize = true
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val delta = (event.rawX - startX) + (event.rawY - startY)
                    val newScale = (startScale + delta / (400f * density)).coerceIn(0.7f, 1.6f)
                    prefs = prefs.copy(overlayScale = newScale)
                    applyScale(newScale)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDraggingResize = false
                    val finalScale = prefs.overlayScale
                    serviceScope.launch {
                        container.preferencesRepository.setOverlayScale(finalScale)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun applyScale(scale: Float) {
        if (rootView == null) return
        val density = resources.displayMetrics.density
        fun dp(v: Float): Int = (v * density * scale).roundToInt()

        val lp = panelContainer.layoutParams
        lp.width = dp(236f)
        panelContainer.layoutParams = lp
        panelContainer.setPadding(dp(10f), dp(8f), dp(10f), dp(6f))
        panelBg.cornerRadius = dp(18f).toFloat()

        smallLogoView.layoutParams = (smallLogoView.layoutParams as LinearLayout.LayoutParams).apply {
            width = dp(26f)
            height = dp(26f)
        }
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f * scale)
        indexView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f * scale)
        idValueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f * scale)
        idLabelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f * scale)
        prevBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f * scale)
        copyBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f * scale)
        nextBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f * scale)
        searchToggleBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f * scale)
        resizeGrip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f * scale)

        val btnH = dp(38f)
        prevBtn.layoutParams = (prevBtn.layoutParams as LinearLayout.LayoutParams).apply { height = btnH }
        copyBtn.layoutParams = (copyBtn.layoutParams as LinearLayout.LayoutParams).apply { height = btnH }
        nextBtn.layoutParams = (nextBtn.layoutParams as LinearLayout.LayoutParams).apply { height = btnH }
        searchToggleBtn.layoutParams = (searchToggleBtn.layoutParams as LinearLayout.LayoutParams).apply { height = dp(34f) }

        bubbleContainer.layoutParams = (bubbleContainer.layoutParams as FrameLayout.LayoutParams).apply {
            width = dp(58f).coerceIn((46f * density).roundToInt(), (74f * density).roundToInt())
            height = dp(58f).coerceIn((46f * density).roundToInt(), (74f * density).roundToInt())
        }

        if (rootView?.isAttachedToWindow == true) {
            runCatching { windowManager.updateViewLayout(rootView, layoutParams) }
        }
    }

    private fun panelColorWithAlpha(): Int {
        val alphaInt = (prefs.panelOpacity.coerceIn(0.60f, 1.0f) * 255).roundToInt()
        return Color.argb(alphaInt, 0x0D, 0x10, 0x20)
    }

    private fun applyPanelSurfaceAlpha() {
        if (rootView == null) return
        val bgColor = panelColorWithAlpha()
        panelBg.setColor(bgColor)
        bubbleBg.setColor(bgColor)
    }

    private fun applyNeonColor(color: Int) {
        currentNeonColor = color
        if (rootView == null) return
        val density = resources.displayMetrics.density
        panelBg.setStroke((2.2f * density).roundToInt(), color)
        bubbleBg.setStroke((2.5f * density).roundToInt(), color)
        titleView.setTextColor(color)
        progressFillBg.setColor(color)
        val borderTint = Color.argb(90, Color.red(color), Color.green(color), Color.blue(color))
        idCardBg.setStroke((1f * density).roundToInt(), borderTint)
        searchBtnBg.setStroke((1f * density).roundToInt(), borderTint)
        copyBtnBg.setColor(color)
        copyBtn.setTextColor(if (isLightColor(color)) Color.parseColor("#FF061018") else Color.WHITE)
    }

    private fun isLightColor(color: Int): Boolean {
        val luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0
        return luminance > 0.52
    }

    private fun setMinimized(minimized: Boolean) {
        isMinimized = minimized
        if (minimized && isSearchOpen) {
            setSearchOpen(false)
        }
        panelContainer.visibility = if (minimized) View.GONE else View.VISIBLE
        bubbleContainer.visibility = if (minimized) View.VISIBLE else View.GONE
        if (rootView?.isAttachedToWindow == true) {
            runCatching { windowManager.updateViewLayout(rootView, layoutParams) }
        }
    }

    private fun setSearchOpen(open: Boolean) {
        isSearchOpen = open
        searchBox.visibility = if (open) View.VISIBLE else View.GONE
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        if (open) {
            layoutParams.flags = layoutParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            runCatching { windowManager.updateViewLayout(rootView, layoutParams) }
            searchInput.requestFocus()
            mainHandler.postDelayed({
                imm.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT)
            }, 80L)
        } else {
            imm.hideSoftInputFromWindow(searchInput.windowToken, 0)
            searchInput.clearFocus()
            searchInput.setText("")
            layoutParams.flags = layoutParams.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            runCatching { windowManager.updateViewLayout(rootView, layoutParams) }
        }
    }

    private fun performSearch() {
        val query = searchInput.text?.toString().orEmpty()
        val matchIdx = IdParser.findMatchIndex(entries, query)
        if (matchIdx < 0) {
            Toast.makeText(this, getString(R.string.toast_not_found), Toast.LENGTH_SHORT).show()
            return
        }
        currentPos = matchIdx
        renderEntry()
        serviceScope.launch { container.preferencesRepository.setCurrentPos(matchIdx) }
        setSearchOpen(false)
    }

    private fun stepBy(delta: Int) {
        if (entries.isEmpty()) return
        currentPos = IdParser.wrapIndex(currentPos + delta, entries.size)
        renderEntry()
        serviceScope.launch { container.preferencesRepository.setCurrentPos(currentPos) }
    }

    private fun copyCurrentEntry() {
        if (entries.isEmpty()) {
            Toast.makeText(this, getString(R.string.empty_list_title), Toast.LENGTH_SHORT).show()
            return
        }
        val entry = entries[IdParser.clampIndex(currentPos, entries.size)]
        val text = IdParser.textToCopy(entry.rawText, prefs.copyIdOnly)
        if (text.isEmpty()) return

        IdParser.copyToClipboard(this, text)
        if (prefs.hapticsEnabled) {
            IdParser.triggerCopyHaptic(this)
        }
        Toast.makeText(this, getString(R.string.toast_copied_prefix, text), Toast.LENGTH_SHORT).show()

        serviceScope.launch {
            container.preferencesRepository.incrementCopiedCount()
            if (prefs.autoAdvanceOnCopy && entries.size > 1) {
                val next = IdParser.wrapIndex(currentPos + 1, entries.size)
                currentPos = next
                renderEntry()
                container.preferencesRepository.setCurrentPos(next)
            }
        }
    }

    private fun renderEntry() {
        if (rootView == null) return
        if (entries.isEmpty()) {
            indexView.text = "0 / 0"
            progressBar.progress = 0
            idValueView.text = "Daftar Kosong"
            idLabelView.text = "Impor id.txt di aplikasi"
            idLabelView.visibility = View.VISIBLE
            copyBtn.isEnabled = false
            copyBtn.alpha = 0.5f
            return
        }
        val safeIdx = IdParser.clampIndex(currentPos, entries.size)
        val entry = entries[safeIdx]
        val parsedId = IdParser.extractId(entry.rawText)
        val label = IdParser.extractLabel(entry.rawText)

        indexView.text = "${safeIdx + 1} / ${entries.size}"
        progressBar.progress = (((safeIdx + 1).toFloat() / entries.size) * 100f).roundToInt()
        idValueView.text = parsedId.ifEmpty { entry.rawText }
        if (label.isNotEmpty()) {
            idLabelView.text = label
            idLabelView.visibility = View.VISIBLE
        } else {
            idLabelView.visibility = View.GONE
        }
        copyBtn.isEnabled = true
        copyBtn.alpha = 1f
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(neonRunnable)
        serviceScope.cancel()
        container.setOverlayRunning(false)
        rootView?.let {
            runCatching {
                if (it.isAttachedToWindow) {
                    windowManager.removeView(it)
                }
            }
        }
        rootView = null
        circularLogoBitmap?.let {
            if (!it.isRecycled) it.recycle()
        }
        circularLogoBitmap = null
        super.onDestroy()
    }
}
