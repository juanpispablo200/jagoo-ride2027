package com.rideapp.driver.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.Primary

enum class DriverTab(
    val label: String,
    @DrawableRes val activeIconRes: Int,
    @DrawableRes val inactiveIconRes: Int,
) {
    HOME("Inicio", CoreR.drawable.ic_drv_inicio, CoreR.drawable.ic_drv_inicio_off),
    EARNINGS("Ganancias", CoreR.drawable.ic_drv_ganancias, CoreR.drawable.ic_drv_ganancias_off),
    ACTIVITY("Viajes", CoreR.drawable.ic_drv_viajes, CoreR.drawable.ic_drv_viajes_off),
    PROFILE("Cuenta", CoreR.drawable.ic_drv_cuenta, CoreR.drawable.ic_drv_cuenta_off),
}

@Composable
fun DriverBottomBar(
    selectedTab: DriverTab,
    onSelectTab: (DriverTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = BorderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DriverTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 56.dp)
                        .clickable(role = Role.Tab) { onSelectTab(tab) }
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .padding(bottom = 4.dp)
                            .background(
                                color = if (selected) Primary else Color.Transparent,
                                shape = RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp),
                            )
                            .size(height = 2.5.dp, width = 28.dp),
                    )
                    Icon(
                        painter = painterResource(id = if (selected) tab.activeIconRes else tab.inactiveIconRes),
                        contentDescription = tab.label,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Primary else Color(0xFF8A929E),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
