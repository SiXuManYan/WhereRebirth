package com.jiechengsheng.city.api

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import okhttp3.Request
import retrofit2.Invocation
import java.net.URLEncoder

/**
 * 从本地响应中保留原有接口数据，并按请求补齐分页、搜索和详情关联。
 *
 * @property readFixture 按不带扩展名的方法键读取 JSON；缺失时返回 null。
 */
class LocalMockResponses(private val readFixture: (String) -> String?) {
    /** 保留分页边界和错误响应中的显式 null，以及可编辑 JSON 的可读格式。 */
    private val gson = GsonBuilder().serializeNulls().setPrettyPrinting().create()

    /** 关联数据也按各自的声明校验，避免损坏的列表影响另一个详情接口。 */
    private val methods = RetrofitApi::class.java.declaredMethods.associateBy(MockJsonFactory::apiKey)

    /**
     * 本地响应及其来源，供拦截器输出诊断日志。
     *
     * @property json 交给 Retrofit 转换器的完整响应。
     * @property source 资产方法键，或生成兜底的原因。
     */
    data class Result(val json: String, val source: String)

    /** 读取并校验资产，所有分支都在本地结束，不调用网络。 */
    fun response(request: Request): Result {
        val method = request.tag(Invocation::class.java)?.method()
        val key = method?.let(MockJsonFactory::apiKey)
        val assetJson = key?.let(readFixture)
        val compatible = assetJson != null && MockJsonFactory.isCompatible(assetJson, method?.genericReturnType)
        val json = if (compatible) {
            assetJson!!
        } else {
            MockJsonFactory.responseJson(returnType = method?.genericReturnType, path = key ?: request.url.encodedPath)
        }
        val source = when {
            compatible -> "mock/api/$key.json"
            assetJson != null -> "asset incompatible, generated fallback"
            else -> "generated fallback"
        }
        val root = JsonParser.parseString(json).asJsonObject
        // 错误示例必须原样进入原有 onError 链路，不能被成功数据覆盖。
        if (root["code"].asInt == 200 && key != null) {
            LocalMockCategoryResponses.transform(
                key = key,
                request = request,
                root = root,
                readFixture = ::readRelatedFixture
            )
            LocalMockOrderResponses.transform(
                key = key,
                request = request,
                root = root,
                readFixture = ::readRelatedFixture
            )
            if (key == "getNewsDetail") bindNewsDetail(request = request, root = root)
            filterCollection(key = key, request = request, root = root)
            filterSearch(key = key, request = request, root = root)
            paginate(request = request, root = root)
        }
        return Result(json = gson.toJson(root), source = source)
    }

    /** 收藏标签使用请求中的最后一个 type，兼容旧声明中重复的固定查询参数。 */
    private fun filterCollection(key: String, request: Request, root: JsonObject) {
        if (key != "getCollection") return
        val type = request.url.queryParameterValues("type").lastOrNull()?.toIntOrNull() ?: return
        val page = root.getAsJsonObject("data")
        val records = page["data"]?.takeIf { it.isJsonArray }?.asJsonArray ?: return
        val selected = records.filter { item ->
            val record = item.asJsonObject
            val news = record["news"]?.takeIf { it.isJsonObject }?.asJsonObject
            when (type) {
                1 -> record["type"].asInt != 3
                2 -> record["type"].asInt == 3 && news?.get("content_type")?.asInt == 1
                3 -> record["type"].asInt == 3 && news?.get("content_type")?.asInt == 2
                else -> true
            }
        }
        page.add("data", JsonArray().apply { selected.forEach(::add) })
    }

    /** 关键字只匹配已有名称、标题与说明，避免把图片路径当成搜索内容。 */
    private fun filterSearch(key: String, request: Request, root: JsonObject) {
        val keyword = (request.url.queryParameter("search_input")
            ?: if (key == "getMallGoodList") request.url.queryParameter("title") else null)
            ?.trim()?.takeIf(String::isNotEmpty) ?: return
        val data = root["data"]
        val page = data.takeIf { it.isJsonObject }?.asJsonObject
        val records = when {
            data.isJsonArray -> data.asJsonArray
            page?.get("data")?.isJsonArray == true -> page.getAsJsonArray("data")
            else -> return
        }
        val filtered = JsonArray().apply {
            records.filter { containsKeyword(value = it, keyword = keyword) }.forEach(::add)
        }
        if (data.isJsonArray) root.add("data", filtered) else page!!.add("data", filtered)
    }

    /** 在嵌套业务数据中查找文本，忽略 URL、编号和原生界面状态。 */
    private fun containsKeyword(value: JsonElement, keyword: String): Boolean = when {
        value.isJsonArray -> value.asJsonArray.any { containsKeyword(value = it, keyword = keyword) }
        value.isJsonObject -> value.asJsonObject.entrySet().any { (name, child) ->
            if (child.isJsonObject || child.isJsonArray) {
                containsKeyword(value = child, keyword = keyword)
            } else {
                child.isJsonPrimitive && child.asJsonPrimitive.isString &&
                    listOf("name", "title", "description", "address").any(name::contains) &&
                    child.asString.contains(other = keyword, ignoreCase = true)
            }
        }

        else -> false
    }

