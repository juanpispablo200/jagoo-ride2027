package com.rideapp.passenger.feature.search_destination

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.core.ui.theme.BackgroundLight
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.ErrorColor
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TextSecondary

@Composable
fun SearchDestinationScreen(
    onNavigateBack: () -> Unit,
    onDestinationSelected: (name: String, lat: Double, lng: Double) -> Unit,
    presetQuery: String? = null,
    viewModel: SearchDestinationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    LaunchedEffect(presetQuery) {
        if (!presetQuery.isNullOrBlank() && uiState.query.isBlank()) {
            viewModel.onQueryChange(presetQuery)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.navigationEvent.collect { dest ->
            onDestinationSelected(dest.name, dest.lat, dest.lng)
        }
    }

    Scaffold(
        containerColor = Color.White,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(innerPadding)
        ) {
            // ── Cabecera: Flecha + "Planifica tu viaje" ───────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = OnBackgroundLight,
                    )
                }
                Text(
                    text = "Planifica tu viaje",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = OnBackgroundLight,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            // ── Chips: Iniciar viaje · Para mí ────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = BackgroundLight,
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
                        Text("Iniciar viaje", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = OnBackgroundLight)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = BackgroundLight,
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
                        Text("Para mí", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = OnBackgroundLight)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ── Caja combinada Origen + Destino con conector vertical ─────────
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, Primary),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Conector visual ● — | — ▪
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(20.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Primary,
                            modifier = Modifier.size(10.dp),
                        ) {}
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(26.dp)
                                .background(BorderSubtle)
                        )
                        Surface(
                            shape = RoundedCornerShape(2.dp),
                            color = OnBackgroundLight,
                            modifier = Modifier.size(9.dp),
                        ) {}
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tu ubicación actual",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                        HorizontalDivider(
                            color = BorderSubtle,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (uiState.query.isEmpty()) {
                                Text(
                                    text = "¿A dónde vas?",
                                    color = TextSecondary,
                                    fontSize = 16.sp,
                                )
                            }
                            BasicTextField(
                                value = uiState.query,
                                onValueChange = { viewModel.onQueryChange(it) },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = OnBackgroundLight,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                cursorBrush = SolidColor(Primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // ── Lista de recientes / sugerencias ──────────────────────────────
            Box(modifier = Modifier.weight(1f)) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        color = Primary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                uiState.error?.let { errorMsg ->
                    Text(
                        text = errorMsg,
                        color = ErrorColor,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp),
                    )
                }

                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (uiState.query.isEmpty()) {
                        items(uiState.recentDestinations) { dest ->
                            DestinationRow(
                                title = dest.name,
                                subtitle = dest.address.ifBlank { "Loja" },
                                isRecent = true,
                                onClick = { viewModel.onRecentDestinationSelected(dest) },
                            )
                            HorizontalDivider(
                                color = BorderSubtle,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    } else {
                        items(uiState.suggestions) { prediction ->
                            DestinationRow(
                                title = prediction.getPrimaryText(null).toString(),
                                subtitle = prediction.getSecondaryText(null).toString(),
                                isRecent = false,
                                onClick = { viewModel.onDestinationSelected(prediction) },
                            )
                            HorizontalDivider(
                                color = BorderSubtle,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }

                    // Acción inferior: Establece la ubicación en el mapa
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDestinationSelected("Punto en el mapa, Loja", -3.9985, -79.2047)
                                }
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PrimaryContainer,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = null,
                                        tint = Primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Establece la ubicación en el mapa",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = OnBackgroundLight,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationRow(
    title: String,
    subtitle: String,
    isRecent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = BackgroundLight,
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isRecent) Icons.Default.AccessTime else Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = if (isRecent) OnBackgroundLight else Primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = OnBackgroundLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Default.StarBorder,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}
