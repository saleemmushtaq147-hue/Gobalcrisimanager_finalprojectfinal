package com.crisis.globalmanager

import android.content.Context
import com.lab.globalcrisismanager.R
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Vibrator
import android.view.ViewGroup
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {
    
    private lateinit var world: World
    private lateinit var engine: GameEngine
    private val eventLog = mutableListOf<String>()
    
    private lateinit var yearText: TextView
    private lateinit var fundsText: TextView
    private lateinit var co2Text: TextView
    private lateinit var regionListView: ListView
    private lateinit var eventListView: ListView
    private lateinit var policyContainer: LinearLayout
    
    private var selectedRegion: Region? = null
    
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var lastShakeTime = 0L
    private val shakeThreshold = 15.0f
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        
        initViews()
        initGame()
        setupShakeDetection()
        updateUI()
    }
    
    private fun initViews() {
        yearText = findViewById(R.id.yearText)
        fundsText = findViewById(R.id.fundsText)
        co2Text = findViewById(R.id.co2Text)
        regionListView = findViewById(R.id.regionList)
        eventListView = findViewById(R.id.eventList)
        policyContainer = findViewById(R.id.policyContainer)
        
        regionListView.setOnItemClickListener { _, _, position, _ ->
            selectedRegion = world.regions[position]
            Toast.makeText(this, "Selected: ${selectedRegion?.name}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun initGame() {
        world = World()
        world.addRegion(Region("North America", 80.0, 60.0, 75.0, 70.0, 0.8, 500.0))
        world.addRegion(Region("Europe", 75.0, 70.0, 80.0, 75.0, 0.6, 400.0))
        world.addRegion(Region("Asia", 65.0, 40.0, 60.0, 55.0, 0.9, 4000.0))
        world.addRegion(Region("Africa", 30.0, 50.0, 40.0, 40.0, 0.7, 1200.0))
        
        val policies = listOf(
            Policy(
                "Green Investment",
                "Subsidize renewable energy",
                30.0,
                mapOf("emissionsFactor" to -0.1, "environment" to 10.0, "economy" to -2.0)
            ),
            Policy(
                "Vaccination Drive",
                "Fund vaccines globally",
                20.0,
                mapOf("health" to 15.0, "stability" to 5.0)
            ),
            Policy(
                "Trade Agreement",
                "Promote free trade",
                10.0,
                mapOf("economy" to 15.0, "emissionsFactor" to 0.05, "stability" to -3.0)
            ),
            Policy(
                "Conflict Mediation",
                "Diplomatic peace efforts",
                25.0,
                mapOf("stability" to 12.0, "economy" to -2.0)
            ),
            Policy(
                "Healthcare Reform",
                "Improve public health systems",
                35.0,
                mapOf("health" to 20.0, "economy" to -5.0, "stability" to 8.0)
            )
        )
        
        val events = listOf(
            GameEvent(
                "Pandemic Outbreak",
                "A new virus spreads globally",
                mapOf("health" to -20.0, "stability" to -10.0, "economy" to -8.0)
            ),
            GameEvent(
                "Extreme Weather",
                "Floods and droughts hit multiple regions",
                mapOf("environment" to -15.0, "economy" to -10.0, "stability" to -5.0)
            ),
            GameEvent(
                "Tech Boom",
                "Innovation accelerates economic growth",
                mapOf("economy" to 20.0, "emissionsFactor" to 0.02, "environment" to -2.0)
            ),
            GameEvent(
                "Social Unrest",
                "Protests erupt across regions",
                mapOf("stability" to -15.0, "economy" to -5.0)
            )
        )
        
        engine = GameEngine(world, policies, events)
        
        createPolicyButtons(policies)
    }
    
    private fun createPolicyButtons(policies: List<Policy>) {
        policies.forEach { policy ->
            val button = Button(this).apply {
                text = getString(R.string.policy_label, policy.name, policy.cost.toInt())
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setOnClickListener { onPolicyClick(policy) }
                setPadding(16, 16, 16, 16)
            }
            policyContainer.addView(button)
        }
        
        val nextYearButton = Button(this).apply {
            text = getString(R.string.next_year)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { processTurn(null, null) }
            setPadding(16, 16, 16, 16)
            setBackgroundColor(resources.getColor(R.color.accent, null))
        }
        policyContainer.addView(nextYearButton)
    }
    
    private fun onPolicyClick(policy: Policy) {
        if (selectedRegion == null) {
            Toast.makeText(this, getString(R.string.select_region), Toast.LENGTH_SHORT).show()
            return
        }
        processTurn(policy, selectedRegion)
    }
    
    private fun processTurn(policy: Policy?, region: Region?) {
        val event = engine.triggerRandomEvent()
        event?.let {
            val eventMsg = "⚠️ EVENT: ${it.name} - ${it.description}"
            eventLog.add(0, eventMsg)
            if (eventLog.size > 20) eventLog.removeAt(eventLog.size - 1)
        }
        
        if (policy != null && region != null) {
            val success = engine.applyPolicy(policy, region)
            val msg = if (success) {
                getString(R.string.policy_applied, policy.name, region.name)
            } else {
                getString(R.string.insufficient_funds)
            }
            eventLog.add(0, msg)
        }
        
        engine.advanceYear()
        updateUI()
        checkGameOver()
    }
    
    private fun updateUI() {
        yearText.text = getString(R.string.year, world.year)
        fundsText.text = getString(R.string.funds, world.funds)
        co2Text.text = getString(R.string.co2, world.globalCO2)
        
        val regionAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            world.regions.map { it.toString() }
        )
        regionListView.adapter = regionAdapter
        
        val eventAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            eventLog
        )
        eventListView.adapter = eventAdapter
    }
    
    private fun checkGameOver() {
        if (world.globalCO2 > 550) {
            showGameOver(getString(R.string.climate_collapse))
        }
    }
    
    private fun showGameOver(reason: String) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.game_over))
            .setMessage(reason)
            .setPositiveButton("OK") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }
    
    private fun setupShakeDetection() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }
    
    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }
    
    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }
    
    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            val x = it.values[0]
            val y = it.values[1]
            val z = it.values[2]
            
            val acceleration = sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH
            
            if (acceleration > shakeThreshold) {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastShakeTime > 1000) {
                    lastShakeTime = currentTime
                    onShakeDetected()
                }
            }
        }
    }
    
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    
    private fun onShakeDetected() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        vibrator.vibrate(200)
        
        Toast.makeText(this, "🌍 Crisis Alert! Shake detected!", Toast.LENGTH_SHORT).show()
        
        val randomEvent = GameEvent(
            "Shake Crisis",
            "Emergency situation triggered by shake!",
            mapOf("stability" to -5.0, "economy" to -3.0)
        )
        
        world.regions.forEach { region ->
            region.stability = region.clamp(region.stability - 5.0)
        }
        
        eventLog.add(0, "⚡ SHAKE ALERT: Emergency crisis triggered!")
        updateUI()
    }
}
