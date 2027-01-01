package com.io.aaos.vehicle.dashboard.data.car.probe

import android.app.Activity
import android.car.Car
import android.car.hardware.property.CarPropertyManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.io.aaos.vehicle.dashboard.data.car.R
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** 各プロパティを実際に読めるかを調べる、開発専用の画面。 */
class PropertyProbeActivity : Activity() {
    private lateinit var executor: ExecutorService
    private lateinit var output: TextView
    private var car: Car? = null
    private var manager: CarPropertyManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        executor = Executors.newSingleThreadExecutor()
        setContentView(createContent())
        car = Car.createCar(this, null, Car.CAR_WAIT_TIMEOUT_DO_NOT_WAIT) { connected, ready ->
            if (ready) {
                manager = connected.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager
                reload()
            } else {
                manager = null
                output.setText(R.string.probe_disconnected)
            }
        }
    }

    // 走行制限でボタンを押せないときも、開き直すだけで読み直せるようにする
    override fun onStart() {
        super.onStart()
        reload()
    }

    override fun onDestroy() {
        manager = null
        car?.disconnect()
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun createContent(): LinearLayout {
        output = TextView(this).apply {
            setText(R.string.probe_connecting)
            setTextIsSelectable(true)
        }
        val reloadButton = Button(this).apply {
            setText(R.string.probe_reload)
            setOnClickListener { reload() }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            addView(reloadButton)
            addView(ScrollView(context).apply { addView(output) })
        }
    }

    private fun reload() {
        val current = manager ?: return
        output.setText(R.string.probe_reading)
        executor.execute {
            Log.i(TAG, "--- API ${Build.VERSION.SDK_INT}, ${Build.PRODUCT}, ${Build.SUPPORTED_ABIS.first()}")
            val lines = probeTargets.map { target ->
                probe(this, current, target).toString().also { Log.i(TAG, it) }
            }
            runOnUiThread { output.text = lines.joinToString("\n\n") }
        }
    }

    private companion object {
        const val TAG = "PropertyProbe"
    }
}
