package com.jiechengsheng.city.api

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Invocation
import java.io.File
import java.net.URLDecoder

/** 验证本地响应的参数处理、跨页边界、详情关联和生成兜底，不访问网络。 */
class LocalMockResponsesTest {
    /** 页码变化时切片本地数据集，越界页不再返回首屏。 */
    @Test
    fun paginationReturnsDistinctPagesAndStopsAtTheEnd() {
        val fixture = fixture(key = "getNews").apply { getAsJsonObject("data").addProperty("per_page", 3) }.toString()
        val responses = LocalMockResponses { key -> if (key == "getNews") fixture else readFixture(key = key) }
        val first =
            response(responses = responses, key = "getNews", path = "newsapi/v2/news?page=1").getAsJsonObject("data")
        val second =
            response(responses = responses, key = "getNews", path = "newsapi/v2/news?page=2").getAsJsonObject("data")
        val beyond = response(
            responses = responses,
            key = "getNews",
            path = "newsapi/v2/news?page=2147483647"
        ).getAsJsonObject("data")
        assertEquals(10, first["total"].asInt)
        assertEquals(4, first["last_page"].asInt)
        assertEquals(listOf(1, 2, 3), first.getAsJsonArray("data").map { it.asJsonObject["id"].asInt })
        assertEquals(listOf(4, 5, 6), second.getAsJsonArray("data").map { it.asJsonObject["id"].asInt })
        assertEquals(4, second["from"].asInt)
        assertEquals(6, second["to"].asInt)
        assertTrue(beyond.getAsJsonArray("data").isEmpty)
        assertTrue(beyond["from"].isJsonNull)
        assertTrue(beyond["next_page_url"].isJsonNull)
    }

    /** 搜索只返回匹配记录，空结果的分页信息与数组保持一致。 */
    @Test
    fun searchFiltersBeforePagination() {
        val matched =
            response(key = "getNews", path = "newsapi/v2/news?search_input=coastal&page=1").getAsJsonObject("data")
        assertEquals(1, matched["total"].asInt)
        assertEquals(1, matched.getAsJsonArray("data")[0].asJsonObject["id"].asInt)
        val empty = response(
            key = "getNews",
            path = "newsapi/v2/news?search_input=__no_local_match__&page=1"
        ).getAsJsonObject("data")
        assertEquals(0, empty["total"].asInt)
        assertEquals(1, empty["last_page"].asInt)
        assertTrue(empty.getAsJsonArray("data").isEmpty)
    }

    /** 收藏的固定 type=1 不能覆盖文章与视频标签实际传入的 type。 */
    @Test
    fun collectionTabsUseTheRequestedType() {
        val city = response(key = "getCollection", path = "commonapi/v2/collects?type=1&type=1&page=1").records()
        val articles = response(key = "getCollection", path = "commonapi/v2/collects?type=1&type=2&page=1").records()
        val videos = response(key = "getCollection", path = "commonapi/v2/collects?type=1&type=3&page=1").records()
        assertEquals(5, city.size())
        assertTrue(city.all { it.asJsonObject["type"].asInt != 3 })
        assertEquals(1, articles.size())
        assertEquals(1, articles[0].asJsonObject.getAsJsonObject("news")["content_type"].asInt)
        assertEquals(1, videos.size())
        assertEquals(2, videos[0].asJsonObject.getAsJsonObject("news")["content_type"].asInt)
    }

    /** 首页、推荐、搜索和收藏进入详情后保留各自标题、ID 和图文/视频类型。 */
    @Test
    fun newsDetailsMatchEveryEntryPoint() {
        val records = fixture(key = "getNews").records().toList() +
            fixture(key = "getRecommendNews").getAsJsonArray("data").toList() +
            fixture(key = "getNewsListByInputAtSearch").records().toList() +
            fixture(key = "getHomeNewsList").getAsJsonArray("data")
                .flatMap { it.asJsonObject.getAsJsonArray("news_list").toList() } +
            fixture(key = "getCollection").records().filter { it.asJsonObject["type"].asInt == 3 }
                .map { it.asJsonObject["news"] }
        records.forEach { value ->
            val news = value.asJsonObject
            val id = news["id"].asInt
            val detail = response(key = "getNewsDetail", path = "newsapi/v2/news/$id").getAsJsonObject("data")
            assertEquals(news["title"], detail["title"])
            assertEquals(news["content_type"], detail["content_type"])
            assertEquals(id, detail["id"].asInt)
            assertTrue(detail.getAsJsonObject("publisher")["avatar"].asString.startsWith("android.resource://"))
            assertTrue(detail["article_link"].asString.startsWith("data:text/html"))
            if (news["content_type"].asInt == 2) {
                assertTrue(detail["video_link"].asString.startsWith("android.resource://"))
            }
        }
    }

