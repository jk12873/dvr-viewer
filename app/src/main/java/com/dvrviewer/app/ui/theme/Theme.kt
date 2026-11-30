package com.dvrviewer.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text as TvText
import androidx.tv.material3.darkColorScheme

object DvrColors {
    val Background = Color(0xFF0A0D12)
    val Surface = Color(0xFF141A24)
    val SurfaceFocused = Color(0xFF1E293B)
    val Accent = Color(0xFF38BDF8)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val LiveGreen = Color(0xFF22C55E)
    val ReconnectAmber = Color(0xFFF59E0B)
    val ErrorRed = Color(0xFFEF4444)
    val FavoriteGold = Color(0xFFFACC15)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DvrViewerTheme(content: @Composable () -> Unit) {
    val colorScheme = darkColorScheme(
        primary = DvrColors.Accent,
        onPrimary = Color.Black,
        surface = DvrColors.Surface,
        onSurface = DvrColors.TextPrimary,
        background = DvrColors.Background,
        onBackground = DvrColors.TextPrimary
    )
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DvrActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = ButtonDefaults.colors(
            containerColor = if (isPrimary) DvrColors.Accent else DvrColors.Surface,
            contentColor = if (isPrimary) Color.Black else DvrColors.TextPrimary,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black
        ),
        border = ButtonDefaults.border(
            border = Border(BorderStroke(1.dp, Color(0x33FFFFFF))),
            focusedBorder = Border(BorderStroke(2.dp, DvrColors.Accent))
        )
    ) {
        TvText(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun TvTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    placeholder: String = ""
) {
    var focused by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = label,
            color = if (focused) DvrColors.Accent else DvrColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = if (focused) DvrColors.SurfaceFocused else DvrColors.Surface,
                    shape = RoundedCornerShape(8.dp)
                )
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    color = if (focused) DvrColors.Accent else Color(0x33FFFFFF),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    color = Color(0x6694A3B8),
                    fontSize = 15.sp
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = DvrColors.TextPrimary,
                    fontSize = 15.sp
                ),
                cursorBrush = SolidColor(DvrColors.Accent),
                visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions.Default,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
                    .focusable()
            )
        }
    }
}

@Composable
fun EngineeredFooter(modifier: Modifier = Modifier) {
    Text(
        text = "Engineered by Jatin 🚀",
        color = DvrColors.TextSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier
    )
}
