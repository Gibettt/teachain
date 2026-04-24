package com.example.teh

import com.reown.appkit.client.Modal
import org.junit.Test
import java.io.File
import java.lang.reflect.Modifier

class TestAppKitCore {
    @Test
    fun analyzeAppKit() {
        val clazz = Modal.Model.SessionRequestResponse::class.java
        val sb = StringBuilder()
        for (m in clazz.declaredMethods) {
            sb.append("${Modifier.toString(m.modifiers)} ${m.returnType.name} ${m.name}(${m.parameterTypes.map{it.name}.joinToString()})\n")
        }
        File("/tmp/response_methods.txt").writeText(sb.toString())
    }
}
