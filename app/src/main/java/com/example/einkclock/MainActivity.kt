package com.example.einkclock

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.concurrent.thread
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var settings: Settings
    private val handler = Handler(Looper.getMainLooper())

    private var clockTask: Runnable? = null
    private var weatherTask: Runnable? = null
    private var weeklyTask: Runnable? = null
    private var einkTask: Runnable? = null
    private var lastDay = -1
    private var lastYear = -1
    private var lastTouch = 0L
    private var fullscreen = false
    private var pendingGpsIdx = -1
    private var calYear = 0
    private var calMonth = 0
    private var toolbarThickness = 0

    private lateinit var places: MutableList<Place>
    private val currents = arrayOf<CurrentWeather?>(null, null)
    private var weekly = listOf<DayWeather>()

    private lateinit var root: FrameLayout
    private lateinit var digitalContent: LinearLayout
    private lateinit var analogView: AnalogClockView
    private lateinit var toolbar: LinearLayout
    private lateinit var tvClock: TextView
    private lateinit var tvSeconds: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvLunar: TextView
    private lateinit var tvDay: TextView
    private lateinit var tvNames: Array<TextView>
    private lateinit var tvTemps: Array<TextView>
    private lateinit var tvIcons: Array<TextView>
    private lateinit var tvDescs: Array<TextView>
    private lateinit var tvDetails: Array<TextView>
    private lateinit var weeklyRow: LinearLayout
    private lateinit var calOverlay: LinearLayout
    private lateinit var calTitle: TextView
    private lateinit var calGrid: GridLayout
    private lateinit var btnTheme: Button
    private lateinit var btnMode: Button
    private lateinit var btnHelp: Button
    private lateinit var btnPower: Button
    private lateinit var btnRotate: Button
    private lateinit var btnLock: Button

    private data class DayViews(val name: TextView, val icon: TextView, val max: TextView, val min: TextView)
    private val dayViews = mutableListOf<DayViews>()

    override fun attachBaseContext(newBase: Context) {
        val lang = Settings(newBase).language
        val ctx = if (lang.isNotBlank()) {
            val c = newBase.resources.configuration
            c.setLocale(Locale(lang))
            newBase.createConfigurationContext(c)
        } else newBase
        super.attachBaseContext(ctx)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        settings = Settings(this)
        setTheme(if (settings.lightMode) R.style.AppTheme_Light else R.style.AppTheme)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        places = settings.loadPlaces()
        bindViews()
        buildWeeklyColumns()
        buildCalendar()
        applyModeViews()
        applyLockState()
        root.post { applyOrientation() }
        setupListeners()
        startTimers()
        refreshWeather()
        refreshWeekly()
        // 首屏内容（含异步天气）绘完后全刷一次，清除启动过渡残影
        root.postDelayed({ EinkRefresh.request(this, 0L) }, 1200L)
    }

    private fun bindViews() {
        root = findViewById(R.id.root)
        digitalContent = findViewById(R.id.digitalContent)
        analogView = findViewById(R.id.analogClock)
        toolbar = findViewById(R.id.toolbar)
        tvClock = findViewById(R.id.tvClock)
        tvSeconds = findViewById(R.id.tvSeconds)
        tvDate = findViewById(R.id.tvDate)
        tvLunar = findViewById(R.id.tvLunar)
        tvDay = findViewById(R.id.tvDay)
        tvNames = arrayOf(findViewById(R.id.tvName0), findViewById(R.id.tvName1))
        tvTemps = arrayOf(findViewById(R.id.tvTemp0), findViewById(R.id.tvTemp1))
        tvIcons = arrayOf(findViewById(R.id.tvIcon0), findViewById(R.id.tvIcon1))
        tvDescs = arrayOf(findViewById(R.id.tvDesc0), findViewById(R.id.tvDesc1))
        tvDetails = arrayOf(findViewById(R.id.tvDetail0), findViewById(R.id.tvDetail1))
        weeklyRow = findViewById(R.id.weeklyRow)
        calOverlay = findViewById(R.id.calOverlay)
        calTitle = findViewById(R.id.calTitle)
        calGrid = findViewById(R.id.calGrid)
        btnTheme = findViewById(R.id.btnTheme)
        btnMode = findViewById(R.id.btnMode)
        btnHelp = findViewById(R.id.btnHelp)
        btnPower = findViewById(R.id.btnPower)
        btnRotate = findViewById(R.id.btnRotate)
        btnLock = findViewById(R.id.btnLock)
        tvNames.forEachIndexed { i, tv -> tv.text = places.getOrNull(i)?.name ?: "--" }
    }

    private fun fgColor(): Int = if (settings.lightMode) Color.BLACK else Color.WHITE

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildWeeklyColumns() {
        weeklyRow.removeAllViews()
        dayViews.clear()
        val labels = if (settings.language == "zh" || (settings.language.isEmpty() && Locale.getDefault().language == "zh"))
            arrayOf("日", "一", "二", "三", "四", "五", "六")
        else
            arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        repeat(7) { i ->
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val name = TextView(this).apply { text = labels[i]; textSize = 16f; gravity = Gravity.CENTER }
            val icon = TextView(this).apply { text = "☀"; textSize = 24f; gravity = Gravity.CENTER }
            val max = TextView(this).apply { text = "--°"; textSize = 18f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD) }
            val min = TextView(this).apply { text = "--°"; textSize = 16f; gravity = Gravity.CENTER }
            col.addView(name); col.addView(icon); col.addView(max); col.addView(min)
            weeklyRow.addView(col)
            dayViews.add(DayViews(name, icon, max, min))
        }
    }

    private fun setupListeners() {
        btnTheme.setOnClickListener {
            if (!settings.locked) { settings.setLightMode(!settings.lightMode); recreate() }
        }
        btnMode.setOnClickListener {
            if (!settings.locked) { settings.analogMode = !settings.analogMode; applyModeViews(); EinkRefresh.request(this) }
        }
        btnHelp.setOnClickListener { showHelpDialog() }
        btnPower.setOnClickListener {
            if (!settings.locked) { settings.powerSave = !settings.powerSave; startTimers(); EinkRefresh.request(this) }
        }
        btnRotate.setOnClickListener {
            if (!settings.locked) { settings.orientation += 1; applyOrientation(); root.postDelayed({ EinkRefresh.request(this, 0L) }, 300L) }
        }
        btnLock.setOnClickListener {
            settings.locked = !settings.locked
            applyLockState()
        }
        findViewById<Button>(R.id.calPrev).setOnClickListener {
            if (--calMonth < 0) { calMonth = 11; calYear-- }; renderCalendar(); EinkRefresh.request(this)
        }
        findViewById<Button>(R.id.calNext).setOnClickListener {
            if (++calMonth > 11) { calMonth = 0; calYear++ }; renderCalendar(); EinkRefresh.request(this)
        }
        tvDate.setOnClickListener { if (!settings.locked) toggleCalendar() }
        tvDay.setOnClickListener { if (!settings.locked) toggleCalendar() }
        calOverlay.setOnClickListener { toggleCalendar() }
        tvNames.forEachIndexed { i, tv ->
            tv.setOnClickListener { if (!settings.locked) showLocationDialog(i) }
        }

        analogView.setOnTouchListener { v, e ->
            if (e.action == MotionEvent.ACTION_UP) {
                val dx = e.x - v.width / 2f
                val dy = e.y - v.height / 2f
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                val now = System.currentTimeMillis()
                if (now - lastTouch < 350) {
                    toggleFullscreen(); lastTouch = 0
                    EinkRefresh.request(this)
                } else {
                    lastTouch = now
                    if (!settings.locked) {
                        if (dist < minOf(v.width, v.height) * 0.12f) {
                            settings.handMode += 1
                            analogView.refresh(settings.analogState, settings.handMode, !settings.lightMode)
                            Toast.makeText(this, "指针 ${settings.handMode + 1}/6", Toast.LENGTH_SHORT).show()
                        } else {
                            settings.analogState += 1
                            analogView.refresh(settings.analogState, settings.handMode, !settings.lightMode)
                            Toast.makeText(this, "刻度 ${settings.analogState + 1}/12", Toast.LENGTH_SHORT).show()
                        }
                        EinkRefresh.request(this)
                    }
                }
            }
            true
        }

        digitalContent.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_UP) {
                val now = System.currentTimeMillis()
                if (now - lastTouch < 350) { toggleFullscreen(); lastTouch = 0 } else lastTouch = now
            }
            false
        }
    }

    private fun applyHomeTextScale() {
        // 竖屏按放大后的尺寸显示；横屏（翻转 90/270）可用高度更小，等比缩小避免周预报被裁掉
        val scale = if (settings.orientation % 2 == 1) 0.84f else 1f
        tvClock.textSize = 96f * scale
        tvSeconds.textSize = 26f * scale
        tvDate.textSize = 30f * scale
        tvLunar.textSize = 20f * scale
        tvDay.textSize = 22f * scale
        tvNames.forEach { it.textSize = 20f * scale }
        tvTemps.forEach { it.textSize = 44f * scale }
        tvIcons.forEach { it.textSize = 26f * scale }
        tvDescs.forEach { it.textSize = 18f * scale }
        tvDetails.forEach { it.textSize = 15f * scale }
        dayViews.forEach { v ->
            v.name.textSize = 16f * scale
            v.icon.textSize = 24f * scale
            v.max.textSize = 18f * scale
            v.min.textSize = 16f * scale
        }
    }

    private fun applyModeViews() {
        val analog = settings.analogMode
        digitalContent.visibility = if (analog) View.GONE else View.VISIBLE
        analogView.visibility = if (analog) View.VISIBLE else View.GONE
        if (analog) analogView.refresh(settings.analogState, settings.handMode, !settings.lightMode)
    }

    private fun applyLockState() {
        val hidden = settings.locked
        listOf(btnTheme, btnMode, btnPower, btnRotate).forEach {
            it.visibility = if (hidden) View.GONE else View.VISIBLE
        }
        btnLock.text = if (hidden) "🔓" else "🔒"
    }

    private fun applyOrientation() {
        applyHomeTextScale()
        val rot = settings.orientation * 90f
        // 用应用内容区（系统已排除状态栏/导航栏）计算，避免工具栏被推到导航栏下面
        val contentFrame = window.decorView.findViewById<View>(android.R.id.content)
        val navRes = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        val navH = if (navRes > 0) resources.getDimensionPixelSize(navRes) else 0
        val w = contentFrame.width; val h = contentFrame.height - navH
        if (w <= 0 || h <= 0) return
        // 按钮默认最小高度 48dp + 工具栏上下各 6dp padding，固定为 60dp，避免旋转后测量值失效
        if (toolbarThickness <= 0) toolbarThickness = dp(60)
        val swapped = settings.orientation % 2 == 1
        listOf<View>(digitalContent, analogView).forEach { v ->
            v.rotation = rot
            if (swapped) {
                v.layoutParams.width = h; v.layoutParams.height = w
                v.pivotX = h / 2f; v.pivotY = w / 2f
                v.translationX = (w - h) / 2f
                v.translationY = (h - w) / 2f
            } else {
                v.layoutParams.width = w; v.layoutParams.height = h
                v.pivotX = w / 2f; v.pivotY = h / 2f
                v.translationX = 0f; v.translationY = 0f
            }
            v.requestLayout()
        }

        // 工具栏和时钟内容同步旋转，并始终贴在翻转后的“顶部”
        // 0°: 父容器上边；90°: 右边；180°: 下边；270°: 左边
        val tlp = toolbar.layoutParams as FrameLayout.LayoutParams
        tlp.width = if (swapped) h else w
        tlp.height = toolbarThickness
        tlp.gravity = Gravity.TOP or Gravity.LEFT
        toolbar.layoutParams = tlp
        val tw = tlp.width; val th = tlp.height
        toolbar.pivotX = tw / 2f
        toolbar.pivotY = th / 2f
        toolbar.rotation = rot
        when (settings.orientation % 4) {
            0 -> { toolbar.translationX = 0f; toolbar.translationY = 0f }
            1 -> { // 旋转后局部顶边落在父容器右侧
                toolbar.translationX = (w - h / 2f - th / 2f)
                toolbar.translationY = (h - th) / 2f
            }
            2 -> { // 旋转后局部顶边落在父容器下侧
                toolbar.translationX = 0f
                toolbar.translationY = (h - th).toFloat()
            }
            else -> { // 270°：旋转后局部顶边落在父容器左侧
                toolbar.translationX = (th - h) / 2f
                toolbar.translationY = (h - th) / 2f
            }
        }
        toolbar.requestLayout()
    }

    private fun toggleFullscreen() {
        fullscreen = !fullscreen
        if (fullscreen) {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            toolbar.visibility = View.GONE
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            toolbar.visibility = if (settings.locked) View.GONE else View.VISIBLE
        }
    }

    private fun toggleCalendar() {
        if (calOverlay.visibility == View.VISIBLE) {
            calOverlay.visibility = View.GONE
            applyModeViews()
        } else {
            // 日历打开时隐藏底层时钟，避免放大后的日历压住日期/指针
            digitalContent.visibility = View.GONE
            analogView.visibility = View.GONE
            val today = Calendar.getInstance()
            calYear = today.get(Calendar.YEAR); calMonth = today.get(Calendar.MONTH)
            renderCalendar()
            calOverlay.visibility = View.VISIBLE
        }
        EinkRefresh.request(this)
    }

    private fun buildCalendar() {
        val row = findViewById<LinearLayout>(R.id.calWeekdays)
        row.removeAllViews()
        val zh = settings.language == "zh" || (settings.language.isEmpty() && Locale.getDefault().language == "zh")
        val names = if (zh) arrayOf("日", "一", "二", "三", "四", "五", "六")
                    else arrayOf("S", "M", "T", "W", "T", "F", "S")
        names.forEachIndexed { i, s ->
            val tv = TextView(this).apply {
                text = s; gravity = Gravity.CENTER; textSize = 18f; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setTextColor(fgColor())
            }
            row.addView(tv)
        }
    }

    private fun renderCalendar() {
        val zh = settings.language == "zh" || (settings.language.isEmpty() && Locale.getDefault().language == "zh")
        calTitle.text = if (zh) "${calYear}年 ${calMonth + 1}月" else "$calYear / ${calMonth + 1}"
        calGrid.removeAllViews()
        val first = Calendar.getInstance().apply { set(calYear, calMonth, 1) }.get(Calendar.DAY_OF_WEEK) - 1
        repeat(first) { addCalCell("", false) }
        val days = Calendar.getInstance().apply { set(calYear, calMonth + 1, 0) }.get(Calendar.DAY_OF_MONTH)
        val today = Calendar.getInstance()
        for (d in 1..days) {
            val isToday = calYear == today.get(Calendar.YEAR) && calMonth == today.get(Calendar.MONTH) && d == today.get(Calendar.DAY_OF_MONTH)
            addCalCell(d.toString(), isToday)
        }
    }

    private fun addCalCell(text: String, isToday: Boolean) {
        val tv = TextView(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            textSize = 21f
            // GridLayout 的 weight 列宽在某些 ROM 上会被算成 0，这里显式按列指定宽度
            val index = calGrid.childCount
            val col = index % 7
            val row = index / 7
            val gridW = if (calGrid.width > 0) calGrid.width else (if (root.width > 0) root.width - dp(32) else resources.displayMetrics.widthPixels - dp(32))
            val lp = GridLayout.LayoutParams(GridLayout.spec(col), GridLayout.spec(row))
            lp.width = maxOf(dp(40), gridW / 7)
            lp.height = dp(60)
            layoutParams = lp
            setTextColor(fgColor())
            // 墨水屏：用加粗+反转底色区分今天，避免半透明灰块和彩色
            if (isToday) {
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (settings.lightMode) Color.WHITE else Color.BLACK)
                setBackgroundColor(if (settings.lightMode) Color.BLACK else Color.WHITE)
            }
        }
        calGrid.addView(tv)
    }

    private fun startTimers() {
        clockTask?.let { handler.removeCallbacks(it) }
        weatherTask?.let { handler.removeCallbacks(it) }
        weeklyTask?.let { handler.removeCallbacks(it) }
        einkTask?.let { handler.removeCallbacks(it) }

        val tickMs = if (settings.powerSave) 60_000L else 1000L
        clockTask = object : Runnable {
            override fun run() {
                tick()
                handler.postDelayed(this, tickMs)
            }
        }
        val cTask = clockTask!!
        handler.post(cTask)

        weatherTask = object : Runnable {
            override fun run() {
                refreshWeather()
                handler.postDelayed(this, 10 * 60_000L)
            }
        }
        val wTask = weatherTask!!
        handler.post(wTask)

        weeklyTask = object : Runnable {
            override fun run() {
                refreshWeekly()
                handler.postDelayed(this, 60 * 60_000L)
            }
        }
        val kTask = weeklyTask!!
        handler.post(kTask)

        // 每 15 分钟全屏刷新一次，清除长时间局部刷新累积的残影
        einkTask = object : Runnable {
            override fun run() {
                EinkRefresh.now(this@MainActivity)
                handler.postDelayed(this, 15 * 60_000L)
            }
        }
        val eTask = einkTask!!
        handler.postDelayed(eTask, 15 * 60_000L)
    }

    private fun tick() {
        val now = Calendar.getInstance()
        if (settings.analogMode) {
            analogView.refresh(settings.analogState, settings.handMode, !settings.lightMode)
            return
        }
        tvClock.text = "%02d:%02d".format(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        tvSeconds.visibility = if (settings.powerSave) View.GONE else View.VISIBLE
        if (!settings.powerSave) tvSeconds.text = "%02d".format(now.get(Calendar.SECOND))
        if (now.get(Calendar.DAY_OF_YEAR) != lastDay || now.get(Calendar.YEAR) != lastYear) {
            lastDay = now.get(Calendar.DAY_OF_YEAR); lastYear = now.get(Calendar.YEAR)
            tvDate.text = "%d . %02d . %02d".format(
                now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
            tvLunar.text = LunarCalendar.format(now)
            val zh = settings.language == "zh" || (settings.language.isEmpty() && Locale.getDefault().language == "zh")
            val week = if (zh) arrayOf("日", "一", "二", "三", "四", "五", "六")
                       else arrayOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
            val wd = week[now.get(Calendar.DAY_OF_WEEK) - 1]
            tvDay.text = if (zh) "星期$wd" else wd
        }
    }

    private fun refreshWeather() {
        places.take(2).forEachIndexed { i, p ->
            if (i >= tvNames.size) return@forEachIndexed
            tvNames[i].text = p.name
            tvDescs[i].text = getString(R.string.loading)
            thread {
                val w = WeatherRepository.fetchCurrent(p)
                runOnUiThread {
                    currents[i] = w
                    if (w == null) tvDescs[i].text = getString(R.string.error) else renderWeather(i, w)
                }
            }
        }
    }

    private fun renderWeather(idx: Int, w: CurrentWeather) {
        if (idx >= tvTemps.size) return
        val (icon, descRes) = weatherInfo(w.symbolCode)
        tvTemps[idx].text = "${Math.round(w.temp)}°"
        tvIcons[idx].text = icon
        tvDescs[idx].text = getString(descRes)
        val zh = settings.language == "zh" || (settings.language.isEmpty() && Locale.getDefault().language == "zh")
        tvDetails[idx].text = if (zh)
            "体感${Math.round(w.feelsLike)}° 湿度${Math.round(w.humidity)}% 风${Math.round(w.windKmh)}"
        else
            "${getString(R.string.feels_label)} ${Math.round(w.feelsLike)}°  ${getString(R.string.humid_label)} ${Math.round(w.humidity)}%  ${getString(R.string.wind_label)} ${Math.round(w.windKmh)}"
    }

    private fun weatherInfo(code: String): Pair<String, Int> {
        val s = code.replace(Regex("_(day|night|polartwilight)$"), "")
        return when {
            s == "clearsky" -> "☀" to R.string.w_clearsky
            s == "fair" || s == "partlycloudy" -> "⛅" to R.string.w_fair
            s == "cloudy" -> "☁" to R.string.w_cloudy
            s == "fog" -> "≋" to R.string.w_fog
            s.contains("thunder") -> "⚡" to R.string.w_thunder
            s.contains("snow") && s.contains("shower") -> "❄" to R.string.w_snow_shower
            s.contains("sleet") -> "☂" to R.string.w_sleet
            s.contains("snow") -> "❄" to R.string.w_snow
            s.contains("shower") -> "☂" to R.string.w_shower
            s.contains("rain") -> "☂" to R.string.w_rain
            else -> "?" to R.string.w_unknown
        }
    }

    private fun refreshWeekly() {
        val p = places.getOrNull(settings.weeklyLocationIndex) ?: return
        thread {
            val list = WeatherRepository.fetchWeekly(p)
            runOnUiThread {
                weekly = list
                renderWeekly()
            }
        }
    }

    private fun renderWeekly() {
        dayViews.forEach { it.name.text = "--" }
        weekly.take(7).forEachIndexed { i, d ->
            val v = dayViews.getOrNull(i) ?: return@forEachIndexed
            val zh = settings.language == "zh" || (settings.language.isEmpty() && Locale.getDefault().language == "zh")
            val names = if (zh) arrayOf("日", "一", "二", "三", "四", "五", "六")
                        else arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            v.name.text = if (d.isToday) getString(R.string.today) else names[d.dayOfWeek - 1]
            v.icon.text = weatherInfo(d.symbolCode).first
            v.max.text = "${Math.round(d.maxTemp)}°"
            v.min.text = "${Math.round(d.minTemp)}°"
        }
    }

    private fun showLocationDialog(idx: Int) {
        val v = layoutInflater.inflate(R.layout.dialog_location, null)
        val et = v.findViewById<EditText>(R.id.etQuery)
        val status = v.findViewById<TextView>(R.id.tvStatus)
        val list = v.findViewById<LinearLayout>(R.id.resultList)
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.location_search).setView(v)
            .setNegativeButton(R.string.btn_close, null).create()

        fun showResults(items: List<Place>) {
            list.removeAllViews()
            items.forEach { p ->
                val tv = TextView(this).apply {
                    text = "${p.name}  (${String.format("%.2f", p.lat)}, ${String.format("%.2f", p.lon)})"
                    textSize = 15f
                    setPadding(dp(8), dp(12), dp(8), dp(12))
                    setTextColor(fgColor())
                }
                tv.setOnClickListener {
                    if (idx in 0..1) {
                        places[idx] = p
                        settings.savePlaces(places)
                        dialog.dismiss()
                        refreshWeather()
                        if (idx == settings.weeklyLocationIndex) refreshWeekly()
                        // 等天气异步回填完成后全刷，清除城市切换的残影
                        EinkRefresh.request(this, 1500L)
                    }
                }
                list.addView(tv)
            }
        }

        v.findViewById<Button>(R.id.btnSearch).setOnClickListener {
            val q = et.text.toString().trim()
            if (q.isBlank()) return@setOnClickListener
            status.text = getString(R.string.searching)
            thread {
                val items = GeoRepository.search(q)
                runOnUiThread {
                    if (items.isEmpty()) status.text = getString(R.string.no_results)
                    else { status.text = getString(R.string.n_results, items.size); showResults(items) }
                }
            }
        }

        v.findViewById<Button>(R.id.btnGps).setOnClickListener {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                pendingGpsIdx = idx
                requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1001)
                return@setOnClickListener
            }
            status.text = getString(R.string.getting_location)
            val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val loc = try {
                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            } catch (_: SecurityException) { null }
            if (loc == null) { status.text = getString(R.string.geo_error_2); return@setOnClickListener }
            thread {
                val name = GeoRepository.reverseName(loc.latitude, loc.longitude)
                val items = if (name.isNullOrBlank()) emptyList() else GeoRepository.search(name)
                runOnUiThread {
                    if (items.isEmpty()) status.text = getString(R.string.no_results)
                    else { et.setText(name); status.text = getString(R.string.n_results, items.size); showResults(items) }
                }
            }
        }
        dialog.show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED && pendingGpsIdx >= 0) {
            showLocationDialog(pendingGpsIdx)
            pendingGpsIdx = -1
        }
    }

    private fun showHelpDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(16)) }
        val helpText = TextView(this).apply { text = getString(R.string.help_body); textSize = 15f; setTextColor(fgColor()) }
        val credit = TextView(this).apply { text = getString(R.string.weather_credit); textSize = 11f; setPadding(0, dp(14), 0, 0); setTextColor(fgColor()) }
        box.addView(helpText); box.addView(credit)

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("" to "系统", "zh" to "中文", "en" to "English", "ko" to "한국어").forEach { (code, label) ->
            val b = Button(this).apply { text = label; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            b.setOnClickListener { settings.language = code; recreate() }
            row.addView(b)
        }
        box.addView(row)
        val reset = Button(this).apply { text = getString(R.string.reset) }
        reset.setOnClickListener {
            getSharedPreferences("einkclock_native", Context.MODE_PRIVATE).edit().clear().apply()
            recreate()
        }
        box.addView(reset)

        AlertDialog.Builder(this).setTitle(R.string.help_title).setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton(R.string.btn_ok, null).show()
    }

    override fun onDestroy() {
        clockTask?.let { handler.removeCallbacks(it) }
        weatherTask?.let { handler.removeCallbacks(it) }
        weeklyTask?.let { handler.removeCallbacks(it) }
        einkTask?.let { handler.removeCallbacks(it) }
        EinkRefresh.cancel()
        super.onDestroy()
    }
}
