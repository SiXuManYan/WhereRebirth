package com.jiechengsheng.city.api

import android.content.Context
import android.util.Log
import java.io.IOException
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * 本地 Mock 拦截器：按 Retrofit 方法名读取 `assets/mock/api/<method>.json`。
 * 资产缺失或无法按方法声明的 JavaBean 解析时，使用 [MockJsonFactory] 生成兜底响应，
 * 保证旧接口在服务器停用后仍能走完整的 Retrofit/RxJava 链路。
 *
 * @param context 用于读取应用内置资产。
 */
class LocalMockInterceptor(context: Context) : Interceptor {
    /** 使用应用 Context 的资产，避免持有页面。 */
    private val assets = context.applicationContext.assets

    /** 统一处理查询参数与列表、详情的数据关联。 */
    private val responses = LocalMockResponses { key -> readAsset("mock/api/$key.json") }

    /** 资产在安装包内不会变化，缓存读取结果避免每次请求重复 IO。 */
    private val assetCache = HashMap<String, String?>()

    /** 在应用拦截器直接返回响应，不进入 DNS、连接或上传阶段。 */
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val result = responses.response(request)
        Log.d("LocalMock", "${request.method} ${request.url.encodedPath} -> ${result.source}")
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("LOCAL_MOCK")
            .body(result.json.toResponseBody(JSON))
            .build()
    }

    /** 读取失败交给统一生成兜底；不吞掉 JSON 以外的编程错误。 */
    private fun readAsset(path: String): String? {
        if (assetCache.containsKey(path)) {
            return assetCache[path]
        }
        val content = try {
            assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: IOException) {
            null
        }
        assetCache[path] = content
        return content
    }

    private companion object {
        /** Retrofit Gson 转换器使用的响应格式。 */
        val JSON: MediaType = "application/json; charset=utf-8".toMediaType()
    }
}
