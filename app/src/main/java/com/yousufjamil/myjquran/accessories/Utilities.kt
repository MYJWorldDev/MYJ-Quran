package com.yousufjamil.myjquran.accessories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LiquidGlassColumn(
    modifier: Modifier = Modifier,
    backgroundColour: Color = MaterialTheme.colorScheme.background.copy(alpha = 0.4f),
    borderColor: Color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    containerModifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val cardShape = RoundedCornerShape(25.dp)

    Box(
        modifier = containerModifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(backgroundColour.copy(alpha = 0.6f), cardShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    shape = cardShape
                    clip = true
                }
                .blur(20.dp)
                .background(backgroundColour)
                .border(width = 1.dp, color = borderColor, shape = cardShape)
        )

        Column(
            modifier = modifier
                .clip(cardShape)
                .padding(20.dp),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment
        ) {
            content()
        }
    }
}

@Composable
fun AutoResizeText(
    text: String,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Normal,
    style: TextStyle = TextStyle.Default,
    color: Color = Color.Black,
    textAlign: TextAlign = TextAlign.Start,
    maxFontSize: Float = 18f,
    minFontSize: Float = 10f
) {
    var textSize by remember(text, maxFontSize) { mutableFloatStateOf(maxFontSize) }
    var textToShow by remember(text, maxFontSize) { mutableStateOf(text) }

    Text(
        text = textToShow,
        fontSize = textSize.sp,
        lineHeight = (textSize + 2).sp,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { result ->
            if (result.didOverflowWidth) {
                if (textSize > minFontSize) {
                    textSize -= 2f
                } else {
                    val end = result.getLineEnd(0, visibleEnd = true)
                    val visibleText = textToShow.substring(0, end - 1)

                    textToShow = visibleText
                        .dropLast(1)
                        .trimEnd() + "…"
                }
            }
        },
        modifier = modifier,
        fontWeight = fontWeight,
        style = style,
        color = color,
        textAlign = textAlign
    )
}

@Preview(name = "Pixel 7 Pro", device = Devices.PIXEL_7_PRO, showSystemUi = true)
@Composable
fun PreviewLiquidGlassColumn() {
    val colours = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF00F5A0),
                        Color(0xFF00D9F5),
                        Color(0xFF6A00F4),
                        Color(0xFFF400A1)
                    )
                )
            )
    ) {
        Spacer(modifier = Modifier.height(100.dp))

        LiquidGlassColumn(
            backgroundColour = colours.surfaceVariant.copy(alpha = 0.4f),
            borderColor = colours.onSurface.copy(alpha = 0.12f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Hello World")
            }
        }
    }
}