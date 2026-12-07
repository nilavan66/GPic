package com.example.gpic.view.detail

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.widget.ViewPager2
import com.example.gpic.GPicApplication
import com.example.gpic.R
import com.example.gpic.databinding.ActivityPhotoDetailBinding
import com.example.gpic.model.PhotoEntity
import com.example.gpic.utils.FileUtils
import com.example.gpic.viewmodel.PhotoDetailViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import androidx.core.net.toUri

class PhotoDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPhotoDetailBinding

    private val viewModel: PhotoDetailViewModel by viewModels {
        (application as GPicApplication).viewModelFactory
    }

    private lateinit var pagerAdapter: PhotoPagerAdapter
    private var currentPhotos: List<PhotoEntity> = emptyList()
    private var hasReceivedPhotos = false
    private var hasSetInitialPage = false
    private var isChromeVisible = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityPhotoDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyWindowInsets()
        setupViewPager()
        setupListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.pruneMissingPhotos { uri ->
            FileUtils.isMediaUriValid(contentResolver, uri)
        }
    }

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.photoDetailRoot) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.toolbar.setPadding(
                binding.toolbar.paddingLeft,
                systemBars.top,
                binding.toolbar.paddingRight,
                binding.toolbar.paddingBottom
            )
            binding.bottomActionBar.setPadding(
                binding.bottomActionBar.paddingLeft,
                binding.bottomActionBar.paddingTop,
                binding.bottomActionBar.paddingRight,
                systemBars.bottom + 10
            )
            insets
        }
    }

    private fun setupViewPager() {
        pagerAdapter = PhotoPagerAdapter(
            onPhotoClick = { toggleChromeVisibility() }
        )
        binding.viewPager.adapter = pagerAdapter
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                val photo = currentPhotos.getOrNull(position) ?: return
                viewModel.selectPhoto(photo.id)
            }
        })
    }

    private fun setupListeners() {
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.btnInfo.setOnClickListener {
            val photo = getVisiblePhoto() ?: return@setOnClickListener
            InfoDialog.newInstance(photo).show(supportFragmentManager, TAG_INFO_DIALOG)
        }

        binding.btnLocation.setOnClickListener {
            val photo = getVisiblePhoto() ?: return@setOnClickListener
            openPhotoLocation(photo)
        }

        binding.btnDelete.setOnClickListener {
            getVisiblePhoto() ?: return@setOnClickListener
            DeleteDialog().show(supportFragmentManager, TAG_DELETE_DIALOG)
        }

        supportFragmentManager.setFragmentResultListener(
            DeleteDialog.REQUEST_KEY_DELETE,
            this
        ) { _, _ ->
            val photo = getVisiblePhoto() ?: return@setFragmentResultListener
            viewModel.deletePhoto(photo) {
                FileUtils.deleteMediaUri(contentResolver, photo.uri)
            }
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.photos.collect { photos ->
                    if (photos.isEmpty()) {
                        if (hasReceivedPhotos) {
                            finish()
                        }
                        return@collect
                    }

                    hasReceivedPhotos = true
                    currentPhotos = photos
                    val selectedId = viewModel.currentPhotoId.value
                    pagerAdapter.submitList(photos) {
                        if (!hasSetInitialPage) {
                            hasSetInitialPage = true
                            val index = photos.indexOfFirst { it.id == selectedId }
                            if (index >= 0) {
                                binding.viewPager.setCurrentItem(index, false)
                            }
                        } else {
                            val currentIdx = binding.viewPager.currentItem
                            val activePhoto = photos.getOrNull(currentIdx)
                            if (activePhoto != null) {
                                viewModel.selectPhoto(activePhoto.id)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun getVisiblePhoto(): PhotoEntity? =
        currentPhotos.getOrNull(binding.viewPager.currentItem) ?: viewModel.currentPhoto.value

    private fun toggleChromeVisibility() {
        isChromeVisible = !isChromeVisible
        val interpolator = DecelerateInterpolator()

        if (isChromeVisible) {
            binding.toolbar.animate().cancel()
            binding.bottomActionBar.animate().cancel()

            binding.toolbar.visibility = View.VISIBLE
            binding.bottomActionBar.visibility = View.VISIBLE

            binding.toolbar.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(CHROME_ANIM_DURATION_MS)
                .setInterpolator(interpolator)
                .start()

            binding.bottomActionBar.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(CHROME_ANIM_DURATION_MS)
                .setInterpolator(interpolator)
                .start()
        } else {
            val topSlide = -(binding.toolbar.height.takeIf { it > 0 } ?: 200).toFloat()
            val bottomSlide = (binding.bottomActionBar.height.takeIf { it > 0 } ?: 200).toFloat()

            binding.toolbar.animate().cancel()
            binding.bottomActionBar.animate().cancel()

            binding.toolbar.animate()
                .translationY(topSlide)
                .alpha(0f)
                .setDuration(CHROME_ANIM_DURATION_MS)
                .setInterpolator(interpolator)
                .withEndAction {
                    if (!isChromeVisible) binding.toolbar.visibility = View.GONE
                }
                .start()

            binding.bottomActionBar.animate()
                .translationY(bottomSlide)
                .alpha(0f)
                .setDuration(CHROME_ANIM_DURATION_MS)
                .setInterpolator(interpolator)
                .withEndAction {
                    if (!isChromeVisible) binding.bottomActionBar.visibility = View.GONE
                }
                .start()
        }
    }

    private fun openPhotoLocation(photo: PhotoEntity) {
        val lat = photo.latitude
        val lng = photo.longitude
        if (lat == null || lng == null) {
            Snackbar.make(binding.photoDetailRoot, R.string.no_location_saved, Snackbar.LENGTH_SHORT)
                .show()
            return
        }

        val label = Uri.encode("Photo")
        val geoUri = "geo:0,0?q=$lat,$lng($label)".toUri()

        val googleMapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage(GOOGLE_MAPS_PACKAGE)
        }
        try {
            startActivity(googleMapsIntent)
            return
        } catch (_: ActivityNotFoundException) {
        }

        val genericGeoIntent = Intent(Intent.ACTION_VIEW, geoUri)
        try {
            startActivity(genericGeoIntent)
            return
        } catch (_: ActivityNotFoundException) {
        }

        val webMapsUri = "https://www.google.com/maps/search/?api=1&query=$lat,$lng".toUri()
        try {
            startActivity(Intent(Intent.ACTION_VIEW, webMapsUri))
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(binding.photoDetailRoot, R.string.no_map_app, Snackbar.LENGTH_SHORT)
                .show()
        }
    }

    companion object {
        private const val TAG_INFO_DIALOG = "info_dialog"
        private const val TAG_DELETE_DIALOG = "delete_dialog"
        private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"
        private const val CHROME_ANIM_DURATION_MS = 220L
    }
}
