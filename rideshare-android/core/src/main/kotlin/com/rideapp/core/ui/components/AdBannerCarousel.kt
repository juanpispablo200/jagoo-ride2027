package com.rideapp.core.ui.components

import android.content.Intent
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import com.rideapp.core.domain.model.AdCampaign
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.JagooGreen
import com.rideapp.core.ui.theme.TextSecondary

/**
 * Carrusel institucional de anuncios propios (Banners y Videos cortos) cargados en vivo desde Supabase.
 * Los videos se reproducen automáticamente en bucle dentro de la misma tarjeta con control de sonido,
 * sin sacar al usuario a otra pantalla (solo abre enlace externo si la campaña tiene targetUrl).
 */
@Composable
fun AdBannerCarousel(
    campaigns: List<AdCampaign>,
    onImpression: (String) -> Unit,
    onClick: (AdCampaign) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (campaigns.isEmpty()) return
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Anuncios y comunicados",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = JagooGreen.copy(alpha = 0.08f),
            ) {
                Text(
                    text = "Tena",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = JagooGreen,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(campaigns, key = { it.id }) { ad ->
                LaunchedEffect(ad.id) {
                    onImpression(ad.id)
                }

                var isMuted by remember(ad.id) { mutableStateOf(true) }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = JagooGreen,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .width(if (campaigns.size == 1) 328.dp else 292.dp)
                        .height(if (ad.isVideo) 168.dp else 132.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onClick(ad)
                            val targetUrl = ad.targetUrl?.takeIf { it.isNotBlank() }
                            if (targetUrl != null) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                                    )
                                }
                            } else if (ad.isVideo) {
                                // Si es video sin enlace externo, tocar la tarjeta activa/silencia el audio inline
                                isMuted = !isMuted
                            }
                        },
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (ad.isVideo) {
                            InlineLoopingAdVideo(
                                videoUrl = ad.mediaUrl,
                                isMuted = isMuted,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            AsyncImage(
                                model = ad.mediaUrl,
                                contentDescription = ad.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Gradiente sutil solo en la base para legibilidad del título sin oscurecer el video
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Transparent,
                                            0.55f to Color.Transparent,
                                            1.0f to Color(0xCC141824),
                                        )
                                    )
                                )
                        )

                        // Botón discreto de silencio / sonido para anuncios de video
                        if (ad.isVideo) {
                            Surface(
                                onClick = { isMuted = !isMuted },
                                shape = CircleShape,
                                color = Color(0x99141824),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isMuted) {
                                            Icons.AutoMirrored.Filled.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Filled.VolumeUp
                                        },
                                        contentDescription = if (isMuted) "Activar sonido" else "Silenciar",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = ad.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!ad.description.isNullOrBlank()) {
                                Text(
                                    text = ad.description,
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reproductor de video inline basado en TextureView + MediaPlayer:
 * - Se reproduce automáticamente en bucle continuo sin abrir reproductores externos.
 * - Aplica recorte centrado (center-crop) respetando bordes redondeados de Compose.
 * - Pausa/reanuda automáticamente según el ciclo de vida de la pantalla.
 */
@Composable
private fun InlineLoopingAdVideo(
    videoUrl: String,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val playerHolder = remember(videoUrl) { AdVideoPlayerHolder() }

    LaunchedEffect(isMuted) {
        playerHolder.setMuted(isMuted)
    }

    DisposableEffect(lifecycleOwner, videoUrl) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> playerHolder.pause()
                Lifecycle.Event.ON_RESUME -> playerHolder.resume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            playerHolder.release()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                        playerHolder.attachAndStart(
                            textureView = this@apply,
                            surfaceTexture = st,
                            url = videoUrl,
                            muted = isMuted,
                        )
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                        playerHolder.applyCenterCrop(this@apply)
                    }

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        playerHolder.release()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        },
        update = {
            playerHolder.setMuted(isMuted)
        },
    )
}

private class AdVideoPlayerHolder {
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var prepared = false
    private var muted = true
    private var videoWidth = 0
    private var videoHeight = 0

    fun attachAndStart(
        textureView: TextureView,
        surfaceTexture: SurfaceTexture,
        url: String,
        muted: Boolean,
    ) {
        release()
        this.muted = muted
        val s = Surface(surfaceTexture)
        surface = s
        val mp = MediaPlayer()
        mediaPlayer = mp
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            mp.setDataSource(url)
            mp.setSurface(s)
            mp.isLooping = true
            mp.setOnVideoSizeChangedListener { _, w, h ->
                videoWidth = w
                videoHeight = h
                applyCenterCrop(textureView)
            }
            mp.setOnPreparedListener { player ->
                prepared = true
                val vol = if (this.muted) 0f else 1f
                player.setVolume(vol, vol)
                applyCenterCrop(textureView)
                player.start()
            }
            mp.setOnErrorListener { _, _, _ -> true }
            mp.prepareAsync()
        }.onFailure {
            release()
        }
    }

    fun applyCenterCrop(textureView: TextureView) {
        val vw = videoWidth
        val vh = videoHeight
        val viewW = textureView.width.toFloat()
        val viewH = textureView.height.toFloat()
        if (vw <= 0 || vh <= 0 || viewW <= 0f || viewH <= 0f) return

        val videoRatio = vw.toFloat() / vh.toFloat()
        val viewRatio = viewW / viewH
        var scaleX = 1f
        var scaleY = 1f
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
        } else {
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix().apply {
            setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
        }
        textureView.setTransform(matrix)
    }

    fun setMuted(muted: Boolean) {
        this.muted = muted
        if (prepared) {
            val vol = if (muted) 0f else 1f
            runCatching { mediaPlayer?.setVolume(vol, vol) }
        }
    }

    fun pause() {
        if (prepared) {
            runCatching {
                if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
            }
        }
    }

    fun resume() {
        if (prepared) {
            runCatching {
                if (mediaPlayer?.isPlaying == false) mediaPlayer?.start()
            }
        }
    }

    fun release() {
        prepared = false
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { surface?.release() }
        surface = null
    }
}
