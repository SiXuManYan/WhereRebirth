package com.jiechengsheng.city.api

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import com.google.gson.JsonParser

/** 仅在显式启用 generateApiMocks 时，按声明的 JavaBean 重新生成全部资产。 */
class GenerateApiMocksTest {
    /** 普通单元测试跳过写入，防止覆盖作者精修的本地演示数据。 */
    @Test
    fun generateAllApiJson() {
        assumeTrue(
            "Use -PgenerateApiMocks=true to overwrite fixtures",
            System.getProperty("generateApiMocks") == "true"
        )
        val output = File("src/main/assets/mock/api").apply { mkdirs() }
        val methods =
            RetrofitApi::class.java.declaredMethods.sortedWith(compareBy({ it.name }, { it.toGenericString() }))
        methods.forEach { method ->
            val key = MockJsonFactory.apiKey(method)
            File(output, "$key.json")
                .writeText(MockJsonFactory.responseJson(method.genericReturnType, key), Charsets.UTF_8)
        }
        File(output, "_index.json").writeText(
            methods.joinToString(prefix = "[\n", postfix = "\n]\n", separator = ",\n") {
                "  {\"method\":\"${it.name}\",\"file\":\"${MockJsonFactory.apiKey(it)}.json\",\"returnType\":\"${
                    it.genericReturnType.typeName.replace(
                        "\\",
                        "\\\\"
                    ).replace("\"", "\\\"")
                }\"}"
            },
            Charsets.UTF_8
        )
        assertTrue("Expected all Retrofit API methods to be generated", methods.size >= 275)
        assertTrue(File(output, "_index.json").isFile)
        output.listFiles { file -> file.extension == "json" }!!.forEach {
            JsonParser().parse(it.readText(Charsets.UTF_8))
        }
    }
}
