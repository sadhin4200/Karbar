package com.sadhin.karbar

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Product(val id: Long, var name: String, var price: Double, var unit: String)

data class Shop(val id: Long, var name: String, var phone: String, var address: String)

data class MemoItem(val productId: Long, val name: String, val price: Double, var qty: Int) {
    val total: Double get() = price * qty
}

data class Memo(
    val id: Long,
    val shopId: Long,
    val date: String,
    val items: MutableList<MemoItem>,
    var delivered: Boolean
) {
    val total: Double get() = items.sumOf { it.total }
}

data class Payment(
    val id: Long,
    val shopId: Long,
    val date: String,
    val amount: Double,
    val method: String
)

/** Simple on-device storage (SharedPreferences + JSON). Works fully offline. */
object Store {
    private const val PREFS = "karbar_data"

    val products = mutableListOf<Product>()
    val shops = mutableListOf<Shop>()
    val memos = mutableListOf<Memo>()
    val payments = mutableListOf<Payment>()

    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun load(context: Context) {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("data", null) ?: return
        try {
            val root = JSONObject(raw)
            products.clear(); shops.clear(); memos.clear(); payments.clear()
            root.optJSONArray("products")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    products.add(Product(o.getLong("id"), o.getString("name"),
                        o.getDouble("price"), o.optString("unit", "pcs")))
                }
            }
            root.optJSONArray("shops")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    shops.add(Shop(o.getLong("id"), o.getString("name"),
                        o.optString("phone"), o.optString("address")))
                }
            }
            root.optJSONArray("memos")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val items = mutableListOf<MemoItem>()
                    val ia = o.optJSONArray("items") ?: JSONArray()
                    for (j in 0 until ia.length()) {
                        val it = ia.getJSONObject(j)
                        items.add(MemoItem(it.optLong("pid"), it.getString("name"),
                            it.getDouble("price"), it.getInt("qty")))
                    }
                    memos.add(Memo(o.getLong("id"), o.getLong("shopId"),
                        o.getString("date"), items, o.optBoolean("delivered")))
                }
            }
            root.optJSONArray("payments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    payments.add(Payment(o.getLong("id"), o.getLong("shopId"),
                        o.getString("date"), o.getDouble("amount"), o.optString("method", "Cash")))
                }
            }
        } catch (_: Exception) {
        }
    }

    fun save(context: Context) {
        val root = JSONObject()
        root.put("products", JSONArray().apply {
            products.forEach { p ->
                put(JSONObject().put("id", p.id).put("name", p.name)
                    .put("price", p.price).put("unit", p.unit))
            }
        })
        root.put("shops", JSONArray().apply {
            shops.forEach { s ->
                put(JSONObject().put("id", s.id).put("name", s.name)
                    .put("phone", s.phone).put("address", s.address))
            }
        })
        root.put("memos", JSONArray().apply {
            memos.forEach { m ->
                put(JSONObject().put("id", m.id).put("shopId", m.shopId)
                    .put("date", m.date).put("delivered", m.delivered)
                    .put("items", JSONArray().apply {
                        m.items.forEach { it ->
                            put(JSONObject().put("pid", it.productId).put("name", it.name)
                                .put("price", it.price).put("qty", it.qty))
                        }
                    }))
            }
        })
        root.put("payments", JSONArray().apply {
            payments.forEach { p ->
                put(JSONObject().put("id", p.id).put("shopId", p.shopId)
                    .put("date", p.date).put("amount", p.amount).put("method", p.method))
            }
        })
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("data", root.toString()).apply()
    }

    fun shopDue(shopId: Long): Double =
        memos.filter { it.shopId == shopId }.sumOf { it.total } -
            payments.filter { it.shopId == shopId }.sumOf { it.amount }

    fun totalDue(): Double = shops.sumOf { shopDue(it.id).coerceAtLeast(0.0) }

    fun todayCollection(): Double =
        payments.filter { it.date == today() }.sumOf { it.amount }

    fun todayMemoTotal(): Double =
        memos.filter { it.date == today() }.sumOf { it.total }

    fun todayDeliveries(): Int =
        memos.count { it.date == today() && it.delivered }

    fun pendingDeliveries(): Int = memos.count { !it.delivered }
}
