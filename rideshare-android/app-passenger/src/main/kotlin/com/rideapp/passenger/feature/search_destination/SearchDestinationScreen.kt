package com.rideapp.passenger.feature.search_destination

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private data class LojaPlace(
    val id: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
)

// Solo se usa al escribir para acelerar búsqueda local en Loja si Places demora
private val LOJA_SEARCH_FALLBACK = listOf(
    LojaPlace("tebaida", "Parque Lineal La Tebaida", "Gardenias, Loja", -4.0176, -79.2059),
    LojaPlace("uide", "Universidad Internacional del Ecuador (UIDE)", "C. Agustín Carrión Palacios, Loja", -4.0063, -79.2116),
    LojaPlace("supermaxi", "Supermaxi La Pradera", "18 de Noviembre, Loja", -4.0088, -79.2032),
    LojaPlace("utpl", "Universidad Técnica Particular de Loja (UTPL)", "San Cayetano Alto, Loja", -3.9869, -79.1993),
    LojaPlace("terminal", "Terminal Terrestre de Loja", "Av. Isidro Ayora, Loja", -3.9817, -79.2044),
    LojaPlace("parque_central", "Parque Central de Loja", "Bolívar y José Antonio Eguiguren, Loja", -3.9931, -79.2042),
    LojaPlace("jipiro", "Parque Recreacional Jipiro", "Av. Salvador Bustamante Celi, Loja", -3.9722, -79.2036),
    LojaPlace("hospital", "Hospital Isidro Ayora", "Av. Iberoamérica, Loja", -3.9999, -79.2089),
)

