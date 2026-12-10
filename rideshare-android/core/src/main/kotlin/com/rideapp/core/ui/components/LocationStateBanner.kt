package com.rideapp.core.ui.components

import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class LocationBannerState {
    OK,
    PERMISSION_DENIED,
    PERMISSION_PERMANENTLY_DENIED,
    GPS_DISABLED,
    OFFLINE,
}

fun isGpsEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return runCatching {
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)
}

fun isNetworkAvailable(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

@Composable
fun LocationStateBanner(
    state: LocationBannerState,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == LocationBannerState.OK) return

    val context = LocalContext.current
    val isOffline = state == LocationBannerState.OFFLINE

    val bgColor = if (isOffline) Color(0xFFFDECEC) else Color(0xFFFEF6DC)
    val contentColor = if (isOffline) Color(0xFFB3261E) else Color(0xFF92400E)

    val title = when (state) {
        LocationBannerState.PERMISSION_DENIED -> "Permiso de ubicación requerido"
        LocationBannerState.PERMISSION_PERMANENTLY_DENIED -> "Ubicación bloqueada en Ajustes"
        LocationBannerState.GPS_DISABLED -> "GPS desactivado"
        LocationBannerState.OFFLINE -> "Sin conexión a internet"
        LocationBannerState.OK -> ""
    }

    val subtitle = when (state) {
        LocationBannerState.PERMISSION_DENIED -> "Activa el permiso para ver tu ubicación en el mapa."
        LocationBannerState.PERMISSION_PERMANENTLY_DENIED -> "Habilita la ubicación desde los ajustes de la app."
        LocationBannerState.GPS_DISABLED -> "Enciende el GPS para encontrar viajes cercanos."
        LocationBannerState.OFFLINE -> "Revisa tu Wi-Fi o datos móviles para continuar."
        LocationBannerState.OK -> ""
    }

    val actionLabel = when (state) {
        LocationBannerState.PERMISSION_DENIED -> "Permitir"
        LocationBannerState.PERMISSION_PERMANENTLY_DENIED -> "Ajustes"
        LocationBannerState.GPS_DISABLED -> "Activar GPS"
        LocationBannerState.OFFLINE -> null
        LocationBannerState.OK -> null
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isOffline) Icons.Default.WifiOff else Icons.Default.LocationOff,
                contentDescription = title,
                tint = contentColor,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f),
                )
            }
            if (actionLabel != null) {
                TextButton(
                    onClick = {
                        when (state) {
                            LocationBannerState.PERMISSION_DENIED -> onRequestPermission()
                            LocationBannerState.PERMISSION_PERMANENTLY_DENIED -> {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                            LocationBannerState.GPS_DISABLED -> {
                                val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                            else -> Unit
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = contentColor),
                ) {
                    Text(text = actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
