package com.virtualcam.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.virtualcam.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val prefs by lazy { getSharedPreferences("standalone_cam", MODE_PRIVATE) }
    private var selectedPackages: MutableSet<String> = linkedSetOf()

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { showImage(it) }
    }
    private val pickVideo = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { showVideo(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        selectedPackages = linkedSetOf<String>().apply {
            addAll(prefs.getStringSet("selected_packages", emptySet()) ?: emptySet())
        }

        binding.selectAppsButton.setOnClickListener { showAppSelector() }
        binding.pickPhotoButton.setOnClickListener { pickImage.launch("image/*") }
        binding.pickVideoButton.setOnClickListener { pickVideo.launch("video/*") }
        binding.clearMediaButton.setOnClickListener { clearPreview() }
        binding.openSelectedButton.setOnClickListener { showOpenAppDialog() }
        refreshSelectedApps()
    }

    private data class LaunchableApp(val label: String, val packageName: String)

    @Suppress("DEPRECATION")
    private fun installedLaunchableApps(): List<LaunchableApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                if (activity.packageName == packageName) return@mapNotNull null
                LaunchableApp(info.loadLabel(packageManager).toString(), activity.packageName)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun showAppSelector() {
        val apps = installedLaunchableApps()
        if (apps.isEmpty()) {
            Toast.makeText(this, "No launchable apps found", Toast.LENGTH_SHORT).show()
            return
        }
        val labels = apps.map { "${it.label}  (${it.packageName})" }.toTypedArray()
        val draftSelection = selectedPackages.toMutableSet()
        val checked = BooleanArray(apps.size) { apps[it].packageName in draftSelection }
        AlertDialog.Builder(this)
            .setTitle("Select apps")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                val packageName = apps[which].packageName
                if (isChecked) draftSelection.add(packageName) else draftSelection.remove(packageName)
            }
            .setPositiveButton("Save") { _, _ ->
                selectedPackages = draftSelection
                prefs.edit().putStringSet("selected_packages", selectedPackages.toSet()).apply()
                refreshSelectedApps()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun refreshSelectedApps() {
        val apps = installedLaunchableApps().filter { it.packageName in selectedPackages }
        binding.selectedAppsText.text = if (apps.isEmpty()) "No apps selected" else
            apps.joinToString("\n") { "• ${it.label}" }
    }

    private fun showOpenAppDialog() {
        val apps = installedLaunchableApps().filter { it.packageName in selectedPackages }
        if (apps.isEmpty()) {
            Toast.makeText(this, "Select at least one app first", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Open selected app")
            .setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, apps.map { it.label })) { _, which ->
                val launchIntent = packageManager.getLaunchIntentForPackage(apps[which].packageName)
                if (launchIntent != null) startActivity(launchIntent)
                else Toast.makeText(this, "This app cannot be opened", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showImage(uri: Uri) {
        binding.videoPreview.visibility = View.GONE
        binding.imagePreview.visibility = View.VISIBLE
        binding.imagePreview.setImageURI(uri)
        binding.mediaStatus.text = "Photo preview"
    }

    private fun showVideo(uri: Uri) {
        binding.imagePreview.visibility = View.GONE
        binding.videoPreview.visibility = View.VISIBLE
        binding.videoPreview.setVideoURI(uri)
        binding.videoPreview.setOnPreparedListener { player ->
            player.isLooping = true
            binding.videoPreview.start()
        }
        binding.mediaStatus.text = "Video preview (looping)"
    }

    private fun clearPreview() {
        binding.videoPreview.stopPlayback()
        binding.videoPreview.visibility = View.GONE
        binding.imagePreview.setImageDrawable(null)
        binding.imagePreview.visibility = View.GONE
        binding.mediaStatus.text = "No media selected"
    }

    override fun onPause() {
        if (::binding.isInitialized && binding.videoPreview.isPlaying) binding.videoPreview.pause()
        super.onPause()
    }
}
