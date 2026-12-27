package com.rideapp.passenger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rideapp.core.R as CoreR
import androidx.compose.ui.draw.alpha

enum class PassengerTab(val label: String, @DrawableRes val iconRes: Int) {
    HOME("Inicio", CoreR.drawable.ic_tena_inicio),
    OPTIONS("Opciones", CoreR.drawable.ic_driver_mi_taxi),
    ACTIVITY("Actividad", CoreR.drawable.ic_driver_historial),
    ACCOUNT("Cuenta", CoreR.drawable.ic_tena_perfil),
}

@Composable
fun RideAppBottomBar(
    selectedTab: PassengerTab,
    onSelectTab: (PassengerTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = Color(0xFFEAEAEA))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PassengerTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val contentColor = if (selected) Color(0xFF0B6B4F) else Color(0xFF8A929E)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 56.dp)
                        .clickable(
                            role = Role.Tab,
                            onClick = { onSelectTab(tab) },
                        )
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.42f)
                            .height(2.5.dp)
                            .background(
                                color = if (selected) Color(0xFF0B6B4F) else Color.Transparent,
                                shape = RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp),
                            ),
                    )
                    Spacer(Modifier.height(2.dp))
                    val isDuotone = tab == PassengerTab.OPTIONS || tab == PassengerTab.ACTIVITY
                    Icon(
                        painter = painterResource(id = tab.iconRes),
                        contentDescription = tab.label,
                        tint = if (isDuotone) Color.Unspecified else contentColor,
                        modifier = Modifier.size(if (isDuotone) 24.dp else 22.dp).alpha(if (selected) 1f else 0.55f),
                    )
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
