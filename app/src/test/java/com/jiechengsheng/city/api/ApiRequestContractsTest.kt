package com.jiechengsheng.city.api

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.jiechengsheng.city.frames.common.Html5Url
import io.reactivex.Observable
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.Invocation
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.HTTP
import java.io.File
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Type
import java.util.Locale

/** 校验每个接口都能构造请求，防止在到达本地 Mock 拦截器前被 Retrofit 拒绝。 */
class ApiRequestContractsTest {
    /** 使用真实资产执行全部接口，覆盖请求构造、本地参数处理与响应转换。 */
    @Test
    fun everyApiMethodBuildsARequestWithoutNetwork() {
        val requests = mutableListOf<Request>()
        val responses = LocalMockResponses(readFixture = { key ->
            File("src/main/assets/mock/api/$key.json").takeIf(File::isFile)?.readText(Charsets.UTF_8)
        })
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            // 显式写出请求体，使 Multipart 和 Gson 转换器的错误也能被此测试发现。
            request.body?.writeTo(Buffer())
            requests += request
            val result = responses.response(request = request)
            val method = request.tag(Invocation::class.java)!!.method()
            // 类型不兼容的资产不能被运行时兜底掩盖，所有接口都必须使用自己的 fixture。
            assertEquals(method.name, "mock/api/${MockJsonFactory.apiKey(method)}.json", result.source)
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("LOCAL_CONTRACT_CHECK")
                .body(result.json.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        val api = Retrofit.Builder()
            .baseUrl("https://local.invalid/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .addCallAdapterFactory(RxJava2CallAdapterFactory.create())
            .validateEagerly(true)
            .build()
            .create(RetrofitApi::class.java)
        val errors = mutableListOf<String>()
        val methods = RetrofitApi::class.java.declaredMethods
        methods.forEach { method ->
            try {
                val args = method.genericParameterTypes.map(::sampleArgument).toTypedArray()
                val response = (method.invoke(api, *args) as Observable<*>).blockingFirst() as JcsResponse<*>
                assertEquals(method.name, 200, response.code)
            } catch (error: Exception) {
                val cause = if (error is InvocationTargetException) error.targetException else error
                errors += "${MockJsonFactory.apiKey(method)}: ${cause.message}"
            }
        }
        assertTrue(errors.joinToString(separator = "\n"), errors.isEmpty())
        assertEquals("每个接口都应到达本地拦截器", methods.size, requests.size)
        requests.forEach { request ->
            assertFalse("路径占位符尚未替换：${request.url}", request.url.encodedPath.contains("{"))
        }
        val refundRequest = requests.single { it.url.encodedPath == "/billsapi/v2/bills/refund" }
        assertEquals("1", refundRequest.url.queryParameter("order_id"))
    }

    /** URL 构造器会吞掉部分空白，单独检查声明可防止路径中的换行长期潜伏。 */
    @Test
    fun endpointDeclarationsContainNoWhitespace() {
        RetrofitApi::class.java.declaredMethods.forEach { method ->
            method.annotations.forEach annotationLoop@{ annotation ->
                val annotationType = annotation.annotationClass.java
                val path = when {
                    annotation is HTTP -> annotation.path
                    annotationType.simpleName in HTTP_METHODS ->
                        annotationType.getMethod("value").invoke(annotation) as String

                    else -> return@annotationLoop
                }
                assertFalse("${method.name} 的接口路径为空", path.isBlank())
                assertFalse("${method.name} 的接口路径包含空白", path.any(Char::isWhitespace))
            }
        }
    }

    /** 图片、视频和内嵌网页都必须使用存在的本地资产，不能回到停用的服务器。 */
    @Test
    fun fixtureResourceReferencesExist() {
        val resources = File("src/main/res").listFiles()!!.filter(File::isDirectory).flatMap { directory ->
            directory.listFiles()!!.filter(File::isFile).map { file ->
                "${directory.name.substringBefore('-')}/${file.name.substringBefore('.')}"
            }
        }.toSet()
        val errors = mutableListOf<String>()
        File("src/main/assets/mock/api").listFiles()!!.filter { it.extension == "json" }.forEach { file ->
            checkFixtureReferences(
                element = JsonParser.parseString(file.readText(Charsets.UTF_8)), owner = file.name,
                resources = resources, errors = errors
            )
        }
        assertTrue("未找到本地资源：\n${errors.joinToString(separator = "\n")}", errors.isEmpty())
    }

    /** 四种协议入口支持中英语言参数，且页面的 CSS、脚本与其他依赖均随包提供。 */
    @Test
    fun bundledWebPagesAndDependenciesExist() {
        val entries = listOf(
            Html5Url.USER_AGREEMENT_URL, Html5Url.PRIVACY_POLICY,
            Html5Url.DISCLAIMER, Html5Url.CONDITION_AGREEMENT
        )
        entries.forEach { entry ->
            listOf("zh-CN", "en", "zh", "auto").forEach { language ->
                val url = String.format(Locale.ROOT, entry, language)
                assertTrue("网页入口仍依赖外站：$url", url.startsWith(ASSET_PREFIX))
                assertTrue("网页入口丢失语言参数：$url", url.endsWith("?lang=$language"))
                assertTrue("网页资产不存在：$url", assetFile(url).isFile)
            }
        }
        File("src/main/assets/mock/web").listFiles()!!.filter { it.extension == "html" }.forEach { page ->
            val html = page.readText(Charsets.UTF_8)
            HTML_DEPENDENCY.findAll(html).forEach { match ->
                val url = match.groupValues[1]
                val dependency = if (url.startsWith(ASSET_PREFIX)) assetFile(url)
                else File(page.parentFile, url.substringBefore('?').substringBefore('#'))
                assertFalse(
                    "本地网页包含外部依赖：${page.name}: $url",
                    url.contains("://") && !url.startsWith(ASSET_PREFIX)
                )
                assertTrue("网页依赖不存在：${page.name}: $url", dependency.isFile)
            }
        }
    }

    /** 遍历字段与集合，保留字段名以检查视频地址，其他字符串也检查内嵌资产链接。 */
    private fun checkFixtureReferences(
        element: JsonElement, owner: String, resources: Set<String>, errors: MutableList<String>, fieldName: String = ""
    ) {
        when {
            element.isJsonObject -> element.asJsonObject.entrySet().forEach { (name, value) ->
                checkFixtureReferences(
                    element = value,
                    owner = owner,
                    resources = resources,
                    errors = errors,
                    fieldName = name
                )
            }

            element.isJsonArray -> element.asJsonArray.forEach { value ->
                checkFixtureReferences(
                    element = value,
                    owner = owner,
                    resources = resources,
                    errors = errors,
                    fieldName = fieldName
                )
            }

            element.isJsonPrimitive && element.asJsonPrimitive.isString -> {
                val text = element.asString
                if (fieldName == "video_link" && text.isNotBlank() && !text.startsWith("android.resource://")) {
                    errors += "$owner: video_link 未使用本地视频：$text"
                }
                RESOURCE_URI.findAll(text).forEach { match ->
                    val resourcePath = "${match.groupValues[2]}/${match.groupValues[3]}"
                    if (match.groupValues[1] != "com.jiechengsheng.city" || resourcePath !in resources) {
                        errors += "$owner: ${match.value}"
                    }
                }
                ASSET_URI.findAll(text).forEach { match ->
                    if (!assetFile(match.value).isFile) errors += "$owner: ${match.value}"
                }
            }
        }
    }

    /** 去除页面查询与片段后，映射为测试可直接读取的 assets 文件。 */
    private fun assetFile(url: String): File = File(
        "src/main/assets", url.removePrefix(ASSET_PREFIX).substringBefore('?').substringBefore('#')
    )

    /** 构造满足 Retrofit 参数类型要求的最小样本，不读取任何账号或本机文件。 */
    private fun sampleArgument(type: Type): Any = when (type) {
        Int::class.javaPrimitiveType, Int::class.javaObjectType -> 1
        Boolean::class.javaPrimitiveType, Boolean::class.javaObjectType -> false
        Long::class.javaPrimitiveType, Long::class.javaObjectType -> 1L
        Double::class.javaPrimitiveType, Double::class.javaObjectType -> 1.0
        Float::class.javaPrimitiveType, Float::class.javaObjectType -> 1.0f
        String::class.java -> "1"
        RequestBody::class.java -> "local".toRequestBody("text/plain".toMediaType())
        MultipartBody.Part::class.java -> MultipartBody.Part.createFormData(
            "file", "local.txt", "local".toRequestBody("text/plain".toMediaType())
        )

        else -> when {
            type.typeName.startsWith("java.util.Map<") ->
                mapOf("file" to "local".toRequestBody("text/plain".toMediaType()))

            type.typeName.startsWith("java.util.List<") || type.typeName.startsWith("java.util.ArrayList<") ->
                Gson().fromJson<Any>("[]", type)

            else -> Gson().fromJson<Any>("{}", type)
        }
    }

    private companion object {
        /** 使用 value 属性声明相对路径的 Retrofit HTTP 注解。 */
        val HTTP_METHODS = setOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")

        /** Android 资源 URI 的包名、资源类型和资源名，排除 HTML/JSON 引号。 */
        val RESOURCE_URI = Regex("android\\.resource://([A-Za-z0-9_.]+)/([A-Za-z0-9_]+)/([A-Za-z0-9_]+)")

        /** WebView 随包资产的统一入口。 */
        const val ASSET_PREFIX = "file:///android_asset/"

        /** JSON 字符串或 HTML 中直接引用的本地网页资产。 */
        val ASSET_URI = Regex("file:///android_asset/[^\\s\"'<>]+")

        /** 随包页面的样式、脚本和媒体文件依赖。 */
        val HTML_DEPENDENCY = Regex("(?:src|href)=[\"']([^\"']+)[\"']")
    }
}
