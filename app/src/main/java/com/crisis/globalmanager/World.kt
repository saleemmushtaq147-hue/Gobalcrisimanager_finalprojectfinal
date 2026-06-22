package com.crisis.globalmanager

class World {
    val regions = mutableListOf<Region>()
    var year = 2024
    var globalCO2 = 400.0
    var funds = 100.0
    
    fun addRegion(region: Region) {
        regions.add(region)
    }
    
    fun nextYear() {
        year++
    }
}
