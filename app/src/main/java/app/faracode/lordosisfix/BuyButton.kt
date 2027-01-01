package app.faracode.lordosisfix

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*
import kotlin.math.PI
import kotlin.math.sin

// دکمه‌ی خرید هم‌رنگ تم: موج‌هایی که از لبه‌ی دکمه بیرون می‌روند و محو می‌شوند
@Composable
fun BuyButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    // یک ساعت مشترک: اول آیکون‌ها می‌تپند و همان لحظه موج از دکمه بیرون می‌رود
    val cycle by rememberInfiniteTransition(label = "buy").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "cycle"
    )
    // ترتیب هر دور: دکمه کمی بلند می‌شود، برقی از رویش می‌گذرد، موج بیرون می‌رود و مکث
    fun beat() = if (cycle < 0.3f) sin(cycle / 0.3f * PI.toFloat()) else 0f
    val accent = Mint

    Box(
        modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 6.dp).height(58.dp)
            .graphicsLayer {
                scaleX = 1f + beat() * 0.022f
                scaleY = scaleX
            }
            .drawBehind {
                // موج از اوج تپش (۰٫۱۵) شروع می‌شود
                val t = ((cycle - 0.15f) / 0.55f)
                if (t in 0f..1f) {
                    val out = 1f - (1f - t) * (1f - t)
                    val grow = 9.dp.toPx() * out
                    drawRoundRect(
                        accent.copy(alpha = 0.52f * (1f - t)),
                        topLeft = Offset(-grow, -grow),
                        size = Size(size.width + grow * 2, size.height + grow * 2),
                        cornerRadius = CornerRadius(18.dp.toPx() + grow),
                        style = Stroke(1.5.dp.toPx())
                    )
                }
            }
            .clip(RoundedCornerShape(18.dp))
            .background(ButtonGradient)
            .clickable(onClick = onClick)
            .drawWithContent {
                drawContent()
                val t = (cycle - 0.08f) / 0.36f
                if (t in 0f..1f) {
                    // نوار نور مورب و نرم
                    val eased = t * t * (3f - 2f * t)
                    val width = size.width * 0.35f
                    val x = -width * 1.5f + (size.width + width * 2f) * eased
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.38f), Color.Transparent),
                            start = Offset(x, 0f), end = Offset(x + width, size.height)
                        )
                    )
                }
            }
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_sparkles), null,
                Modifier.size(24.dp).graphicsLayer {
                    scaleX = 1f + beat() * 0.12f
                    scaleY = scaleX
                    rotationZ = beat() * 18f
                },
                tint = OnButton
            )
            Text(text, Modifier.weight(1f), color = OnButton, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            // فلش کمی به جلو (چپ) می‌رود و برمی‌گردد
            Icon(
                painterResource(R.drawable.ic_chevron_left), null,
                Modifier.size(22.dp).graphicsLayer { translationX = -beat() * 2.6.dp.toPx() },
                tint = OnButton
            )
        }
    }
}