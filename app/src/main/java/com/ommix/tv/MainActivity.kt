package com.ommix.tv

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.setPadding
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

private data class TvChannel(
    val name: String,
    val stream: String,
    val logo: String = "",
    val group: String = "Genel"
)

private data class Provider(
    val name: String,
    val packageName: String,
    val webUrl: String
)

class MainActivity : AppCompatActivity() {
    private val bg = Color.rgb(9, 13, 22)
    private val panel = Color.rgb(22, 30, 45)
    private val mint = Color.rgb(66, 214, 164)
    private val white = Color.WHITE
    private val muted = Color.rgb(166, 178, 197)

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private var player: ExoPlayer? = null
    private var playerView: PlayerView? = null
    private val channels = mutableListOf<TvChannel>()
    private val favorites = mutableSetOf<String>()
    private var activePage = "home"
    private var activeCategory = "Tümü"
    private var searchText = ""

    private val playlistUrl = "https://iptv-org.github.io/iptv/countries/tr.m3u"

    private val providers = listOf(
        Provider("Turkcell TV+", "com.turkcell.tvplus", "https://tvplus.com.tr/"),
        Provider("Exxen", "com.exxen.app", "https://www.exxen.com/"),
        Provider("HBO Max", "com.wbd.stream", "https://www.hbomax.com/"),
        Provider("Amazon Prime Video", "com.amazon.amazonvideo.livingroom", "https://www.primevideo.com/"),
        Provider("S Sport", "com.ssportplus.app", "https://www.ssportplus.com/"),
        Provider("Tivibu", "com.ttnet.tivibu", "https://www.tivibu.com.tr/"),
        Provider("beIN SPORTS", "com.beinsports.connect", "https://www.beinsports.com/"),
        Provider("DAZN", "com.dazn", "https://www.dazn.com/")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        favorites.addAll(getSharedPreferences("ommix", MODE_PRIVATE)
            .getStringSet("favorites", emptySet()) ?: emptySet())
        buildShell()
        showHome()
        loadPlaylist()
    }

