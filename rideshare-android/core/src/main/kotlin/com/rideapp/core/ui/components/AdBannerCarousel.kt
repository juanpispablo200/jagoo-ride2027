package com.rideapp.core.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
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
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.rideapp.core.domain.model.AdCampaign
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.JagooGreen
import com.rideapp.core.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

/**
 * Carrusel adaptable de anuncios propios (Banners y Videos cortos) cargados en vivo desde Supabase.
 * - Se adapta al ancho completo de cualquier pantalla (HorizontalPager 16:9).
 * - Cachea videos e imágenes en disco para carga casi instantánea en visitas posteriores.
 * - Solo reproduce el video visible en la página activa y rota automáticamente cada 7 segundos.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AdBannerCarousel(
    campaigns: List<AdCampaign>,
    onImpression: (String) -> Unit,
    onClick: (AdCampaign) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (campaigns.isEmpty()) return
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { campaigns.size })

    // Rotación automática suave cada 6 segundos cuando hay más de 1 anuncio.
    // IMPORTANTE: no incluir pagerState.isScrollInProgress como clave del LaunchedEffect,
    // porque al iniciar animateScrollToPage cambia a true y cancelaría la animación en el primer frame.
    LaunchedEffect(campaigns.size) {
        if (campaigns.size <= 1) return@LaunchedEffect
        while (true) {
            delay(6_000L)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % campaigns.size
                runCatching {
                    pagerState.animateScrollToPage(next)
                }
            }
        }
    }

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
                    text = if (campaigns.size > 1) "${pagerState.currentPage + 1}/${campaigns.size}" else "Tena",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = JagooGreen,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            beyondBoundsPageCount = 1,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val ad = campaigns[page]
            val isActivePage = pagerState.currentPage == page
            var isMuted by remember(ad.id) { mutableStateOf(true) }

            LaunchedEffect(ad.id, isActivePage) {
                if (isActivePage) onImpression(ad.id)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF141824),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .heightIn(min = 156.dp, max = 204.dp)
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
                            isMuted = !isMuted
                        }
                    },
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (ad.isVideo) {
                        InlineLoopingAdVideo(
                            videoUrl = ad.mediaUrl,
                            isMuted = isMuted,
                            isActivePage = isActivePage,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        val imageRequest = remember(ad.mediaUrl) {
                            ImageRequest.Builder(context)
                                .data(ad.mediaUrl)
                                .crossfade(true)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .build()
                        }
                        // Fondo ambiental suave (evita franjas negras cuando la imagen es cuadrada o vertical)
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.35f,
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Imagen principal completa sin recortar textos, precios ni teléfonos
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = ad.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Gradiente sutil en la base para legibilidad sin oscurecer el contenido
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.58f to Color.Transparent,
                                        1.0f to Color(0xCC141824),
                                    )
                                )
                            )
                    )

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
                            .padding(horizontal = 14.dp, vertical = 10.dp),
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

        // Indicadores del carrusel (solo si hay 2+ anuncios)
        if (campaigns.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                campaigns.forEachIndexed { idx, _ ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .animateContentSize()
                            .height(6.dp)
                            .width(if (selected) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) JagooGreen else Color(0xFFD1D5DB))
                    )
                }
            }
        }
    }
}

/**
 * Reproductor de video inline basado en TextureView + MediaPlayer con caché local en disco:
 * - Si el MP4 ya está en cacheDir, inicia al instante (<50 ms).
 * - Si es la primera vez, reproduce directo mientras guarda copia en caché para las siguientes aperturas.
 * - Solo reproduce cuando la página del carrusel está activa y pausa al cambiar de pantalla.
 */
