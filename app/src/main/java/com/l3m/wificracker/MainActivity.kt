package com.l3m.wificracker

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var wifiManager: WifiManager
    private lateinit var listView: ListView
    private lateinit var logView: TextView
    private lateinit var startBtn: Button
    private lateinit var stopBtn: Button
    private lateinit var statusView: TextView

    private val networks = mutableListOf<Pair<String, String>>()
    private var selectedSsid: String? = null
    private var selectedBssid: String? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == CrackService.ACTION_LOG) {
                val line = intent.getStringExtra(CrackService.EXTRA_LINE) ?: return
                logView.append("$line\n")
                val scroll = (logView.parent as ScrollView)
                scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
            }
            if (intent?.action == CrackService.ACTION_STATUS) {
                statusView.text = intent.getStringExtra(CrackService.EXTRA_STATUS) ?: ""
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        listView = findViewById(R.id.netList)
        logView = findViewById(R.id.logView)
        startBtn = findViewById(R.id.startBtn)
        stopBtn = findViewById(R.id.stopBtn)
        statusView = findViewById(R.id.statusView)

        requestPerms()
        refreshNetworks()

        listView.setOnItemClickListener { _, _, pos, _ ->
            selectedSsid = networks[pos].first
            selectedBssid = networks[pos].second
            Toast.makeText(this, "Выбрано: $selectedSsid", Toast.LENGTH_SHORT).show()
        }

        startBtn.setOnClickListener {
            if (selectedSsid == null) {
                Toast.makeText(this, "Сначала выбери сеть", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intent = Intent(this, CrackService::class.java).apply {
                action = CrackService.ACTION_START
                putExtra(CrackService.EXTRA_SSID, selectedSsid)
                putExtra(CrackService.EXTRA_BSSID, selectedBssid)
            }
            ContextCompat.startForegroundService(this, intent)
            logView.text = ""
            Toast.makeText(this, "Штурм начат", Toast.LENGTH_SHORT).show()
        }

        stopBtn.setOnClickListener {
            val intent = Intent(this, CrackService::class.java).apply {
                action = CrackService.ACTION_STOP
            }
            startService(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter().apply {
            addAction(CrackService.ACTION_LOG)
            addAction(CrackService.ACTION_STATUS)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(receiver)
    }

    private fun requestPerms() {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.NEARBY_WIFI_DEVICES)
                != PackageManager.PERMISSION_GRANTED) perms.add(Manifest.permission.NEARBY_WIFI_DEVICES)
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) perms.add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (perms.isNotEmpty()) ActivityCompat.requestPermissions(this, perms.toTypedArray(), 42)
    }

    private fun refreshNetworks() {
        networks.clear()
        @Suppress("DEPRECATION")
        val results = wifiManager.scanResults
        for (r in results) {
            if (r.SSID.isNullOrBlank()) continue
            networks.add(r.SSID to r.BSSID)
        }
        networks.sortBy { it.first }
        val labels = networks.map { "${it.first}  [${it.second}]" }
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        if (networks.isEmpty()) {
            statusView.text = "Сетей нет — включи Wi-Fi и нажми ещё раз (тап по статусу = refresh)"
            statusView.setOnClickListener { wifiManager.startScan(); refreshNetworks() }
        }
    }
}
