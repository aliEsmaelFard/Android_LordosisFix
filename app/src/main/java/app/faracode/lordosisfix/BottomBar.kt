package app.faracode.lordosisfix

import android.content.pm.ApplicationInfo
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.faracode.lordosisfix.ui.theme.*

private val LineWidth = 40.dp
private val GlowWidth = 64.dp

// منوی مینیمال با خط کشسان بالای صفحه‌ی انتخاب‌شده و نور نرم زیر آن
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BottomBar(tabs: List<Triple<String, String, Int>>, route: String?, onSelect: (String) -> Unit) {
    val context = LocalContext.current
    val debug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    val current = tabs.indexOfFirst { it.first == route }.coerceAtLeast(0)
    val height = 48.dp + with(LocalDensity.current) { 24.sp.toDp() }
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)

    Box(
        Modifier.fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = Mint, spotColor = Mint)
            .background(CardColor, shape)
            .navigationBarsPadding()
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(height)) {
            val tab = maxWidth / tabs.size
            val move = updateTransition(current, label = "tab")

            // لبه‌ی جلویی زودتر می‌رسد؛ همین خط را کش می‌دهد
            val start by move.animateDp(
                transitionSpec = {
                    if (targetState > initialState) tween(380, delayMillis = 60) else tween(200)
                },
                label = "start"
            ) { tab * it + (tab - LineWidth) / 2 }
            val end by move.animateDp(
                transitionSpec = {
                    if (targetState > initialState) tween(200) else tween(380, delayMillis = 60)
                },
                label = "end"
            ) { tab * it + (tab + LineWidth) / 2 }
            val glow by move.animateDp(
                transitionSpec = { spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow) },
                label = "glow"
            ) { tab * it + (tab - GlowWidth) / 2 }

            // نوری که از خط به پایین می‌تابد
            Box(
                Modifier.offset(x = glow).size(GlowWidth, height)
                    .background(Brush.verticalGradient(listOf(Mint.copy(alpha = 0.28f), Color.Transparent)))
            )
            Box(
                Modifier.offset(x = start).size((end - start).coerceAtLeast(0.dp), 4.dp)
                    .background(Mint, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
            )

            Row(Modifier.fillMaxSize().selectableGroup()) {
                tabs.forEachIndexed { index, (target, label, icon) ->
                    val on = index == current
                    val color by animateColorAsState(if (on) Mint else TextSub, tween(300), label = "color")
                    val iconTop by animateDpAsState(if (on) 15.dp else 24.dp, tween(300), label = "icon")
                    val scale by animateFloatAsState(
                        if (on) 1.15f else 1f,
                        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
                        label = "scale"
                    )
                    val shown by animateFloatAsState(if (on) 1f else 0f, tween(300), label = "text")

                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                role = Role.Tab,
                                // موقت (فقط debug): نگه‌داشتن «حساب» اعلان آزمایشی می‌فرستد
                                onLongClick = if (debug && target == "account") {
                                    { showTestReminder(context) }
                                } else null,
                                onClick = { onSelect(target) }
                            )
                            .semantics { selected = on }
                    ) {
                        Icon(
                            painterResource(icon),
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.align(Alignment.TopCenter).offset(y = iconTop).size(24.dp)
                                .graphicsLayer { scaleX = scale; scaleY = scale }
                        )
                        Text(
                            label,
                            color = color,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp)
                                .graphicsLayer {
                                    alpha = shown
                                    translationY = (1f - shown) * 6.dp.toPx()
                                }
                        )
                    }
                }
            }
        }
    }
}