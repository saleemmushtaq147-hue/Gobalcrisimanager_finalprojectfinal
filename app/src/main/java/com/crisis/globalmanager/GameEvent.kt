package com.crisis.globalmanager

data class GameEvent(
    val name: String,
    val description: String,
    val impacts: Map<String, Double>
)
