package com.evolve.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.evolve.app.R
import com.evolve.app.ui.Strings
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.ObsidianBlack
import com.evolve.app.ui.theme.SteelGray

/**
 * Interruptor animado de tema: la bolita se desliza con rebote, el ícono gira y cambia
 * de sol a luna. Los colores de toda la app hacen la transición en EvolveTheme.
 */
@Composable
fun ThemeToggle(dark: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val thumbOffset by animateDpAsState(
        targetValue = if (dark) 30.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "thumb"
    )
    val rotation by animateFloatAsState(
        targetValue = if (dark) 360f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "icon-rotation"
    )

    Box(
        modifier = modifier
            .size(width = 68.dp, height = 38.dp)
            .clip(CircleShape)
            .background(if (dark) ObsidianBlack else SteelGray.copy(alpha = 0.35f))
            .toggleable(value = dark, role = Role.Switch, onValueChange = onToggle)
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(30.dp)
                .clip(CircleShape)
                .background(EvolutionLime),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = dark,
                transitionSpec = { (fadeIn() + scaleIn()) togetherWith (fadeOut() + scaleOut()) },
                label = "icon"
            ) { isDark ->
                Icon(
                    imageVector = if (isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    contentDescription = Strings.get(if (isDark) R.string.theme_dark else R.string.theme_light),
                    tint = ObsidianBlack,
                    modifier = Modifier.size(18.dp).rotate(rotation)
                )
            }
        }
    }
}
