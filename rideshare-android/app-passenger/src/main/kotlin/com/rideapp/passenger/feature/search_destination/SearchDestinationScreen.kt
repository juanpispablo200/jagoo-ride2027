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

private val DarkBg = Color(0xFF111111)
private val DarkCard = Color(0xFF1E1E1E)
private val DarkBorder = Color(0xFF2E2E2E)
private val DarkMuted = Color(0xFFA0A0A0)

private val LOJA_SUGGESTED = listOf(
    Triple("Parque Lineal La Tebaida", "Gardenias, Loja", Pair(-4.0176, -79.2059)),
    Triple("Universidad Internacional (UIDE)", "C. Agustín Carrión Palacios, Loja", Pair(-4.0063, -79.2116)),
    Triple("Supermaxi La Pradera", "18 de Noviembre, Loja", Pair(-4.0088, -79.2032)),
)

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

    Scaffold(containerColor = DarkBg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Text(
                    text = "Planifica tu viaje",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = DarkCard, border = BorderStroke(1.dp, DarkBorder)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Iniciar viaje", fontSize = 13.sp, color = Color.White)
                    }
                }
                Surface(shape = RoundedCornerShape(20.dp), color = DarkCard, border = BorderStroke(1.dp, DarkBorder)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Para mí", fontSize = 13.sp, color = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Caja blanca delineada Origen + Destino
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(16.dp),
                color = DarkCard,
                border = BorderStroke(1.5.dp, Color.White),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(20.dp)) {
                        Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(10.dp)) {}
                        Box(modifier = Modifier.width(2.dp).height(26.dp).background(DarkMuted))
                        Surface(shape = RoundedCornerShape(2.dp), color = Color.White, modifier = Modifier.size(9.dp)) {}
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tu ubicación actual", fontSize = 15.sp, color = Color.White, modifier = Modifier.padding(vertical = 4.dp))
                        HorizontalDivider(color = DarkBorder, modifier = Modifier.padding(vertical = 6.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (uiState.query.isEmpty()) {
                                Text("¿A dónde vas?", color = DarkMuted, fontSize = 16.sp)
                            }
                            BasicTextField(
                                value = uiState.query,
                                onValueChange = { viewModel.onQueryChange(it) },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium),
                                cursorBrush = SolidColor(Color.White),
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

            Box(modifier = Modifier.weight(1f)) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
                }

                uiState.error?.let { errorMsg ->
                    Text(
                        text = errorMsg,
                        color = Color(0xFFFCA5A5),
                        fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.TopCenter).padding(16.dp),
                    )
                }

                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (uiState.query.isEmpty()) {
                        if (uiState.recentDestinations.isNotEmpty()) {
                            items(uiState.recentDestinations) { dest ->
                                DarkDestinationRow(
                                    title = dest.name,
                                    subtitle = dest.address.ifBlank { "Loja" },
                                    isRecent = true,
                                    onClick = { viewModel.onRecentDestinationSelected(dest) },
                                )
                                HorizontalDivider(color = DarkBorder, modifier = Modifier.padding(horizontal = 20.dp))
                            }
                        } else {
                            items(LOJA_SUGGESTED) { (name, addr, coords) ->
                                DarkDestinationRow(
                                    title = name,
                                    subtitle = addr,
                                    isRecent = true,
                                    onClick = { onDestinationSelected(name, coords.first, coords.second) },
                                )
                                HorizontalDivider(color = DarkBorder, modifier = Modifier.padding(horizontal = 20.dp))
                            }
                        }
                    } else {
                        items(uiState.suggestions) { prediction ->
                            DarkDestinationRow(
                                title = prediction.getPrimaryText(null).toString(),
                                subtitle = prediction.getSecondaryText(null).toString(),
                                isRecent = false,
                                onClick = { viewModel.onDestinationSelected(prediction) },
                            )
                            HorizontalDivider(color = DarkBorder, modifier = Modifier.padding(horizontal = 20.dp))
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDestinationSelected("Punto en el mapa, Loja", -3.9985, -79.2047) }
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(shape = CircleShape, color = DarkCard, modifier = Modifier.size(38.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text("Establece la ubicación en el mapa", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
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
        Surface(shape = CircleShape, color = DarkCard, modifier = Modifier.size(38.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isRecent) Icons.Default.AccessTime else Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 12.sp, color = DarkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Default.StarBorder, contentDescription = null, tint = DarkMuted, modifier = Modifier.size(20.dp))
    }
}
