package com.toobeloong.trove

import android.content.Context
import android.content.Intent
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Surface
import android.view.TextureView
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
 * 播放失败时直接进入主界面，不阻塞启动。
 * 视频解码就绪前显示首帧封面，避免启动瞬间空背景。
 */
class SplashActivity : ComponentActivity() {

    private lateinit var coverImage: ImageView
    private lateinit var textureView: TextureView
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

        // 沉浸式全屏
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

        coverImage = ImageView(this).apply {
            setImageResource(R.drawable.splash_first_frame)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        container.addView(coverImage, fullScreen)

        textureView = TextureView(this)
        container.addView(textureView, fullScreen)

        setContentView(container)

        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(
                surface: SurfaceTexture,
                width: Int,
                height: Int
            ) {
                play(surface, width, height)
            }

            override fun onSurfaceTextureSizeChanged(
                surface: SurfaceTexture,
                width: Int,
                height: Int
            ) {
                if (prepared) {
                    mediaPlayer?.let { applyFitCenter(it.videoWidth, it.videoHeight, width, height) }
                }
            }

            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true

            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
        }
    }

    private fun play(surface: SurfaceTexture, viewWidth: Int, viewHeight: Int) {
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
            mp.setSurface(Surface(surface))
            mp.setVolume(0f, 0f) // 启动动画静音
            mp.setOnPreparedListener { player ->
                prepared = true
                applyFitCenter(player.videoWidth, player.videoHeight, viewWidth, viewHeight)
                player.start()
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

    /** 等比缩放完整显示（fitCenter），不裁剪画面，比例与屏幕一致时正好铺满 */
    private fun applyFitCenter(videoW: Int, videoH: Int, viewW: Int, viewH: Int) {
        if (videoW <= 0 || videoH <= 0 || viewW <= 0 || viewH <= 0) return
        val scale = minOf(viewW.toFloat() / videoW, viewH.toFloat() / videoH)
        val dx = (viewW - videoW * scale) / 2f
        val dy = (viewH - videoH * scale) / 2f
        textureView.setTransform(
            Matrix().apply {
                setScale(scale, scale)
                postTranslate(dx, dy)
            }
        )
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
        mediaPlayer?.let { if (it.isPlaying) it.pause() }
    }

    override fun onResume() {
        super.onResume()
        mediaPlayer?.let {
            if (prepared && !navigated && !it.isPlaying) {
                it.start()
            }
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
