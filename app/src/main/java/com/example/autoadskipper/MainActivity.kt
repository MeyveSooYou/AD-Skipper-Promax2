package com.example.autoadskipper

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.autoadskipper.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = AppPreferences(this)
        LocaleHelper.applyLanguage(prefs.appLanguage)
        ThemeHelper.applyTheme(prefs.appTheme)

        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requestNotificationPermissionIfNeeded()

        binding.btnPowerContainer.setOnClickListener {
            if (!isAccessibilityServiceEnabled()) {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
                Toast.makeText(this, getString(R.string.toast_enable_service), Toast.LENGTH_LONG).show()
            } else {
                prefs.isServiceEnabled = !prefs.isServiceEnabled
                updatePowerButtonState()
            }
        }

        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updatePowerButtonState()
        binding.tvSkippedCount.text = prefs.skippedCount.toString()
    }

    private fun updatePowerButtonState() {
        val isServiceOn = isAccessibilityServiceEnabled() && prefs.isServiceEnabled
        val greenColor = ContextCompat.getColor(this, R.color.green_primary)
        val mutedColor = ContextCompat.getColor(this, R.color.text_muted)
        val strokeOffColor = ContextCompat.getColor(this, R.color.power_stroke_off)

        if (isServiceOn) {
            binding.tvPowerStatus.text = getString(R.string.status_skip_ads)
            binding.tvSubStatus.text = getString(R.string.status_active)
            binding.tvSubStatus.setTextColor(greenColor)

            val drawable = binding.btnPowerContainer.background as GradientDrawable
            drawable.setStroke(8, greenColor)
            binding.ivPowerIcon.setColorFilter(greenColor)
        } else {
            binding.tvPowerStatus.text = getString(R.string.status_off)
            binding.tvSubStatus.text = getString(R.string.status_tap_to_enable)
            binding.tvSubStatus.setTextColor(mutedColor)

            val drawable = binding.btnPowerContainer.background as GradientDrawable
            drawable.setStroke(4, strokeOffColor)
            binding.ivPowerIcon.setColorFilter(mutedColor)
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponentName = "${packageName}/${AdSkipperService::class.java.canonicalName}"
        val enabledServicesSetting = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServicesSetting)

        while (colonSplitter.hasNext()) {
            val componentName = colonSplitter.next()
            if (componentName.equals(expectedComponentName, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}
