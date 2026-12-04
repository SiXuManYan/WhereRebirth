package com.jiechengsheng.city.api

import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 校验每份资产 JSON 都能按 Retrofit 方法声明的 JavaBean 解析。 */
class ValidateApiMocksTest {
    /** 覆盖全部方法、响应外层和 Bean 类型，缺失或空成功响应都要明确报错。 */
    @Test
    fun fixturesMatchDeclaredBeans() {
        val gson = Gson()
        val errors = mutableListOf<String>()
        RetrofitApi::class.java.declaredMethods.forEach { method ->
            val file = File("src/main/assets/mock/api/${MockJsonFactory.apiKey(method)}.json")
            if (!file.isFile) {
                errors += "missing ${file.name}"
                return@forEach
            }
            val type = MockJsonFactory.responseWrapperType(method.genericReturnType) ?: return@forEach
            try {
                val json = file.readText(Charsets.UTF_8)
                assertTrue(
                    "Invalid response envelope: ${file.name}",
                    MockJsonFactory.isCompatible(json, method.genericReturnType)
                )
                gson.fromJson<Any>(json, type)
            } catch (e: Exception) {
                errors += "${file.name}: ${e.message}"
            }
        }
        assertTrue("Invalid mock fixtures:\n" + errors.joinToString("\n"), errors.isEmpty())
    }

    /** 索引必须准确记录当前的所有方法、重载文件名和返回类型。 */
    @Test
    fun indexMatchesAllApiMethods() {
        val index = JsonParser.parseString(File("src/main/assets/mock/api/_index.json").readText()).asJsonArray
        val actual = index.associate { entry ->
            val row = entry.asJsonObject
            row["file"].asString to (row["method"].asString to row["returnType"].asString)
        }
        val expected = RetrofitApi::class.java.declaredMethods.associate { method ->
            "${MockJsonFactory.apiKey(method)}.json" to (method.name to method.genericReturnType.typeName)
        }
        org.junit.Assert.assertEquals("Index contains duplicate files", actual.size, index.size())
        org.junit.Assert.assertEquals(expected, actual)
    }

    /** 只在内存中生成兜底数据，验证缺失资产时的解析路径，不改写手工 JSON。 */
    @Test
    fun generatedFallbacksMatchDeclaredBeans() {
        RetrofitApi::class.java.declaredMethods.forEach { method ->
            val key = MockJsonFactory.apiKey(method)
            val json = MockJsonFactory.responseJson(returnType = method.genericReturnType, path = key)
            assertTrue("Invalid generated fallback: $key", MockJsonFactory.isCompatible(json, method.genericReturnType))
        }
    }
}
