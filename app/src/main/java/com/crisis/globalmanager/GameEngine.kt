package com.crisis.globalmanager

import kotlin.random.Random

class GameEngine(
    private val world: World,
    val policies: List<Policy>,
    private val events: List<GameEvent>
) {
    private val random = Random.Default
    
    fun applyPolicy(policy: Policy, region: Region): Boolean {
        if (world.funds < policy.cost) return false
        
        world.funds -= policy.cost
        applyImpacts(policy.impacts, region)
        return true
    }
    
    fun triggerRandomEvent(): GameEvent? {
        if (events.isEmpty() || random.nextDouble() > 0.5) return null
        
        val event = events.random()
        world.regions.forEach { region ->
            applyImpacts(event.impacts, region)
        }
        return event
    }
    
    private fun applyImpacts(impacts: Map<String, Double>, region: Region) {
        impacts.forEach { (attr, value) ->
            when (attr) {
                "economy" -> region.economy = region.clamp(region.economy + value)
                "environment" -> region.environment = region.clamp(region.environment + value)
                "health" -> region.health = region.clamp(region.health + value)
                "stability" -> region.stability = region.clamp(region.stability + value)
                "emissionsFactor" -> region.emissionsFactor = (region.emissionsFactor + value).coerceIn(0.0, 1.0)
            }
        }
    }
    
    fun advanceYear() {
        val totalEmissions = world.regions.sumOf { 
            it.emissionsFactor * it.economy * it.population / 1000.0 
        }
        
        val co2Change = (totalEmissions / 100.0) - (world.globalCO2 - 350) * 0.01
        world.globalCO2 += co2Change
        
        world.regions.forEach { region ->
            val envLoss = (world.globalCO2 - 350) * 0.05
            region.environment = region.clamp(region.environment - envLoss)
        }
        
        world.funds += 20.0
        world.nextYear()
    }
}
