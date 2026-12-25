package com.rideapp.core.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.rideapp.core.domain.model.AdCampaign
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.JagooGreen
import com.rideapp.core.ui.theme.JagooYellow
import com.rideapp.core.ui.theme.TextSecondary

/**
 * Carrusel institucional de anuncios propios (Banners y Videos cortos) cargados en vivo desde Supabase.
 * Al tocar un anuncio de video o con enlace, registra el clic y abre el destino en el navegador/reproductor.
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

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = JagooGreen,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .width(if (campaigns.size == 1) 320.dp else 284.dp)
                        .height(126.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onClick(ad)
                            val urlToOpen = ad.targetUrl?.takeIf { it.isNotBlank() }
                                ?: if (ad.isVideo) ad.mediaUrl else null
                            if (!urlToOpen.isNullOrBlank()) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(urlToOpen))
                                    )
                                }
                            }
                        },
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!ad.isVideo) {
                            AsyncImage(
                                model = ad.mediaUrl,
                                contentDescription = ad.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Gradiente institucional legible
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x33181B2A),
                                            Color(0xCC181B2A),
                                        )
                                    )
                                )
                        )

                        if (ad.isVideo) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .size(34.dp)
                                    .background(JagooYellow, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Ver video",
                                    tint = JagooGreen,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(12.dp),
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
                                    color = Color.White.copy(alpha = 0.85f),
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
