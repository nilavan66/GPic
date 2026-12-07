package com.example.gpic.view.gallery

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.GridLayoutManager
import com.example.gpic.GPicApplication
import com.example.gpic.databinding.ActivityGalleryBinding
import com.example.gpic.utils.FileUtils
import com.example.gpic.view.camera.CameraActivity
import com.example.gpic.view.detail.PhotoDetailActivity
import com.example.gpic.viewmodel.GalleryViewModel
import com.example.gpic.viewmodel.PhotoDetailViewModel
import kotlinx.coroutines.launch

class GalleryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGalleryBinding

    private val viewModel: GalleryViewModel by viewModels {
        (application as GPicApplication).viewModelFactory
    }

    private lateinit var adapter: GalleryAdapter
    private lateinit var gridLayoutManager: GridLayoutManager
    private val defaultItemAnimator = DefaultItemAnimator()
    private var currentSpanCount: Int = PORTRAIT_SPAN_COUNT
    private var hasPendingBackgroundUpdate: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityGalleryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        currentSpanCount = spanCountForConfig(resources.configuration)

        applyWindowInsets()
        setupToolbar()
        setupRecyclerView()
        observeGallery()
    }

    override fun onResume() {
        super.onResume()
        syncSpanCount(resources.configuration)
        if (hasPendingBackgroundUpdate) {
            binding.rvGallery.post {
                binding.rvGallery.itemAnimator = defaultItemAnimator
                hasPendingBackgroundUpdate = false
            }
        }
        viewModel.pruneMissingPhotos { uri ->
            FileUtils.isMediaUriValid(contentResolver, uri)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        syncSpanCount(newConfig)
    }

    private fun syncSpanCount(config: Configuration) {
        val newSpanCount = spanCountForConfig(config)
        if (newSpanCount != currentSpanCount) {
            currentSpanCount = newSpanCount
            val firstVisible = gridLayoutManager.findFirstVisibleItemPosition()
            gridLayoutManager.spanCount = newSpanCount
            binding.rvGallery.recycledViewPool.clear()
            adapter.notifyItemRangeChanged(0, adapter.itemCount)
            if (firstVisible >= 0) {
                gridLayoutManager.scrollToPosition(firstVisible)
            }
        }
    }

    private fun spanCountForConfig(config: Configuration): Int =
        if (config.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            LANDSCAPE_SPAN_COUNT
        } else {
            PORTRAIT_SPAN_COUNT
        }

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.galleryRoot) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.toolbar.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                0
            )
            val basePad = (4 * resources.displayMetrics.density).toInt()
            binding.rvGallery.setPadding(
                systemBars.left + basePad,
                basePad,
                systemBars.right + basePad,
                systemBars.bottom + basePad
            )
            insets
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.emptyStateCard.setOnActionClickListener {
            if (isTaskRoot) {
                startActivity(Intent(this, CameraActivity::class.java))
            }
            finish()
        }
    }

    private fun setupRecyclerView() {
        adapter = GalleryAdapter(
            onPhotoClick = { photo ->
                val intent = Intent(this, PhotoDetailActivity::class.java).apply {
                    putExtra(PhotoDetailViewModel.EXTRA_PHOTO_ID, photo.id)
                }
                startActivity(intent)
            },
            onImageLoadError = { photo ->
                viewModel.deleteMissingPhoto(photo)
            }
        )

        gridLayoutManager = GridLayoutManager(this, currentSpanCount).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int =
                    if (adapter.getItemViewType(position) == GalleryAdapter.VIEW_TYPE_HEADER) {
                        currentSpanCount
                    } else {
                        1
                    }
            }
        }

        binding.rvGallery.layoutManager = gridLayoutManager
        binding.rvGallery.itemAnimator = defaultItemAnimator
        binding.rvGallery.adapter = adapter
    }

    private fun observeGallery() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                viewModel.items.collect { items ->
                    if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                        hasPendingBackgroundUpdate = true
                        binding.rvGallery.itemAnimator = null
                    }
                    adapter.submitList(items)
                    binding.emptyStateCard.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    companion object {
        private const val PORTRAIT_SPAN_COUNT = 3
        private const val LANDSCAPE_SPAN_COUNT = 6
    }
}
