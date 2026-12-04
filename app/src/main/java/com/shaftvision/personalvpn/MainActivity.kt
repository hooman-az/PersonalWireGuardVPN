package com.shaftvision.personalvpn

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var backend: GoBackend
    private lateinit var status: TextView
    private lateinit var connectButton: Button
    private var config: Config? = null
    private var isConnected = false
    private var pendingConnect = false

    private val tunnel = object : Tunnel {
        override fun getName() = "PersonalVPN"
        override fun onStateChange(newState: Tunnel.State) {
            runOnUiThread {
                isConnected = newState == Tunnel.State.UP
                status.text = if (isConnected) "Connected" else "Disconnected"
                connectButton.text = if (isConnected) "Disconnect" else "Connect"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        backend = GoBackend(this)

        status = TextView(this).apply {
            text = "No WireGuard profile selected"
            textSize = 18f
            gravity = Gravity.CENTER
        }

        val chooseButton = Button(this).apply {
            text = "Import .conf profile"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
                startActivityForResult(intent, PICK_CONFIG)
            }
        }

        connectButton = Button(this).apply {
            text = "Connect"
            isEnabled = false
            setOnClickListener { toggleTunnel() }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            addView(status, LinearLayout.LayoutParams(-1, 100))
            addView(chooseButton, LinearLayout.LayoutParams(-1, 64))
            addView(connectButton, LinearLayout.LayoutParams(-1, 64))
        }
        setContentView(layout)
    }

    private fun toggleTunnel() {
        val selected = config
        if (selected == null) {
            Toast.makeText(this, "Import a .conf profile first", Toast.LENGTH_SHORT).show()
            return
        }
        if (!isConnected) {
            val permissionIntent = VpnService.prepare(this)
            if (permissionIntent != null) {
                pendingConnect = true
                startActivityForResult(permissionIntent, VPN_PERMISSION)
            } else {
                setTunnel(Tunnel.State.UP)
            }
        } else {
            setTunnel(Tunnel.State.DOWN)
        }
    }

    private fun setTunnel(state: Tunnel.State) {
        val selected = config ?: return
        connectButton.isEnabled = false
        executor.execute {
            try {
                backend.setState(tunnel, state, if (state == Tunnel.State.UP) selected else null)
                runOnUiThread { connectButton.isEnabled = true }
            } catch (e: Exception) {
                runOnUiThread {
                    connectButton.isEnabled = true
                    status.text = "Connection failed"
                    Toast.makeText(this, e.message ?: "VPN error", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_CONFIG && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.openInputStream(uri).use { stream ->
                    config = Config.parse(requireNotNull(stream))
                }
                status.text = "WireGuard profile loaded"
                connectButton.isEnabled = true
            } catch (e: Exception) {
                status.text = "Invalid profile"
                Toast.makeText(this, e.message ?: "Invalid configuration", Toast.LENGTH_LONG).show()
            }
        } else if (requestCode == VPN_PERMISSION) {
            if (resultCode == RESULT_OK && pendingConnect) setTunnel(Tunnel.State.UP)
            pendingConnect = false
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    companion object {
        private const val PICK_CONFIG = 10
        private const val VPN_PERMISSION = 11
    }
}
