package com.crisis.globalmanager

data class Region(
    val name: String,
    var economy: Double,
    var environment: Double,
    var health: Double,
    var stability: Double,
    var emissionsFactor: Double,
    val population: Double
) {
    fun clamp(value: Double): Double = value.coerceIn(0.0, 100.0)
    
    override fun toString(): String {
        return "$name: Eco=%.1f Env=%.1f Health=%.1f Stab=%.1f".format(
            economy, environment, health, stability
        )
    }
}
