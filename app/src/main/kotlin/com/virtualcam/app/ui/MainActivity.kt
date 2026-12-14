package com.virtualcam.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.virtualcam.app.R
import com.virtualcam.app.databinding.ActivityMainBinding
import com.virtualcam.app.hook.ConfigStore
import com.virtualcam.app.service.VirtualCameraService

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repository: MediaRepository

    private val pickVideo = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { onMediaPicked(it, ConfigStore.TYPE_VIDEO) }
    }

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { onMediaPicked(it, ConfigStore.TYPE_IMAGE) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        repository = MediaRepository(this)

        binding.pickVideoButton.setOnClickListener {
            pickVideo.launch(arrayOf("video/*"))
        }
        binding.pickPhotoButton.setOnClickListener {
            pickPhoto.launch(arrayOf("image/*"))
        }
        binding.enableSwitch.setOnCheckedChangeListener { _, isChecked ->
            repository.setEnabled(isChecked)
            val serviceIntent = Intent(this, VirtualCameraService::class.java)
            if (isChecked) {
                ContextCompat.startForegroundService(this, serviceIntent)
            } else {
                stopService(serviceIntent)
            }
            refreshStatus()
        }
        binding.openLsposedButton.setOnClickListener { openLsposedManager() }

        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun onMediaPicked(uri: Uri, type: String) {
        // We only need to read the file once, right now, to copy its bytes —
        // no need for takePersistableUriPermission (which some simplified
        // pickers, like the ones bundled with LDPlayer, don't support and
        // would fail on).
        val error = repository.publish(uri, type)
        Toast.makeText(
            this,
            error ?: "Media saved",
            Toast.LENGTH_SHORT
        ).show()
        refreshStatus()
    }

    private fun refreshStatus() {
        val cfg = repository.currentConfig()
        binding.enableSwitch.isChecked = cfg.enabled
        binding.statusText.setText(if (cfg.enabled) R.string.status_on else R.string.status_off)
        binding.selectedMediaText.text = cfg.mediaPath ?: getString(R.string.no_media_selected)
    }

    private fun openLsposedManager() {
        val intent = packageManager.getLaunchIntentForPackage("org.lsposed.manager")
        if (intent != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "LSPosed Manager isn't installed", Toast.LENGTH_LONG).show()
        }
    }
}
