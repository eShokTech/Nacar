package com.nacar.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nacar.engine.AbilityId
import com.nacar.engine.CardCatalog
import com.nacar.engine.CardDefinition
import com.nacar.engine.CardKind
import com.nacar.engine.DefaultCards
import com.nacar.engine.EntryChoice
import com.nacar.engine.GameEngine
import com.nacar.engine.GameRules
import com.nacar.engine.MatchSetup
import com.nacar.engine.PlayerSetup
import com.nacar.engine.PublicGameView
import com.nacar.engine.CardProjection

private val Ink = Color(0xFF100A19)
private val Plum = Color(0xFF21132F)
private val Violet = Color(0xFF653A8D)
private val Gold = Color(0xFFE8BD69)
private val Parchment = Color(0xFFF4E8D8)
private val SoftText = Color(0xFFE9DFF2)
private val Green = Color(0xFF86C59A)
private val Red = Color(0xFFE68B91)

private val leaders = listOf(
    "luk" to "Luk",
    "rok" to "Rok",
    "sektir" to "Sektir",
    "tuiq" to "Tuiq",
    "bord" to "Bord",
    "kret" to "Kret",
    "trat" to "Trat",
    "glar-iv" to "Glar IV"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Gold,
                secondary = Violet,
                background = Ink,
                surface = Plum,
                onPrimary = Ink,
                onSecondary = Color.White,
                onBackground = Parchment,
                onSurface = Parchment
            )) {
                NacarApp()
            }
        }
    }
}

@Composable
private fun NacarApp() {
    val catalog = remember { DefaultCards.catalog() }
    var engine by remember { mutableStateOf<GameEngine?>(null) }
    var viewerId by remember { mutableStateOf("p1") }
    var view by remember { mutableStateOf<PublicGameView?>(null) }
    var globalError by remember { mutableStateOf<String?>(null) }
    var showUpdates by remember { mutableStateOf(false) }

    fun refresh(forPlayer: String = viewerId) {
        val current = engine ?: return
        viewerId = forPlayer
        view = current.viewFor(forPlayer)
    }

    fun execute(action: () -> Unit): Boolean {
        val current = engine ?: return false
        return try {
            action()
            view = current.viewFor(viewerId)
            globalError = null
            true
        } catch (error: Exception) {
            globalError = error.message ?: "No se pudo resolver la acción."
            false
        }
    }

    if (showUpdates) {
        UpdateCenter(onBack = { showUpdates = false })
    } else if (engine == null || view == null) {
        StartScreen(catalog = catalog, onUpdates = { showUpdates = true }, onStart = { p1Name, p1Leader, p2Name, p2Leader ->
            val deck = listOf(
                "caballero", "tirador", "guardian", "hondero", "acolito",
                "lobo-salvaje", "jabali-salvaje", "aguila-real", "rakkor",
                "atrapasuenos", "bolsa-dimensiones", "caballero", "tirador",
                "guardian", "lobo-salvaje", "jabali-salvaje", "aguila-real",
                "acolito", "bolsa-dimensiones", "hondero"
            )
            val match = GameEngine.start(
                setup = MatchSetup(
                    players = listOf(
                        PlayerSetup(
                            id = "p1",
                            name = p1Name.ifBlank { "Jugador 1" },
                            leaderCardId = p1Leader,
                            deckCardIds = deck,
                            leaderEntryChoice = if (p1Leader == "glar-iv") EntryChoice.DRAW_TWO else null
                        ),
                        PlayerSetup(
                            id = "p2",
                            name = p2Name.ifBlank { "Jugador 2" },
                            leaderCardId = p2Leader,
                            deckCardIds = deck,
                            leaderEntryChoice = if (p2Leader == "glar-iv") EntryChoice.DRAW_TWO else null
                        )
                    ),
                    firstPlayerId = "p1"
                ),
                catalog = catalog,
                rules = GameRules(),
            )
            engine = match
            viewerId = match.activePlayerId
            view = match.viewFor(viewerId)
            globalError = null
        })
    } else {
        MatchScreen(
            engine = engine!!,
            view = view!!,
            viewerId = viewerId,
            catalog = catalog,
            errorMessage = globalError,
            onAction = ::execute,
            onViewerChange = { refresh(it) },
            onOpenUpdates = { showUpdates = true },
            onExit = {
                engine = null
                view = null
                viewerId = "p1"
                globalError = null
            }
        )
    }
}

