package com.jiechengsheng.city.api

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.Request
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 按本地订单列表关联订单详情，并保持订单标签与实际展示的记录一致。 */
object LocalMockOrderResponses {
    /** 详情方法对应的订单模块；不同模块允许使用相同的订单编号。 */
    private val detailTypes = mapOf(
        "hotelOrderDetail" to 1,
        "getFoodOrderDetail" to 2,
        "getTakeawayOrderDetail" to 3,
        "getStoreOrderDetail" to 4,
        "mallOrderDetail" to 5,
    )

    /**
     * 仅调整本次返回的快照，不保存取消、支付、评价等写操作。
     * @param readFixture 按不带扩展名的方法 key 读取原始 JSON，避免读取已经筛选的订单列表。
     */
    fun transform(key: String, request: Request, root: JsonObject, readFixture: (String) -> String?) {
        when (key) {
            "getOrderList" -> {
                val page = root.getAsJsonObject("data")
                val type = request.url.queryParameter("type")?.toIntOrNull() ?: 0
                page.add("data", page.getAsJsonArray("data").filterOrders(type = type))
            }

            "getOrderTabs" -> {
                val orders = readFixture.readPage(key = "getOrderList")
                val refunds = readFixture.readPage(key = "refundOrderList")
                root.getAsJsonArray("data").forEach { value ->
                    val tab = value.asJsonObject
                    val type = tab["type"].asInt
                    val count = if (type == 6) refunds.size() else orders.filterOrders(type = type).size()
                    tab.addProperty("count", count)
                }
            }

            in detailTypes -> {
                val orderId = request.url.pathSegments.lastOrNull()?.toIntOrNull() ?: return
                val module = detailTypes.getValue(key)
                val data = root.getAsJsonObject("data")
                val orderData = if (module <= 3) data.getAsJsonObject("order_data") else data
                orderData.addProperty("id", orderId)
                if (module == 5) {
                    data.getAsJsonArray("goods").forEach { it.asJsonObject.addProperty("order_id", orderId) }
                }
                val row = readFixture.readPage(key = "getOrderList").firstOrNull {
                    it.asJsonObject["id"].asInt == orderId && it.asJsonObject["order_type"].asInt == module
                }?.asJsonObject ?: return
                val model = row.getAsJsonObject("model_data")
                orderData.copyFields(source = row, names = arrayOf("trade_no", "created_at", "price"))
                orderData.copyFields(source = model, names = arrayOf("comment_status"))
                orderData.copyField(
                    source = model,
                    from = "order_status",
                    to = if (module in 2..4) "status" else "order_status"
                )
                when (module) {
                    1 -> bindHotel(data = data, row = row, model = model)
                    2, 3 -> bindFood(data = data, row = row, model = model, takeaway = module == 3)
                    4 -> bindStore(data = data, row = row, model = model)
                    5 -> bindMall(data = data, row = row, model = model, readFixture = readFixture)
                }
            }
        }
    }

    /** 本地标签按页面使用的模块状态筛选；售后页使用独立的退款列表接口。 */
    private fun JsonArray.filterOrders(type: Int): JsonArray = JsonArray().also { result ->
        forEach { value ->
            val row = value.asJsonObject
            val module = row["order_type"].asInt
            val model = row.getAsJsonObject("model_data")
            val status = model["order_status"].asInt
            val matches = when (type) {
                1 -> status == 1
                2 -> status == when (module) {
                    1, 4, 5 -> 4
                    2 -> 5
                    3 -> 7
                    else -> -1
                }

                3 -> {
                    val completed = status == when (module) {
                        1, 4, 5 -> 5
                        2 -> 6
                        3 -> 8
                        else -> -1
                    }
                    completed && model["comment_status"].asInt == 1 &&
                        (module != 5 || model["order_comment_status"].asInt == 1)
                }

                6 -> false
                else -> true
            }
            if (matches) result.add(value.deepCopy())
        }
    }

    /** 酒店详情的预订日期、房型和酒店名称沿用列表，避免点击后显示另一笔预订。 */
    private fun bindHotel(data: JsonObject, row: JsonObject, model: JsonObject) {
        data.getAsJsonObject("hotel_data").apply {
            copyField(source = row, from = "model_id", to = "id")
            copyField(source = row, from = "title", to = "name")
            copyField(source = row, from = "title", to = "mer_name")
            copyField(source = row, from = "image", to = "images")
        }
        data.getAsJsonObject("room_data").apply {
            copyFields(source = model, names = arrayOf("room_num", "room_type", "start_date", "end_date"))
            copyField(source = model, from = "room_name", to = "name")
            val start = LocalDate.parse(model["start_date"].asString.take(10))
            val end = LocalDate.parse(model["end_date"].asString.take(10))
            addProperty("days", ChronoUnit.DAYS.between(start, end))
        }
    }