    private fun buildShell() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(22))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "OMMIX_TV"
            textSize = 27f
            setTextColor(mint)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(58), 1f))
        val status = TextView(this).apply {
            text = "ANDROID TV  •  v1.0"
            textSize = 11f
            setTextColor(muted)
        }
        header.addView(status)
        root.addView(header)

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(5), 0, dp(12))
        }
        listOf("Ana Sayfa", "Canlı TV", "Filmler", "Diziler", "Platformlar", "Favoriler").forEach { label ->
            val key = when (label) {
                "Ana Sayfa" -> "home"; "Canlı TV" -> "live"; "Filmler" -> "movies"
                "Diziler" -> "series"; "Platformlar" -> "platforms"; else -> "favorites"
            }
            nav.addView(navButton(label) { navigate(key) })
        }
        root.addView(nav)
        val scroll = ScrollView(this).apply { isFillViewport = true }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun navButton(label: String, action: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            textSize = 14f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(dp(13), dp(12), dp(13), dp(12))
            isFocusable = true
            isClickable = true
            setOnClickListener { action() }
            setBackgroundResource(android.R.drawable.list_selector_background)
        }

    private fun navigate(page: String) {
        stopPlayer()
        activePage = page
        when (page) {
            "home" -> showHome()
            "live" -> showLive()
            "movies" -> showLibrary("Filmler", movieSamples)
            "series" -> showLibrary("Diziler", seriesSamples)
            "platforms" -> showPlatforms()
            "favorites" -> showFavorites()
        }
    }

    private fun reset(title: String, subtitle: String? = null) {
        content.removeAllViews()
        text(title, 25f, white, true).also { content.addView(it) }
        if (subtitle != null) text(subtitle, 13f, muted).also {
            it.setPadding(0, dp(4), 0, dp(18)); content.addView(it)
        } else content.addView(space(12))
    }

    private fun showHome() {
        reset("Eğlence tek merkezde.", "Canlı yayınlar, filmler, diziler ve yayın platformları.")
        val hero = TextView(this).apply {
            text = "OMMIX_TV\nTEK EKRAN. TÜM EĞLENCE."
            textSize = 23f
            setTextColor(white)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22))
            background = rounded(panel, 22)
        }
        content.addView(hero, LinearLayout.LayoutParams(-1, dp(150)))
        content.addView(space(18))
        addSectionButton("CANLI TV", "Türkiye kanallarını aç", "live")
        addSectionButton("FİLMLER", "Film kataloğuna git", "movies")
        addSectionButton("DİZİLER", "Sezon ve bölümleri keşfet", "series")
        addSectionButton("YAYIN PLATFORMLARI", "TV+, Exxen, HBO Max, Prime Video ve diğerleri", "platforms")
        val count = if (channels.isEmpty()) "Kanal listesi yükleniyor…" else "${channels.size} kanal hazır"
        text(count, 12f, muted).also { content.addView(it) }
    }

    private fun addSectionButton(title: String, desc: String, page: String) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16))
            background = rounded(panel, 16)
            isFocusable = true
            isClickable = true
            setOnClickListener { navigate(page) }
        }
        text(title, 17f, mint, true).also { box.addView(it) }
        text(desc, 12f, muted).also { box.addView(it) }
        val lp = LinearLayout.LayoutParams(-1, dp(76))
        lp.bottomMargin = dp(10)
        content.addView(box, lp)
    }

    private fun showPlatforms() {
        reset("Yayın Platformları", "Servisi seçtiğinde OMMIX_TV cihazdaki resmi uygulamayı açmayı dener.")
        providers.forEach { provider ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16))
                background = rounded(panel, 14)
                isFocusable = true
                isClickable = true
                setOnClickListener { openProvider(provider) }
            }
            text(provider.name, 16f, white, true).also { row.addView(it, LinearLayout.LayoutParams(0, dp(56), 1f)) }
            text("AÇ  ›", 13f, mint, true).also { row.addView(it) }
            val lp = LinearLayout.LayoutParams(-1, dp(62)); lp.bottomMargin = dp(8)
            content.addView(row, lp)
        }
        text("Not: Uygulama cihazda bulunamazsa servis web adresi açılır. Servislerin kendi hesap/abonelik oturumları kullanılır.",
            12f, muted).also { it.setPadding(0, dp(10), 0, 0); content.addView(it) }
    }

    private fun openProvider(provider: Provider) {
        val launch = packageManager.getLaunchIntentForPackage(provider.packageName)
        try {
            if (launch != null) startActivity(launch)
            else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(provider.webUrl)))
        } catch (_: Exception) {
            Toast.makeText(this, "${provider.name} açılamadı.", Toast.LENGTH_LONG).show()
        }
    }

    private fun showLive() {
        reset("Canlı TV", "Türkiye kanal listesi • M3U/M3U8")
        val search = EditText(this).apply {
            hint = "Kanal ara…"
            setSingleLine(true)
            setTextColor(white); setHintTextColor(muted)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundColor(panel)
            addTextChangedListener(SimpleTextWatcher { searchText = it; renderChannels() })
        }
        content.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        val categories = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Tümü", "Haber", "Spor", "Çocuk", "Müzik", "Favoriler").forEach { cat ->
            categories.addView(navButton(cat) { activeCategory = cat; renderChannels() })
        }
        content.addView(categories)
        val playerContainer = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        playerView = PlayerView(this).apply {
            useController = true
            player = this@MainActivity.player
        }
        playerContainer.addView(playerView, FrameLayout.LayoutParams(-1, dp(220)))
        content.addView(playerContainer, LinearLayout.LayoutParams(-1, dp(220)))
        text("KANALLAR", 14f, mint, true).also { it.setPadding(0, dp(16), 0, dp(8)); content.addView(it) }
        channelList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(channelList)
        renderChannels()
    }

    private lateinit var channelList: LinearLayout

    private fun renderChannels() {
        if (!::channelList.isInitialized) return
        channelList.removeAllViews()
        val filtered = channels.filter { ch ->
            val categoryMatch = when (activeCategory) {
                "Tümü" -> true
                "Favoriler" -> favorites.contains(ch.stream)
                else -> ch.group.contains(activeCategory, true) || ch.name.contains(activeCategory, true)
            }
            categoryMatch && ch.name.contains(searchText, true)
        }
        if (filtered.isEmpty()) {
            text(if (channels.isEmpty()) "Kanal listesi yükleniyor…" else "Bu filtrede kanal bulunamadı.",
                13f, muted).also { channelList.addView(it) }
        }
        filtered.take(500).forEach { ch ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12))
                background = rounded(panel, 10)
                isFocusable = true; isClickable = true
                setOnClickListener { play(ch) }
            }
            text(ch.name, 14f, white).also { row.addView(it, LinearLayout.LayoutParams(0, dp(48), 1f)) }
            val fav = TextView(this).apply {
                text = if (favorites.contains(ch.stream)) "★" else "☆"
                textSize = 22f; setTextColor(mint); gravity = Gravity.CENTER
                setOnClickListener {
                    if (!favorites.add(ch.stream)) favorites.remove(ch.stream)
                    getSharedPreferences("ommix", MODE_PRIVATE).edit().putStringSet("favorites", favorites).apply()
                    renderChannels()
                }
            }
            row.addView(fav, LinearLayout.LayoutParams(dp(48), dp(48)))
            val lp = LinearLayout.LayoutParams(-1, dp(54)); lp.bottomMargin = dp(5)
            channelList.addView(row, lp)
        }
    }

    private fun play(channel: TvChannel) {
        try {
            if (player == null) player = ExoPlayer.Builder(this).build()
            playerView?.player = player
            player?.setMediaItem(MediaItem.fromUri(channel.stream))
            player?.prepare()
            player?.play()
            Toast.makeText(this, "Oynatılıyor: ${channel.name}", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Yayın açılamadı: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun showFavorites() {
        reset("Favoriler", "Kaydettiğin kanallar")
        val favs = channels.filter { favorites.contains(it.stream) }
        if (favs.isEmpty()) text("Henüz favori kanal eklemedin.", 14f, muted).also { content.addView(it) }
        favs.forEach { ch ->
            val b = navButton(ch.name) { navigate("live"); play(ch) }
            content.addView(b)
        }
    }

    private fun showLibrary(title: String, items: List<String>) {
        reset(title, "Örnek katalog görünümü. Gerçek film/dizi kataloğu için içerik sağlayıcı API bağlantısı gerekir.")
        val search = EditText(this).apply {
            hint = "$title içinde ara…"; setSingleLine(true)
            setTextColor(white); setHintTextColor(muted); setPadding(dp(12))
            setBackgroundColor(panel)
        }
        content.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(list)
        fun render(q: String = "") {
            list.removeAllViews()
            items.filter { it.contains(q, true) }.forEach { name ->
                val item = TextView(this).apply {
                    text = name
                    textSize = 15f; setTextColor(white); setPadding(dp(16))
                    background = rounded(panel, 12); isFocusable = true
                }
                val lp = LinearLayout.LayoutParams(-1, dp(58)); lp.topMargin = dp(7)
                list.addView(item, lp)
            }
        }
        search.addTextChangedListener(SimpleTextWatcher { render(it) })
        render()
    }

    private fun loadPlaylist() {
        thread {
            try {
                val conn = URL(playlistUrl).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000; conn.readTimeout = 20000
                conn.setRequestProperty("User-Agent", "OMMIX_TV/1.0")
                val lines = conn.inputStream.bufferedReader().use { it.readLines() }
                val parsed = parseM3u(lines)
                runOnUiThread {
                    channels.clear(); channels.addAll(parsed)
                    if (activePage == "live") renderChannels()
                    if (activePage == "home") showHome()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Kanal listesi alınamadı. İnternet bağlantısını kontrol et.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun parseM3u(lines: List<String>): List<TvChannel> {
        val result = mutableListOf<TvChannel>()
        var name = ""
        var logo = ""
        var group = "Genel"
        for (line in lines) {
            val s = line.trim()
            if (s.startsWith("#EXTINF", true)) {
                name = s.substringAfterLast(",").trim().ifBlank { "İsimsiz kanal" }
                logo = Regex("""tvg-logo=["']([^"']*)""").find(s)?.groupValues?.getOrNull(1) ?: ""
                group = Regex("""group-title=["']([^"']*)""").find(s)?.groupValues?.getOrNull(1) ?: "Genel"
            } else if (s.isNotEmpty() && !s.startsWith("#") && name.isNotBlank()) {
                result.add(TvChannel(name, s, logo, group))
                name = ""; logo = ""; group = "Genel"
            }
        }
        return result
    }

    private fun stopPlayer() {
        playerView?.player = null
        player?.release()
        player = null
        playerView = null
    }

    override fun onDestroy() {
        stopPlayer()
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && activePage != "home") {
            navigate("home"); return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun rounded(color: Int, radius: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private val movieSamples = listOf(
        "Örnek film kataloğu – API bağlantısı bekleniyor",
        "Aksiyon • Macera", "Komedi • Dram", "Bilim Kurgu • Gerilim"
    )
    private val seriesSamples = listOf(
        "Örnek dizi kataloğu – API bağlantısı bekleniyor",
        "Dram dizileri", "Komedi dizileri", "Belgesel dizileri"
    )
}

private class SimpleTextWatcher(val changed: (String) -> Unit) :
    android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
        changed(s?.toString() ?: "")
    }
    override fun afterTextChanged(s: android.text.Editable?) {}
}
