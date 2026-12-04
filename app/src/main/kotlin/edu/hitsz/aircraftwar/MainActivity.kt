package edu.hitsz.aircraftwar

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import android.widget.*
import edu.hitsz.core.*
import edu.hitsz.network.*
import java.io.File
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newFixedThreadPool(2)
    private val preferences by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private val records by lazy { FileRecordDAO(File(filesDir, "scores.json")) }
    private var game: GameView? = null
    private var session: LanSession? = null
    private var screen = 0
    private var difficulty = Difficulty.NORMAL
    private var playMode = PlayMode.SOLO
    private var playerName = "飞行员"
    private var endpoint = "http://10.0.2.2:8080"
    private var sound = true
    private var resumed = false
    private var resultDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        playerName = preferences.getString("player", playerName) ?: playerName
        endpoint = preferences.getString("endpoint", endpoint) ?: endpoint
        sound = preferences.getBoolean("sound", true)
        difficulty = runCatching { Difficulty.valueOf(preferences.getString("difficulty", "NORMAL")!!) }.getOrDefault(Difficulty.NORMAL)
        // Android 15 默认 edge-to-edge，给操作控件留出系统栏空间。
        window.decorView.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT) { handleBack() }
        }
        showMenu()
    }
    private fun layout(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(12), dp(18), dp(12))
        setBackgroundColor(Color.rgb(12, 19, 32))
    }
    private fun text(parent: LinearLayout, value: String, size: Float = 17f): TextView = TextView(this).apply {
        text = value; textSize = size; setTextColor(Color.WHITE); setPadding(0, dp(8), 0, dp(8)); parent.addView(this)
    }
    private fun button(parent: LinearLayout, value: String, action: () -> Unit): Button = Button(this).apply {
        text = value; parent.addView(this); setOnClickListener { action() }
    }
    private fun input(parent: LinearLayout, hint: String, value: String): EditText = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
        isSingleLine = true; parent.addView(this)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun showMenu(message: String = "") {
        screen++; closeGame()
        val column = layout()
        setContentView(ScrollView(this).apply { addView(column) })
        text(column, "飞机大战 · Kotlin", 28f)
        text(column, "拖动战机，自动射击。血包回复 10 HP；火力道具持续 20 秒；炸弹清弹，冰冻减速。")
        if (message.isNotBlank()) text(column, message)
        val name = input(column, "玩家名字（最多 24 字）", playerName)
        text(column, "难度")
        val selector = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, Difficulty.values().map { it.label })
            setSelection(difficulty.ordinal); column.addView(this)
        }
        val audio = CheckBox(this).apply { text = "开启音乐和音效"; setTextColor(Color.WHITE); isChecked = sound; column.addView(this) }
        text(column, "排行榜服务地址（模拟器访问本机用 10.0.2.2；真机填电脑局域网 IP）")
        val url = input(column, "http://电脑IP:8080", endpoint)
        fun saveSettings(): Boolean {
            val proposedName = name.text.toString().trim()
            if (proposedName.isBlank() || proposedName.length > 24) { toast("名字需要 1～24 个字符"); return false }
            playerName = proposedName; endpoint = url.text.toString().trim(); sound = audio.isChecked
            difficulty = Difficulty.values()[selector.selectedItemPosition]
            preferences.edit().putString("player", playerName).putString("endpoint", endpoint)
                .putBoolean("sound", sound).putString("difficulty", difficulty.name).apply()
            return true
        }
        button(column, "开始单人游戏") { if (saveSettings()) { playMode = PlayMode.SOLO; startGame(GameEngine(difficulty), null, 0) } }
        button(column, "本地 Top10") { if (saveSettings()) showRanking(false) }
        button(column, "网络 Top10") { if (saveSettings()) showRanking(true) }
        button(column, "创建局域网合作房间") { if (saveSettings()) connect(true, "") }
        button(column, "加入合作房间") {
            if (saveSettings()) {
                val address = EditText(this).apply { hint = "主机手机 IP，例如 192.168.1.20"; setText(preferences.getString("host", "")); isSingleLine = true }
                AlertDialog.Builder(this).setTitle("加入房间 · 端口 8989").setView(address)
                    .setPositiveButton("连接") { _, _ ->
                        val host = address.text.toString().trim()
                        if (host.isBlank()) toast("请输入主机 IP") else {
                            preferences.edit().putString("host", host).apply(); connect(false, host)
                        }
                    }.setNegativeButton("取消", null).show()
            }
        }
        text(column, "合作模式：两台手机接入同一 Wi-Fi，主机先创建房间，客机填主机 Wi-Fi IP。共享分数，任一战机死亡即结束；合作榜与单人榜分开。")
    }
    private fun connect(host: Boolean, address: String) {
        screen++; closeGame(); playMode = PlayMode.COOP
        val token = screen
        val column = layout(); setContentView(column)
        text(column, if (host) "等待队友连接…" else "正在连接房间…", 24f)
        text(column, if (host) "请在手机的 Wi-Fi 详情查看 IP，队友输入该 IP；端口 8989。60 秒无人加入会自动关闭。" else "主机决定难度，同步双方战机和弹幕。")
        button(column, "取消") { showMenu() }
        val connection = LanSession(host, address, listener = object : LanSession.Listener {
            override fun onConnected() = dispatch { if (screen == token) startGame(if (host) GameEngine(difficulty, 2) else null, session, if (host) 0 else 1) }
            override fun onInput(input: PlayerInput) = dispatch { if (screen == token) game?.receiveInput(input) }
            override fun onSnapshot(snapshot: GameSnapshot) = dispatch { if (screen == token) game?.receiveSnapshot(snapshot) }
            override fun onDisconnected(reason: String) = dispatch { if (screen == token) showMenu("联机已结束：$reason") }
        })
        session = connection; connection.start()
    }
    private fun startGame(engine: GameEngine?, connection: LanSession?, localPlayer: Int) {
        val column = layout().apply { setPadding(0, 0, 0, 0) }
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; column.addView(this) }
        Button(this).apply {
            text = if (localPlayer == 1) "由主机暂停" else "暂停"
            isEnabled = localPlayer != 1
            controls.addView(this, LinearLayout.LayoutParams(0, dp(48), 1f))
            setOnClickListener { if (game?.togglePause() == true) text = if (game?.paused == true) "继续" else "暂停" }
        }
        Button(this).apply {
            text = "返回菜单"; controls.addView(this, LinearLayout.LayoutParams(0, dp(48), 1f))
            setOnClickListener { confirmLeave() }
        }
        val view = GameView(this, engine, difficulty, connection, localPlayer, sound) { state -> showResult(state) }
        game = view; column.addView(view, LinearLayout.LayoutParams(-1, 0, 1f)); setContentView(column)
        if (resumed) view.resume()
    }
    private fun showResult(state: GameSnapshot) {
        val token = screen
        difficulty = state.difficulty
        val record = ScoreRecord(player = playerName, score = state.score, difficulty = state.difficulty, mode = playMode)
        val column = layout()
        text(column, "游戏结束 · ${state.score} 分", 25f)
        val status = text(column, "正在保存本地成绩…")
        val upload = button(column, "上传成绩 / 重试") {}
        var localSaved = false
        fun uploadRecord() {
            upload.isEnabled = false; status.text = "正在上传成绩…"
            background(token, { LeaderboardClient(endpoint).submit(record) }) { result ->
                upload.isEnabled = true
                val localStatus = if (localSaved) "本地已保存" else "本地保存失败"
                status.text = result.fold({ "$localStatus，网络上传成功。" }, { "$localStatus，上传失败：${it.message}\n可重试，或返回菜单修改服务地址。" })
            }
        }
        upload.setOnClickListener { uploadRecord() }
        upload.isEnabled = false
        background(token, { records.save(record) }) { result ->
            result.fold({ localSaved = true; uploadRecord() }, { status.text = getString(R.string.local_save_failed, it.message); upload.isEnabled = true })
        }
        button(column, "查看本地排行") { showRanking(false) }
        button(column, "返回菜单") { showMenu() }
        resultDialog = AlertDialog.Builder(this).setView(column).setCancelable(false).create().also { it.show() }
    }
    private fun showRanking(remote: Boolean) {
        screen++; closeGame()
        val token = screen
        val column = layout(); setContentView(ScrollView(this).apply { addView(column) })
        text(column, "${if (remote) "网络" else "本地"} Top10 · ${difficulty.label}", 24f)
        val mode = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("单人", "合作"))
            setSelection(playMode.ordinal); column.addView(this)
        }
        val content = text(column, "点击刷新读取排行榜")
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; column.addView(this) }
        if (!remote) text(column, "长按一条本地成绩可删除。")
        var requestId = 0
        fun refresh() {
            val currentRequest = ++requestId
            val selected = PlayMode.values()[mode.selectedItemPosition]
            content.text = "正在读取…"
            rows.removeAllViews()
            background(token, { if (remote) LeaderboardClient(endpoint).top(difficulty, selected) else records.top(difficulty, selected) }) { result ->
                if (currentRequest == requestId) result.fold({ list ->
                    content.text = if (list.isEmpty()) "暂无成绩" else "${if (selected == PlayMode.SOLO) "单人" else "合作"} · Top${list.size}"
                    list.forEachIndexed { index, record ->
                        val date = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(record.timestamp))
                        val row = text(rows, "${index + 1}. ${record.player}   ${record.score} 分\n$date")
                        if (!remote) row.setOnLongClickListener {
                            AlertDialog.Builder(this).setMessage("删除 ${record.player} 的 ${record.score} 分成绩？")
                                .setPositiveButton("删除") { _, _ ->
                                    background(token, { records.delete(record.id) }) { deleted ->
                                        deleted.fold({ refresh() }, { toast("删除失败：${it.message}") })
                                    }
                                }.setNegativeButton("取消", null).show()
                            true
                        }
                    }
                }, { content.text = getString(R.string.ranking_load_failed, it.message) })
            }
        }
        button(column, "刷新 / 重试") { refresh() }
        button(column, "返回菜单") { showMenu() }
        refresh()
    }
    /** screen 代次丢弃旧页面结果；socket 也由相同代次隔离。 */
    private fun <T> background(token: Int, action: () -> T, done: (Result<T>) -> Unit) {
        io.execute { val result = runCatching(action); dispatch { if (screen == token) done(result) } }
    }
    private fun dispatch(action: () -> Unit) { handler.post { if (!isDestroyed && !isFinishing) action() } }
    private fun toast(message: String) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show() }
    private fun closeGame() {
        resultDialog?.dismiss(); resultDialog = null
        game?.dispose(); game = null; session?.close(); session = null
    }
    private fun confirmLeave() {
        AlertDialog.Builder(this).setMessage("结束当前游戏并返回菜单？")
            .setPositiveButton("返回") { _, _ -> showMenu() }.setNegativeButton("继续游戏", null).show()
    }
    @Deprecated("Activity back callback")
    override fun onBackPressed() { handleBack() }
    private fun handleBack() { if (game != null) confirmLeave() else showMenu() }
    override fun onResume() { super.onResume(); resumed = true; game?.resume() }
    override fun onPause() { resumed = false; game?.pause(); super.onPause() }
    override fun onStop() {
        if (session != null) showMenu("应用进入后台，合作房间已关闭；可重新连接。")
        super.onStop()
    }
    override fun onDestroy() { screen++; closeGame(); io.shutdownNow(); handler.removeCallbacksAndMessages(null); super.onDestroy() }
}
