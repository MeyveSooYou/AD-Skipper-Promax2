package com.example.autoadskipper

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.autoadskipper.databinding.ActivitySettingsBinding
import java.io.File
import java.io.FileOutputStream

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var prefs: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = AppPreferences(this)
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.switchAutoSkip.isChecked = prefs.isServiceEnabled
        binding.switchAutoSkip.setOnCheckedChangeListener { _, isChecked ->
            prefs.isServiceEnabled = isChecked
        }

        binding.switchNotifications.isChecked = prefs.isNotificationsEnabled
        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            prefs.isNotificationsEnabled = isChecked
        }

        val currentSec = prefs.scanIntervalSeconds
        binding.seekInterval.progress = (currentSec - 1).coerceIn(0, 9)
        binding.tvIntervalTitle.text = getString(R.string.scan_interval_format, currentSec)

        binding.seekInterval.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val sec = progress + 1
                binding.tvIntervalTitle.text = getString(R.string.scan_interval_format, sec)
                prefs.scanIntervalSeconds = sec
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.btnSelectRegion.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, getString(R.string.toast_overlay_permission), Toast.LENGTH_LONG).show()
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                showResizableOverlayRegionSelector()
            }
        }

        updateKeywordsSummary()
        binding.btnEditKeywords.setOnClickListener { showEditKeywordsDialog() }

        updateSelectedAppsText()
        binding.btnChooseApps.setOnClickListener { showWhitelistDialog() }

        updateLanguageText()
        binding.btnSelectLanguage.setOnClickListener { showLanguageDialog() }

        updateThemeText()
        binding.btnSelectTheme.setOnClickListener { showThemeDialog() }

        renderSavedRegions()
    }

    private fun renderSavedRegions() {
        val list = prefs.getRegionTemplates()
        binding.tvSavedRegionsHeader.text = getString(R.string.saved_regions_title, list.size)
        binding.layoutSavedRegionsContainer.removeAllViews()

        if (list.isEmpty()) {
            binding.tvSavedRegionsEmpty.visibility = View.VISIBLE
            return
        }
        binding.tvSavedRegionsEmpty.visibility = View.GONE

        val inflater = LayoutInflater.from(this)
        list.forEachIndexed { index, region ->
            val card = inflater.inflate(R.layout.item_region_template, binding.layoutSavedRegionsContainer, false)
            val ivThumb = card.findViewById<ImageView>(R.id.ivRegionThumb)
            val tvTitle = card.findViewById<TextView>(R.id.tvRegionTitle)
            val tvMeta = card.findViewById<TextView>(R.id.tvRegionMeta)
            val btnDelete = card.findViewById<Button>(R.id.btnDeleteRegion)
            val tvInterval = card.findViewById<TextView>(R.id.tvItemInterval)
            val seekInterval = card.findViewById<SeekBar>(R.id.seekItemInterval)
            val tvSimilarity = card.findViewById<TextView>(R.id.tvItemSimilarity)
            val seekSimilarity = card.findViewById<SeekBar>(R.id.seekItemSimilarity)

            tvTitle.text = "Region #${index + 1}"
            val orientLabel = when (region.orientation) {
                android.content.res.Configuration.ORIENTATION_LANDSCAPE -> "L"
                android.content.res.Configuration.ORIENTATION_PORTRAIT -> "P"
                else -> "A"
            }
            tvMeta.text = "${getString(R.string.region_meta_format, region.x, region.y, region.width, region.height)} • $orientLabel"

            val file = File(filesDir, region.fileName)
            if (file.exists()) {
                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                ivThumb.setImageBitmap(bmp)
            }

            seekInterval.progress = (region.intervalSeconds - 1).coerceIn(0, 9)
            tvInterval.text = getString(R.string.region_interval_label, region.intervalSeconds)
            seekInterval.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val sec = progress + 1
                    tvInterval.text = getString(R.string.region_interval_label, sec)
                    region.intervalSeconds = sec
                    prefs.updateRegionTemplate(region)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })

            seekSimilarity.progress = (region.similarityPercent - 50).coerceIn(0, 49)
            tvSimilarity.text = getString(R.string.region_similarity_label, region.similarityPercent)
            seekSimilarity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val sim = progress + 50
                    tvSimilarity.text = getString(R.string.region_similarity_label, sim)
                    region.similarityPercent = sim
                    prefs.updateRegionTemplate(region)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })

            btnDelete.setOnClickListener {
                if (file.exists()) file.delete()
                prefs.removeRegionTemplate(region.id)
                AdSkipperService.instance?.clearRegionCheckHistory(region.id)
                Toast.makeText(this, getString(R.string.toast_region_deleted), Toast.LENGTH_SHORT).show()
                renderSavedRegions()
            }

            binding.layoutSavedRegionsContainer.addView(card)
        }
    }

    private fun showResizableOverlayRegionSelector() {
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            260,
            260,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 200
            y = 320
        }

        val rootFrame = FrameLayout(this)

        val captureBox = FrameLayout(this).apply {
            setBackgroundResource(R.drawable.overlay_frame_bg)
        }
        rootFrame.addView(
            captureBox,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#CC16161E"))
            setPadding(4, 4, 4, 4)
        }

        val btnSmaller = Button(this).apply {
            text = "−"
            textSize = 14f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#30303F"))
            minimumWidth = 0
            minWidth = 0
            setPadding(18, 0, 18, 0)
        }

        val btnLarger = Button(this).apply {
            text = "+"
            textSize = 14f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#30303F"))
            minimumWidth = 0
            minWidth = 0
            setPadding(18, 0, 18, 0)
        }

        val btnSave = Button(this).apply {
            text = "OK"
            textSize = 11f
            setBackgroundColor(Color.parseColor("#00E676"))
            setTextColor(Color.BLACK)
            minimumWidth = 0
            minWidth = 0
            setPadding(18, 0, 18, 0)
        }

        val btnCancel = Button(this).apply {
            text = "X"
            textSize = 11f
            setBackgroundColor(Color.parseColor("#FF5252"))
            setTextColor(Color.WHITE)
            minimumWidth = 0
            minWidth = 0
            setPadding(18, 0, 18, 0)
        }

        val smallLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, 88).apply {
            setMargins(4, 0, 4, 0)
        }
        btnRow.addView(btnSmaller, smallLp)
        btnRow.addView(btnLarger, smallLp)
        btnRow.addView(btnSave, smallLp)
        btnRow.addView(btnCancel, smallLp)

        rootFrame.addView(
            btnRow,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            )
        )

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        captureBox.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(rootFrame, params)
                    true
                }
                else -> false
            }
        }

        btnSmaller.setOnClickListener {
            params.width = (params.width - 40).coerceAtLeast(220)
            params.height = (params.height - 40).coerceAtLeast(140)
            windowManager.updateViewLayout(rootFrame, params)
        }

        btnLarger.setOnClickListener {
            params.width = (params.width + 40).coerceAtMost(800)
            params.height = (params.height + 40).coerceAtMost(800)
            windowManager.updateViewLayout(rootFrame, params)
        }

        btnCancel.setOnClickListener {
            windowManager.removeView(rootFrame)
        }

        btnSave.setOnClickListener {
            val loc = IntArray(2)
            captureBox.getLocationOnScreen(loc)
            val saveX = loc[0]
            val saveY = loc[1]
            val saveW = captureBox.width
            val saveH = captureBox.height

            windowManager.removeView(rootFrame)

            val service = AdSkipperService.instance
            if (service == null) {
                Toast.makeText(this, getString(R.string.toast_region_failed), Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            Handler(Looper.getMainLooper()).postDelayed({
                service.captureScreenBitmap { bitmap ->
                    runOnUiThread {
                        if (isFinishing || isDestroyed) {
                            bitmap?.recycle()
                            return@runOnUiThread
                        }
                        if (bitmap == null) {
                            Toast.makeText(this, getString(R.string.toast_region_failed), Toast.LENGTH_LONG).show()
                            return@runOnUiThread
                        }
                        try {
                            val cx = saveX.coerceIn(0, bitmap.width - 1)
                            val cy = saveY.coerceIn(0, bitmap.height - 1)
                            val cw = saveW.coerceAtMost(bitmap.width - cx)
                            val ch = saveH.coerceAtMost(bitmap.height - cy)

                            if (cw > 10 && ch > 10) {
                                val crop = Bitmap.createBitmap(bitmap, cx, cy, cw, ch)
                                val id = System.currentTimeMillis().toString()
                                val fileName = "region_${id}.png"
                                val file = File(filesDir, fileName)
                                FileOutputStream(file).use { out ->
                                    crop.compress(Bitmap.CompressFormat.PNG, 100, out)
                                }
                                crop.recycle()

                                val template = RegionTemplate(
                                    id = id,
                                    fileName = fileName,
                                    x = cx,
                                    y = cy,
                                    width = cw,
                                    height = ch,
                                    intervalSeconds = 2,
                                    similarityPercent = 80,
                                    orientation = resources.configuration.orientation
                                )
                                prefs.addRegionTemplate(template)
                                renderSavedRegions()
                                Toast.makeText(this, getString(R.string.toast_region_saved), Toast.LENGTH_SHORT).show()
                            }
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
            }, 150L)
        }

        windowManager.addView(rootFrame, params)
    }

    private fun updateThemeText() {
        binding.tvCurrentTheme.text = when (prefs.appTheme) {
            "light" -> getString(R.string.theme_light)
            "dark" -> getString(R.string.theme_dark)
            else -> getString(R.string.theme_system)
        }
    }

    private fun showThemeDialog() {
        val options = arrayOf(
            getString(R.string.theme_system),
            getString(R.string.theme_dark),
            getString(R.string.theme_light)
        )
        val codes = arrayOf("system", "dark", "light")
        val checkedIndex = codes.indexOf(prefs.appTheme).coerceAtLeast(0)

        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(getString(R.string.dialog_theme_title))
            .setSingleChoiceItems(options, checkedIndex) { dialog, which ->
                val selectedCode = codes[which]
                prefs.appTheme = selectedCode
                ThemeHelper.applyTheme(selectedCode)
                updateThemeText()
                dialog.dismiss()
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    private fun updateLanguageText() {
        binding.tvCurrentLanguage.text = when (prefs.appLanguage) {
            "en" -> getString(R.string.language_en)
            "tr" -> getString(R.string.language_tr)
            else -> getString(R.string.language_auto)
        }
    }

    private fun showLanguageDialog() {
        val options = arrayOf(
            getString(R.string.language_auto),
            getString(R.string.language_en),
            getString(R.string.language_tr)
        )
        val codes = arrayOf("auto", "en", "tr")
        val checkedIndex = codes.indexOf(prefs.appLanguage).coerceAtLeast(0)

        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(getString(R.string.dialog_language_title))
            .setSingleChoiceItems(options, checkedIndex) { dialog, which ->
                val selectedCode = codes[which]
                prefs.appLanguage = selectedCode
                LocaleHelper.applyLanguage(selectedCode)
                updateLanguageText()
                dialog.dismiss()
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    private fun updateKeywordsSummary()
        binding.btnEditKeywords.setOnClickListener { showEditKeywordsDialog() }

        updateSelectedAppsText() {
        val count = prefs.whitelistedPackages.size
        binding.tvSelectedAppsCount.text = if (count > 0) {
            getString(R.string.whitelist_count, count)
        } else {
            getString(R.string.whitelist_all)
        }
    }

    private fun showWhitelistDialog() {
        val pm = packageManager
        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != packageName }
            .sortedBy { pm.getApplicationLabel(it).toString() }

        val appNames = installedApps.map { pm.getApplicationLabel(it).toString() }.toTypedArray()
        val appPackages = installedApps.map { it.packageName }
        val currentWhitelist = prefs.whitelistedPackages.toMutableSet()
        val checkedItems = BooleanArray(installedApps.size) { index ->
            currentWhitelist.contains(appPackages[index])
        }

        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(getString(R.string.dialog_whitelist_title))
            .setMultiChoiceItems(appNames, checkedItems) { _, which, isChecked ->
                if (isChecked) {
                    currentWhitelist.add(appPackages[which])
                } else {
                    currentWhitelist.remove(appPackages[which])
                }
            }
            .setPositiveButton(getString(R.string.action_save)) { _, _ ->
                prefs.whitelistedPackages = currentWhitelist
                updateKeywordsSummary()
        binding.btnEditKeywords.setOnClickListener { showEditKeywordsDialog() }

        updateSelectedAppsText()
                Toast.makeText(
                    this,
                    getString(R.string.toast_apps_saved, currentWhitelist.size),
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    private fun updateKeywordsSummary() {
        val count = prefs.getCustomWatchKeywordsList().size
        binding.tvKeywordsSummary.text = getString(R.string.custom_keywords_count, count)
    }

    private fun showEditKeywordsDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }

        val tvHelper = TextView(this).apply {
            text = getString(R.string.dialog_keywords_helper)
            textSize = 13f
            setPadding(0, 0, 0, 16)
        }

        val etKeywords = EditText(this).apply {
            hint = getString(R.string.dialog_keywords_hint)
            setText(prefs.customWatchKeywordsRaw)
            minLines = 3
            maxLines = 8
            gravity = Gravity.TOP or Gravity.START
        }

        container.addView(tvHelper)
        container.addView(etKeywords)

        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(getString(R.string.dialog_keywords_title))
            .setView(container)
            .setPositiveButton(getString(R.string.action_save)) { _, _ ->
                prefs.customWatchKeywordsRaw = etKeywords.text.toString()
                val count = prefs.getCustomWatchKeywordsList().size
                updateKeywordsSummary()
                Toast.makeText(
                    this,
                    getString(R.string.toast_keywords_saved, count),
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }
}
