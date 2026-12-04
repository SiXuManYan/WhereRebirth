package com.jiechengsheng.city.api

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jiechengsheng.city.api.response.gourmet.order.FoodOrderDetail
import com.jiechengsheng.city.api.response.gourmet.order.TakeawayOrderDetail
import com.jiechengsheng.city.api.response.hotel.HotelOrderDetail
import com.jiechengsheng.city.api.response.mall.MallOrderDetail
import com.jiechengsheng.city.api.response.order.store.StoreOrderDetail
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.math.BigDecimal

/** 使用真实演示资产核对订单筛选、列表关联以及各 response bean 的图片字段类型。 */
class LocalMockOrderResponsesTest {
    /** 各标签应显示不同集合，计数与当前资产一致；分页由通用响应层处理。 */
    @Test
    fun orderTabsMatchFilteredSnapshots() {
        val tabs = response(key = "getOrderTabs", path = "commonapi/v2/orders/filters").getAsJsonArray("data")
        val expected = mapOf(0 to 6, 1 to 2, 2 to 1, 3 to 3, 6 to 3)
        tabs.forEach { value ->
            val tab = value.asJsonObject
            val type = tab["type"].asInt
            assertEquals("Tab $type", expected.getValue(type), tab["count"].asInt)
            if (type != 6) {
                val list = response(key = "getOrderList", path = "commonapi/v2/orders?type=$type&page=1")
                assertEquals(
                    "List $type",
                    tab["count"].asInt,
                    list.getAsJsonObject("data").getAsJsonArray("data").size()
                )
            }
        }
    }

    /** 酒店预订的编号、状态、金额和入住日期与所点列表行一致。 */
    @Test
    fun hotelDetailMatchesSelectedReservation() {
        val data = response(key = "hotelOrderDetail", path = "hotelapi/v2/orders/101").getAsJsonObject("data")
        val detail = Gson().fromJson(data, HotelOrderDetail::class.java)
        assertEquals(101, detail.order_data!!.id)
        assertEquals(1, detail.order_data!!.order_status)
        assertEquals(0, BigDecimal("3200").compareTo(detail.order_data!!.price))
        assertEquals("2026-11-15", detail.room_data!!.start_date)
        assertEquals(1, detail.room_data!!.days)
        assertEquals("Deluxe King Room with Sea View", detail.room_data!!.name)
    }

    /** 堂食和外卖保持各自的单品/商品数组类型，并展示列表中的餐厅与菜品。 */
    @Test
    fun foodDetailsKeepTheirDeclaredShapes() {
        val food = response(key = "getFoodOrderDetail", path = "restaurantapi/v2/eat_in/orders/102")
        val dine = Gson().fromJson(food["data"], FoodOrderDetail::class.java)
        assertEquals(102, dine.order_data.id)
        assertEquals(6, dine.order_data.status)
        assertEquals("Mariveles Seafood Grill", dine.restaurant_data.name)
        assertEquals("Grilled Tilapia Platter with Atchara", dine.good_data.name)
        assertEquals(2, dine.good_data.good_num)

        val delivery = response(key = "getTakeawayOrderDetail", path = "restaurantapi/v2/take_out/orders/103")
        val takeaway = Gson().fromJson(delivery["data"], TakeawayOrderDetail::class.java)
        assertEquals(103, takeaway.order_data.id)
        assertEquals(8, takeaway.order_data.status)
        assertEquals("Balanga Pizza Corner", takeaway.restaurant_data.name)
        assertEquals(1, takeaway.good_data.size)
        assertEquals("Hawaiian Pizza 12\" with Garlic Bread", takeaway.good_data[0].good_name)
    }

    /** 两代商城商品的图片类型不同，关联后仍应能解析为各自的 response bean。 */
    @Test
    fun storeAndMallDetailsKeepGoodsAndImageTypes() {
        val storeJson = response(key = "getStoreOrderDetail", path = "generalapi/v2/orders/2")
        val store = Gson().fromJson(storeJson["data"], StoreOrderDetail::class.java)
        assertEquals(2, store.id)
        assertEquals(2, store.shop!!.goods.size)
        assertTrue(store.shop!!.goods[0].images[0].startsWith("android.resource://"))

        val mallJson = response(key = "mallOrderDetail", path = "estoreapi/v2/order/3")
        val mall = Gson().fromJson(mallJson["data"], MallOrderDetail::class.java)
        assertEquals(3, mall.id)
        assertEquals(1, mall.order_status)
        assertEquals("Ayala Harbor Point", mall.shop_title)
        assertEquals(1, mall.goods.size)
        assertEquals(3, mall.goods[0].order_id)
        assertEquals("Handwoven Abaca Tote Bag", mall.goods[0].good_title)
        assertTrue(mall.goods[0].good_image.startsWith("android.resource://"))
    }

    /** 列表外的提交订单继续显示模板，但不会返回另一笔订单的 ID。 */
    @Test
    fun unknownOrderUsesRequestedIdWithoutMutatingFixture() {
        val data = response(key = "mallOrderDetail", path = "estoreapi/v2/order/9090").getAsJsonObject("data")
        assertEquals(9090, data["id"].asInt)
        data.getAsJsonArray("goods").forEach { assertEquals(9090, it.asJsonObject["order_id"].asInt) }
        val original = JsonParser().parse(readFixture(key = "mallOrderDetail")).asJsonObject
        assertEquals(1, original.getAsJsonObject("data")["id"].asInt)
    }

    /** 相同订单编号在不同业务模块中应分别关联，不可串用酒店与外卖的状态。 */
    @Test
    fun identicalIdsRemainScopedToOrderModule() {
        val root = JsonParser().parse(readFixture(key = "getTakeawayOrderDetail")).asJsonObject
        val list = JsonParser().parse(readFixture(key = "getOrderList")).asJsonObject
        list.getAsJsonObject("data").getAsJsonArray("data").forEach { value ->
            value.asJsonObject.addProperty("id", 42)
        }
        val request = Request.Builder().url("https://local.invalid/restaurantapi/v2/take_out/orders/42").build()
        LocalMockOrderResponses.transform(
            key = "getTakeawayOrderDetail",
            request = request,
            root = root,
            readFixture = {
                if (it == "getOrderList") list.toString() else readFixture(key = it)
            })
        val takeaway = Gson().fromJson(root["data"], TakeawayOrderDetail::class.java)
        assertEquals(42, takeaway.order_data.id)
        assertEquals(8, takeaway.order_data.status)
        assertEquals("Balanga Pizza Corner", takeaway.restaurant_data.name)
    }

    /** 测试只运行纯 JVM 转换，不建立网络连接。 */
    private fun response(key: String, path: String): JsonObject {
        val root = JsonParser().parse(readFixture(key = key)).asJsonObject
        val request = Request.Builder().url("https://local.invalid/$path").build()
        LocalMockOrderResponses.transform(key = key, request = request, root = root, readFixture = ::readFixture)
        return root
    }

    /** 直接读取仓库资产，使字段结构调整能在验证时暴露。 */
    private fun readFixture(key: String): String = File("src/main/assets/mock/api/$key.json").readText(Charsets.UTF_8)
}