    /** 资产中的标题按文本输出，不能向演示正文插入 HTML 标签。 */
    @Test
    fun generatedArticleEscapesFixtureTitle() {
        val source = fixture(key = "getNews").apply {
            records()[1].asJsonObject.addProperty("title", "<script>alert('demo')</script>")
        }.toString()
        val responses = LocalMockResponses { key -> if (key == "getNews") source else readFixture(key = key) }
        val detail =
            response(responses = responses, key = "getNewsDetail", path = "newsapi/v2/news/2").getAsJsonObject("data")
        val html = URLDecoder.decode(detail["article_link"].asString.substringAfter(','), "UTF-8")
        assertTrue(html.contains("&lt;script&gt;"))
        assertFalse(html.contains("<script>"))
    }

    /** 缺失、损坏或空的成功响应使用生成数据，合法的错误示例继续进入原有错误链路。 */
    @Test
    fun fallbackDoesNotHideDeliberateErrors() {
        val request = request(key = "getUserInfo", path = "userapi/v2/users")
        listOf(null, "not json", "null", "{}", """{"code":200,"message":"local","data":null}""").forEach { fixture ->
            val result = LocalMockResponses { fixture }.response(request)
            assertTrue(result.source.contains("fallback"))
            val response = JsonParser.parseString(result.json).asJsonObject
            assertTrue(response["data"].isJsonObject)
            assertFalse(response.getAsJsonObject("data").entrySet().isEmpty())
        }
        val error = """{"code":500,"message":"deliberate fixture error","data":null}"""
        val result = LocalMockResponses { error }.response(request)
        assertEquals(JsonParser.parseString(error), JsonParser.parseString(result.json))
        assertNotEquals("generated fallback", result.source)
    }

    /** 每次都从只读资产开始，翻页、搜索和详情合并不改写 fixture。 */
    @Test
    fun requestsDoNotMutateAssets() {
        val before = readFixture(key = "getNews")
        val responses = LocalMockResponses(::readFixture)
        response(responses = responses, key = "getNews", path = "newsapi/v2/news?search_input=coastal&page=2")
        val all = response(responses = responses, key = "getNews", path = "newsapi/v2/news?page=1")
        assertEquals(10, all.records().size())
        assertEquals(before, readFixture(key = "getNews"))
    }

    /** 用 Retrofit Invocation 标记构造纯 JVM 请求，以覆盖生产方法键选择逻辑。 */
    private fun request(key: String, path: String): Request {
        val method = RetrofitApi::class.java.declaredMethods.single { MockJsonFactory.apiKey(it) == key }
        return Request.Builder().url("https://local.invalid/$path")
            .tag(Invocation::class.java, Invocation.of(method, emptyList<Any>())).build()
    }

    /** 读取响应并保留来源断言，确保定制用例没有意外退回生成数据。 */
    private fun response(
        key: String,
        path: String,
        responses: LocalMockResponses = LocalMockResponses(::readFixture)
    ): JsonObject {
        val result = responses.response(request(key = key, path = path))
        assertEquals("mock/api/$key.json", result.source)
        return JsonParser.parseString(result.json).asJsonObject
    }

    /** 测试直接读取真实资产。 */
    private fun readFixture(key: String): String = File("src/main/assets/mock/api/$key.json").readText(Charsets.UTF_8)

    /** 返回独立的 JSON 节点，允许测试构造不同分页和内容场景。 */
    private fun fixture(key: String): JsonObject = JsonParser.parseString(readFixture(key = key)).asJsonObject

    /** 提取分页数组，供断言复用。 */
    private fun JsonObject.records(): JsonArray = getAsJsonObject("data").getAsJsonArray("data")
}
