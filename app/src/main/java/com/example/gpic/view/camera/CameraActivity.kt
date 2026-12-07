package com.example.gpic.view.camera

import android.content.ComponentName
import android.content.ContentValues
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.MediaStore
import android.view.OrientationEventListener
import android.view.Surface
import android.view.View
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bumptech.glide.Glide
import com.example.gpic.GPicApplication
import com.example.gpic.R
import com.example.gpic.databinding.ActivityCameraBinding
import com.example.gpic.model.AspectRatioMode
import com.example.gpic.model.FlashMode
import com.example.gpic.service.LocationService
import com.example.gpic.utils.FileUtils
import com.example.gpic.utils.PermissionHelper
import com.example.gpic.view.gallery.GalleryActivity
import com.example.gpic.viewmodel.CameraUiState
import com.example.gpic.viewmodel.CameraViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CameraActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCameraBinding

    private val viewModel: CameraViewModel by viewModels {
        (application as GPicApplication).viewModelFactory
    }

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null

    private var locationService: LocationService? = null
    private var isBound = false
    private var locationCollectionJob: Job? = null

    private var lastBoundLensFacing: Int? = null
    private var isActivityResumed: Boolean = false
    private var currentTargetRotation: Int = Surface.ROTATION_0
    private var currentUiRotation: Float = 0f

    private val hideShutterMaskRunnable = Runnable {
        binding.shutterMaskView.visibility = View.GONE
    }

    private val orientationEventListener: OrientationEventListener by lazy {
        object : OrientationEventListener(this) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return

                val (surfaceRotation, uiAngle) = when (orientation) {
                    in 45 until 135 -> Surface.ROTATION_270 to -90f
                    in 135 until 225 -> Surface.ROTATION_180 to 180f
                    in 225 until 315 -> Surface.ROTATION_90 to 90f
                    else -> Surface.ROTATION_0 to 0f
                }

                if (surfaceRotation != currentTargetRotation) {
                    currentTargetRotation = surfaceRotation
                    imageCapture?.targetRotation = surfaceRotation
                }

                if (uiAngle != currentUiRotation) {
                    rotateCameraControls(uiAngle)
                }
            }
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? LocationService.LocalBinder ?: return
            val boundService = binder.getService()
            locationService = boundService
            isBound = true
            boundService.startLocationUpdates()

            locationCollectionJob?.cancel()
            locationCollectionJob = lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    boundService.locationState.collect { state ->
                        viewModel.updateLocationState(state)
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            locationCollectionJob?.cancel()
            locationService = null
            isBound = false
        }
    }

    private var isAwaitingInitialPermissionResult: Boolean = false
    private var hasShownLocationDialogThisSession: Boolean = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        isAwaitingInitialPermissionResult = false
        markPermissionsRequested(requestedCamera = true, requestedLocation = true)
        handlePermissionsState()
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        markPermissionsRequested(requestedCamera = false, requestedLocation = true)
        handlePermissionsState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyWindowInsets()
        setupListeners()
        observeUiState()

        if (!PermissionHelper.hasCameraPermission(this)) {
            isAwaitingInitialPermissionResult = true
            permissionLauncher.launch(PermissionHelper.requiredPermissions())
        }
    }

    override fun onStart() {
        super.onStart()
        orientationEventListener.enable()
        if (PermissionHelper.hasLocationPermission(this)) {
            bindLocationService()
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        handlePermissionsState()
        applyFlashAndTorch(viewModel.uiState.value.flashMode)
        viewModel.pruneMissingPhotos { uri ->
            FileUtils.isMediaUriValid(contentResolver, uri)
        }
    }

    override fun onPause() {
        isActivityResumed = false
        disableTorch()
        super.onPause()
    }

    override fun onStop() {
        isActivityResumed = false
        disableTorch()
        orientationEventListener.disable()
        unbindLocationService()
        super.onStop()
    }

    override fun onDestroy() {
        isActivityResumed = false
        disableTorch()
        binding.shutterMaskView.removeCallbacks(hideShutterMaskRunnable)
        super.onDestroy()
    }

    private fun applyWindowInsets() {
        val topBarBasePaddingTop = binding.topBar.paddingTop
        val bottomBarBasePaddingBottom = binding.bottomBar.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.cameraRoot) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.topBar.setPadding(
                binding.topBar.paddingLeft,
                systemBars.top + topBarBasePaddingTop,
                binding.topBar.paddingRight,
                binding.topBar.paddingBottom
            )
            binding.bottomBar.setPadding(
                binding.bottomBar.paddingLeft,
                binding.bottomBar.paddingTop,
                binding.bottomBar.paddingRight,
                systemBars.bottom + bottomBarBasePaddingBottom
            )
            insets
        }
    }

    private fun setupListeners() {
        binding.btnFlash.setOnClickListener { viewModel.cycleFlashMode() }
        binding.btnRatio.setOnClickListener { viewModel.cycleAspectRatio() }
        binding.btnGrid.setOnClickListener { viewModel.toggleGrid() }
        binding.btnSwitchCamera.setOnClickListener { viewModel.toggleLensFacing() }
        binding.btnShutter.setOnClickListener { capturePhoto() }
        binding.ivGalleryThumb.setOnClickListener {
            startActivity(Intent(this, GalleryActivity::class.java))
        }
        binding.cameraPermissionCard.setOnActionClickListener {
            val canRequest = !hasRequestedCameraPermission() ||
                PermissionHelper.CAMERA_PERMISSIONS.any {
                    shouldShowRequestPermissionRationale(it)
                }
            if (canRequest) {
                isAwaitingInitialPermissionResult = true
                permissionLauncher.launch(PermissionHelper.requiredPermissions())
            } else {
                showSettingsDialog()
            }
        }
        supportFragmentManager.setFragmentResultListener(
            LocationPermissionDialog.REQUEST_KEY_ENABLE_LOCATION,
            this
        ) { _, _ ->
            handleEnableLocationAction()
        }
        binding.cameraRoot.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val rootW = binding.cameraRoot.width
            val rootH = binding.cameraRoot.height
            if (rootW > 0 && rootH > 0) {
                updatePreviewAndGridBounds(viewModel.uiState.value.aspectRatioMode)
            }
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderUiState(state)
                }
            }
        }
    }

    private fun renderUiState(state: CameraUiState) {
        binding.btnFlash.setImageResource(
            when (state.flashMode) {
                FlashMode.OFF -> R.drawable.ic_flash_off
                FlashMode.ON -> R.drawable.ic_flash_on
                FlashMode.AUTO -> R.drawable.ic_flash_auto_on
                FlashMode.FILL -> R.drawable.ic_flash_fill
            }
        )
        applyFlashAndTorch(state.flashMode)

        binding.btnRatio.text = state.aspectRatioMode.label
        updatePreviewAndGridBounds(state.aspectRatioMode)

        binding.gridOverlay.visibility = if (state.isGridEnabled) View.VISIBLE else View.GONE
        binding.btnGrid.setImageResource(
            if (state.isGridEnabled) R.drawable.ic_frame_on else R.drawable.ic_frame_off
        )

        binding.btnShutter.isEnabled = !state.isCapturing

        val latest = state.latestPhoto
        if (latest != null) {
            Glide.with(this)
                .load(latest.uri)
                .centerCrop()
                .into(binding.ivGalleryThumb)
        } else {
            binding.ivGalleryThumb.setImageDrawable(null)
        }

        if (PermissionHelper.hasCameraPermission(this) &&
            lastBoundLensFacing != state.lensFacing
        ) {
            bindCameraUseCases(state)
        }
    }

    private fun rotateCameraControls(targetAngle: Float) {
        currentUiRotation = targetAngle
        val controls = listOf(
            binding.btnFlash,
            binding.btnRatio,
            binding.btnGrid,
            binding.ivGalleryThumb,
            binding.btnSwitchCamera
        )
        for (control in controls) {
            val current = control.rotation
            var delta = (targetAngle - current) % 360f
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            control.animate()
                .rotation(current + delta)
                .setDuration(ICON_ROTATE_DURATION_MS)
                .start()
        }
    }

    private fun applyFlashAndTorch(flashMode: FlashMode) {
        imageCapture?.flashMode = when (flashMode) {
            FlashMode.OFF, FlashMode.FILL -> ImageCapture.FLASH_MODE_OFF
            FlashMode.ON -> ImageCapture.FLASH_MODE_ON
            FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
        }

        val currentCamera = camera ?: return
        val hasFlash = currentCamera.cameraInfo.hasFlashUnit()
        val shouldEnableTorch = flashMode == FlashMode.FILL && hasFlash && isActivityResumed
        currentCamera.cameraControl.enableTorch(shouldEnableTorch)
    }

    private fun disableTorch() {
        camera?.cameraControl?.enableTorch(false)
    }

    private fun updatePreviewAndGridBounds(mode: AspectRatioMode) {
        val rootW = binding.cameraRoot.width
        val rootH = binding.cameraRoot.height
        if (rootW <= 0 || rootH <= 0) return

        val (frameW, frameH) = computeFrameSize(mode, rootW, rootH)
        val params = binding.previewView.layoutParams as ConstraintLayout.LayoutParams
        if (params.width != frameW || params.height != frameH) {
            params.width = frameW
            params.height = frameH
            binding.previewView.layoutParams = params
            binding.gridOverlay.requestLayout()
            binding.gridOverlay.invalidate()
        }
        binding.previewView.scaleType = PreviewView.ScaleType.FILL_CENTER
    }

    private fun computeFrameSize(mode: AspectRatioMode, rootW: Int, rootH: Int): Pair<Int, Int> {
        if (mode == AspectRatioMode.FULL) {
            return ViewGroup.LayoutParams.MATCH_PARENT to ViewGroup.LayoutParams.MATCH_PARENT
        }

        val isLandscape = rootW > rootH
        val targetAspect = when (mode) {
            AspectRatioMode.RATIO_16_9 -> if (isLandscape) 16f / 9f else 9f / 16f
            AspectRatioMode.RATIO_4_3 -> if (isLandscape) 4f / 3f else 3f / 4f
            AspectRatioMode.RATIO_1_1, AspectRatioMode.FULL -> 1f
        }

        val rootAspect = rootW.toFloat() / rootH.toFloat()
        return if (rootAspect > targetAspect) {
            val w = (rootH * targetAspect).toInt().coerceAtLeast(1)
            w to rootH
        } else {
            val h = (rootW / targetAspect).toInt().coerceAtLeast(1)
            rootW to h
        }
    }

    private fun handlePermissionsState() {
        val hasCamera = PermissionHelper.hasCameraPermission(this)
        binding.permissionContainer.visibility = if (hasCamera) View.GONE else View.VISIBLE

        if (hasCamera) {
            startCameraIfNeeded()
            val hasLocationAccess = PermissionHelper.hasLocationPermission(this) &&
                PermissionHelper.isLocationEnabled(this)
            if (hasLocationAccess) {
                dismissLocationDialogIfShowing()
                if (!isBound) {
                    bindLocationService()
                } else {
                    locationService?.startLocationUpdates()
                }
            } else if (!isAwaitingInitialPermissionResult && !hasShownLocationDialogThisSession) {
                showLocationDialogIfNeeded()
            }
        } else {
            dismissLocationDialogIfShowing()
        }
    }

    private fun handleEnableLocationAction() {
        if (!PermissionHelper.hasLocationPermission(this)) {
            val canRequest = !hasRequestedLocationPermission() ||
                PermissionHelper.LOCATION_PERMISSIONS.any {
                    shouldShowRequestPermissionRationale(it)
                }
            if (canRequest) {
                locationPermissionLauncher.launch(PermissionHelper.LOCATION_PERMISSIONS)
            } else {
                startActivity(PermissionHelper.createAppSettingsIntent(this))
            }
        } else if (!PermissionHelper.isLocationEnabled(this)) {
            startActivity(PermissionHelper.createLocationSettingsIntent())
        }
    }

    private fun showLocationDialogIfNeeded() {
        if (isFinishing || isDestroyed || supportFragmentManager.isStateSaved) return
        if (supportFragmentManager.findFragmentByTag(LocationPermissionDialog.TAG) != null) return
        hasShownLocationDialogThisSession = true
        LocationPermissionDialog().show(supportFragmentManager, LocationPermissionDialog.TAG)
    }

    private fun dismissLocationDialogIfShowing() {
        val existing = supportFragmentManager.findFragmentByTag(LocationPermissionDialog.TAG)
            as? LocationPermissionDialog
        existing?.dismissAllowingStateLoss()
    }

    private fun prefs() = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

    private fun hasRequestedCameraPermission(): Boolean =
        prefs().getBoolean(KEY_REQUESTED_CAMERA, false)

    private fun hasRequestedLocationPermission(): Boolean =
        prefs().getBoolean(KEY_REQUESTED_LOCATION, false)

    private fun markPermissionsRequested(requestedCamera: Boolean, requestedLocation: Boolean) {
        prefs().edit().apply {
            if (requestedCamera) putBoolean(KEY_REQUESTED_CAMERA, true)
            if (requestedLocation) putBoolean(KEY_REQUESTED_LOCATION, true)
            apply()
        }
    }

    private fun startCameraIfNeeded() {
        if (cameraProvider != null) {
            val state = viewModel.uiState.value
            if (lastBoundLensFacing != state.lensFacing) {
                bindCameraUseCases(state)
            }
            return
        }
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            cameraProvider = providerFuture.get()
            bindCameraUseCases(viewModel.uiState.value)
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCameraUseCases(state: CameraUiState) {
        val provider = cameraProvider ?: return
        lastBoundLensFacing = state.lensFacing
        updatePreviewAndGridBounds(state.aspectRatioMode)

        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(state.lensFacing)
            .build()

        val resolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()

        val preview = Preview.Builder()
            .setResolutionSelector(resolutionSelector)
            .setTargetRotation(Surface.ROTATION_0)
            .build()
            .also { it.surfaceProvider = binding.previewView.surfaceProvider }

        val capture = ImageCapture.Builder()
            .setResolutionSelector(resolutionSelector)
            .setTargetRotation(currentTargetRotation)
            .setFlashMode(
                when (state.flashMode) {
                    FlashMode.OFF, FlashMode.FILL -> ImageCapture.FLASH_MODE_OFF
                    FlashMode.ON -> ImageCapture.FLASH_MODE_ON
                    FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                }
            )
            .build()
        imageCapture = capture

        runCatching {
            provider.unbindAll()
            camera = provider.bindToLifecycle(this, cameraSelector, preview, capture)
            val hasFlash = camera?.cameraInfo?.hasFlashUnit() == true
            binding.btnFlash.visibility = if (hasFlash) View.VISIBLE else View.INVISIBLE
            applyFlashAndTorch(state.flashMode)
        }
    }

    private fun capturePhoto() {
        val capture = imageCapture ?: return
        viewModel.setCapturing(true)
        triggerShutterPreviewBlink()

        val selectedMode = viewModel.uiState.value.aspectRatioMode
        val rootW = binding.cameraRoot.width.takeIf { it > 0 } ?: 9
        val rootH = binding.cameraRoot.height.takeIf { it > 0 } ?: 16

        capture.targetRotation = currentTargetRotation
        capture.takePicture(
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val rotationDegrees = image.imageInfo.rotationDegrees
                    val buffer = image.planes[0].buffer
                    val bytes = ByteArray(buffer.remaining())
                    buffer.get(bytes)
                    image.close()

                    saveProcessedPhoto(bytes, rotationDegrees, selectedMode, rootW, rootH)
                }

                override fun onError(exception: ImageCaptureException) {
                    viewModel.setCapturing(false)
                    Snackbar.make(
                        binding.cameraRoot,
                        exception.message ?: "Capture failed",
                        Snackbar.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun triggerShutterPreviewBlink() {
        binding.shutterMaskView.removeCallbacks(hideShutterMaskRunnable)
        binding.shutterMaskView.visibility = View.VISIBLE
        binding.shutterMaskView.postDelayed(hideShutterMaskRunnable, SHUTTER_BLINK_DURATION_MS)
    }

    private fun saveProcessedPhoto(
        jpegBytes: ByteArray,
        rotationDegrees: Int,
        aspectRatioMode: AspectRatioMode,
        rootW: Int,
        rootH: Int
    ) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val decoded = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                    ?: return@launch
                val upright = if (rotationDegrees != 0) {
                    val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                    Bitmap.createBitmap(
                        decoded,
                        0,
                        0,
                        decoded.width,
                        decoded.height,
                        matrix,
                        true
                    ).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                val cropped = cropBitmapToAspectRatio(upright, aspectRatioMode, rootW, rootH)
                if (cropped !== upright) {
                    upright.recycle()
                }

                val timestamp = System.currentTimeMillis()
                val fileName = "img_${timestamp}.jpg"
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Gpic")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }

                val uri = contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    contentValues
                ) ?: run {
                    cropped.recycle()
                    return@launch
                }

                contentResolver.openOutputStream(uri)?.use { out ->
                    cropped.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                }
                cropped.recycle()

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val doneValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    contentResolver.update(uri, doneValues, null, null)
                }

                val sizeBytes = FileUtils.queryFileSize(contentResolver, uri)
                viewModel.saveCapturedPhoto(
                    uri = uri.toString(),
                    displayPath = "Phone storage/Gpic/$fileName",
                    capturedAt = timestamp,
                    sizeBytes = sizeBytes
                )
            } finally {
                withContext(Dispatchers.Main) {
                    viewModel.setCapturing(false)
                }
            }
        }
    }

    private fun cropBitmapToAspectRatio(
        bitmap: Bitmap,
        mode: AspectRatioMode,
        rootW: Int,
        rootH: Int
    ): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val isLandscapePhoto = w > h

        val targetAspect = when (mode) {
            AspectRatioMode.FULL -> {
                val shortSide = minOf(rootW, rootH).coerceAtLeast(1).toFloat()
                val longSide = maxOf(rootW, rootH).coerceAtLeast(1).toFloat()
                if (isLandscapePhoto) longSide / shortSide else shortSide / longSide
            }
            AspectRatioMode.RATIO_16_9 -> if (isLandscapePhoto) 16f / 9f else 9f / 16f
            AspectRatioMode.RATIO_4_3 -> if (isLandscapePhoto) 4f / 3f else 3f / 4f
            AspectRatioMode.RATIO_1_1 -> 1f
        }

        val currentAspect = w.toFloat() / h.toFloat()
        val cropW: Int
        val cropH: Int
        if (currentAspect > targetAspect) {
            cropH = h
            cropW = (h * targetAspect).toInt().coerceIn(1, w)
        } else {
            cropW = w
            cropH = (w / targetAspect).toInt().coerceIn(1, h)
        }

        if (cropW == w && cropH == h) return bitmap
        val x = ((w - cropW) / 2).coerceAtLeast(0)
        val y = ((h - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(bitmap, x, y, cropW, cropH)
    }

    private fun bindLocationService() {
        if (isBound) return
        val intent = Intent(this, LocationService::class.java)
        bindService(intent, serviceConnection, BIND_AUTO_CREATE)
    }

    private fun unbindLocationService() {
        if (!isBound) return
        locationCollectionJob?.cancel()
        unbindService(serviceConnection)
        isBound = false
        locationService = null
    }

    private fun showSettingsDialog() {
        MaterialAlertDialogBuilder(this)
            .setMessage(R.string.camera_permission_rationale)
            .setPositiveButton(R.string.open_settings) { _, _ ->
                startActivity(PermissionHelper.createAppSettingsIntent(this))
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    companion object {
        private const val SHUTTER_BLINK_DURATION_MS = 300L
        private const val ICON_ROTATE_DURATION_MS = 200L
        private const val JPEG_QUALITY = 95
        private const val PREFS_NAME = "gpic_permission_prefs"
        private const val KEY_REQUESTED_CAMERA = "requested_camera"
        private const val KEY_REQUESTED_LOCATION = "requested_location"
    }
}
