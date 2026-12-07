package com.example.gpic.model

sealed interface LocationState {
    data object Loading : LocationState

    data class Available(
        val lat: Double,
        val lng: Double,
        val accuracy: Float,
        val time: Long
    ) : LocationState

    data class Unavailable(val reason: String) : LocationState
}
