package com.pranon.sca.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.pranon.sca.R
import com.pranon.sca.data.db.DeviceAssignment
import com.pranon.sca.databinding.ActivityConfiguredDevicesBinding
import com.pranon.sca.databinding.ItemConfiguredDeviceBinding
import com.pranon.sca.viewmodel.ConfiguredDevicesViewModel
import java.text.SimpleDateFormat
import java.util.*

/**
 * Lists all active device assignments and allows revoking them.
 */
class ConfiguredDevicesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConfiguredDevicesBinding
    private val viewModel: ConfiguredDevicesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConfiguredDevicesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupObservers()
    }

    private fun setupToolbar() {
        // Since we use NoActionBar theme, we use the TextView as header or could add a Toolbar
        // For this demo, the XML has a tvHeader.
    }

    private fun setupRecyclerView() {
        val adapter = ConfiguredDevicesAdapter { assignment ->
            showRevokeConfirmation(assignment)
        }
        binding.rvDevices.layoutManager = LinearLayoutManager(this)
        binding.rvDevices.adapter = adapter

        viewModel.devices.observe(this) { devices ->
            adapter.submitList(devices)
            binding.layoutEmpty.visibility = if (devices.isEmpty()) View.VISIBLE else View.GONE
            binding.rvDevices.visibility = if (devices.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun setupObservers() {
        viewModel.revokeResult.observe(this) { result ->
            result?.let {
                val message = if (it.success) {
                    getString(R.string.msg_revoke_success, it.individualName) + " (${it.method})"
                } else {
                    "Failed to revoke: ${it.error}"
                }
                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                viewModel.clearRevokeResult()
            }
        }
    }

    private fun showRevokeConfirmation(assignment: DeviceAssignment) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Revoke Configuration")
            .setMessage(getString(R.string.msg_revoke_confirm, assignment.individualName))
            .setPositiveButton(R.string.btn_revoke) { _, _ ->
                viewModel.revokeDevice(assignment)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}

class ConfiguredDevicesAdapter(
    private val onRevokeClick: (DeviceAssignment) -> Unit
) : ListAdapter<DeviceAssignment, ConfiguredDevicesAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemConfiguredDeviceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onRevokeClick)
    }

    class ViewHolder(private val binding: ItemConfiguredDeviceBinding) : RecyclerView.ViewHolder(binding.root) {
        private val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

        fun bind(assignment: DeviceAssignment, onRevokeClick: (DeviceAssignment) -> Unit) {
            binding.tvIndividualName.text = assignment.individualName
            binding.tvDeviceName.text = assignment.deviceName ?: "Unknown Device"
            binding.tvDeviceId.text = "ID: ${assignment.deviceId.take(8)}..."
            binding.tvPairedDate.text = "Paired: ${dateFormat.format(Date(assignment.pairedAt))}"
            
            binding.btnRevoke.setOnClickListener {
                onRevokeClick(assignment)
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<DeviceAssignment>() {
        override fun areItemsTheSame(oldItem: DeviceAssignment, newItem: DeviceAssignment): Boolean =
            oldItem.deviceId == newItem.deviceId

        override fun areContentsTheSame(oldItem: DeviceAssignment, newItem: DeviceAssignment): Boolean =
            oldItem == newItem
    }
}
