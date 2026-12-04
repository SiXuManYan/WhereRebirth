package com.jiechengsheng.city.api

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.Request

/** 让通用分类接口依据同一棵本地分类树处理 pid、level，避免酒店与便民服务串用分类。 */
object LocalMockCategoryResponses {
    /** 商城与旧商店拥有独立分类接口，不参与这组通用分类的转换。 */
    private val methods = setOf(
        "getCategoriesList",
        "getParentCategory",
        "getCategories__String",
        "getCategories__int_String",
        "getAllChildCategories",
    )

    /**
     * 使用 getCategoriesList 资产作为主树，保留该资产已有的分类名称、类型和图标。
     * @param readFixture 按不带扩展名的方法 key 读取原始 JSON。
     */
    fun transform(key: String, request: Request, root: JsonObject, readFixture: (String) -> String?) {
        if (key !in methods) return
        val source = readFixture("getCategoriesList") ?: return
        val tree = JsonParser().parse(source).asJsonObject.getAsJsonArray("data")
        val pid = request.url.queryParameter("pid")
        val level = request.url.queryParameter("level")?.toIntOrNull() ?: 1
        // 既有调用同时使用单个数字与 JSON 数组形式，分类 ID 均为整数。
        val parents = pid?.trim()?.removePrefix("[")?.removeSuffix("]")
            ?.split(',')?.mapNotNull { it.trim().toIntOrNull() }.orEmpty().toSet()
        val rows = when {
            key == "getParentCategory" || pid.isNullOrBlank() || parents == setOf(0) -> tree.deepCopy()
            level == 1 -> JsonArray().apply {
                tree.forEach { if (it.asJsonObject["id"].asInt in parents) add(it.deepCopy()) }
            }

            else -> JsonArray().apply {
                parents.forEach { parent ->
                    tree.findCategory(id = parent)?.getAsJsonArray("child_categories")?.forEach { add(it.deepCopy()) }
                }
            }
        }
        if (request.url.queryParameter("type") == "1") {
            // 只看下一级时不携带更深子树；has_children 仍表示该分类在主树中是否有下级。
            rows.forEach { it.asJsonObject.add("child_categories", JsonArray()) }
        }
        root.add("data", rows)
    }

    /** 根据父 ID 查找实际节点；叶节点的空 child_categories 会自然返回空列表。 */
    private fun JsonArray.findCategory(id: Int): JsonObject? {
        forEach { value ->
            val node = value.asJsonObject
            if (node["id"].asInt == id) return node
            node.getAsJsonArray("child_categories").findCategory(id = id)?.let { return it }
        }
        return null
    }
}