    /**
     * 分页 JSON 的 data 数组代表完整的本地数据集，per_page 决定每页条数。
     * 超过最后一页返回空数组，避免上拉加载反复追加首屏。
     */
    private fun paginate(request: Request, root: JsonObject) {
        val data = root["data"].takeIf { it.isJsonObject }?.asJsonObject ?: return
        if (!data.has("current_page") || data["data"]?.isJsonArray != true) return
        val records = data.getAsJsonArray("data")
        val total = records.size()
        val perPage = (data["per_page"]?.asInt ?: total).coerceAtLeast(1)
        val page = (request.url.queryParameter("page")?.toIntOrNull() ?: 1).coerceAtLeast(1)
        val lastPage = ((total.toLong() + perPage - 1) / perPage).toInt().coerceAtLeast(1)
        val start = ((page.toLong() - 1) * perPage).coerceAtMost(total.toLong()).toInt()
        val end = (start.toLong() + perPage).coerceAtMost(total.toLong()).toInt()
        data.add("data", JsonArray().apply { (start until end).forEach { add(records[it]) } })
        data.addProperty("current_page", page)
        data.addProperty("last_page", lastPage)
        data.addProperty("total", total)
        data.add("from", if (start == end) JsonNull.INSTANCE else JsonPrimitive(start + 1))
        data.add("to", if (start == end) JsonNull.INSTANCE else JsonPrimitive(end))
        val baseUrl = request.url.newBuilder().removeAllQueryParameters("page").build()
        data.addProperty("path", baseUrl.toString())
        data.addProperty("first_page_url", baseUrl.newBuilder().setQueryParameter("page", "1").build().toString())
        data.addProperty(
            "last_page_url",
            baseUrl.newBuilder().setQueryParameter("page", lastPage.toString()).build().toString()
        )
        data.add(
            "next_page_url", if (page < lastPage) {
                JsonPrimitive(baseUrl.newBuilder().setQueryParameter("page", (page + 1).toString()).build().toString())
            } else JsonNull.INSTANCE
        )
        data.add(
            "prev_page_url", if (page > 1) {
                JsonPrimitive(baseUrl.newBuilder().setQueryParameter("page", (page - 1).toString()).build().toString())
            } else JsonNull.INSTANCE
        )
    }

    /** 详情沿用被点击新闻的编号、标题和媒体类型，正文保持明确的本地演示说明。 */
    private fun bindNewsDetail(request: Request, root: JsonObject) {
        val id = request.url.pathSegments.last().toIntOrNull() ?: return
        val detail = root.getAsJsonObject("data")
        val news = newsRecords().firstOrNull { it["id"]?.asInt == id } ?: return
        listOf(
            "id", "content_type", "title", "publisher", "video_link", "video_time", "read_num",
            "follow_status", "collect_status", "created_at"
        ).forEach { field ->
            news[field]?.let { detail.add(field, it.deepCopy()) }
        }
        // 收藏列表中的简化发布者不含头像，需要保留详情中的默认头像。
        if (detail.getAsJsonObject("publisher")?.has("avatar") == false) {
            detail.getAsJsonObject("publisher")
                .addProperty("avatar", "android.resource://com.jiechengsheng.city/drawable/mock_avatar_1")
        }
        detail.addProperty("uuid", "local-news-$id")
        // 保留主 fixture 中已编辑的第一篇完整文章，其他新闻按各自标题生成离线摘要。
        if (id != 1) {
            val title = escapeHtml(news["title"].asString)
            val html =
                """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head><body style="font:16px/1.7 sans-serif;padding:20px"><h1>$title</h1><p>WhereRebirth 本地演示 / Local offline demo</p><p>此页面来自应用内的 JSON 演示数据，不代表真实新闻发布。视频入口播放应用自带的静音演示片。</p><p>This preview uses bundled JSON data. It is not a live news report. Video entries play the bundled silent demo clip.</p></body></html>"""
            detail.addProperty(
                "article_link",
                "data:text/html;charset=utf-8," + URLEncoder.encode(html, "UTF-8").replace("+", "%20")
            )
        }
    }

    /** 从各新闻入口读取相互独立的演示条目，兼容首页分组和收藏的精简结构。 */
    private fun newsRecords(): List<JsonObject> = buildList {
        listOf(
            "getNews",
            "getRecommendNews",
            "getNewsListByInputAtSearch",
            "getHomeNewsList",
            "getCollection"
        ).forEach { key ->
            val data =
                readRelatedFixture(key)?.let { JsonParser.parseString(it).asJsonObject["data"] } ?: return@forEach
            val records =
                if (data.isJsonArray) data.asJsonArray else data.asJsonObject.getAsJsonArray("data") ?: return@forEach
            records.forEach { record ->
                when (key) {
                    "getHomeNewsList" -> record.asJsonObject.getAsJsonArray("news_list")
                        .forEach { add(it.asJsonObject) }

                    "getCollection" -> if (record.asJsonObject["type"].asInt == 3) add(
                        record.asJsonObject.getAsJsonObject(
                            "news"
                        )
                    )

                    else -> add(record.asJsonObject)
                }
            }
        }
    }

    /** 关联资产缺失、损坏或是错误响应时，不用它覆盖主接口的有效演示数据。 */
    private fun readRelatedFixture(key: String): String? = readFixture(key)?.takeIf {
        MockJsonFactory.isCompatible(json = it, returnType = methods[key]?.genericReturnType) &&
            JsonParser.parseString(it).asJsonObject["code"].asInt == 200
    }

    /** 标题作为普通正文插入 HTML，不解释数据中的标记。 */
    private fun escapeHtml(value: String): String = value.replace("&", "&amp;")
        .replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")
}
