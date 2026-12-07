package com.example.gpic.model

enum class FlashMode {
    OFF,
    ON,
    AUTO,
    FILL;

    fun next(): FlashMode {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }
}
