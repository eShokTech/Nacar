package com.nacar.android

import android.os.Bundle
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.platform.LocalContext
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
import com.nacar.engine.CollectionState
import com.nacar.engine.PackGenerator
import com.nacar.engine.PackOpeningRecord
import com.nacar.engine.SeededRandomSource

private val Ink = Color(0xFF202326)
private val Plum = Color(0xFF34393D)
private val Violet = Color(0xFF77838A)
private val Gold = Color(0xFFB49A72)
private val Parchment = Color(0xFFD8D5CC)
private val SoftText = Color(0xFFE5E2DA)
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
    val context = LocalContext.current
    val collectionStorage = remember(context) { CollectionStorage(context) }
    var collectionState by remember { mutableStateOf(collectionStorage.load()) }
    var engine by remember { mutableStateOf<GameEngine?>(null) }
    var viewerId by remember { mutableStateOf("p1") }
    var view by remember { mutableStateOf<PublicGameView?>(null) }
    var globalError by remember { mutableStateOf<String?>(null) }
    var showUpdates by remember { mutableStateOf(false) }
    var deckCardIds by remember { mutableStateOf(listOf(
        "caballero", "tirador", "guardian", "hondero", "acolito",
        "lobo-salvaje", "jabali-salvaje", "aguila-real", "rakkor",
        "atrapasuenos", "bolsa-dimensiones", "caballero", "tirador",
        "guardian", "lobo-salvaje", "jabali-salvaje", "aguila-real",
        "acolito", "bolsa-dimensiones", "hondero"
    )) }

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
        NacarHomeScreen(
            catalog = catalog,
            deckCardIds = deckCardIds,
            collectionState = collectionState,
            onOpenPack = {
                val now = System.currentTimeMillis()
                val pack = PackGenerator.openStandardPack(catalog, SeededRandomSource(now))
                val record = PackOpeningRecord(
                    openingId = "pack-$now",
                    openedAtEpochMillis = now,
                    printingIds = pack.map { it.printingId }
                )
                collectionState = collectionState.recordOpening(record)
                collectionStorage.save(collectionState)
                pack
            },
            onDeckChange = { deckCardIds = it },
            onUpdates = { showUpdates = true },
            onStart = { p1Name, p1Leader, p2Name, p2Leader, deck ->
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
                    rules = GameRules()
                )
                engine = match
                viewerId = match.activePlayerId
                view = match.viewFor(viewerId)
                globalError = null
            }
        )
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

    val myBag = me.objects.firstOrNull { it.card.definitionId == "bolsa-dimensiones" }
    val rivalBag = rival.objects.firstOrNull { it.card.definitionId == "bolsa-dimensiones" && it.storedCard != null }
    var zoomedId by remember { mutableStateOf<String?>(null) }
    val focusedCard = selectedHand ?: selectedUnit ?: selectedEnemy ?: selectedObject?.card

    fun toggleUnit(card: CardProjection) {
        selectedUnitId = if (selectedUnitId == card.instanceId) null else card.instanceId
        // Un objeto en mano se conserva seleccionado para poder elegir su portador.
        if (selectedDefinition?.kind != CardKind.OBJETO) selectedHandId = null
        selectedObjectId = null
        selectedEnemyId = null
        selectedSecondEnemyId = null
    }

    fun toggleEnemy(card: CardProjection) {
        when {
            selectedEnemyId == card.instanceId -> {
                selectedEnemyId = null
                selectedSecondEnemyId = null
            }
            selectedSecondEnemyId == card.instanceId -> selectedSecondEnemyId = null
            selectedEnemyId != null && selectedUnitDefinition?.ability == AbilityId.HONDERO_SUPPORT_SHOT ->
                selectedSecondEnemyId = card.instanceId
            else -> selectedEnemyId = card.instanceId
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A0E2E), Color(0xFF3A1F63), Color(0xFF0D0718))))
            .safeDrawingPadding()
    ) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            // El tablero se diseñó sobre 390 x 844 y se escala a cada teléfono.
            val unit = minOf(maxWidth.value / 390f, maxHeight.value / 844f)
            val small = (80 * unit).dp
            val big = (112 * unit).dp

            Column(
                modifier = Modifier.width((390 * unit).dp).padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((4 * unit).dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height((20 * unit).dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${rival.name} · Mano ${rival.handCount}", color = Parchment, fontSize = 11.sp, maxLines = 1)
                    Text("Actualizar", color = Gold, fontSize = 11.sp, modifier = Modifier.clickable(onClick = onOpenUpdates))
                    Text("Salir", color = Gold, fontSize = 11.sp, modifier = Modifier.clickable(onClick = onExit))
                }

                BenchRow(rival.units.filter { !it.isLeader }, rival.objects.map { it.card }, small,
                    selectedIds = setOfNotNull(selectedEnemyId, selectedSecondEnemyId), highlight = Red,
                    onClick = ::toggleEnemy, onZoom = { zoomedId = it })

                LeaderRow(rival, small, big, highlight = Red,
                    selectedIds = setOfNotNull(selectedEnemyId, selectedSecondEnemyId),
                    onClick = ::toggleEnemy, onZoom = { zoomedId = it })

                // Zona central: turno, cartas de campo (objetos sin portador) y fin de turno.
                Row(
                    modifier = Modifier.fillMaxWidth().height((48 * unit).dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Turno ${view.turn} · ${activePlayer.name}", color = Parchment, fontSize = 11.sp, maxLines = 1)
                        Text(view.events.lastOrNull()?.message ?: "", color = SoftText.copy(alpha = 0.7f), fontSize = 9.sp, maxLines = 2, lineHeight = 11.sp)
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val fieldCards = view.players.flatMap { it.objects }.filter { it.card.equippedToId == null }
                        if (fieldCards.isEmpty()) {
                            Text("Campo", color = SoftText.copy(alpha = 0.5f), fontSize = 10.sp)
                        }
                        fieldCards.forEach { obj ->
                            GameCard(obj.card, (30 * unit).dp,
                                selected = selectedObjectId == obj.card.instanceId,
                                onClick = {
                                    if (obj.card.ownerId == viewerId) {
                                        selectedObjectId = obj.card.instanceId
                                        selectedHandId = null
                                        selectedUnitId = null
                                    } else {
                                        zoomedId = obj.card.definitionId
                                    }
                                },
                                onZoom = { zoomedId = obj.card.definitionId })
                        }
                    }
                    Button(
                        enabled = isMyTurn,
                        onClick = {
                            val ok = onAction { engine.endTurn() }
                            if (ok) {
                                clearSelection()
                                onViewerChange(engine.activePlayerId)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)
                    ) { Text("Fin de turno", fontSize = 11.sp, fontWeight = FontWeight.Black) }
                }

                LeaderRow(me, small, big, highlight = Gold,
                    selectedIds = setOfNotNull(selectedUnitId),
                    onClick = ::toggleUnit, onZoom = { zoomedId = it })

                BenchRow(me.units.filter { !it.isLeader }, me.objects.map { it.card }, small,
                    selectedIds = setOfNotNull(selectedUnitId), highlight = Gold,
                    onClick = ::toggleUnit, onZoom = { zoomedId = it })

                LazyRow(
                    modifier = Modifier.fillMaxWidth().height(small * 1.5f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(me.hand, key = { it.instanceId }) { card ->
                        GameCard(card, small,
                            selected = selectedHandId == card.instanceId,
                            onClick = {
                                selectedHandId = if (selectedHandId == card.instanceId) null else card.instanceId
                                selectedObjectId = null
                            },
                            onZoom = { zoomedId = card.definitionId })
                    }
                }

                // Acciones disponibles según lo que esté seleccionado.
                Row(
                    modifier = Modifier.fillMaxWidth().height((52 * unit).dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (errorMessage != null) Text(errorMessage, color = Red, fontSize = 11.sp)
                    focusedCard?.definitionId?.let { id -> ActionButton("Ver carta") { zoomedId = id } }

                    if (isMyTurn) {
                        if (selectedHand != null && selectedDefinition != null) {
                            if (selectedDefinition.kind == CardKind.OBJETO) {
                                val needsCarrier = selectedDefinition.ability in setOf(
                                    AbilityId.DREAMCATCHER_IMMUNITY,
                                    AbilityId.CHRONORELOJ_PENDING_CHOICE,
                                    AbilityId.MIRROR_CUBE_PENDING_TEXT
                                )
                                if (needsCarrier && selectedUnit == null) {
                                    Text("Toca a quién equiparlo", color = Gold, fontSize = 11.sp)
                                } else {
                                    ActionButton(if (needsCarrier) "Equipar" else "Jugar objeto") {
                                        runAction { engine.playObject(selectedHand.instanceId, if (needsCarrier) selectedUnitId else null) }
                                    }
                                }
                            } else {
                                ActionButton("Jugar unidad") {
                                    val entry = if (selectedDefinition.ability == AbilityId.GLAR_CONQUEROR_MIND) EntryChoice.DRAW_TWO else null
                                    runAction { engine.playUnit(selectedHand.instanceId, entryChoice = entry) }
                                }
                            }
                        }

                        // Al elegir un objeto para equipar se conserva la carta de la mano seleccionada.
                        if (selectedUnit != null && selectedHand == null) {
                            if (selectedUnitDefinition?.ability == AbilityId.SEKTIR_MIRRORED_ILLUSION) {
                                ActionButton("Crear Ilusión") { sektirDialogId = selectedUnit.instanceId }
                            }
                            val eagleReady = view.events.lastOrNull {
                                it.sourceId == selectedUnit.instanceId && it.type in setOf("eagle_sight_ready", "eagle_sight")
                            }?.type == "eagle_sight_ready"
                            if (selectedUnitDefinition?.ability == AbilityId.EAGLE_FATE_SIGHT && eagleReady) {
                                ActionButton("Vista del Destino") {
                                    var topId: String? = null
                                    onAction { topId = engine.lookAtEagleTopCard(selectedUnit.instanceId) }
                                    eagleDialog = selectedUnit.instanceId to topId
                                }
                            }
                            if (selectedEnemy != null) {
                                ActionButton("Atacar a ${selectedEnemy.name}") {
                                    runAction {
                                        engine.attack(
                                            selectedUnit.instanceId,
                                            selectedEnemy.instanceId,
                                            additionalTargetId = if (selectedUnitDefinition?.ability == AbilityId.HONDERO_SUPPORT_SHOT) selectedSecondEnemyId else null
                                        )
                                    }
                                }
                                if (selectedUnitDefinition?.ability == AbilityId.RAKKOR_FEROCIOUS_CHARGE &&
                                    view.events.any { it.type == "rakkor_followup" && it.sourceId == selectedUnit.instanceId }
                                ) {
                                    ActionButton("Segundo ataque") {
                                        runAction { engine.resolveRakkorSecondAttack(selectedUnit.instanceId, selectedEnemy.instanceId) }
                                    }
                                }
                            }
                        }

                        if (myBag != null && !myBag.used && myBag.storedCard == null) {
                            ActionButton("Usar Bolsa") { bagDialogId = myBag.card.instanceId }
                        }
                    }

                    if (myBag?.storedCard != null) {
                        ActionButton("Recuperar de la Bolsa") {
                            val ok = onAction { engine.retrieveDimensionBag(myBag.card.instanceId, requestingPlayerId = viewerId) }
                            if (ok) {
                                clearSelection()
                                if (!isMyTurn) onViewerChange(view.activePlayerId)
                            }
                        }
                    }
                    if (isMyTurn && rivalBag != null) {
                        ActionButton("Bolsa de ${rival.name}") {
                            clearSelection()
                            onViewerChange(rival.id)
                        }
                    }
                    if (!isMyTurn) {
                        ActionButton("Volver al jugador activo") {
                            clearSelection()
                            onViewerChange(view.activePlayerId)
                        }
                    }
                }
            }
        }

        zoomedId?.let { id ->
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xEB080410)).clickable { zoomedId = null }.padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                val art = cardArt(id)
                if (art != null) {
                    Image(painterResource(art), contentDescription = catalog[id].name, modifier = Modifier.fillMaxSize())
                } else {
                    Text("${catalog[id].name}\n\n${catalog[id].description}", color = Parchment, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
