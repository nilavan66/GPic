package com.example.gpic.view

import android.R
import android.app.ActivityOptions
import android.content.Intent
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.gpic.databinding.ActivityMainBinding
import com.example.gpic.view.camera.CameraActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var hasNavigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        binding.ivSplashLogo.alpha = 0f
        binding.ivSplashLogo.animate()
            .alpha(1f)
            .setDuration(FADE_IN_DURATION_MS)
            .setInterpolator(DecelerateInterpolator())
            .start()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                delay(SPLASH_DURATION_MS.milliseconds)
                navigateToCamera()
            }
        }
    }

    private fun navigateToCamera() {
        if (hasNavigated || isFinishing || isDestroyed) return
        hasNavigated = true

        val intent = Intent(this, CameraActivity::class.java)
        val options = ActivityOptions.makeCustomAnimation(
            this,
            R.anim.fade_in,
            R.anim.fade_out
        )
        startActivity(intent, options.toBundle())
        finish()
    }

    companion object {
        private const val FADE_IN_DURATION_MS = 800L
        private const val SPLASH_DURATION_MS = 2_000L
    }
}
