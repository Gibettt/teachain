package com.example.teh

import org.junit.Test

import org.junit.Assert.*

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun dumpAppKit() {
        com.reown.appkit.client.AppKit::class.java.methods.forEach { 
            println("APPKIT_METHOD: ${it.name}") 
        }
    }
}