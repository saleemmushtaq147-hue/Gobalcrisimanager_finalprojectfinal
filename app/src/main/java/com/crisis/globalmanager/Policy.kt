package com.crisis.globalmanager

data class Policy(
    val name: String,
    val description: String,
    val cost: Double,
    val impacts: Map<String, Double>
)
