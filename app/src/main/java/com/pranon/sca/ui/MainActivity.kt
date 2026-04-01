package com.pranon.sca.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.pranon.sca.R
import com.pranon.sca.databinding.ActivityMainBinding
import com.pranon.sca.viewmodel.MainViewModel

/**
 * Landing page of the application.
 * Ensures Tuya SDK is initialized and logged in before allowing device management.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set logo
        binding.ivLogo.setImageResource(R.drawable.ic_toothbrush)

        setupObservers()
        setupListeners()

        // Start initialization if not already done
        viewModel.initialize()
    }

    private fun setupObservers() {
        viewModel.isInitialized.observe(this) { isInitialized ->
            if (isInitialized) {
                binding.progressInit.visibility = View.GONE
                binding.btnConfiguredDevices.isEnabled = true
                binding.btnAddDevice.isEnabled = true
            } else {
                binding.progressInit.visibility = View.VISIBLE
                binding.btnConfiguredDevices.isEnabled = false
                binding.btnAddDevice.isEnabled = false
            }
        }

        viewModel.errorMessage.observe(this) { error ->
            error?.let {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setupListeners() {
        binding.btnConfiguredDevices.setOnClickListener {
            startActivity(Intent(this, ConfiguredDevicesActivity::class.java))
        }

        binding.btnAddDevice.setOnClickListener {
            val intent = Intent(this, AddDeviceActivity::class.java)
            // Pass the current homeId to the add device flow
            intent.putExtra("HOME_ID", viewModel.getHomeId())
            startActivity(intent)
        }
    }
}
