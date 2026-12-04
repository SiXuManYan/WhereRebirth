package com.jiechengsheng.city.api

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.jiechengsheng.city.api.response.CategoryResponse
import com.jiechengsheng.city.api.response.ParentCategoryResponse
import com.jiechengsheng.city.api.response.category.Category
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 校验通用分类入口、父子关联和两代 response bean，避免仅能反序列化的空白分类。 */
class LocalMockCategoryResponsesTest {
    /** 分类只能使用约定的有/无子级枚举，叶节点必须有空数组。 */
    @Test
    fun everyCategoryHasValidChildrenAndUniqueId() {
        val ids = mutableSetOf<Int>()
        fun visit(rows: JsonArray) {
            rows.forEach { value ->
                val node = value.asJsonObject
                assertTrue("Duplicate category ${node["id"]}", ids.add(node["id"].asInt))
                assertFalse(node["name"].asString.isBlank())
                val children = node.getAsJsonArray("child_categories")
                assertEquals(if (children.size() == 0) 1 else 2, node["has_children"].asInt)
                visit(children)
            }
        }
        visit(fixture(key = "getCategoriesList").getAsJsonArray("data"))
        listOf("getParentCategory", "getCategories__String").forEach { key ->
            val json = fixture(key = key)["data"]
            val type = if (key == "getParentCategory") object : TypeToken<List<ParentCategoryResponse>>() {}.type
            else object : TypeToken<List<CategoryResponse>>() {}.type
            assertEquals(9, Gson().fromJson<List<*>>(json, type).size)
        }
    }

    /** 首页走通用分类的模块必须指向存在的根节点。 */
    @Test
    fun homeModuleCategoryIdsExistInCommonTree() {
        val ids = fixture(key = "getCategoriesList").getAsJsonArray("data").map { it.asJsonObject["id"].asInt }.toSet()
        fixture(key = "getModules").getAsJsonArray("data").forEach { value ->
            val module = value.asJsonObject
            // 缴费、商城和招聘使用各自入口，不把它们的业务编号强制当成通用分类。
            if (module["id"].asInt !in setOf(8, 10, 11)) {
                module.getAsJsonArray("categories").forEach { assertTrue("Unknown root $it", it.asInt in ids) }
            }
        }
    }

    /** 分类页保留原有文案和图标，同时使用主树中的同域编号。 */
    @Test
    fun editableCategoryIdsStayInTheirOwnDomain() {
        val roots = fixture(key = "getCategoriesList").getAsJsonArray("data").map { it.asJsonObject }
            .associateBy { it["id"].asInt }
        val editable = fixture(key = "getEditableCategory").getAsJsonObject("data")
        listOf("follow", "unfollow").forEach { group ->
            editable.getAsJsonArray(group).forEach { value ->
                val category = value.asJsonObject
                val canonical = roots.getValue(category["id"].asInt)
                assertEquals(canonical["type"], category["type"])
                val children =
                    canonical.getAsJsonArray("child_categories").map { it.asJsonObject }.associateBy { it["id"].asInt }
                category.getAsJsonArray("child_categories").forEach { child ->
                    assertEquals(child.asJsonObject["type"], children.getValue(child.asJsonObject["id"].asInt)["type"])
                }
            }
        }
    }

    /** 同一个方法根据 pid 返回政府、酒店或餐饮下级，避免固定返回全部领域。 */
    @Test
    fun categoryQueriesRespectParentIdsAndLeafNodes() {
        val hotel = response(key = "getCategoriesList", query = "level=2&pid=3&type=2")
        assertEquals(setOf(301, 302, 303), hotel.map { it.asJsonObject["id"].asInt }.toSet())
        val government = response(key = "getCategories__int_String", query = "level=2&pid=1")
        assertTrue(government.all { it.asJsonObject["type"].asInt == 3 })
        val food = response(key = "getCategoriesList", query = "level=3&pid=89&type=1")
        assertEquals(2, food.size())
        assertTrue(food.all { it.asJsonObject["type"].asInt == 5 })
        assertEquals(0, response(key = "getAllChildCategories", query = "level=3&pid=301&type=2").size())
        assertEquals(0, response(key = "getCategoriesList", query = "level=2&pid=99999").size())
        val beans = Gson().fromJson<List<Category>>(hotel, object : TypeToken<List<Category>>() {}.type)
        assertTrue(beans.all { it.child_categories.isEmpty() && it.has_children == 1 })
    }

    /** 一级分类支持现有调用使用的 JSON ID 数组形式。 */
    @Test
    fun rootCategorySelectionAcceptsJsonArray() {
        val rows = response(key = "getCategories__String", query = "level=1&pid=%5B3%2C4%5D")
        assertEquals(setOf(3, 4), rows.map { it.asJsonObject["id"].asInt }.toSet())
        assertTrue(rows.all { it.asJsonObject.getAsJsonArray("child_categories").size() > 0 })
    }

    /** 运行时仅转换读取到的快照，不修改手工资产。 */
    private fun response(key: String, query: String): JsonArray {
        val root = fixture(key = key)
        val request = Request.Builder().url("https://local.invalid/commonapi/v2/categories?$query").build()
        LocalMockCategoryResponses.transform(key = key, request = request, root = root, readFixture = ::readFixture)
        return root.getAsJsonArray("data")
    }

    /** 从仓库读取真实分类响应，测试覆盖实际数据关联。 */
    private fun fixture(key: String): JsonObject = JsonParser().parse(readFixture(key = key)).asJsonObject

    /** 方法 key 与 mock 资产一一对应，不经过 Android AssetManager。 */
    private fun readFixture(key: String): String = File("src/main/assets/mock/api/$key.json").readText(Charsets.UTF_8)
}
