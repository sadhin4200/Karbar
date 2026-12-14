package com.sadhin.karbar

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Karbar — professional sales & collection app.
 *
 * Design rule: every page fits one screen (no page scroll).
 * Only the shop list scrolls; long lists open in a popup where scrolling works.
 */
class MainActivity : Activity() {

    companion object {
        val GREEN = Color.parseColor("#0B3D91")
        val GREEN_DARK = Color.parseColor("#071F4D")
        val GREEN_LIGHT = Color.parseColor("#CCE4EDFF")
        val BG = Color.parseColor("#F4F7FF")
        val CARD = Color.WHITE
        val TEXT = Color.parseColor("#12211B")
        val MUTED = Color.parseColor("#64756C")
        val RED = Color.parseColor("#D64545")
        val AMBER = Color.parseColor("#E8A13A")
        val BORDER = Color.parseColor("#DCE7E0")
    }

    private lateinit var content: LinearLayout
    private var langBn = false

    /** Bilingual text: English / Bangla, switched from the header. */
    private fun t(en: String, bn: String): String = if (langBn) bn else en
    private var tab = 0
    private val tabButtons = mutableListOf<TextView>()

    // Calculator state
    private var calcExpr = ""
    private var calcDisplay: TextView? = null
    private var calcResult: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.load(this)
        langBn = getSharedPreferences("karbar_ui", MODE_PRIVATE).getBoolean("lang_bn", false)
        setContentView(buildRoot())
        showTab(0)
    }

    // ------------------------------------------------------------ root / nav

    private fun buildRoot(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#DCE9FF"), Color.parseColor("#EEF3FF"),
                    Color.parseColor("#FFE9D2"), Color.parseColor("#E2F0FF"))
            )
            setPadding(dp(14), dp(14), dp(14), dp(12))
        }
        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#071F4D"), GREEN, Color.parseColor("#1E6BFF"))
            ).apply {
                cornerRadius = dp(26).toFloat()
                setStroke(dp(1), Color.parseColor("#88FFFFFF"))
            }
            setPadding(dp(14), dp(14), dp(14), dp(14))
            elevation = dp(6).toFloat()
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.wordmark)
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = rounded(Color.WHITE, 16)
            clipToOutline = true
            elevation = dp(4).toFloat()
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(148), dp(64)).apply {
            rightMargin = dp(12)
        })
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(label(t("Sales · Delivery · Collection", "বিক্রয় · ডেলিভারি · সংগ্রহ"), 12f, Color.parseColor("#CFE0FF")))
        val clock = label("", 12.5f, Color.parseColor("#FFB03A"), true)
        titles.addView(clock, lp(3))
        val tick = object : Runnable {
            override fun run() {
                clock.text = "🕐 " + SimpleDateFormat(
                    if (langBn) "dd MMM yyyy · hh:mm:ss a" else "dd MMM yyyy · hh:mm:ss a",
                    Locale.US).format(Date())
                clock.postDelayed(this, 1000)
            }
        }
        clock.post(tick)
        header.addView(titles, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val langSwitch = TextView(this).apply {
            text = if (langBn) "EN" else "বাংলা"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("serif", Typeface.BOLD)
            setTextColor(GREEN_DARK)
            gravity = Gravity.CENTER
            background = rounded(Color.parseColor("#FF9E00"), 999)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            isClickable = true
            setOnClickListener {
                langBn = !langBn
                getSharedPreferences("karbar_ui", MODE_PRIVATE)
                    .edit().putBoolean("lang_bn", langBn).apply()
                setContentView(buildRoot())
                showTab(tab)
            }
        }
        header.addView(langSwitch)
        root.addView(header)

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(14), dp(2), dp(10))
        }
        root.addView(content, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Bottom navigation
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#E6FFFFFF"), Color.parseColor("#B8FFFFFF"))
            ).apply {
                cornerRadius = dp(26).toFloat()
                setStroke(dp(1), Color.WHITE)
            }
            setPadding(dp(6), dp(8), dp(6), dp(10))
            elevation = dp(10).toFloat()
        }
        val tabs = if (langBn) listOf(
            "🏠\nহোম", "🏪\nদোকান", "📦\nপণ্য", "🧮\nক্যালকুলেটর", "📊\nরিপোর্ট"
        ) else listOf(
            "🏠\nHome", "🏪\nShops", "📦\nProducts", "🧮\nCalculator", "📊\nReport"
        )
        tabs.forEachIndexed { i, title ->
            val b = TextView(this).apply {
                text = title
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setLineSpacing(0f, 1.15f)
                setPadding(0, dp(8), 0, dp(8))
                isClickable = true
                setOnClickListener {
                    animate().scaleX(0.88f).scaleY(0.88f).setDuration(90)
                        .withEndAction {
                            animate().scaleX(1f).scaleY(1f).setDuration(160).start()
                        }.start()
                    showTab(i)
                }
            }
            tabButtons.add(b)
            nav.addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        root.addView(nav)
        return root
    }

    private fun showTab(i: Int) {
        tab = i
        tabButtons.forEachIndexed { idx, b ->
            val active = idx == i
            b.setTextColor(if (active) GREEN else MUTED)
            b.typeface = if (active) Typeface.create("serif", Typeface.BOLD) else Typeface.create("serif", Typeface.NORMAL)
            b.background = if (active) rounded(GREEN_LIGHT, 14) else null
        }
        content.removeAllViews()
        content.alpha = 0f
        content.translationY = dp(18).toFloat()
        content.animate().alpha(1f).translationY(0f).setDuration(320).start()
        when (i) {
            0 -> pageHome()
            1 -> pageShops()
            2 -> pageProducts()
            3 -> pageCalculator()
            else -> pageReport()
        }
    }

    private fun refresh() = showTab(tab)

    /** Beautiful popup animation: scale + fade + rise with a soft overshoot. */
    private fun AlertDialog.Builder.showAnimated(): AlertDialog {
        val dialog = create()
        dialog.window?.attributes?.windowAnimations = R.style.PopupAnimation
        dialog.show()
        return dialog
    }

    // ------------------------------------------------------------ Home

    private fun pageHome() {
        content.addView(label(t("Today's Summary", "আজকের হিসাব"), 18f, TEXT, true))
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(statCard(t("Collection", "সংগ্রহ"), money(Store.todayCollection()), GREEN),
            weightLp(right = 8))
        row1.addView(statCard(t("Memo Total", "মেমো মোট"), money(Store.todayMemoTotal()), TEXT), weightLp())
        content.addView(row1, lp(12))

        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row2.addView(statCard(t("Delivered", "ডেলিভারি"), "${Store.todayDeliveries()} " + t("memos", "মেমো"), TEXT), weightLp(right = 8))
        row2.addView(statCard(t("Pending", "বাকি ডেলিভারি"), "${Store.pendingDeliveries()} " + t("memos", "মেমো"), AMBER), weightLp())
        content.addView(row2, lp(10))

        val dueCard = card()
        dueCard.addView(label(t("Total Due (All Shops)", "মোট বাকি (সব দোকান)"), 13f, MUTED, true))
        dueCard.addView(label(money(Store.totalDue()), 30f, RED, true), lp(4))
        dueCard.addView(label("${Store.shops.size} " + t("shops", "দোকান") + " · ${Store.products.size} " + t("products", "পণ্য"), 13f, MUTED), lp(4))
        content.addView(dueCard, lp(12))

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(primaryButton(t("＋ Add Shop", "＋ দোকান যোগ")) { addShopDialog() }, weightLp(right = 8))
        actions.addView(primaryButton(t("＋ Add Product", "＋ পণ্য যোগ")) { addProductDialog() }, weightLp())
        content.addView(actions, lp(12))

        content.addView(secondaryButton(t("🧮  Calculator — add result to a shop", "🧮  ক্যালকুলেটর — হিসাব করে দোকানে যোগ")) { showTab(3) }, lp(10))
        content.addView(secondaryButton(
            t("🧾  Transaction History", "🧾  লেনদেনের ইতিহাস")) { historyPopup() }, lp(10))
        content.addView(label(t("Tap a shop in the Shops tab to create a memo, confirm delivery and collect payment.", "দোকান ট্যাবে কোনো দোকানে চাপ দিয়ে মেমো তৈরি, ডেলিভারি নিশ্চিত ও টাকা সংগ্রহ করুন।"),
            13f, MUTED), lp(14))
    }

    // ------------------------------------------------------------ Shops (only scrolling list)

    private fun pageShops() {
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(label(t("Shops", "দোকান") + " (${Store.shops.size})", 18f, TEXT, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(primaryButton(t("＋ Add Shop", "＋ দোকান যোগ")) { addShopDialog() })
        content.addView(head)

        if (Store.shops.isEmpty()) {
            content.addView(label(t("No shops yet. Tap Add Shop to start.", "এখনো কোনো দোকান নেই। দোকান যোগ করে শুরু করুন।"), 14f, MUTED), lp(20))
            return
        }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        Store.shops.sortedByDescending { Store.shopDue(it.id) }.forEach { shop ->
            val due = Store.shopDue(shop.id)
            val row = card()
            row.isClickable = true
            row.setOnClickListener { shopDetailPopup(shop) }
            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            top.addView(label(shop.name, 16f, TEXT, true),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            top.addView(label(
                if (due > 0.5) t("Due", "বাকি") + " ${money(due)}" else t("Clear", "পরিশোধিত"),
                14f, if (due > 0.5) RED else GREEN, true))
            row.addView(top)
            val sub = listOf(shop.address, shop.phone).filter { it.isNotBlank() }.joinToString(" · ")
            if (sub.isNotEmpty()) row.addView(label(sub, 13f, MUTED), lp(3))
            list.addView(row, lp(10))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(list)
        }
        content.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(6) })
    }

    private fun addShopDialog() {
        val box = formBox()
        val name = input("Shop name *")
        val phone = input("Phone (optional)", InputType.TYPE_CLASS_PHONE)
        val address = input("Address / area (optional)")
        box.addView(name); box.addView(phone, lp(10)); box.addView(address, lp(10))
        AlertDialog.Builder(this)
            .setTitle("Add Shop")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                val n = name.text.toString().trim()
                if (n.isEmpty()) { toast("Shop name is required"); return@setPositiveButton }
                Store.shops.add(Shop(System.currentTimeMillis(), n,
                    phone.text.toString().trim(), address.text.toString().trim()))
                Store.save(this)
                toast("Shop added: $n")
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .showAnimated()
    }

    /** Shop detail opens as a popup; inside the popup, scrolling works. */
    private fun shopDetailPopup(shop: Shop) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }
        val due = Store.shopDue(shop.id)
        box.addView(label("Due: ${money(due)}", 20f, if (due > 0.5) RED else GREEN, true))
        val sub = listOf(shop.address, shop.phone).filter { it.isNotBlank() }.joinToString(" · ")
        if (sub.isNotEmpty()) box.addView(label(sub, 13f, MUTED), lp(4))

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(primaryButton("🧾 New Memo") { newMemoPopup(shop) }, weightLp(right = 8))
        actions.addView(primaryButton("💰 Collect") { collectDialog(shop) }, weightLp())
        box.addView(actions, lp(14))
        box.addView(secondaryButton(
            t("🧾  This Shop's Full History", "🧾  এই দোকানের পুরো ইতিহাস")) {
            historyPopup(shop)
        }, lp(10))

        box.addView(label(t("Recent Memos & Payments", "সাম্প্রতিক মেমো ও পেমেন্ট"), 15f, TEXT, true), lp(16))
        val history = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val shopMemos = Store.memos.filter { it.shopId == shop.id }.sortedByDescending { it.id }
        val shopPays = Store.payments.filter { it.shopId == shop.id }.sortedByDescending { it.id }
        if (shopMemos.isEmpty() && shopPays.isEmpty()) {
            history.addView(label("No memo or payment yet.", 13f, MUTED), lp(8))
        }
        shopMemos.take(10).forEach { memo ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(label("Memo ${dateTime(memo.id)} · ${memo.items.size} items", 14f, TEXT, true))
            texts.addView(label(
                memo.items.joinToString(", ") { "${it.name} ×${it.qty}" }, 12f, MUTED), lp(2))
            row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val right = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END
            }
            right.addView(label(money(memo.total), 14f, TEXT, true))
            val status = label(if (memo.delivered) "✓ Delivered" else "Tap: Deliver",
                12f, if (memo.delivered) GREEN else AMBER, true)
            status.isClickable = !memo.delivered
            status.setOnClickListener {
                memo.delivered = true
                Store.save(this)
                toast("Delivery confirmed")
                refresh()
            }
            right.addView(status, lp(2))
            row.addView(right)
            history.addView(row)
            history.addView(divider())
        }
        shopPays.take(10).forEach { pay ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(8), 0, dp(8))
            }
            row.addView(label("Payment ${dateTime(pay.id)} · ${pay.method}", 14f, TEXT),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(label(money(pay.amount), 14f, GREEN, true))
            history.addView(row)
            history.addView(divider())
        }
        val scroll = ScrollView(this).apply {
            addView(history)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(300))
        }
        box.addView(scroll, lp(6))

        AlertDialog.Builder(this)
            .setTitle(shop.name)
            .setView(box)
            .setPositiveButton("Close", null)
            .showAnimated()
    }

    /** Product select popup: tick products, set quantity. Scrolls inside popup. */
    private fun newMemoPopup(shop: Shop) {
        if (Store.products.isEmpty()) {
            toast("Add products first (Products tab)")
            showTab(2)
            return
        }
        val selected = mutableMapOf<Long, Int>() // productId -> qty
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        val totalLabel = label("Total: ${money(0.0)}", 17f, GREEN, true)
        fun updateTotal() {
            val total = selected.entries.sumOf { (pid, qty) ->
                (Store.products.firstOrNull { it.id == pid }?.price ?: 0.0) * qty
            }
            totalLabel.text = "Total: ${money(total)}"
        }
        val search = input(t("🔍 Search product...", "🔍 পণ্য খুঁজুন..."))
        box.addView(search)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun render(query: String) {
        list.removeAllViews()
        Store.products.filter { it.name.contains(query.trim(), ignoreCase = true) }
            .forEach { product ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, dp(6))
            }
            val check = CheckBox(this)
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(label(product.name, 15f, TEXT, true))
            texts.addView(label("${money(product.price)} / ${product.unit}", 12f, MUTED), lp(2))
            val minus = smallButton("−")
            val qtyLabel = label("1", 16f, TEXT, true).apply {
                gravity = Gravity.CENTER
                minWidth = dp(34)
            }
            val plus = smallButton("＋")
            var qty = 1
            fun sync() {
                qtyLabel.text = qty.toString()
                if (check.isChecked) selected[product.id] = qty else selected.remove(product.id)
                updateTotal()
            }
            check.setOnCheckedChangeListener { _, _ -> sync() }
            minus.setOnClickListener { if (qty > 1) { qty--; sync() } }
            plus.setOnClickListener { qty++; sync() }
            row.addView(check)
            row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(minus); row.addView(qtyLabel); row.addView(plus)
            if (selected.containsKey(product.id)) {
                check.isChecked = true
                qty = selected[product.id] ?: 1
                qtyLabel.text = qty.toString()
            }
            list.addView(row)
            list.addView(divider())
            }
        if (list.childCount == 0) {
            list.addView(label(t("No product found", "কোনো পণ্য পাওয়া যায়নি"), 14f, MUTED))
        }
        }
        render("")
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(e: Editable?) { render(e?.toString() ?: "") }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        val scroll = ScrollView(this).apply {
            addView(list)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(320))
        }
        box.addView(scroll, lp(10))
        box.addView(totalLabel, lp(12))

        AlertDialog.Builder(this)
            .setTitle("New Memo — ${shop.name}")
            .setView(box)
            .setPositiveButton("Save Memo") { _, _ ->
                if (selected.isEmpty()) { toast("Tick at least one product"); return@setPositiveButton }
                val items = selected.entries.mapNotNull { (pid, qty) ->
                    Store.products.firstOrNull { it.id == pid }?.let {
                        MemoItem(it.id, it.name, it.price, qty)
                    }
                }.toMutableList()
                Store.memos.add(Memo(System.currentTimeMillis(), shop.id,
                    Store.today(), items, delivered = false))
                Store.save(this)
                toast("Memo saved for ${shop.name}")
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .showAnimated()
    }

    private fun collectDialog(shop: Shop, presetAmount: Double? = null) {
        val box = formBox()
        val due = Store.shopDue(shop.id)
        box.addView(label("Due: ${money(due)}", 15f, if (due > 0.5) RED else GREEN, true))
        val amount = input("Amount received (৳)",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        if (presetAmount != null) amount.setText(trimNumber(presetAmount))
        box.addView(amount, lp(10))
        var method = "Cash"
        val methods = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val methodButtons = mutableListOf<Button>()
        listOf("Cash", "bKash", "Nagad", "Bank").forEach { m ->
            val b = smallButton(m)
            b.setOnClickListener {
                method = m
                methodButtons.forEach { it.alpha = if (it === b) 1f else 0.45f }
            }
            if (m != "Cash") b.alpha = 0.45f
            methodButtons.add(b)
            methods.addView(b, weightLp(right = 6))
        }
        box.addView(methods, lp(12))
        AlertDialog.Builder(this)
            .setTitle("Collect — ${shop.name}")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                val value = amount.text.toString().toDoubleOrNull()
                if (value == null || value <= 0) { toast("Enter a valid amount"); return@setPositiveButton }
                Store.payments.add(Payment(System.currentTimeMillis(), shop.id,
                    Store.today(), value, method))
                Store.save(this)
                toast("Collected ${money(value)} from ${shop.name}")
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .showAnimated()
    }

    // ------------------------------------------------------------ Products

    private fun pageProducts() {
        content.addView(label(t("Products", "পণ্য") + " (${Store.products.size})", 18f, TEXT, true))
        content.addView(label("Full product list with price. Add a product with its price; " +
            "it appears in memo selection automatically.", 13f, MUTED), lp(6))

        val summary = card()
        summary.addView(label("Total Products", 13f, MUTED, true))
        summary.addView(label("${Store.products.size}", 30f, TEXT, true), lp(4))
        content.addView(summary, lp(14))

        content.addView(primaryButton("＋ Add Product (name + price)") { addProductDialog() }, lp(14))
        content.addView(secondaryButton("📦  View Product List") { productListPopup() }, lp(10))
        content.addView(label("Product list opens in a popup — scroll there, page stays fixed.",
            13f, MUTED), lp(14))
    }

    private fun addProductDialog() {
        val box = formBox()
        val name = input("Product name *")
        val price = input("Price (৳) *",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val unit = input("Unit (pcs / packet / carton)")
        unit.setText("pcs")
        box.addView(name); box.addView(price, lp(10)); box.addView(unit, lp(10))
        AlertDialog.Builder(this)
            .setTitle("Add Product")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                val n = name.text.toString().trim()
                val p = price.text.toString().toDoubleOrNull()
                if (n.isEmpty() || p == null || p < 0) {
                    toast("Product name and price are required")
                    return@setPositiveButton
                }
                Store.products.add(Product(System.currentTimeMillis(), n, p,
                    unit.text.toString().trim().ifEmpty { "pcs" }))
                Store.save(this)
                toast("Product added: $n")
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .showAnimated()
    }

    private fun productListPopup() {
        if (Store.products.isEmpty()) { toast(t("No products yet", "এখনো কোনো পণ্য নেই")); return }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        val search = input(t("🔍 Search product...", "🔍 পণ্য খুঁজুন..."))
        box.addView(search)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun render(query: String) {
        list.removeAllViews()
        Store.products.filter { it.name.contains(query.trim(), ignoreCase = true) }
            .forEach { product ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(9), 0, dp(9))
            }
            row.addView(label(product.name, 15f, TEXT, true),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(label("${money(product.price)} / ${product.unit}", 14f, GREEN, true))
            val edit = smallButton("Edit")
            edit.setOnClickListener { editProductDialog(product) }
            row.addView(edit, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { leftMargin = dp(10) })
            list.addView(row)
            list.addView(divider())
            }
        if (list.childCount == 0) {
            list.addView(label(t("No product found", "কোনো পণ্য পাওয়া যায়নি"), 14f, MUTED))
        }
        }
        render("")
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(e: Editable?) { render(e?.toString() ?: "") }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        val scroll = ScrollView(this).apply {
            addView(list)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(380))
        }
        box.addView(scroll, lp(10))
        AlertDialog.Builder(this)
            .setTitle(t("Product List", "পণ্যের তালিকা"))
            .setView(box)
            .setPositiveButton("Close", null)
            .showAnimated()
    }

    private fun editProductDialog(product: Product) {
        val box = formBox()
        val name = input("Product name").apply { setText(product.name) }
        val price = input("Price (৳)",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
            .apply { setText(trimNumber(product.price)) }
        val unit = input("Unit").apply { setText(product.unit) }
        box.addView(name); box.addView(price, lp(10)); box.addView(unit, lp(10))
        AlertDialog.Builder(this)
            .setTitle("Edit Product")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                val p = price.text.toString().toDoubleOrNull()
                if (name.text.isBlank() || p == null) { toast("Name and price required"); return@setPositiveButton }
                product.name = name.text.toString().trim()
                product.price = p
                product.unit = unit.text.toString().trim().ifEmpty { "pcs" }
                Store.save(this)
                toast("Product updated")
                refresh()
            }
            .setNeutralButton("Delete") { _, _ ->
                Store.products.remove(product)
                Store.save(this)
                toast("Product deleted")
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .showAnimated()
    }

    // ------------------------------------------------------------ Calculator

    private fun pageCalculator() {
        content.addView(label(t("Calculator", "ক্যালকুলেটর"), 18f, TEXT, true))
        val displayCard = card()
        calcExpr = ""
        calcDisplay = label("0", 34f, TEXT, true).apply { gravity = Gravity.END }
        calcResult = label("", 16f, GREEN, true).apply { gravity = Gravity.END }
        displayCard.addView(calcDisplay)
        displayCard.addView(calcResult, lp(4))
        content.addView(displayCard, lp(12))

        val keys = listOf(
            listOf("C", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("0", "00", ".", "=")
        )
        keys.forEach { rowKeys ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowKeys.forEachIndexed { idx, key ->
                val b = Button(this).apply {
                    text = key
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                    typeface = Typeface.create("serif", Typeface.BOLD)
                    isAllCaps = false
                    setTextColor(when (key) {
                        "=", "÷", "×", "−", "+", "%" -> Color.WHITE
                        "C", "⌫" -> RED
                        else -> TEXT
                    })
                    background = rounded(
                        when (key) {
                            "=" -> GREEN
                            "÷", "×", "−", "+", "%" -> Color.parseColor("#2E8B6E")
                            else -> Color.WHITE
                        }, 16)
                    setOnClickListener { calcKey(key) }
                }
                row.addView(b, LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                    if (idx < 3) rightMargin = dp(8)
                })
            }
            content.addView(row, lp(8))
        }

        content.addView(primaryButton(t("🏪  Add Result to Shop", "🏪  ফলাফল দোকানে যোগ করুন")) { calcAddToShop() }, lp(12))
        content.addView(label(t("Add the result directly to a shop collection.", "হিসাব শেষে ফলাফল সরাসরি দোকানের সংগ্রহে যোগ করা যাবে।"),
            13f, MUTED), lp(10))
    }

    private fun calcKey(key: String) {
        when (key) {
            "C" -> calcExpr = ""
            "⌫" -> calcExpr = calcExpr.dropLast(1)
            "=" -> {
                val value = evaluate(calcExpr)
                if (value != null) calcExpr = trimNumber(value)
            }
            else -> calcExpr += key
        }
        calcDisplay?.text = calcExpr.ifEmpty { "0" }
        val value = evaluate(calcExpr)
        calcResult?.text = if (value != null && calcExpr.any { it in "÷×−+%" })
            "= ${money(value)}" else ""
    }

    private fun calcAddToShop() {
        val value = evaluate(calcExpr)
        if (value == null || value <= 0) { toast(t("Calculate something first", "আগে হিসাব করুন")); return }
        if (Store.shops.isEmpty()) { toast(t("Add a shop first (Shops tab)", "আগে দোকান যোগ করুন")); showTab(1); return }
        val names = Store.shops.map { "${it.name}  (Due ${money(Store.shopDue(it.id))})" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Add ${money(value)} to which shop?")
            .setItems(names) { _, which ->
                collectDialog(Store.shops[which], presetAmount = value)
            }
            .setNegativeButton("Cancel", null)
            .showAnimated()
    }

    /** Small safe expression evaluator: + − × ÷ % and decimals. */
    private fun evaluate(expr: String): Double? {
        if (expr.isBlank()) return null
        return try {
            val tokens = mutableListOf<Any>()
            var num = StringBuilder()
            fun flush() {
                if (num.isNotEmpty()) {
                    tokens.add(num.toString().toDouble())
                    num = StringBuilder()
                }
            }
            for (ch in expr) {
                when {
                    ch.isDigit() || ch == '.' -> num.append(ch)
                    ch in "÷×−+%" -> { flush(); tokens.add(ch) }
                    else -> return null
                }
            }
            flush()
            if (tokens.isEmpty() || tokens.last() is Char) return null
            // First pass: × ÷ %
            val pass1 = mutableListOf<Any>()
            var i = 0
            while (i < tokens.size) {
                val t = tokens[i]
                if (t is Char && (t == '×' || t == '÷' || t == '%')) {
                    val left = pass1.removeAt(pass1.lastIndex) as Double
                    val right = tokens[i + 1] as Double
                    pass1.add(when (t) {
                        '×' -> left * right
                        '÷' -> if (right == 0.0) return null else left / right
                        else -> left * right / 100.0
                    })
                    i += 2
                } else {
                    pass1.add(t); i++
                }
            }
            var result = pass1[0] as Double
            i = 1
            while (i < pass1.size) {
                val op = pass1[i] as Char
                val right = pass1[i + 1] as Double
                result = if (op == '+') result + right else result - right
                i += 2
            }
            if (result.isNaN() || result.isInfinite()) null else result
        } catch (_: Exception) {
            null
        }
    }

    // ------------------------------------------------------------ Report

    private fun historyPopup(onlyShop: Shop? = null) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        class Entry(val time: Long, val title: String, val sub: String,
                    val amount: String, val color: Int)
        val entries = mutableListOf<Entry>()
        Store.memos.filter { onlyShop == null || it.shopId == onlyShop.id }.forEach { memo ->
            val shopName = Store.shops.firstOrNull { it.id == memo.shopId }?.name ?: "?"
            entries.add(Entry(memo.id,
                "🧾 " + t("Memo", "মেমো") + " — $shopName",
                dateTime(memo.id) + " · " + if (memo.delivered)
                    t("Delivered", "ডেলিভারি হয়েছে") else t("Pending", "বাকি আছে"),
                money(memo.total), if (memo.delivered) GREEN else AMBER))
        }
        Store.payments.filter { onlyShop == null || it.shopId == onlyShop.id }.forEach { pay ->
            val shopName = Store.shops.firstOrNull { it.id == pay.shopId }?.name ?: "?"
            entries.add(Entry(pay.id,
                "💰 " + t("Collection", "সংগ্রহ") + " — $shopName",
                dateTime(pay.id) + " · " + pay.method,
                money(pay.amount), GREEN))
        }
        entries.sortedByDescending { it.time }.forEach { e ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(label(e.title, 14.5f, TEXT, true))
            texts.addView(label(e.sub, 12f, MUTED), lp(2))
            row.addView(texts, LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(label(e.amount, 15f, e.color, true))
            list.addView(row)
            list.addView(divider())
        }
        if (entries.isEmpty()) {
            list.addView(label(t("No transactions yet", "এখনো কোনো লেনদেন নেই"), 14f, MUTED))
        }
        val scroll = ScrollView(this).apply {
            addView(list)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(440))
        }
        box.addView(scroll)
        AlertDialog.Builder(this)
            .setTitle(if (onlyShop != null)
                t("History", "ইতিহাস") + " — " + onlyShop.name
                else t("Transaction History", "লেনদেনের ইতিহাস"))
            .setView(box)
            .setPositiveButton(t("Close", "বন্ধ করুন"), null)
            .showAnimated()
    }

    private fun pageReport() {
        content.addView(label(t("Daily Report", "দৈনিক রিপোর্ট"), 18f, TEXT, true))
        content.addView(label(dateTime(System.currentTimeMillis()), 13f, MUTED, true), lp(4))

        val card1 = card()
        card1.addView(reportRow(t("Memo total today", "আজকের মেমো মোট"), money(Store.todayMemoTotal())))
        card1.addView(divider(), lp(8))
        card1.addView(reportRow(t("Collection today", "আজকের সংগ্রহ"), money(Store.todayCollection())), lp(8))
        card1.addView(divider(), lp(8))
        card1.addView(reportRow(t("Delivered memos", "ডেলিভারি হওয়া মেমো"), "${Store.todayDeliveries()}"), lp(8))
        card1.addView(divider(), lp(8))
        card1.addView(reportRow(t("Pending deliveries", "বাকি ডেলিভারি"), "${Store.pendingDeliveries()}"), lp(8))
        content.addView(card1, lp(14))

        val card2 = card()
        card2.addView(label(t("Total Due (All Shops)", "মোট বাকি (সব দোকান)"), 13f, MUTED, true))
        card2.addView(label(money(Store.totalDue()), 28f, RED, true), lp(4))
        content.addView(card2, lp(12))

        content.addView(label(t("Top Due Shops", "সবচেয়ে বেশি বাকি দোকান"), 15f, TEXT, true), lp(16))
        val top = Store.shops
            .map { it to Store.shopDue(it.id) }
            .filter { it.second > 0.5 }
            .sortedByDescending { it.second }
            .take(3)
        if (top.isEmpty()) {
            content.addView(label(t("No due. All shops clear! 🎉", "কোনো বাকি নেই। সব দোকান পরিশোধিত! 🎉"), 14f, GREEN, true), lp(8))
        } else {
            top.forEach { (shop, due) ->
                val row = card()
                row.isClickable = true
                row.setOnClickListener { shopDetailPopup(shop) }
                val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                line.addView(label(shop.name, 15f, TEXT, true),
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                line.addView(label(money(due), 15f, RED, true))
                row.addView(line)
                content.addView(row, lp(8))
            }
        }
        content.addView(developerCard(), lp(16))
    }

    private fun developerCard(): View {
        val c = card()
        c.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#071F4D"), GREEN)
        ).apply { cornerRadius = dp(18).toFloat() }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val photo = ImageView(this).apply {
            setImageResource(R.drawable.about)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(Color.WHITE, 18)
            clipToOutline = true
            elevation = dp(4).toFloat()
        }
        row.addView(photo, LinearLayout.LayoutParams(dp(88), dp(88)))
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(label(t("About the Developer", "ডেভেলপার সম্পর্কে"), 13f,
            Color.parseColor("#FFB03A"), true))
        texts.addView(label("MD SADIQUL ISLAM", 18f, Color.WHITE, true), lp(3))
        texts.addView(label(
            t("App Developer & Builder", "অ্যাপ ডেভেলপার ও বিল্ডার"),
            12.5f, Color.parseColor("#D6E4FF")), lp(4))
        texts.addView(label("mdsadikul0islam@gmail.com · github.com/sadhin4200",
            11.5f, Color.parseColor("#FFB03A"), true), lp(5))
        row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            .apply { leftMargin = dp(14) })
        c.addView(row)
        return c
    }

    private fun reportRow(title: String, value: String): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(label(title, 15f, TEXT),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(label(value, 15f, TEXT, true))
        return row
    }

    // ------------------------------------------------------------ UI helpers

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun lp(top: Int) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(top) }

    private fun weightLp(right: Int = 0) = LinearLayout.LayoutParams(
        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
    ).apply { rightMargin = dp(right) }

    private fun rounded(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radius).toFloat()
        setColor(color)
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            typeface = Typeface.create("serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            setTextColor(color)
            if (bold) typeface = Typeface.create("serif", Typeface.BOLD)
        }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#D9FFFFFF"), Color.parseColor("#A6FFFFFF"))
        ).apply {
            cornerRadius = dp(22).toFloat()
            setStroke(dp(1), Color.WHITE)
        }
        setPadding(dp(16), dp(14), dp(16), dp(14))
        elevation = dp(4).toFloat()
    }

    private fun statCard(title: String, value: String, color: Int): View {
        val c = card()
        c.background = rounded(
            when (color) {
                GREEN -> Color.parseColor("#CCE4EDFF")
                AMBER -> Color.parseColor("#CCFDEBD2")
                RED -> Color.parseColor("#CCFBE0E0")
                else -> Color.parseColor("#CCE3ECFF")
            }, 18, BORDER)
        c.addView(label(title, 12f, MUTED, true))
        c.addView(label(value, 20f, color, true), lp(4))
        return c
    }

    private fun primaryButton(text: String, onClick: () -> Unit) = Button(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.create("serif", Typeface.BOLD)
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#071F4D"), GREEN, Color.parseColor("#1E6BFF"))
        ).apply {
            cornerRadius = dp(999).toFloat()
            setStroke(dp(1), Color.parseColor("#66FFFFFF"))
        }
        elevation = dp(4).toFloat()
        setPadding(dp(16), dp(12), dp(16), dp(12))
        setOnClickListener { onClick() }
    }

    private fun secondaryButton(text: String, onClick: () -> Unit) = Button(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.create("serif", Typeface.BOLD)
        isAllCaps = false
        setTextColor(GREEN)
        background = rounded(Color.parseColor("#CCFFFFFF"), 999, GREEN)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        setOnClickListener { onClick() }
    }

    private fun smallButton(text: String) = Button(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        typeface = Typeface.create("serif", Typeface.BOLD)
        isAllCaps = false
        setTextColor(GREEN_DARK)
        background = rounded(GREEN_LIGHT, 12, BORDER)
        minWidth = dp(44)
        setPadding(dp(10), dp(6), dp(10), dp(6))
    }

    private fun input(hint: String, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(this).apply {
        this.hint = hint
        inputType = type
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        setTextColor(TEXT)
        setHintTextColor(MUTED)
        background = rounded(Color.WHITE, 12, BORDER)
        setPadding(dp(14), dp(12), dp(14), dp(12))
    }

    private fun formBox() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(14), dp(18), dp(6))
    }

    private fun divider() = View(this).apply {
        setBackgroundColor(BORDER)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
    }

    private fun dateTime(ts: Long): String =
        SimpleDateFormat("dd MMM yyyy · hh:mm a", Locale.US).format(Date(ts))

    private fun money(value: Double): String {
        val fmt = NumberFormat.getNumberInstance(Locale("en", "IN"))
        fmt.maximumFractionDigits = if (abs(value % 1) < 0.005) 0 else 2
        return "৳" + fmt.format(value)
    }

    private fun trimNumber(value: Double): String =
        if (abs(value % 1) < 0.0000001) value.toLong().toString()
        else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
