package com.toobeloong.trove

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * 启动动画：仅首次启动时全屏静音播放 res/raw/splash.mp4（衣橱开门动画），
 * 播放完毕后淡入主界面；后续启动直接进入主界面。
 * 使用 SurfaceView 铺满全屏播放（系统合成器缩放，不依赖变换矩阵），
 * 播放失败时直接进入主界面，不阻塞启动。
 */
class SplashActivity : ComponentActivity() {

    private lateinit var coverImage: ImageView
    private var mediaPlayer: MediaPlayer? = null
    private var prepared = false
    private var navigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("wardrobe_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SPLASH_PLAYED, false)) {
            goToMain()
            return
        }
        prefs.edit().putBoolean(KEY_SPLASH_PLAYED, true).apply()

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val fullScreen = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        val container = FrameLayout(this)
        val surfaceView = SurfaceView(this)
        container.addView(surfaceView, fullScreen)

        coverImage = ImageView(this).apply {
            setImageResource(R.drawable.splash_first_frame)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        container.addView(coverImage, fullScreen)

        setContentView(container)

        surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                play(holder.surface)
            }

            override fun surfaceChanged(
                holder: SurfaceHolder,
                format: Int,
                width: Int,
                height: Int
            ) = Unit

            override fun surfaceDestroyed(holder: SurfaceHolder) = Unit
        })
    }

    private fun play(surface: Surface) {
        if (mediaPlayer != null) return
        val afd = try {
            resources.openRawResourceFd(R.raw.splash)
        } catch (e: Exception) {
            goToMain()
            return
        } ?: run {
            goToMain()
            return
        }

        val mp = MediaPlayer()
        mediaPlayer = mp
        try {
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setSurface(surface)
            mp.setVolume(0f, 0f)
            mp.setOnPreparedListener { player ->
                prepared = true
                player.start()
                coverImage.postDelayed({ fadeOutCover() }, 500)
            }
            mp.setOnCompletionListener { goToMain() }
            mp.setOnErrorListener { _, _, _ ->
                goToMain()
                true
            }
            mp.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    fadeOutCover()
                }
                false
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            goToMain()
        }
    }

    private fun fadeOutCover() {
        if (coverImage.alpha > 0f) {
            coverImage.animate()
                .alpha(0f)
                .setDuration(220)
                .withEndAction { coverImage.visibility = View.GONE }
                .start()
        }
    }

    private fun goToMain() {
        if (navigated) return
        navigated = true
        startActivity(Intent(this, MainActivity::class.java))
        @Suppress("DEPRECATION")
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    override fun onPause() {
        super.onPause()
        mediaPlayer?.let { if (prepared && it.isPlaying) it.pause() }
    }

    override fun onResume() {
        super.onResume()
        mediaPlayer?.let {
            if (prepared && !navigated && !it.isPlaying) it.start()
        }
    }

    override fun onDestroy() {
        mediaPlayer?.release()
        mediaPlayer = null
        super.onDestroy()
    }

    private companion object {
        const val KEY_SPLASH_PLAYED = "splash_played"
    }
}
