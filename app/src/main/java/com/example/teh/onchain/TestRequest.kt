package com.example.teh.onchain

import com.reown.appkit.client.AppKit

fun test() {
    AppKit::class.java.methods.forEach { println(it.name) }
}
