package com.math.solitaire.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.math.solitaire.data.model.SolitaireCard
import com.math.solitaire.data.model.Word

private fun previewCard(id: String, text: String) = SolitaireCard(
    id = id,
    text = text,
    categoryId = "c",
    isCategory = false,
    isFaceUp = true,
    word = Word(id, "c", text, "Easy")
)

@Composable
private fun PreviewStack(texts: List<String>) {
    val cards = texts.mapIndexed { i, t -> previewCard("p$i$t", t) }
    Box(modifier = Modifier.size(width = 100.dp, height = 260.dp)) {
        cards.forEachIndexed { i, card ->
            WordCard(
                card = card,
                isSelected = false,
                isShaking = false,
                isDragged = false,
                stackRole = when {
                    i < cards.size - 1 -> StackRole.COVERED
                    i > 0 -> StackRole.TOP
                    else -> StackRole.NONE
                },
                isInteractionEnabled = false,
                onTap = {},
                onDragStart = {},
                onDrag = {},
                onDragEnd = {},
                onDragCancel = {},
                modifier = Modifier.offset(y = (i * 25).dp)
            )
        }
    }
}

/** Compare: stacked columns (result visible) vs a single card (no result). */
@Preview(showBackground = true, widthDp = 460, heightDp = 300)
@Composable
fun WordCardStackPreview() {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDF4E3))
            .padding(12.dp)
    ) {
        PreviewStack(listOf("4 + 6", "12 − 2", "2 + 3 + 5"))
        PreviewStack(listOf("6 × 2", "(3 + 3) × 2", "12 ÷ 1", "5 + 7"))
        PreviewStack(listOf("4 + 6"))
        PreviewStack(listOf("√144", "5² − 13"))
    }
}
