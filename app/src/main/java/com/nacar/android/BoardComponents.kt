package com.nacar.android

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nacar.engine.CardProjection
import com.nacar.engine.PublicPlayerView

/** Ilustración completa de cada carta; null si todavía no existe. */
fun cardArt(definitionId: String?): Int? = when (definitionId) {
    "sektir" -> R.drawable.card_sektir
    "rok" -> R.drawable.card_rok
    "tuiq" -> R.drawable.card_tuiq
    "bord" -> R.drawable.card_bord
    "kret" -> R.drawable.card_kret
    "trat" -> R.drawable.card_trat
    "glar-iv" -> R.drawable.card_glar_iv
    "caballero" -> R.drawable.card_caballero
    "tirador" -> R.drawable.card_tirador
    "guardian" -> R.drawable.card_guardian
    "hondero" -> R.drawable.card_hondero
    "acolito" -> R.drawable.card_acolito
    "lobo-salvaje" -> R.drawable.card_lobo_salvaje
    "jabali-salvaje" -> R.drawable.card_jabali_salvaje
    "rakkor" -> R.drawable.card_rakkor
    "cronoreloj" -> R.drawable.card_cronoreloj
    "cubo-espejo" -> R.drawable.card_cubo_espejo
    "bolsa-dimensiones" -> R.drawable.card_bolsa_dimensiones
    "atrapasuenos" -> R.drawable.card_atrapasuenos
    else -> null
}

/** Carta completa en proporción 2:3. Toque: seleccionar. Toque largo: ampliar. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameCard(
    card: CardProjection,
    width: Dp,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    highlight: Color = Color(0xFFE9C77A),
    onClick: () -> Unit,
    onZoom: () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .size(width, width * 1.5f)
            .clip(shape)
            .background(Color(0xFF1C1030))
            .border(if (selected) 3.dp else 0.dp, if (selected) highlight else Color.Transparent, shape)
            .combinedClickable(onClick = onClick, onLongClick = onZoom),
        contentAlignment = Alignment.Center
    ) {
        val art = cardArt(card.definitionId)
        if (art != null) {
            Image(
                painterResource(art),
                contentDescription = card.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(if (selected) 3.dp else 0.dp)
            )
        } else {
            Text(card.name ?: "Carta", color = Color(0xFFE5E2DA), fontSize = 10.sp, textAlign = TextAlign.Center)
        }
    }
}

/** Carta en juego: vida actual, ataque, defensa y objetos montados encima. */
@Composable
private fun FieldCard(
    card: CardProjection,
    objects: List<CardProjection>,
    width: Dp,
    selected: Boolean,
    highlight: Color,
    onClick: () -> Unit,
    onZoom: (String?) -> Unit
) {
    Box(Modifier.size(width, width * 1.5f)) {
        GameCard(card, width, selected = selected, highlight = highlight,
            onClick = onClick, onZoom = { onZoom(card.definitionId) })
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StatBadge("${card.currentLife ?: 0} ♥", Color(0xFFC62848))
            StatBadge("${card.currentAttack ?: 0} / ${card.currentDefense ?: 0}", Color(0xE6120920))
            if (card.isIllusion) StatBadge("ILUSIÓN", Color(0xE6106078))
        }
        objects.filter { it.equippedToId == card.instanceId }.forEachIndexed { index, obj ->
            GameCard(
                obj,
                width * 0.55f,
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 12.dp - (14 * index).dp, y = 4.dp),
                onClick = { onZoom(obj.definitionId) },
                onZoom = { onZoom(obj.definitionId) }
            )
        }
    }
}

@Composable
private fun StatBadge(text: String, color: Color) {
    Text(
        text,
        color = Color.White,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.background(color, RoundedCornerShape(8.dp)).padding(horizontal = 5.dp)
    )
}

@Composable
fun BenchRow(
    units: List<CardProjection>,
    objects: List<CardProjection>,
    width: Dp,
    selectedIds: Set<String>,
    highlight: Color,
    onClick: (CardProjection) -> Unit,
    onZoom: (String?) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(width * 1.5f).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally)
    ) {
        units.forEach { card ->
            FieldCard(card, objects, width, card.instanceId in selectedIds, highlight, { onClick(card) }, onZoom)
        }
    }
}

/** Descartes a la izquierda, Portador al centro y mazo boca abajo a la derecha. */
@Composable
fun LeaderRow(
    player: PublicPlayerView,
    pileWidth: Dp,
    leaderWidth: Dp,
    highlight: Color,
    selectedIds: Set<String>,
    onClick: (CardProjection) -> Unit,
    onZoom: (String?) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(leaderWidth * 1.5f),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val top = player.discard.lastOrNull()
            if (top != null) {
                GameCard(top, pileWidth * 0.8f, onClick = { onZoom(top.definitionId) }, onZoom = { onZoom(top.definitionId) })
            } else {
                EmptyPile(pileWidth * 0.8f)
            }
            PileLabel("Descartes ${player.discard.size}")
        }

        val leader = player.units.firstOrNull { it.isLeader }
        if (leader != null) {
            FieldCard(leader, player.objects.map { it.card }, leaderWidth, leader.instanceId in selectedIds,
                highlight, { onClick(leader) }, onZoom)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (player.deckCount > 0) CardBack(pileWidth * 0.8f) else EmptyPile(pileWidth * 0.8f)
            PileLabel("Mazo ${player.deckCount}")
        }
    }
}

@Composable
private fun CardBack(width: Dp) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .size(width, width * 1.5f)
            .background(Color(0xFF3B1A66), shape)
            .border(3.dp, Color(0xFFE9C77A), shape),
        contentAlignment = Alignment.Center
    ) {
        Text("NÁCAR", color = Color(0xFFF3ECFF), fontSize = 11.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun EmptyPile(width: Dp) {
    Box(Modifier.size(width, width * 1.5f).border(1.dp, Color(0xFF6E5A96), RoundedCornerShape(6.dp)))
}

@Composable
private fun PileLabel(text: String) {
    Text(text, color = Color(0xFFC7B8E6), fontSize = 10.sp)
}

@Composable
fun ActionButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick) { Text(label, fontSize = 11.sp, maxLines = 1) }
}