@Composable
private fun InlineLoopingAdVideo(
    videoUrl: String,
    isMuted: Boolean,
    isActivePage: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val playerHolder = remember(videoUrl) { AdVideoPlayerHolder() }
    var isBuffering by remember(videoUrl) { mutableStateOf(true) }
    var resolvedSource by remember(videoUrl) {
        mutableStateOf(getCachedVideoPathIfReady(context, videoUrl) ?: videoUrl)
    }

    // Descargar copia local en segundo plano si aún no estaba en caché
    LaunchedEffect(videoUrl) {
        val cached = getCachedVideoPathIfReady(context, videoUrl)
        if (cached != null) {
            resolvedSource = cached
        } else {
            cacheVideoInBackground(context, videoUrl)
        }
    }

    LaunchedEffect(isMuted) {
        playerHolder.setMuted(isMuted)
    }

    LaunchedEffect(isActivePage) {
        playerHolder.setPageActive(isActivePage)
    }

    DisposableEffect(lifecycleOwner, videoUrl) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> playerHolder.pause()
                Lifecycle.Event.ON_RESUME -> playerHolder.resumeIfActive()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            playerHolder.release()
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            playerHolder.attachAndStart(
                                textureView = this@apply,
                                surfaceTexture = st,
                                source = resolvedSource,
                                muted = isMuted,
                                activePage = isActivePage,
                                onReady = { isBuffering = false },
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
                playerHolder.setPageActive(isActivePage)
            },
        )

        if (isBuffering) {
            CircularProgressIndicator(
                color = Color.White.copy(alpha = 0.85f),
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

private fun adVideoCacheFile(context: Context, url: String): File {
    val dir = File(context.cacheDir, "ad_videos").apply { mkdirs() }
    val key = url.hashCode().toUInt().toString(16)
    return File(dir, "ad_$key.mp4")
}

private fun getCachedVideoPathIfReady(context: Context, url: String): String? {
    val file = adVideoCacheFile(context, url)
    return if (file.exists() && file.length() > 10_000L) file.absolutePath else null
}

private suspend fun cacheVideoInBackground(context: Context, url: String) {
    withContext(Dispatchers.IO) {
        runCatching {
            val target = adVideoCacheFile(context, url)
            if (target.exists() && target.length() > 10_000L) return@runCatching
            val tmp = File(target.parentFile, "${target.name}.tmp")
            val conn = URL(url).openConnection().apply {
                connectTimeout = 8_000
                readTimeout = 15_000
            }
            conn.getInputStream().use { input ->
                tmp.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            }
            if (tmp.length() > 10_000L) {
                tmp.renameTo(target)
            } else {
                tmp.delete()
            }
        }
    }
}

private class AdVideoPlayerHolder {
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var prepared = false
    private var muted = true
    private var activePage = true
    private var videoWidth = 0
    private var videoHeight = 0

    fun attachAndStart(
        textureView: TextureView,
        surfaceTexture: SurfaceTexture,
        source: String,
        muted: Boolean,
        activePage: Boolean,
        onReady: () -> Unit,
    ) {
        release()
        this.muted = muted
        this.activePage = activePage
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
            mp.setDataSource(source)
            mp.setSurface(s)
            mp.isLooping = true
            mp.setOnVideoSizeChangedListener { _, w, h ->
                videoWidth = w
                videoHeight = h
                applyCenterCrop(textureView)
            }
            mp.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    onReady()
                }
                false
            }
            mp.setOnPreparedListener { player ->
                prepared = true
                val vol = if (this.muted) 0f else 1f
                player.setVolume(vol, vol)
                applyCenterCrop(textureView)
                onReady()
                if (this.activePage) {
                    player.start()
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                onReady()
                true
            }
            mp.prepareAsync()
        }.onFailure {
            onReady()
            release()
        }
    }

    fun applyCenterCrop(textureView: TextureView) {
        val vw = videoWidth
        val vh = videoHeight
        val viewW = textureView.width.toFloat()
        val viewH = textureView.height.toFloat()
        if (vw <= 0 || vh <= 0 || viewW <= 0f || viewH <= 0f) return

        // Ajuste proporcional completo (fit-center): nunca deforma ni recorta textos/logos
        val videoRatio = vw.toFloat() / vh.toFloat()
        val viewRatio = viewW / viewH
        var scaleX = 1f
        var scaleY = 1f
        if (videoRatio > viewRatio) {
            scaleY = viewRatio / videoRatio
        } else {
            scaleX = videoRatio / viewRatio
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

    fun setPageActive(active: Boolean) {
        this.activePage = active
        if (!prepared) return
        runCatching {
            if (active && mediaPlayer?.isPlaying == false) {
                mediaPlayer?.start()
            } else if (!active && mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        }
    }

    fun pause() {
        if (prepared) {
            runCatching {
                if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
            }
        }
    }

    fun resumeIfActive() {
        if (prepared && activePage) {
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