@Composable
private fun StartScreen(
    catalog: CardCatalog,
    onUpdates: () -> Unit,
    onStart: (String, String, String, String) -> Unit
) {
    var p1Name by remember { mutableStateOf("Jugador 1") }
    var p2Name by remember { mutableStateOf("Jugador 2") }
    var p1Leader by remember { mutableStateOf("luk") }
    var p2Leader by remember { mutableStateOf("bord") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Plum, Ink, Color(0xFF08060D))))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("NÁCAR", color = Gold, fontSize = 44.sp, fontWeight = FontWeight.Black, letterSpacing = 7.sp)
            Text("T C G", color = SoftText, fontSize = 13.sp, letterSpacing = 8.sp)
            Spacer(Modifier.height(12.dp))
            Text("El mundo no está escrito.", color = Parchment, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(22.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2B1B3C)),
                border = BorderStroke(1.dp, Gold.copy(alpha = 0.75f))
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Text("PARTIDA LOCAL", color = Gold, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Dos jugadores · un mismo dispositivo", color = SoftText, fontSize = 13.sp)
                    OutlinedTextField(
                        value = p1Name,
                        onValueChange = { p1Name = it },
                        label = { Text("Jugador 1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LeaderPicker("Portador inicial", p1Leader) { p1Leader = it }
                    Divider(color = Gold.copy(alpha = 0.3f))
                    OutlinedTextField(
                        value = p2Name,
                        onValueChange = { p2Name = it },
                        label = { Text("Jugador 2") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LeaderPicker("Portador inicial", p2Leader) { p2Leader = it }
                    Button(
                        onClick = { onStart(p1Name, p1Leader, p2Name, p2Leader) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)
                    ) {
                        Text("COMENZAR PARTIDA", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Mazos de prueba · 20 cartas por jugador\nReglas y estadísticas en balance provisional.",
                color = SoftText.copy(alpha = 0.68f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            Text(
                "Cartas disponibles: ${catalog.all().size}",
                color = Gold.copy(alpha = 0.8f),
                fontSize = 11.sp
            )
            OutlinedButton(onClick = onUpdates, modifier = Modifier.fillMaxWidth()) {
                Text("CENTRO DE ACTUALIZACIONES", color = Gold, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LeaderPicker(label: String, selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = leaders.firstOrNull { it.first == selected }?.second ?: selected
    Column {
        Text(label, color = SoftText, fontSize = 12.sp)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(selectedName, color = Parchment)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                leaders.forEach { (id, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            onSelect(id)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchScreen(
    engine: GameEngine,
    view: PublicGameView,
    viewerId: String,
    catalog: CardCatalog,
    errorMessage: String?,
    onAction: (() -> Unit) -> Boolean,
    onViewerChange: (String) -> Unit,
    onOpenUpdates: () -> Unit,
    onExit: () -> Unit
) {
    var selectedHandId by remember { mutableStateOf<String?>(null) }
    var selectedUnitId by remember { mutableStateOf<String?>(null) }
    var selectedEnemyId by remember { mutableStateOf<String?>(null) }
    var selectedSecondEnemyId by remember { mutableStateOf<String?>(null) }
    var selectedObjectId by remember { mutableStateOf<String?>(null) }
    var bagDialogId by remember { mutableStateOf<String?>(null) }
    var sektirDialogId by remember { mutableStateOf<String?>(null) }
    var eagleDialog by remember { mutableStateOf<Pair<String, String?>?>(null) }

    val me = view.players.first { it.id == viewerId }
    val rival = view.players.first { it.id != viewerId }
    val activePlayer = view.players.first { it.id == view.activePlayerId }
    val isMyTurn = viewerId == view.activePlayerId
    val selectedHand = me.hand.firstOrNull { it.instanceId == selectedHandId }
    val selectedUnit = me.units.firstOrNull { it.instanceId == selectedUnitId }
    val selectedEnemy = rival.units.firstOrNull { it.instanceId == selectedEnemyId }
    val selectedObject = me.objects.firstOrNull { it.card.instanceId == selectedObjectId }
    val selectedDefinition = selectedHand?.definitionId?.let { catalog[it] }
    val selectedUnitDefinition = selectedUnit?.definitionId?.let { catalog[it] }

    fun clearSelection() {
        selectedHandId = null
        selectedUnitId = null
        selectedEnemyId = null
        selectedSecondEnemyId = null
        selectedObjectId = null
    }

    fun runAction(action: () -> Unit) {
        if (onAction(action)) clearSelection()
    }

    if (view.winnerId != null) {
        val winnerName = view.players.firstOrNull { it.id == view.winnerId }?.name ?: "Jugador"
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Victoria de $winnerName") },
            text = { Text("El líder rival ha sido derrotado. La partida terminó.") },
            confirmButton = {
                Button(onClick = onExit) { Text("Volver al inicio") }
            }
        )
    }

    if (bagDialogId != null) {
        val bagId = bagDialogId!!
        val available = me.hand + me.units.filter { !it.isLeader && !it.isIllusion }
        AlertDialog(
            onDismissRequest = { bagDialogId = null },
            title = { Text("Bolsa de Dimensiones") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Elige una carta de tu mano o una unidad del campo para guardarla boca abajo.")
                    available.forEach { card ->
                        OutlinedButton(
                            onClick = {
                                runAction { engine.activateDimensionBag(bagId, card.instanceId) }
                                bagDialogId = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(card.name ?: "Carta", maxLines = 1)
                        }
                    }
                    if (available.isEmpty()) Text("No hay cartas válidas para guardar.")
                }
            },
            confirmButton = {
                TextButton(onClick = { bagDialogId = null }) { Text("Cancelar") }
            }
        )
    }

    if (sektirDialogId != null) {
        val sourceId = sektirDialogId!!
        val candidates = me.units.filter { it.instanceId != sourceId && !it.isIllusion }
        AlertDialog(
            onDismissRequest = { sektirDialogId = null },
            title = { Text("Realidad Espejada") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Elige la unidad aliada que Sektir copiará.")
                    candidates.forEach { card ->
                        OutlinedButton(
                            onClick = {
                                runAction { engine.activateSektir(sourceId, card.instanceId) }
                                sektirDialogId = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(card.name ?: "Unidad") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { sektirDialogId = null }) { Text("Cancelar") } }
        )
    }

    if (eagleDialog != null) {
        val (eagleId, topId) = eagleDialog!!
        val topName = topId?.let { catalog[it].name } ?: "No hay cartas en el mazo"
        AlertDialog(
            onDismissRequest = { eagleDialog = null },
            title = { Text("Vista del Destino") },
            text = { Text("La carta superior es: $topName. ¿Quieres dejarla en su sitio o barajar el mazo?") },
            confirmButton = {
                Button(onClick = {
                    runAction { engine.resolveEaglePeek(eagleId, reshuffleDeck = false) }
                    eagleDialog = null
                }) { Text("Dejar arriba") }
            },
            dismissButton = {
                TextButton(onClick = {
                    runAction { engine.resolveEaglePeek(eagleId, reshuffleDeck = true) }
                    eagleDialog = null
                }) { Text("Barajar") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Plum, Ink, Color(0xFF08060D))))
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("NÁCAR", color = Gold, fontWeight = FontWeight.Black, fontSize = 28.sp, letterSpacing = 3.sp)
                Text("T C G  ·  PARTIDA LOCAL", color = SoftText, fontSize = 9.sp, letterSpacing = 2.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onOpenUpdates) {
                    Text("ACTUALIZAR", color = Gold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
                Text("TURNO ${view.turn}", color = Gold, fontWeight = FontWeight.Bold)
                Text("Juega: ${activePlayer.name}", color = Parchment, fontSize = 12.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            LifePanel(rival.name, rival.units.firstOrNull { it.isLeader }, rival.deckCount, rival.handCount, Modifier.weight(1f), opponent = true)
            LifePanel(me.name, me.units.firstOrNull { it.isLeader }, me.deckCount, me.handCount, Modifier.weight(1f), opponent = false)
        }

        if (!isMyTurn) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF3B2A4B)),
                border = BorderStroke(1.dp, Gold.copy(alpha = 0.65f))
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Turno del rival", color = Gold, fontWeight = FontWeight.Bold)
                    Text("Estás viendo tu campo para resolver una recuperación de la Bolsa. No puedes realizar otras acciones.", color = SoftText, fontSize = 12.sp)
                }
            }
        }

        SectionTitle("CAMPO DE ${rival.name.uppercase()}")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(rival.units, key = { it.instanceId }) { card ->
                CardTile(
                    card = card,
                    definition = card.definitionId?.let { catalog[it] },
                    selected = selectedEnemyId == card.instanceId || selectedSecondEnemyId == card.instanceId,
                    onClick = {
                        if (selectedEnemyId == null || selectedEnemyId == card.instanceId) {
                            selectedEnemyId = card.instanceId
                            selectedSecondEnemyId = null
                        } else if (selectedEnemyId != card.instanceId) {
                            selectedSecondEnemyId = card.instanceId
                        }
                    }
                )
            }
        }

        SectionTitle("TU CAMPO · ${me.name.uppercase()}")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(me.units, key = { it.instanceId }) { card ->
                CardTile(
                    card = card,
                    definition = card.definitionId?.let { catalog[it] },
                    selected = selectedUnitId == card.instanceId,
                    onClick = {
                        selectedUnitId = if (selectedUnitId == card.instanceId) null else card.instanceId
                        selectedEnemyId = null
                        selectedSecondEnemyId = null
                    }
                )
            }
        }

        SectionTitle("OBJETOS EN JUEGO")
        if (view.players.none { it.objects.isNotEmpty() }) {
            Text("No hay objetos equipados ni activos.", color = SoftText.copy(alpha = 0.65f), fontSize = 12.sp)
        } else {
            view.players.forEach { owner ->
                owner.objects.forEach { obj ->
                    val name = obj.card.name ?: "Objeto"
                    val storedCard = obj.storedCard
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .background(Color(0xFF1C1426), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("$name · ${owner.name}", color = Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                when {
                                    storedCard == null && obj.card.definitionId == "bolsa-dimensiones" -> "Sin carta almacenada"
                                    storedCard != null && storedCard.isFaceDown -> "Carta almacenada boca abajo"
                                    storedCard != null -> "Almacenada: ${storedCard.name}"
                                    obj.card.equippedToId != null -> "Equipado a una unidad"
                                    else -> "Objeto activo"
                                },
                                color = SoftText,
                                fontSize = 11.sp
                            )
                        }
                        if (obj.card.definitionId == "bolsa-dimensiones" && storedCard != null) {
                            if (owner.id == viewerId) {
                                Button(onClick = {
                                    val ok = onAction {
                                        engine.retrieveDimensionBag(obj.card.instanceId, requestingPlayerId = viewerId)
                                    }
                                    if (ok && !isMyTurn) onViewerChange(view.activePlayerId)
                                }) { Text("Recuperar") }
                            } else {
                                OutlinedButton(onClick = { onViewerChange(owner.id) }) {
                                    Text("Pasar a dueño")
                                }
                            }
                        }
                    }
                }
            }
        }

        SectionTitle("TU MANO · ${me.handCount} CARTAS")
        if (me.hand.isEmpty()) {
            Text("No tienes cartas en la mano.", color = SoftText.copy(alpha = 0.65f), fontSize = 12.sp)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(me.hand, key = { it.instanceId }) { card ->
                    CardTile(
                        card = card,
                        definition = card.definitionId?.let { catalog[it] },
                        selected = selectedHandId == card.instanceId,
                        inHand = true,
                        onClick = {
                            selectedHandId = if (selectedHandId == card.instanceId) null else card.instanceId
                            selectedObjectId = null
                        }
                    )
                }
            }
        }

        if (isMyTurn) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2B1C3C)),
                border = BorderStroke(1.dp, Gold.copy(alpha = 0.65f))
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ACCIONES", color = Gold, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    if (selectedHand != null && selectedDefinition != null) {
                        Text("Seleccionada: ${selectedDefinition.name}", color = Parchment, fontWeight = FontWeight.SemiBold)
                        if (selectedDefinition.kind == CardKind.OBJETO) {
                            Button(
                                onClick = {
                                    val needsCarrier = selectedDefinition.ability in setOf(
                                        AbilityId.DREAMCATCHER_IMMUNITY,
                                        AbilityId.CHRONORELOJ_PENDING_CHOICE,
                                        AbilityId.MIRROR_CUBE_PENDING_TEXT
                                    )
                                    runAction { engine.playObject(selectedHand.instanceId, if (needsCarrier) selectedUnitId else null) }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (selectedDefinition.ability == AbilityId.DREAMCATCHER_IMMUNITY && selectedUnitId == null) "Equipar (elige portador)" else "Jugar objeto")
                            }
                        } else {
                            Button(
                                onClick = {
                                    val entry = if (selectedDefinition.ability == AbilityId.GLAR_CONQUEROR_MIND) EntryChoice.DRAW_TWO else null
                                    runAction { engine.playUnit(selectedHand.instanceId, entryChoice = entry) }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Jugar unidad") }
                        }
                    }

                    if (selectedUnit != null && selectedUnitDefinition != null) {
                        Text("Unidad seleccionada: ${selectedUnitDefinition.name}", color = Parchment, fontWeight = FontWeight.SemiBold)
                        if (selectedUnitDefinition.ability == AbilityId.SEKTIR_MIRRORED_ILLUSION) {
                            OutlinedButton(onClick = { sektirDialogId = selectedUnit.instanceId }, modifier = Modifier.fillMaxWidth()) {
                                Text("Crear Ilusión con Sektir")
                            }
                        }
                        val eagleState = view.events.lastOrNull { it.sourceId == selectedUnit.instanceId && it.type in setOf("eagle_sight_ready", "eagle_sight") }?.type
                        val eagleReady = eagleState == "eagle_sight_ready"
                        if (selectedUnitDefinition.ability == AbilityId.EAGLE_FATE_SIGHT && eagleReady) {
                            OutlinedButton(
                                onClick = {
                                    var topId: String? = null
                                    onAction { topId = engine.lookAtEagleTopCard(selectedUnit.instanceId) }
                                    eagleDialog = selectedUnit.instanceId to topId
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Activar Vista del Destino") }
                        }
                    }

                    val selectedBag = selectedObject
                        ?: me.objects.firstOrNull { it.card.instanceId == selectedObjectId }
                    if (selectedBag?.card?.definitionId == "bolsa-dimensiones" && !selectedBag.used && selectedBag.storedCard == null) {
                        Button(onClick = { bagDialogId = selectedBag.card.instanceId }, modifier = Modifier.fillMaxWidth()) {
                            Text("Activar Bolsa de Dimensiones")
                        }
                    }
                    if (selectedObjectId == null) {
                        me.objects.firstOrNull { it.card.definitionId == "bolsa-dimensiones" && !it.used }?.let { bag ->
                            OutlinedButton(onClick = { selectedObjectId = bag.card.instanceId }, modifier = Modifier.fillMaxWidth()) {
                                Text("Seleccionar Bolsa de Dimensiones")
                            }
                        }
                    }

                    if (selectedUnit != null && selectedEnemy != null) {
                        Button(
                            onClick = {
                                runAction {
                                    engine.attack(
                                        selectedUnit.instanceId,
                                        selectedEnemy.instanceId,
                                        additionalTargetId = if (selectedUnitDefinition?.ability == AbilityId.HONDERO_SUPPORT_SHOT) selectedSecondEnemyId else null
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Atacar a ${selectedEnemy.name}") }
                    }

                    val rakkorFollowUp = selectedUnit != null && selectedUnitDefinition?.ability == AbilityId.RAKKOR_FEROCIOUS_CHARGE &&
                        view.events.any { it.type == "rakkor_followup" && it.sourceId == selectedUnit.instanceId }
                    if (rakkorFollowUp && selectedEnemy != null) {
                        OutlinedButton(
                            onClick = { runAction { engine.resolveRakkorSecondAttack(selectedUnit!!.instanceId, selectedEnemy.instanceId) } },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Segundo ataque de Rakkor") }
                    }

                    if (selectedUnit != null && selectedEnemy != null && selectedUnitDefinition?.ability == AbilityId.HONDERO_SUPPORT_SHOT && selectedSecondEnemyId != null) {
                        Text("Hondero apuntará también a la segunda unidad seleccionada.", color = Gold, fontSize = 11.sp)
                    }
                }
            }
        }

        if (!isMyTurn) {
            val myStoredBag = me.objects.firstOrNull { it.card.definitionId == "bolsa-dimensiones" && it.storedCard != null }
            if (myStoredBag != null) {
                Button(
                    onClick = {
                        val ok = onAction { engine.retrieveDimensionBag(myStoredBag.card.instanceId, requestingPlayerId = viewerId) }
                        if (ok) onViewerChange(view.activePlayerId)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Recuperar mi carta ahora") }
            } else {
                OutlinedButton(onClick = { onViewerChange(view.activePlayerId) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver al jugador activo")
                }
            }
        } else {
            Button(
                onClick = {
                    val ok = onAction { engine.endTurn() }
                    if (ok) onViewerChange(engine.activePlayerId)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)
            ) {
                Text("TERMINAR TURNO", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
        }

        if (errorMessage != null) {
            Text(errorMessage, color = Red, fontSize = 12.sp)
        }

        val recentEvents = view.events.takeLast(4).reversed()
        if (recentEvents.isNotEmpty()) {
            SectionTitle("ÚLTIMOS SUCESOS")
            recentEvents.forEach { event ->
                Text("• ${event.message}", color = SoftText.copy(alpha = 0.8f), fontSize = 11.sp, lineHeight = 15.sp)
            }
        }

        OutlinedButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) {
            Text("Salir de la partida")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LifePanel(
    playerName: String,
    leader: CardProjection?,
    deckCount: Int,
    handCount: Int,
    modifier: Modifier = Modifier,
    opponent: Boolean
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1027)),
        border = BorderStroke(1.dp, if (opponent) Red.copy(alpha = 0.45f) else Gold.copy(alpha = 0.6f))
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(playerName, color = Parchment, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.Bottom) {
                Text((leader?.currentLife ?: 0).toString(), color = if (opponent) Red else Green, fontSize = 28.sp, fontWeight = FontWeight.Black)
                Text(" ♥", color = Red, fontSize = 18.sp)
            }
            Text("Mazo $deckCount  ·  Mano $handCount", color = SoftText.copy(alpha = 0.72f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Gold, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.6.sp)
}

@Composable
private fun CardTile(
    card: CardProjection,
    definition: CardDefinition?,
    selected: Boolean,
    inHand: Boolean = false,
    onClick: () -> Unit
) {
    val isObject = card.kind == CardKind.OBJETO
    val cardName = card.name ?: "Carta oculta"
    val stats = card.stats
    val accent = when {
        card.isIllusion -> Color(0xFF88D5E8)
        isObject -> Color(0xFF8DCEDB)
        card.isLeader -> Gold
        else -> Violet
    }
    Card(
        modifier = Modifier
            .width(if (inHand) 174.dp else 158.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(if (inHand) 18.dp else 14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) Color(0xFF49305C) else Color(0xFF1E152A)
        ),
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) Gold else accent.copy(alpha = 0.68f)
        )
    ) {
        Column(Modifier.padding(if (inHand) 9.dp else 10.dp), verticalArrangement = Arrangement.spacedBy(if (inHand) 6.dp else 4.dp)) {
            Text(
                cardName,
                color = Gold,
                fontWeight = FontWeight.Bold,
                fontSize = if (inHand) 14.sp else 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (card.isFaceDown) "DESCONOCIDA" else definition?.kind?.name?.replace('_', ' ') ?: if (isObject) "OBJETO" else "ENTIDAD",
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    maxLines = 1
                )
                Text(
                    definition?.domain ?: "NÁCAR",
                    color = SoftText.copy(alpha = 0.65f),
                    fontSize = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (inHand) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(94.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF4A315C), Color(0xFF24162F), Color(0xFF171020))
                            ),
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (card.isFaceDown) "?" else cardName.firstOrNull()?.uppercase() ?: "✦",
                        color = Gold.copy(alpha = 0.88f),
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "ILUSTRACIÓN",
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                        color = SoftText.copy(alpha = 0.45f),
                        fontSize = 7.sp,
                        letterSpacing = 1.4.sp
                    )
                }
                if (!isObject && !card.isFaceDown) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${card.currentLife ?: 0}/${card.maxLife ?: 0} ♥", color = Parchment, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("⚔ ${card.currentAttack ?: stats?.attack ?: 0}  ◈ ${card.currentDefense ?: stats?.defense ?: 0}", color = Gold, fontSize = 10.sp)
                    }
                } else {
                    Text(if (card.isFaceDown) "Información oculta" else "Objeto / equipo", color = SoftText, fontSize = 10.sp)
                }
                Text(
                    definition?.description ?: if (card.isFaceDown) "Información oculta." else "Sin descripción.",
                    color = SoftText.copy(alpha = 0.78f),
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                if (!isObject && !card.isFaceDown) {
                    Text(
                        "${card.currentLife ?: 0}/${card.maxLife ?: 0} ♥",
                        color = Parchment,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        "ATQ ${card.currentAttack ?: stats?.attack ?: 0}  ·  DEF ${card.currentDefense ?: stats?.defense ?: 0}",
                        color = Gold.copy(alpha = 0.95f),
                        fontSize = 11.sp
                    )
                    if (card.isLeader) Text("PORTADOR", color = Green, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    if (card.isIllusion) Text("ILUSIÓN", color = Color(0xFF88D5E8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                } else if (isObject) {
                    Text("OBJETO", color = accent, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                } else {
                    Text("Boca abajo", color = SoftText, fontSize = 11.sp)
                }
                Text(
                    definition?.description ?: if (card.isFaceDown) "Información oculta." else "",
                    color = SoftText.copy(alpha = 0.78f),
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (card.canAttackNow == true) Text("LISTO PARA ATACAR", color = Green, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