    /** 堂食保留单品结构，外卖把列表的商品摘要转为可展示的单行商品明细。 */
    private fun bindFood(data: JsonObject, row: JsonObject, model: JsonObject, takeaway: Boolean) {
        data.getAsJsonObject("restaurant_data").apply {
            copyField(source = row, from = "model_id", to = "id")
            copyField(source = row, from = "title", to = "name")
            copyField(source = row, from = "title", to = "mer_name")
            if (!takeaway) copyFields(source = row, names = arrayOf("price"))
        }
        if (takeaway) {
            val order = data.getAsJsonObject("order_data")
            val number = model["good_num"].asInt
            // 订单列表只有外卖商品摘要；按现有配送费、包装费计算该摘要的单价。
            val goodsAmount =
                row["price"].asBigDecimal - order["delivery_cost"].asBigDecimal - order["packing_charges"].asBigDecimal
            val goods = JsonObject().apply {
                copyFields(source = model, names = arrayOf("good_num"))
                copyField(source = model, from = "food_name", to = "good_name")
                copyField(source = model, from = "food_image", to = "good_image")
                addProperty("good_price", goodsAmount.divide(BigDecimal(number), 2, RoundingMode.HALF_UP))
            }
            data.add("good_data", JsonArray().apply { add(goods) })
        } else {
            data.getAsJsonObject("good_data").apply {
                copyFields(source = model, names = arrayOf("good_num"))
                copyField(source = model, from = "food_name", to = "name")
                copyField(source = model, from = "food_image", to = "good_image")
                copyFields(source = row, names = arrayOf("price"))
            }
        }
    }

    /** 旧商店的图片字段是数组，不能直接替换成新版商城的商品结构。 */
    private fun bindStore(data: JsonObject, row: JsonObject, model: JsonObject) {
        data.copyFields(source = model, names = arrayOf("delivery_type"))
        val shop = data.getAsJsonObject("shop")
        shop.copyField(source = row, from = "model_id", to = "id")
        shop.copyField(source = row, from = "title", to = "title")
        shop.copyField(source = row, from = "title", to = "mer_name")
        shop.copyField(source = row, from = "image", to = "images")
        val originals = shop.getAsJsonArray("goods")
        val goods = JsonArray()
        model.getAsJsonArray("goods").forEach { value ->
            val summary = value.asJsonObject
            val item = originals.firstOrNull { it.asJsonObject["id"].asInt == summary["good_id"].asInt }
                ?.asJsonObject?.deepCopy() ?: JsonObject().apply { addProperty("price", 0) }
            item.copyField(source = summary, from = "good_id", to = "id")
            item.copyField(source = summary, from = "good_title", to = "title")
            item.copyFields(source = summary, names = arrayOf("good_num"))
            item.add("images", summary["good_image"].asImageArray())
            goods.add(item)
        }
        shop.add("goods", goods)
    }

    /** 新商城按商品 ID 保留已有售后字段，避免把订单一的商品直接显示在订单三中。 */
    private fun bindMall(data: JsonObject, row: JsonObject, model: JsonObject, readFixture: (String) -> String?) {
        data.copyField(source = row, from = "title", to = "shop_title")
        data.copyField(source = row, from = "title", to = "mer_name")
        data.copyFields(source = row, names = arrayOf("wl_url"))
        data.copyFields(source = model, names = arrayOf("order_comment_status"))
        row.getAsJsonArray("shop_images").firstOrNull()?.let { data.add("shop_images", it.deepCopy()) }
        val originals = data.getAsJsonArray("goods")
        val products = readFixture.readPage(key = "getMallGoodList")
        val goods = JsonArray()
        model.getAsJsonArray("goods").forEach { value ->
            val summary = value.asJsonObject
            val original = originals.firstOrNull { it.asJsonObject["good_id"].asInt == summary["good_id"].asInt }
            val item = original?.asJsonObject?.deepCopy() ?: JsonObject().apply {
                addProperty("delete_status", 0)
                addProperty("good_status", 1)
                addProperty("order_good_status", 2)
                addProperty("refund_id", 0)
                addProperty("refund_money", "0.00")
                val product = products.firstOrNull { it.asJsonObject["id"].asInt == summary["good_id"].asInt }
                add("good_price", product?.asJsonObject?.get("price")?.deepCopy() ?: row["price"].deepCopy())
            }
            item.copyFields(
                source = summary,
                names = arrayOf("good_id", "good_title", "good_num", "good_specs", "status")
            )
            item.copyField(source = row, from = "id", to = "order_id")
            item.copyFields(source = row, names = arrayOf("created_at"))
            item.add("good_image", summary["good_image"].asImageArray().firstOrNull()?.deepCopy())
            goods.add(item)
        }
        data.add("goods", goods)
    }

    /** 读取分页资产中的原始记录，缺少关联资产时保持当前详情模板。 */
    private fun ((String) -> String?).readPage(key: String): JsonArray {
        val json = invoke(key) ?: return JsonArray()
        return JsonParser().parse(json).asJsonObject.getAsJsonObject("data").getAsJsonArray("data")
    }

    /** 仅复制列表实际提供的字段，保留详情专有的地址、支付和售后信息。 */
    private fun JsonObject.copyFields(source: JsonObject, names: Array<String>) {
        names.forEach { copyField(source = source, from = it, to = it) }
    }

    /** 显式映射不同 response bean 中含义相同、名称不同的字段。 */
    private fun JsonObject.copyField(source: JsonObject, from: String, to: String) {
        source[from]?.let { add(to, it.deepCopy()) }
    }

    /** 兼容旧商店图片数组与新版商城图片字符串的两个既有契约。 */
    private fun JsonElement.asImageArray(): JsonArray = if (isJsonArray) asJsonArray.deepCopy() else JsonArray().apply {
        if (!isJsonNull) add(this@asImageArray.deepCopy())
    }
}
