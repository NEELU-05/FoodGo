package com.foodgo.app.features.tracking

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.core.ui.theme.CrimsonPrimary
import com.foodgo.app.core.ui.theme.SaffronSecondary
import com.foodgo.app.core.ui.theme.VegEmerald

@Composable
fun DeliveryRouteRadarMap(
    restaurantName: String,
    deliveryAddressSummary: String,
    status: OrderStatus?,
    targetProgress: Float,
    distanceText: String,
    etaMinutes: Int,
    riderName: String,
    modifier: Modifier = Modifier
) {
    val isMoving = status == OrderStatus.PICKED_UP || status == OrderStatus.OUT_FOR_DELIVERY
    val isDelivered = status == OrderStatus.DELIVERED
    val isAtRestaurant = !isMoving && !isDelivered

    // Target route progress: strictly 0f when at restaurant; advances along road only once picked up!
    val effectiveTarget = when {
        isDelivered -> 1.0f
        status == OrderStatus.OUT_FOR_DELIVERY -> 0.88f
        status == OrderStatus.PICKED_UP -> 0.50f
        else -> 0.0f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = effectiveTarget,
        animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
        label = "RiderProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "RadarTransitions")
    val pulseWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RadarWave"
    )

    // Gentle live driving motion along road curve when rider is in active transit
    val driveVibe by infiniteTransition.animateFloat(
        initialValue = -0.012f,
        targetValue = 0.012f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "DriveVibe"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141A26)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // 1. Stylized Night City Background
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF131824), Color(0xFF1B2332))
                    )
                )

                // 2. City River Stream (Mahananda River Contour)
                val riverPath = Path().apply {
                    moveTo(0f, h * 0.45f)
                    cubicTo(w * 0.35f, h * 0.35f, w * 0.55f, h * 0.65f, w, h * 0.55f)
                    lineTo(w, h * 0.65f)
                    cubicTo(w * 0.55f, h * 0.75f, w * 0.35f, h * 0.45f, 0f, h * 0.55f)
                    close()
                }
                drawPath(riverPath, color = Color(0xFF162A3E))

                // 3. City Street Grid Layout (Siliguri Grid Lines)
                val streetColor = Color(0xFF222B3D)
                drawLine(streetColor, Offset(0f, h * 0.28f), Offset(w, h * 0.28f), strokeWidth = 2.dp.toPx())
                drawLine(streetColor, Offset(0f, h * 0.82f), Offset(w, h * 0.82f), strokeWidth = 2.dp.toPx())
                drawLine(streetColor, Offset(w * 0.30f, 0f), Offset(w * 0.30f, h), strokeWidth = 2.dp.toPx())
                drawLine(streetColor, Offset(w * 0.72f, 0f), Offset(w * 0.72f, h), strokeWidth = 2.dp.toPx())
                drawLine(streetColor, Offset(0f, h * 0.1f), Offset(w * 0.9f, h), strokeWidth = 3.dp.toPx())

                // 4. Delivery Route Bezier Points
                val p0 = Offset(w * 0.16f, h * 0.75f) // Restaurant (Siliguri Commercial Hub)
                val p1 = Offset(w * 0.38f, h * 0.24f) // Sevoke Rd Turn
                val p2 = Offset(w * 0.64f, h * 0.84f) // Panitanki Crossing
                val p3 = Offset(w * 0.86f, h * 0.30f) // Customer Destination

                val routePath = Path().apply {
                    moveTo(p0.x, p0.y)
                    cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
                }

                // Base Highway Track (Dashed Dark Road)
                drawPath(
                    path = routePath,
                    color = Color(0xFF2B364C),
                    style = Stroke(
                        width = 8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                )
                drawPath(
                    path = routePath,
                    color = Color(0xFF455577),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
                        cap = StrokeCap.Round
                    )
                )

                // Traveled Route Glow Line: Only draws when moving or delivered!
                val pathMeasure = PathMeasure()
                pathMeasure.setPath(routePath, false)
                val totalLength = pathMeasure.length

                val currentT = when {
                    isDelivered -> 1.0f
                    isMoving -> (animatedProgress + driveVibe).coerceIn(0.04f, 0.96f)
                    else -> 0.0f
                }

                if (currentT > 0.01f) {
                    val traveledLength = totalLength * currentT
                    val activeSubPath = Path()
                    pathMeasure.getSegment(0f, traveledLength, activeSubPath, true)

                    drawPath(
                        path = activeSubPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(CrimsonPrimary, SaffronSecondary, VegEmerald),
                            startX = 0f,
                            endX = w
                        ),
                        style = Stroke(
                            width = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    )
                }

                // Calculate Current Rider Coordinate along Bezier
                val invT = 1f - currentT
                val riderX = invT * invT * invT * p0.x +
                    3f * invT * invT * currentT * p1.x +
                    3f * invT * currentT * currentT * p2.x +
                    currentT * currentT * currentT * p3.x
                val riderY = invT * invT * invT * p0.y +
                    3f * invT * invT * currentT * p1.y +
                    3f * invT * currentT * currentT * p2.y +
                    currentT * currentT * currentT * p3.y
                val riderPos = Offset(riderX, riderY)

                // Derivative for Heading Angle
                val dx = 3f * invT * invT * (p1.x - p0.x) +
                    6f * invT * currentT * (p2.x - p1.x) +
                    3f * currentT * currentT * (p3.x - p2.x)
                val dy = 3f * invT * invT * (p1.y - p0.y) +
                    6f * invT * currentT * (p2.y - p1.y) +
                    3f * currentT * currentT * (p3.y - p2.y)
                val headingAngle = Math.toDegrees(Math.atan2(dy.toDouble(), dx.toDouble())).toFloat()

                // Headlight beam projecting forward when rider is actively moving
                if (isMoving) {
                    val beamLength = 28.dp.toPx()
                    val rad = Math.toRadians(headingAngle.toDouble())
                    val beamEnd = Offset(
                        riderPos.x + beamLength * Math.cos(rad).toFloat(),
                        riderPos.y + beamLength * Math.sin(rad).toFloat()
                    )
                    drawLine(
                        color = Color(0x66FEF08A),
                        start = riderPos,
                        end = beamEnd,
                        strokeWidth = 8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Radar Pulse Waves radiating from Rider
                if (!isDelivered && status != OrderStatus.CANCELLED) {
                    val maxRadius = if (isMoving) 34.dp.toPx() else 20.dp.toPx()
                    val pulseRadius = 14.dp.toPx() + (pulseWave * maxRadius)
                    val pulseAlpha = (1f - pulseWave) * (if (isMoving) 0.7f else 0.4f)
                    drawCircle(
                        color = if (isMoving) VegEmerald.copy(alpha = pulseAlpha) else SaffronSecondary.copy(alpha = pulseAlpha),
                        radius = pulseRadius,
                        center = riderPos,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // 6. Restaurant Start Node Pin (P0)
                drawCircle(color = Color(0x66E23744), radius = 16.dp.toPx(), center = p0)
                drawCircle(color = CrimsonPrimary, radius = 11.dp.toPx(), center = p0)
                drawCircle(color = Color.White, radius = 4.dp.toPx(), center = p0)

                // 7. Customer Destination Node Pin (P3)
                drawCircle(color = Color(0x663B82F6), radius = 16.dp.toPx(), center = p3)
                drawCircle(color = Color(0xFF3B82F6), radius = 11.dp.toPx(), center = p3)
                drawCircle(color = Color.White, radius = 4.dp.toPx(), center = p3)

                // 8. Rider Node Marker at riderPos
                drawCircle(color = if (isMoving) VegEmerald else SaffronSecondary, radius = 14.dp.toPx(), center = riderPos)
                drawCircle(color = Color(0xFF0F172A), radius = 11.dp.toPx(), center = riderPos)
                drawCircle(color = if (isMoving) Color(0xFFFBBF24) else Color.White, radius = 5.dp.toPx(), center = riderPos)
            }

            // Top-Left Floating Info Chip: ETA & Distance
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xE60D131F),
                border = BorderStroke(1.dp, Color(0x33FFFFFF))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isDelivered) Icons.Default.CheckCircle else Icons.Default.Timer,
                        contentDescription = null,
                        tint = if (isDelivered) VegEmerald else SaffronSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isDelivered) {
                            "Delivered safely"
                        } else {
                            "$etaMinutes mins • $distanceText"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            // Top-Right Live Tracking Badge
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xE60D131F),
                border = BorderStroke(1.dp, Color(0x33FFFFFF))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isDelivered -> VegEmerald
                                    isMoving -> Color(0xFF22C55E)
                                    else -> SaffronSecondary
                                }
                            )
                    )
                    Text(
                        text = when {
                            isDelivered -> "DELIVERED"
                            isMoving -> "RIDER ON ROAD"
                            else -> "KITCHEN PREP"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFFCBD5E1)
                    )
                }
            }

            // Restaurant Tag Pill (Bottom Left near P0)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 48.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xDD0D131F)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        tint = CrimsonPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = restaurantName.take(18),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = Color(0xFFE2E8F0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Customer Destination Tag Pill (Top Right near P3)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 46.dp, end = 12.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xDD0D131F)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Your Home",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = Color(0xFFE2E8F0)
                    )
                }
            }

            // Bottom Floating Bar: Live Action Status
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xEE1E293B),
                border = BorderStroke(1.dp, Color(0x22FFFFFF))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0F172A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isDelivered -> Icons.Default.CheckCircle
                                    status == OrderStatus.OUT_FOR_DELIVERY -> Icons.Default.DeliveryDining
                                    else -> Icons.Default.TwoWheeler
                                },
                                contentDescription = null,
                                tint = if (isMoving || isDelivered) VegEmerald else SaffronSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column {
                            Text(
                                text = when (status) {
                                    OrderStatus.ORDER_PLACED -> "Order confirmed with $restaurantName"
                                    OrderStatus.RESTAURANT_ACCEPTED -> "Kitchen confirmed & starting prep"
                                    OrderStatus.PREPARING -> "Chef cooking fresh • Rider at restaurant"
                                    OrderStatus.READY_FOR_PICKUP -> "Food packed • Rider picking up order"
                                    OrderStatus.PICKED_UP -> "🛵 $riderName picked up parcel • On the road!"
                                    OrderStatus.OUT_FOR_DELIVERY -> "🛵 $riderName is 4 mins away • Approaching your door"
                                    OrderStatus.DELIVERED -> "Delivered safely at your door"
                                    else -> "Order processing"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isMoving) "Rider navigating Siliguri delivery route" else "Rider waiting at restaurant in Siliguri",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    // Progress percentage badge
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = (if (isMoving || isDelivered) VegEmerald else SaffronSecondary).copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = when {
                                isDelivered -> "100%"
                                status == OrderStatus.OUT_FOR_DELIVERY -> "88%"
                                status == OrderStatus.PICKED_UP -> "50%"
                                else -> "Waiting"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isMoving || isDelivered) VegEmerald else SaffronSecondary
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
