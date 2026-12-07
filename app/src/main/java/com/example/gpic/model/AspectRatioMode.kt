package com.example.gpic.model

enum class AspectRatioMode(val label: String) {
    FULL("Full"),
    RATIO_4_3("4:3"),
    RATIO_16_9("16:9"),
    RATIO_1_1("1:1");

    fun next(): AspectRatioMode {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }
}
