package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class InitialsAvatarTone {
    Peach,
    Teal,
}

private val Whitespace = Regex("\\s+")

/** First letter of the first and last word, uppercased; one word uses its first letter. */
fun initialsOf(name: String): String {
    val words = name.trim().split(Whitespace).filter { it.isNotEmpty() }
    if (words.isEmpty()) return ""
    val first = words.first().first().uppercaseChar()
    if (words.size == 1) return first.toString()
    val last = words.last().first().uppercaseChar()
    return "$first$last"
}

/** Stable decorative tone for the same name. */
fun initialsToneFor(name: String): InitialsAvatarTone =
    if (name.sumOf { it.code } % 2 == 0) InitialsAvatarTone.Peach else InitialsAvatarTone.Teal

@Composable
fun InitialsAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    cornerRadius: Dp = 16.dp,
    tone: InitialsAvatarTone = initialsToneFor(name),
    textStyle: TextStyle = OtoGynTypography.avatarInitials,
) {
    val background = when (tone) {
        InitialsAvatarTone.Peach -> OtoGynColors.PendingSoft
        InitialsAvatarTone.Teal -> OtoGynColors.PrimarySoft
    }
    val content: Color = when (tone) {
        InitialsAvatarTone.Peach -> OtoGynColors.OnPendingSoft
        InitialsAvatarTone.Teal -> OtoGynColors.OnPrimaryContainer
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(background)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initialsOf(name),
            color = content,
            style = textStyle,
            maxLines = 1,
        )
    }
}
