package com.example.teh

import com.reown.appkit.client.models.request.SentRequestResult
import org.junit.Test
import java.io.File
import java.lang.reflect.Modifier

class TestRequest {
    @Test
    fun analyzeSentRequestResult() {
        val clazz = SentRequestResult::class.java
        val sb = StringBuilder()
        sb.append("--- Fields of SentRequestResult ---\n")
        for (f in clazz.declaredFields) {
            sb.append("${Modifier.toString(f.modifiers)} ${f.type.simpleName} ${f.name}\n")
        }
        sb.append("\n--- Methods of SentRequestResult ---\n")
        for (m in clazz.declaredMethods) {
            sb.append("${Modifier.toString(m.modifiers)} ${m.returnType.simpleName} ${m.name}(...)\n")
        }
        File("/tmp/test_output.txt").writeText(sb.toString())
    }
}
