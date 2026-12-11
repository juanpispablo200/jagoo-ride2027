package com.rideapp.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rideapp.core.domain.model.PaymentMethod
import com.rideapp.core.domain.model.VehicleType
import java.util.Locale

/**
 * Tarjeta de selección de servicio para Taxi o Moto.
 * Muestra ícono, nombre, tiempo estimado de llegada, precio y selector de pago.
 */
@Composable
fun ServiceCard(
    vehicleType: VehicleType,
    estimatedArrivalMin: Int,
    fare: Double,
    isSelected: Boolean,
    walletBalance: Double,
    selectedPaymentMethod: PaymentMethod,
    onSelect: () -> Unit,
    onPaymentMethodChange: (PaymentMethod) -> Unit
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (isSelected) 2.dp else 1.dp

    OutlinedCard(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(borderWidth, borderColor),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (vehicleType) {
                            VehicleType.TAXI, VehicleType.TAXI_PLUS -> Icons.Filled.DirectionsCar
                            VehicleType.MOTO -> Icons.Filled.TwoWheeler
                        },
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = if (isSelected) MaterialTheme.colorScheme.primary
                               else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = when (vehicleType) {
                                VehicleType.TAXI -> "Taxi"
                                VehicleType.TAXI_PLUS -> "Taxi Plus"
                                VehicleType.MOTO -> "Moto"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "~$estimatedArrivalMin min de llegada",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = String.format(Locale.US, "$%.2f", fare),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(12.dp))

            // Selector de método de pago
            val balanceInsufficient = walletBalance < fare
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedPaymentMethod == PaymentMethod.CASH,
                    onClick = { onPaymentMethodChange(PaymentMethod.CASH) },
                    label = { Text("Efectivo") }
                )
                FilterChip(
                    selected = selectedPaymentMethod == PaymentMethod.BALANCE,
                    onClick = {
                        if (!balanceInsufficient) {
                            onPaymentMethodChange(PaymentMethod.BALANCE)
                        }
                    },
                    enabled = !balanceInsufficient,
                    label = { Text("Saldo") }
                )
            }

            if (balanceInsufficient) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = String.format(Locale.US, "Saldo insuficiente ($%.2f disponibles)", walletBalance),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE53935)
                )
            }
        }
    }
}
