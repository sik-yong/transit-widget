package com.yongsik.transitwidget

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.yongsik.transitwidget.Ui.button
import com.yongsik.transitwidget.Ui.dp
import com.yongsik.transitwidget.Ui.gap
import com.yongsik.transitwidget.Ui.lineRow
import com.yongsik.transitwidget.Ui.rounded
import com.yongsik.transitwidget.Ui.text
import org.json.JSONArray
import org.json.JSONObject

/**
 * 즐겨찾기 추가: 버스/지하철 선택 → 이름 검색 → (버스) 노선·방면 / (지하철) 방향 선택 → 저장.
 * 서버 검색 API: /v1/search/bus, /v1/bus/routes, /v1/search/subway, /v1/subway/directions
 */
class SearchActivity : Activity() {

    private enum class Mode { BUS, SUBWAY }

    private var mode = Mode.BUS

    /** 수정 중인 즐겨찾기(목록에서 버스 줄을 눌러 들어온 경우). null이면 새로 추가. */
    private var editing: Favorite? = null

    companion object {
        const val EXTRA_EDIT_ID = "edit_id"
    }
    private lateinit var busTab: TextView
    private lateinit var subwayTab: TextView
    private lateinit var input: EditText
    private lateinit var heading: TextView
    private lateinit var results: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(Ui.BG)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(56), dp(20), dp(24))
        }
        root.addView(text("즐겨찾기 추가", 28f, Ui.INK, bold = true))
        root.addView(gap(16))

        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        busTab = button("버스") { setMode(Mode.BUS) }
        subwayTab = button("지하철") { setMode(Mode.SUBWAY) }
        tabs.addView(busTab, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
        tabs.addView(subwayTab, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(tabs)
        root.addView(gap(12))

        input = EditText(this).apply {
            textSize = 17f
            setTextColor(Ui.INK)
            setHintTextColor(Ui.INK_DIM)
            background = rounded(Ui.SURFACE, dp(16).toFloat())
            setPadding(dp(16), dp(16), dp(16), dp(16))
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setOnEditorActionListener { _, action, event ->
                if (action == EditorInfo.IME_ACTION_SEARCH || event?.keyCode == KeyEvent.KEYCODE_ENTER) {
                    search(); true
                } else false
            }
        }
        root.addView(input)
        root.addView(gap(8))
        val searchBtn = button("검색", filled = true) { search() }
        root.addView(searchBtn)
        root.addView(gap(20))

        heading = text("", 14f, Ui.INK_DIM).apply { setPadding(0, 0, 0, dp(8)) }
        root.addView(heading)
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(results)

        setContentView(ScrollView(this).apply { addView(root) })
        setMode(Mode.BUS)

        editing = intent.getStringExtra(EXTRA_EDIT_ID)?.let { id -> WidgetStore.favorites(this).find { it.id == id } }
        editing?.let { f ->
            val req = f.request
            val stop = JSONObject().put("provider", req.optString("provider")).put("name", LineColors.place(f.title))
                .put("stationId", req.optString("stationId")).put("arsId", req.optString("arsId"))
            // 수정은 이 정류장의 노선만 바꾼다. 다른 정류장·역 검색은 숨긴다.
            (root.getChildAt(0) as TextView).text = "노선 수정"
            listOf(tabs, input, searchBtn).forEach { it.visibility = android.view.View.GONE }
            loadRoutes(stop)
        }
    }

    /** 노선 식별 키(노선 ID + 정류장 순번). 검색 결과 항목과 저장된 요청을 같은 기준으로 비교한다. */
    private fun routeKey(o: JSONObject) =
        if (o.has("busRouteId")) "${o.optString("busRouteId")}/${o.optInt("staOrd")}" else "${o.optString("routeId")}/${o.optInt("staOrder")}"

    private fun savedRouteKeys(): Set<String> {
        val req = editing?.request ?: return emptySet()
        val routes = req.optJSONArray("routes") ?: return setOf(routeKey(req))
        return (0 until routes.length()).map { routeKey(routes.getJSONObject(it)) }.toSet()
    }

    private fun setMode(m: Mode) {
        mode = m
        requestSeq++ // 탭을 바꾸면 진행 중인 요청 결과는 버린다
        busTab.background = rounded(if (m == Mode.BUS) Ui.ACCENT else Ui.SURFACE_HI, dp(16).toFloat())
        busTab.setTextColor(if (m == Mode.BUS) Ui.BG else Ui.INK)
        subwayTab.background = rounded(if (m == Mode.SUBWAY) Ui.ACCENT else Ui.SURFACE_HI, dp(16).toFloat())
        subwayTab.setTextColor(if (m == Mode.SUBWAY) Ui.BG else Ui.INK)
        input.hint = if (m == Mode.BUS) "정류장 이름 (예: 시험정류장)" else "역 이름 (예: 시험역)"
        results.removeAllViews()
        heading.text = ""
        showRecent()
    }

    // ---------- 최근 검색 ----------
    // 검색 결과에서 고른 정류장·역을 탭별로 최근 5개까지 기기에 저장한다.

    private val recentPrefs get() = getSharedPreferences("search_recent", MODE_PRIVATE)
    private fun recentKey(m: Mode) = if (m == Mode.BUS) "bus" else "subway"

    private fun recent(m: Mode): List<JSONObject> = try {
        val arr = JSONArray(recentPrefs.getString(recentKey(m), "[]"))
        (0 until arr.length()).map { arr.getJSONObject(it) }
    } catch (e: Exception) {
        emptyList()
    }

    private fun remember(m: Mode, item: JSONObject) {
        val same = { o: JSONObject -> o.toString() == item.toString() }
        val list = (listOf(item) + recent(m).filterNot(same)).take(5)
        recentPrefs.edit().putString(recentKey(m), JSONArray(list).toString()).apply()
    }

    private fun showRecent() {
        val list = recent(mode)
        if (list.isEmpty()) return
        show("최근 검색")
        list.forEach { if (mode == Mode.BUS) addBusStop(it) else addSubwayStation(it) }
    }

    private fun search() {
        val q = input.text.toString().trim()
        if (q.isEmpty()) return
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(input.windowToken, 0)
        val path = if (mode == Mode.BUS) "/v1/search/bus?q=${Api.enc(q)}" else "/v1/search/subway?q=${Api.enc(q)}"
        load(path, "검색 중…") { json ->
            val items = json.optJSONArray("items") ?: JSONArray()
            if (items.length() == 0) {
                show("'$q' 검색 결과가 없습니다. 이름 일부만 입력해 보세요.")
                return@load
            }
            show(if (mode == Mode.BUS) "정류장을 고르세요" else "역을 고르세요")
            for (i in 0 until items.length()) {
                val it = items.getJSONObject(i)
                if (mode == Mode.BUS) addBusStop(it) else addSubwayStation(it)
            }
        }
    }

    // ---------- 버스 ----------

    private fun addBusStop(stop: JSONObject) {
        // 같은 이름의 길 건너편 정류장은 "다음 정류장"으로 구분한다.
        val next = stop.optString("nextStop").takeIf { it.isNotBlank() && it != "null" }
        val names = stop.optJSONArray("routeNames")
        val routes = if (names != null && names.length() > 0) {
            val shown = (0 until names.length()).joinToString(" · ") { names.getString(it) }
            val more = stop.optInt("routeCount") - names.length()
            if (more > 0) "$shown 외 ${more}개" else shown
        } else null
        val code = stop.optString("code").takeIf { it.isNotBlank() && it != "null" }
        val sub = listOfNotNull(
            next?.let { "다음 정류장 $it" } ?: "방향 정보 없음",
            listOfNotNull(routes, code?.let { "번호 $it" }).joinToString(" · ").ifBlank { null },
        ).joinToString("\n")
        addRow(lineRow(stop.optString("name"), sub, null) { remember(Mode.BUS, stop); loadRoutes(stop) })
    }

    private fun loadRoutes(stop: JSONObject) {
        val provider = stop.optString("provider")
        val path = if (provider == "gbis") "/v1/bus/routes?provider=gbis&stationId=${stop.optString("stationId")}"
        else "/v1/bus/routes?provider=seoul_bus&arsId=${stop.optString("arsId")}"
        load(path, "노선 불러오는 중…") { json ->
            val items = json.optJSONArray("items") ?: JSONArray()
            if (items.length() == 0) {
                show("이 정류장을 지나는 노선 정보가 없습니다.")
                return@load
            }
            show("${stop.optString("name")} · 탈 노선을 모두 고르세요")
            // 여러 개 고르면 한 즐겨찾기로 묶여 위젯 한 줄에 먼저 오는 버스를 보여준다.
            val picked = linkedSetOf<Int>()
            val saved = savedRouteKeys()
            val verb = if (editing != null) "수정" else "저장"
            val label = { if (picked.isEmpty()) "노선을 고르세요" else "${picked.size}개 노선 $verb" }
            val saveBtn = button("노선을 고르세요", filled = true) {
                if (picked.isNotEmpty()) saveBus(stop, picked.sorted().map { items.getJSONObject(it) })
            }
            addRow(saveBtn)
            for (i in 0 until items.length()) {
                val r = items.getJSONObject(i)
                val lineKey = "$provider:${r.optString("routeType")}"
                val direction = r.optString("direction").takeIf { it.isNotBlank() && it != "null" } ?: "방향 정보 없음"
                val check = text("", 20f, Ui.ACCENT, bold = true).apply { setPadding(dp(8), 0, dp(4), 0) }
                // 노선 유형(시내·좌석 등)은 글자로 쓰지 않고 배지 색으로만 구분한다.
                lateinit var row: android.view.View
                val paint = {
                    val on = i in picked
                    check.text = if (on) "✓" else ""
                    row.background = rounded(if (on) Ui.SURFACE_HI else Ui.SURFACE, dp(16).toFloat())
                    saveBtn.text = label()
                }
                row = lineRow(direction, null, LineColors.forKey(lineKey), trailing = check, badgeLabel = r.optString("routeName")) {
                    if (!picked.remove(i)) picked.add(i)
                    paint()
                }
                if (routeKey(r) in saved) picked.add(i)
                paint()
                addRow(row)
            }
        }
    }

    /** 노선 1개면 기존 형식, 2개 이상이면 같은 정류소 노선 묶음(request.routes)으로 저장. */
    private fun saveBus(stop: JSONObject, picked: List<JSONObject>) {
        val provider = stop.optString("provider")
        val gbis = provider == "gbis"
        fun route(r: JSONObject) = if (gbis) JSONObject().put("routeId", r.optString("routeId")).put("staOrder", r.optInt("staOrder"))
        else JSONObject().put("busRouteId", r.optString("busRouteId")).put("staOrd", r.optInt("staOrd"))
        val first = picked.first()
        val request = if (gbis) JSONObject().put("provider", "gbis").put("stationId", first.optString("stationId"))
        else JSONObject().put("provider", "seoul_bus").put("arsId", first.optString("arsId"))
        val lineKey = "$provider:${first.optString("routeType")}"
        if (picked.size == 1) {
            route(first).let { r -> r.keys().forEach { request.put(it, r.get(it)) } }
            val direction = first.optString("direction").takeIf { it.isNotBlank() && it != "null" } ?: ""
            save(Favorite.create("${first.optString("routeName")} · ${stop.optString("name")}", direction, lineKey, request))
            return
        }
        // name은 위젯 표시용. 서버는 모르는 필드를 무시한다.
        val routes = JSONArray()
        picked.forEach { routes.put(route(it).put("name", it.optString("routeName")).put("type", it.optString("routeType"))) }
        request.put("routes", routes)
        val names = picked.joinToString(" · ") { it.optString("routeName") }
        save(Favorite.create("버스 · ${stop.optString("name")}", names, lineKey, request))
    }

    // ---------- 지하철 ----------

    private fun addSubwayStation(st: JSONObject) {
        val subwayId = st.optString("subwayId")
        val key = "subway:$subwayId"
        addRow(lineRow(st.optString("name"), st.optString("line"), LineColors.forKey(key), badgeLabel = LineColors.badge(key, st.optString("line"))) { remember(Mode.SUBWAY, st); loadDirections(st) })
    }

    private fun loadDirections(st: JSONObject) {
        val subwayId = st.optString("subwayId")
        load("/v1/subway/directions?station=${Api.enc(st.optString("station"))}&subwayId=$subwayId", "방향 불러오는 중…") { json ->
            val items = json.optJSONArray("items") ?: JSONArray()
            show("${st.optString("line")} ${st.optString("name")} · 방향을 고르세요")
            for (i in 0 until items.length()) {
                val d = items.getJSONObject(i)
                val key = "subway:$subwayId"
                addRow(lineRow(d.optString("label"), null, LineColors.forKey(key), badgeLabel = LineColors.badge(key, st.optString("line"))) {
                    val request = JSONObject().put("provider", "seoul_subway").put("station", st.optString("station"))
                        .put("subwayId", subwayId).put("updnLine", d.optString("updnLine"))
                    save(Favorite.create("${st.optString("line")} · ${st.optString("name")}", d.optString("label"), "subway:$subwayId", request))
                })
            }
        }
    }

    // ---------- 공통 ----------

    private fun save(f: Favorite) {
        val edit = editing
        val ok = if (edit != null) WidgetStore.replaceFavorite(this, edit.id, f) else WidgetStore.addFavorite(this, f)
        if (ok) {
            TransitWidgetProvider.renderAll(this)
            finish()
        } else {
            show(
                if (edit == null && WidgetStore.favorites(this).size >= WidgetStore.MAX_FAVORITES) "즐겨찾기는 ${WidgetStore.MAX_FAVORITES}개까지 저장할 수 있습니다. 목록에서 하나를 지운 뒤 다시 추가하세요."
                else "이미 저장한 즐겨찾기입니다.",
                warn = true,
            )
        }
    }

    /** 요청 번호. 늦게 도착한 이전 요청의 응답이 최신 결과를 덮어쓰지 않게 한다. */
    private var requestSeq = 0

    private fun load(path: String, loadingText: String, onSuccess: (JSONObject) -> Unit) {
        results.removeAllViews()
        show(loadingText)
        val seq = ++requestSeq
        Thread {
            val json = try {
                Api.get(path)
            } catch (e: Exception) {
                null
            }
            runOnUiThread {
                if (isFinishing || seq != requestSeq) return@runOnUiThread
                if (json == null) show("서버에 연결하지 못했습니다. 인터넷 연결을 확인하고 다시 시도하세요.", warn = true)
                else onSuccess(json)
            }
        }.start()
    }

    private fun show(message: String, warn: Boolean = false) {
        heading.text = message
        heading.setTextColor(if (warn) Ui.WARN else Ui.INK_DIM)
    }

    private fun addRow(v: android.view.View) {
        results.addView(v)
        results.addView(gap(8))
    }
}