@Composable
fun SearchDestinationScreen(
    onNavigateBack: () -> Unit,
    onDestinationSelected: (
        pickupLat: Double,
        pickupLng: Double,
        pickupAddress: String,
        destName: String,
        destLat: Double,
        destLng: Double,
    ) -> Unit,
    onPickOnMap: (pickupLat: Double, pickupLng: Double, pickupAddress: String) -> Unit,
    presetQuery: String? = null,
    viewModel: SearchDestinationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val horizontalMargin = rememberHorizontalMargin()

    var scheduleLabel by rememberSaveable { mutableStateOf("Iniciar viaje") }
    var riderLabel by rememberSaveable { mutableStateOf("Para mí") }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    LaunchedEffect(presetQuery) {
        if (!presetQuery.isNullOrBlank() && uiState.query.isBlank()) {
            viewModel.onQueryChange(presetQuery)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.navigationEvent.collect { dest ->
            keyboardController?.hide()
            onDestinationSelected(
                dest.pickupLat,
                dest.pickupLng,
                dest.pickupAddress,
                dest.name,
                dest.lat,
                dest.lng,
            )
        }
    }

    val trimmedQuery = uiState.query.trim()

    // Recientes REALES del usuario (nunca inventados)
    val matchingRecents = remember(uiState.recentDestinations, uiState.favoriteNames, trimmedQuery) {
        uiState.recentDestinations
            .filter { dest ->
                trimmedQuery.isEmpty() ||
                    dest.name.contains(trimmedQuery, ignoreCase = true) ||
                    dest.address.contains(trimmedQuery, ignoreCase = true)
            }
            .sortedByDescending { it.name in uiState.favoriteNames }
    }

    // Coincidencias locales SOLO cuando el usuario escribe algo
    val matchingLocalLoja = remember(trimmedQuery, matchingRecents) {
        if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            val recentNames = matchingRecents.map { it.name.lowercase() }.toSet()
            LOJA_SEARCH_FALLBACK.filter { place ->
                place.name.lowercase() !in recentNames && (
                    place.name.contains(trimmedQuery, ignoreCase = true) ||
                        place.address.contains(trimmedQuery, ignoreCase = true)
                    )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PassengerDarkColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .responsiveMaxWidth()
                .fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .align(Alignment.CenterStart),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = PassengerDarkColors.TextPrimary,
                    )
                }
                Text(
                    text = "Planifica tu viaje",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = PassengerDarkColors.TextPrimary,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalMargin),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PassengerDarkColors.Card,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            scheduleLabel = if (scheduleLabel == "Iniciar viaje") "Más tarde" else "Iniciar viaje"
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = PassengerDarkColors.TextPrimary, modifier = Modifier.size(16.dp))
                        Text(scheduleLabel, fontSize = 13.sp, color = PassengerDarkColors.TextPrimary, fontWeight = FontWeight.Medium)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PassengerDarkColors.Card,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            riderLabel = if (riderLabel == "Para mí") "Para otra persona" else "Para mí"
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = PassengerDarkColors.TextPrimary, modifier = Modifier.size(16.dp))
                        Text(riderLabel, fontSize = 13.sp, color = PassengerDarkColors.TextPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalMargin),
                shape = RoundedCornerShape(16.dp),
                color = PassengerDarkColors.Card,
                border = BorderStroke(1.5.dp, Color.White),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(20.dp)) {
                        Surface(shape = CircleShape, color = PassengerDarkColors.TextPrimary, modifier = Modifier.size(10.dp)) {}
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(26.dp)
                                .background(PassengerDarkColors.TextMuted),
                        )
                        Surface(shape = RoundedCornerShape(2.dp), color = PassengerDarkColors.TextPrimary, modifier = Modifier.size(9.dp)) {}
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.pickupAddress,
                            fontSize = 14.sp,
                            color = PassengerDarkColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                        HorizontalDivider(color = PassengerDarkColors.Border, modifier = Modifier.padding(vertical = 6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 40.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (uiState.query.isEmpty()) {
                                    Text("¿A dónde vas?", color = PassengerDarkColors.TextMuted, fontSize = 16.sp)
                                }
                                BasicTextField(
                                    value = uiState.query,
                                    onValueChange = { viewModel.onQueryChange(it) },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = PassengerDarkColors.TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    cursorBrush = SolidColor(Color.White),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester),
                                )
                            }
                            if (uiState.query.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.onQueryChange("") },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpiar búsqueda",
                                        tint = PassengerDarkColors.TextMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    if (uiState.isLoading) {
                        item(key = "loading_indicator") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = horizontalMargin, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = PassengerDarkColors.TextPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text("Buscando lugares...", fontSize = 13.sp, color = PassengerDarkColors.TextMuted)
                            }
                        }
                    }

                    uiState.error?.let { errorMsg ->
                        item(key = "error_banner") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PassengerDarkColors.ErrorBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = horizontalMargin, vertical = 8.dp),
                            ) {
                                Text(
                                    text = errorMsg,
                                    color = PassengerDarkColors.ErrorText,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }

                    // 1) Recientes reales con distancia en km
                    if (matchingRecents.isNotEmpty()) {
                        items(
                            items = matchingRecents,
                            key = { "recent_${it.name}_${it.lat}_${it.lng}" },
                        ) { dest ->
                            val km = formatDistanceKm(uiState.pickupLat, uiState.pickupLng, dest.lat, dest.lng)
                            DarkDestinationRow(
                                title = dest.name,
                                subtitle = dest.address.ifBlank { "Loja" },
                                distanceLabel = km,
                                isRecent = true,
                                isFavorite = dest.name in uiState.favoriteNames,
                                horizontalMargin = horizontalMargin,
                                onToggleFavorite = { viewModel.toggleFavorite(dest.name) },
                                onClick = { viewModel.onRecentDestinationSelected(dest) },
                            )
                            HorizontalDivider(
                                color = PassengerDarkColors.Border,
                                modifier = Modifier.padding(horizontal = horizontalMargin),
                            )
                        }
                    }

                    // 2) Resultados de Google Places cuando escribe
                    if (trimmedQuery.isNotEmpty() && uiState.suggestions.isNotEmpty()) {
                        items(
                            items = uiState.suggestions,
                            key = { "places_${it.placeId}" },
                        ) { prediction ->
                            val title = prediction.getPrimaryText(null).toString()
                            val subtitle = prediction.getSecondaryText(null).toString()
                            DarkDestinationRow(
                                title = title,
                                subtitle = subtitle,
                                distanceLabel = null,
                                isRecent = false,
                                isFavorite = title in uiState.favoriteNames,
                                horizontalMargin = horizontalMargin,
                                onToggleFavorite = { viewModel.toggleFavorite(title) },
                                onClick = { viewModel.onDestinationSelected(prediction) },
                            )
                            HorizontalDivider(
                                color = PassengerDarkColors.Border,
                                modifier = Modifier.padding(horizontal = horizontalMargin),
                            )
                        }
                    }

                    // 3) Coincidencias locales SOLO cuando el usuario escribe
                    if (matchingLocalLoja.isNotEmpty()) {
                        items(
                            items = matchingLocalLoja,
                            key = { "loja_${it.id}" },
                        ) { place ->
                            val km = formatDistanceKm(uiState.pickupLat, uiState.pickupLng, place.lat, place.lng)
                            DarkDestinationRow(
                                title = place.name,
                                subtitle = place.address,
                                distanceLabel = km,
                                isRecent = false,
                                isFavorite = place.name in uiState.favoriteNames,
                                horizontalMargin = horizontalMargin,
                                onToggleFavorite = { viewModel.toggleFavorite(place.name) },
                                onClick = {
                                    viewModel.onLocalDestinationSelected(
                                        name = place.name,
                                        address = place.address,
                                        lat = place.lat,
                                        lng = place.lng,
                                    )
                                },
                            )
                            HorizontalDivider(
                                color = PassengerDarkColors.Border,
                                modifier = Modifier.padding(horizontal = horizontalMargin),
                            )
                        }
                    }

                    // Estado honesto si el usuario aún no tiene viajes recientes y no ha escrito
                    if (trimmedQuery.isEmpty() && matchingRecents.isEmpty()) {
                        item(key = "empty_recents_hint") {
                            Text(
                                text = "Escribe una calle o lugar en Loja, o fija tu destino directamente en el mapa.",
                                fontSize = 13.sp,
                                color = PassengerDarkColors.TextMuted,
                                modifier = Modifier.padding(horizontal = horizontalMargin, vertical = 14.dp),
                            )
                        }
                    }

                    // 4) Establecer la ubicación en el mapa
                    item(key = "pick_on_map_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .clickable {
                                    keyboardController?.hide()
                                    onPickOnMap(
                                        uiState.pickupLat,
                                        uiState.pickupLng,
                                        uiState.pickupAddress,
                                    )
                                }
                                .padding(horizontal = horizontalMargin, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PassengerDarkColors.Card,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = null,
                                        tint = PassengerDarkColors.EmeraldBright,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Establecer la ubicación en el mapa",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PassengerDarkColors.TextPrimary,
                                )
                                Text(
                                    text = "Mueve el pin para elegir el punto exacto",
                                    fontSize = 12.sp,
                                    color = PassengerDarkColors.TextMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DarkDestinationRow(
    title: String,
    subtitle: String,
    distanceLabel: String?,
    isRecent: Boolean,
    isFavorite: Boolean,
    horizontalMargin: androidx.compose.ui.unit.Dp,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(onClick = onClick)
            .padding(start = horizontalMargin, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.width(44.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = PassengerDarkColors.Card,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isRecent) Icons.Default.AccessTime else Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = PassengerDarkColors.TextPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            if (!distanceLabel.isNullOrBlank()) {
                Text(
                    text = distanceLabel,
                    fontSize = 10.sp,
                    color = PassengerDarkColors.TextMuted,
                    maxLines = 1,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = PassengerDarkColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = PassengerDarkColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                contentDescription = if (isFavorite) "Quitar de favoritos" else "Guardar en favoritos",
                tint = if (isFavorite) Color(0xFFFACC15) else PassengerDarkColors.TextMuted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

private fun formatDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): String {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    val km = 2 * r * asin(sqrt(a.coerceIn(0.0, 1.0)))
    return String.format(Locale("es", "EC"), "%.1f km", km)
}
