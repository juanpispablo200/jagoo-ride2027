package com.rideapp.passenger.feature.auth.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val RideEmerald = Color(0xFF0B5D2E)
private val RideMintBg = Color(0xFFE8F3EE)
private val RideSoftButton = Color(0xFFF3F5F4)
private val RideInk = Color(0xFF111C18)
private val RideMuted = Color(0xFF6B7280)

@Composable
fun WelcomeScreen(
    onContinueWithPhone: (String) -> Unit,
    onContinueWithEmail: () -> Unit,
    onFindAccount: () -> Unit,
) {
    var phoneInput by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .imePadding()
        ) {
            // ── Ilustración superior estilo mapa isométrico ───────────────────
            WelcomeMapHero()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "Te damos la bienvenida a\nRideApp",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        lineHeight = 32.sp,
                    ),
                    color = RideInk,
                )

                Spacer(Modifier.height(20.dp))

                // ── Fila País (+593) + Teléfono ───────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RideSoftButton,
                        border = BorderStroke(1.dp, Color(0xFFE2E8E5)),
                        modifier = Modifier.height(56.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(text = "\uD83C\uDDEA\uD83C\uDDE8", fontSize = 20.sp)
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Ecuador",
                                tint = RideInk,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { input ->
                            phoneInput = input.filter { it.isDigit() || it == '+' }.take(13)
                        },
                        placeholder = {
                            Text("Número de teléfono", color = RideMuted)
                        },
                        prefix = {
                            Text(
                                text = "+593 ",
                                fontWeight = FontWeight.Medium,
                                color = RideInk,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RideEmerald,
                            unfocusedBorderColor = Color(0xFFD5DDD9),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = RideInk,
                            unfocusedTextColor = RideInk,
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(16.dp))

                // ── Botón principal: Continuar ────────────────────────────────
                Button(
                    onClick = {
                        val cleaned = phoneInput.trim()
                        val normalized = when {
                            cleaned.isEmpty() -> ""
                            cleaned.startsWith("+") -> cleaned
                            cleaned.startsWith("0") -> "+593${cleaned.drop(1)}"
                            else -> "+593$cleaned"
                        }
                        onContinueWithPhone(normalized)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RideEmerald,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Text(
                        text = "Continuar",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(Modifier.height(20.dp))

                // ── Separador "o" ─────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE5E9E7))
                    Text(
                        text = "  o  ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RideMuted,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE5E9E7))
                }

                Spacer(Modifier.height(16.dp))

                // ── Continúa con Google ───────────────────────────────────────
                Surface(
                    onClick = {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Google Sign-In listo para activar en Supabase Auth. Usa correo por ahora."
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = RideSoftButton,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "G",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF4285F4),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Continúa con Google",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = RideInk,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── Continuar con el correo electrónico ───────────────────────
                Surface(
                    onClick = onContinueWithEmail,
                    shape = RoundedCornerShape(14.dp),
                    color = RideSoftButton,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = RideInk,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Continuar con el correo electrónico",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = RideInk,
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE5E9E7))
                    Text(
                        text = "  o  ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RideMuted,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE5E9E7))
                }

                Spacer(Modifier.height(8.dp))

                // ── Buscar mi cuenta / Iniciar sesión ─────────────────────────
                TextButton(
                    onClick = onFindAccount,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonSearch,
                        contentDescription = null,
                        tint = RideInk,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Buscar mi cuenta",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RideInk,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeMapHero() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .background(RideMintBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right emerald accent band (like Uber's blue corner, in RideApp emerald)
            val cornerPath = Path().apply {
                moveTo(w * 0.52f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.42f)
                close()
            }
            drawPath(cornerPath, color = RideEmerald)

            // Stylized isometric street grid
            val roadColor = Color.White
            val roadStroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Square)

            drawLine(roadColor, Offset(-w * 0.1f, h * 0.45f), Offset(w * 0.65f, -h * 0.05f), strokeWidth = 14.dp.toPx())
            drawLine(roadColor, Offset(0f, h * 0.78f), Offset(w * 0.95f, h * 0.15f), strokeWidth = 14.dp.toPx())
            drawLine(roadColor, Offset(w * 0.25f, h * 1.05f), Offset(w * 1.05f, h * 0.52f), strokeWidth = 14.dp.toPx())

            drawLine(roadColor, Offset(w * 0.15f, 0f), Offset(w * 0.92f, h * 0.65f), strokeWidth = 12.dp.toPx())
            drawLine(roadColor, Offset(-w * 0.05f, h * 0.25f), Offset(w * 0.72f, h * 0.98f), strokeWidth = 12.dp.toPx())

            // Route path from car to destination pin
            val routePath = Path().apply {
                moveTo(w * 0.68f, h * 0.80f)
                lineTo(w * 0.28f, h * 0.48f)
                lineTo(w * 0.44f, h * 0.34f)
            }
            drawPath(
                path = routePath,
                color = RideInk,
                style = Stroke(
                    width = 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
            )
            // Start dot
            drawCircle(color = RideInk, radius = 5.dp.toPx(), center = Offset(w * 0.68f, h * 0.80f))
            drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(w * 0.68f, h * 0.80f))
            // End dot under pin
            drawCircle(color = RideInk, radius = 4.dp.toPx(), center = Offset(w * 0.44f, h * 0.34f))
        }

        // Red destination pin
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = Color(0xFFEF4444),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 28.dp, end = 36.dp)
                .size(56.dp),
        )

        // Car badge on route
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp, start = 48.dp)
                .size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = "RideApp",
                    tint = RideEmerald,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}
