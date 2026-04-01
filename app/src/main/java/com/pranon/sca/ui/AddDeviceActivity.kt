package com.pranon.sca.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.thingclips.smart.android.ble.api.ScanDeviceBean
import com.pranon.sca.R
import com.pranon.sca.constants.AppConstants
import com.pranon.sca.databinding.ActivityAddDeviceBinding
import com.pranon.sca.databinding.ItemScannedDeviceBinding
import com.pranon.sca.util.PermissionHelper
import com.pranon.sca.viewmodel.AddDeviceViewModel
import com.pranon.sca.viewmodel.PairingState

/**
 * Activity for the add device flow: individual selection, Wi-Fi config, BLE scan, and pairing.
 * NOTE: BLE scanning requires a physical Android device. It will not work on emulators.
 */
class AddDeviceActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "AddDeviceActivity"
    }

    private lateinit var binding: ActivityAddDeviceBinding
    private val viewModel: AddDeviceViewModel by viewModels()
    private var homeId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddDeviceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        homeId = intent.getLongExtra("HOME_ID", -1L)
        Log.d(TAG, "Opened with homeId: $homeId")

        setupIndividualSpinner()
        setupWifiPreFill()
        setupScanList()
        setupObservers()
        setupListeners()
    }

    private fun setupIndividualSpinner() {
        val prompt = getString(R.string.spinner_prompt)
        val items = mutableListOf(prompt)
        items.addAll(AppConstants.INDIVIDUALS)

        val adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items) {
            override fun isEnabled(position: Int): Boolean = position != 0
            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getDropDownView(position, convertView, parent) as TextView
                view.setTextColor(if (position == 0) android.graphics.Color.GRAY else android.graphics.Color.BLACK)
                return view
            }
        }
        
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerIndividual.adapter = adapter
        
        binding.spinnerIndividual.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position > 0) {
                    viewModel.onIndividualSelected(items[position])
                } else {
                    viewModel.onIndividualSelected(null)
                }
                updatePairButtonState()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupWifiPreFill() {
        try {
            val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val ssid = wifiManager.connectionInfo?.ssid?.replace("\"", "")
            Log.d(TAG, "Retrieved SSID: $ssid")
            if (ssid != null && ssid != "<unknown ssid>") {
                binding.etSsid.setText(ssid)
            } else if (ssid == "<unknown ssid>") {
                Log.w(TAG, "SSID is <unknown ssid>. This usually means Location permission or Location service is missing.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error pre-filling Wi-Fi: ${e.message}")
        }
    }

    private fun setupScanList() {
        binding.rvScannedDevices.layoutManager = LinearLayoutManager(this)
        val adapter = ScannedDevicesAdapter { device ->
            viewModel.selectDevice(device)
            updatePairButtonState()
        }
        binding.rvScannedDevices.adapter = adapter

        viewModel.scannedDevices.observe(this) { devices ->
            adapter.submitList(devices)
            binding.rvScannedDevices.visibility = if (devices.isNotEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun setupObservers() {
        viewModel.pairingState.observe(this) { state ->
            handleStateChange(state)
        }

        viewModel.individualWarning.observe(this) { hasWarning ->
            binding.tvIndividualWarning.visibility = if (hasWarning) View.VISIBLE else View.GONE
        }

        viewModel.errorMessage.observe(this) { msg ->
            msg?.let { Snackbar.make(binding.root, it, Snackbar.LENGTH_LONG).show() }
        }

        viewModel.progressMessage.observe(this) { msg ->
            msg?.let {
                binding.tvPairingStatus.visibility = View.VISIBLE
                binding.tvPairingStatus.text = it
                Log.d(TAG, "Progress: $it")
            }
        }
        
        viewModel.selectedDevice.observe(this) { updatePairButtonState() }
        
        viewModel.isSessionReady.observe(this) { updatePairButtonState() }
    }

    private fun setupListeners() {
        binding.btnScan.setOnClickListener {
            checkPermissionsAndStartScan()
        }

        // Add text watchers to update button state when user types manually
        val textWatcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updatePairButtonState()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        }
        binding.etSsid.addTextChangedListener(textWatcher)
        binding.etPassword.addTextChangedListener(textWatcher)

        binding.btnPair.setOnClickListener {
            viewModel.wifiSsid.value = binding.etSsid.text.toString()
            viewModel.wifiPassword.value = binding.etPassword.text.toString()
            viewModel.startPairing()
        }

        binding.btnAddAnother.setOnClickListener {
            viewModel.resetState()
            binding.spinnerIndividual.setSelection(0)
            binding.etSsid.text?.clear()
            binding.etPassword.text?.clear()
            setupWifiPreFill()
        }

        binding.btnGoToList.setOnClickListener {
            startActivity(Intent(this, ConfiguredDevicesActivity::class.java))
            finish()
        }
    }

    private fun checkPermissionsAndStartScan() {
        if (!PermissionHelper.hasBluetoothPermissions(this)) {
            Log.d(TAG, "Requesting permissions...")
            PermissionHelper.requestBluetoothPermissions(this)
            return
        }

        if (!PermissionHelper.isBluetoothEnabled(this)) {
            Log.w(TAG, "Bluetooth is disabled.")
            Snackbar.make(binding.root, getString(R.string.msg_enable_bluetooth), Snackbar.LENGTH_LONG).show()
            return
        }

        if (!PermissionHelper.isLocationEnabled(this)) {
            Log.w(TAG, "Location is disabled. This will likely prevent BLE scan results on many devices.")
            Snackbar.make(binding.root, "Please enable Location services to scan for devices.", Snackbar.LENGTH_LONG).show()
        }

        Log.d(TAG, "Starting BLE scan...")
        viewModel.startScan()
    }

    private fun handleStateChange(state: PairingState) {
        binding.progressScan.visibility = View.GONE
        binding.tvScanStatus.visibility = View.GONE
        binding.progressPairing.visibility = View.GONE
        binding.tvPairingStatus.visibility = View.GONE
        binding.layoutSuccess.visibility = View.GONE
        binding.layoutInputs.visibility = View.VISIBLE

        when (state) {
            PairingState.SCANNING -> {
                binding.progressScan.visibility = View.VISIBLE
                binding.tvScanStatus.visibility = View.VISIBLE
                binding.btnScan.isEnabled = false
            }
            PairingState.SCAN_COMPLETE -> {
                binding.btnScan.isEnabled = true
                updatePairButtonState()
            }
            PairingState.PAIRING -> {
                binding.progressPairing.visibility = View.VISIBLE
                binding.tvPairingStatus.visibility = View.VISIBLE
                binding.btnPair.isEnabled = false
                disableInputs(true)
            }
            PairingState.SUCCESS -> {
                binding.layoutSuccess.visibility = View.VISIBLE
                binding.layoutInputs.visibility = View.GONE
                binding.tvSuccessDetail.text = getString(R.string.msg_success_detail, viewModel.selectedIndividual.value)
            }
            PairingState.FAILED -> {
                updatePairButtonState()
                disableInputs(false)
            }
            PairingState.IDLE -> {
                disableInputs(false)
                binding.btnScan.isEnabled = true
                updatePairButtonState()
                binding.rvScannedDevices.visibility = View.GONE
            }
        }
    }

    private fun disableInputs(disable: Boolean) {
        binding.spinnerIndividual.isEnabled = !disable
        binding.etSsid.isEnabled = !disable
        binding.etPassword.isEnabled = !disable
        binding.btnScan.isEnabled = !disable
    }

    private fun updatePairButtonState() {
        val hasIndividual = viewModel.selectedIndividual.value != null
        val hasDevice = viewModel.selectedDevice.value != null
        val ssid = binding.etSsid.text?.toString()?.trim() ?: ""
        val password = binding.etPassword.text?.toString()?.trim() ?: ""
        val ssidNotEmpty = ssid.isNotEmpty()
        val passwordNotEmpty = password.isNotEmpty()
        
        val canPair = hasIndividual && hasDevice && ssidNotEmpty && passwordNotEmpty && 
                     viewModel.pairingState.value != PairingState.PAIRING
        
        binding.btnPair.isEnabled = canPair
        
        if (canPair) {
            Log.d(TAG, "Pairing button ENABLED (Device: ${viewModel.selectedDevice.value?.uuid}, SSID: $ssid)")
        } else {
            Log.d(TAG, "Pairing button DISABLED (Individual: $hasIndividual, Device: $hasDevice, SSID: $ssidNotEmpty, Pwd: $passwordNotEmpty)")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PermissionHelper.REQUEST_CODE_BLE_PERMISSIONS) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                checkPermissionsAndStartScan()
            } else {
                Snackbar.make(binding.root, getString(R.string.msg_permissions_required), Snackbar.LENGTH_LONG).show()
            }
        }
    }
}

class ScannedDevicesAdapter(private val onSelected: (ScanDeviceBean) -> Unit) : RecyclerView.Adapter<ScannedDevicesAdapter.ViewHolder>() {
    private var devices: List<ScanDeviceBean> = emptyList()
    private var selectedPosition = -1

    fun submitList(newDevices: List<ScanDeviceBean>) {
        devices = newDevices
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemScannedDeviceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val device = devices[position]
        holder.bind(device, position == selectedPosition)
        holder.itemView.setOnClickListener {
            val prev = selectedPosition
            selectedPosition = holder.adapterPosition
            notifyItemChanged(prev)
            notifyItemChanged(selectedPosition)
            onSelected(device)
        }
    }

    override fun getItemCount(): Int = devices.size

    class ViewHolder(private val binding: ItemScannedDeviceBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(device: ScanDeviceBean, isSelected: Boolean) {
            binding.tvDeviceUuid.text = "UUID: ${device.uuid.take(12)}..."
            binding.tvDeviceType.text = "Type: ${device.configType ?: "BLE"}"
            binding.rbSelect.isChecked = isSelected
        }
    }
}
