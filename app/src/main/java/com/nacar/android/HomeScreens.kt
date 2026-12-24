package com.nacar.android

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nacar.engine.CardCatalog
import com.nacar.engine.CardDefinition
import com.nacar.engine.CardKind
import com.nacar.engine.CardPrinting
import com.nacar.engine.CollectionState

private val HomeInk = Color(0xFF202326)
private val HomePanel = Color(0xFF34393D)
private val HomeGold = Color(0xFFB49A72)
private val HomeText = Color(0xFFE5E2DA)
private val HomeMuted = Color(0xFFB4B8B8)
private val HomeViolet = Color(0xFF77838A)

private val homeLeaders = listOf(
    "luk" to "Luk", "rok" to "Rok", "sektir" to "Sektir", "tuiq" to "Tuiq",
    "bord" to "Bord", "kret" to "Kret", "trat" to "Trat", "glar-iv" to "Glar IV"
)

private val starterDeck = listOf(
    "caballero", "tirador", "guardian", "hondero", "acolito",
    "lobo-salvaje", "jabali-salvaje", "aguila-real", "rakkor",
    "atrapasuenos", "bolsa-dimensiones", "caballero", "tirador",
    "guardian", "lobo-salvaje", "jabali-salvaje", "aguila-real",
    "acolito", "bolsa-dimensiones", "hondero"
)

@Composable
internal fun NacarHomeScreen(
    catalog: CardCatalog,
    deckCardIds: List<String>,
    collectionState: CollectionState,
    onOpenPack: () -> List<CardPrinting>,
    onDeckChange: (List<String>) -> Unit,
    onStart: (String, String, String, String, List<String>) -> Unit,
    onUpdates: () -> Unit
) {
    var section by remember { mutableStateOf("inicio") }
    var p1Name by remember { mutableStateOf("Jugador 1") }
    var p2Name by remember { mutableStateOf("Jugador 2") }
    var p1Leader by remember { mutableStateOf("luk") }
    var p2Leader by remember { mutableStateOf("bord") }
    var selectedCard by remember { mutableStateOf<CardDefinition?>(null) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("TODAS") }
    var openedPack by remember { mutableStateOf<List<CardPrinting>>(emptyList()) }
    var revealIndex by remember { mutableIntStateOf(-1) }
    var packStage by remember { mutableStateOf("SEALED") }
    LaunchedEffect(packStage) {
        if (packStage == "CUTTING") { delay(850); packStage = "OPENING" }
        else if (packStage == "OPENING") { delay(1050); packStage = "READY" }
    }

    val allCards = remember(catalog) { catalog.all().sortedWith(compareBy<CardDefinition> { it.kind.ordinal }.thenBy { it.name }) }
    val filteredCards = allCards.filter { card ->
        (search.isBlank() || card.name.contains(search, true) || card.description.contains(search, true) || (card.domain ?: "").contains(search, true)) &&
            (filter == "TODAS" || card.kind.name.replace('_', ' ') == filter)
    }
    val counts = deckCardIds.groupingBy { it }.eachCount()

    Box(
        Modifier.fillMaxSize().safeDrawingPadding().background(Brush.verticalGradient(listOf(Color(0xFF454B4F), HomeInk, Color(0xFF15181A))))
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("NÁCAR", color = HomeGold, fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                        Text("◇", color = HomeGold, fontSize = 22.sp)
                    }
                    Text("T C G   ·   EL MUNDO NO ESTÁ ESCRITO", color = HomeMuted, fontSize = 8.sp, letterSpacing = 1.35.sp)
                }
                Text("0.1.35", color = HomeGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            Surface(
                color = Color(0xCC34393D),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HomeGold.copy(alpha = .22f))
            ) {
                Row(Modifier.fillMaxWidth().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("inicio" to "⌂\nINICIO", "coleccion" to "▤\nCARTAS", "sobres" to "✦\nSOBRES", "mazo" to "♜\nMAZO").forEach { (id, label) ->
                        val active = section == id
                        Surface(
                            modifier = Modifier.weight(1f).clickable { section = id },
                            color = if (active) HomeGold else Color.Transparent,
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            Text(label, modifier = Modifier.padding(vertical = 9.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = if (active) HomeInk else HomeMuted, fontWeight = FontWeight.Black, fontSize = 9.sp, lineHeight = 13.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            when (section) {
                "inicio" -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("VIAJERO", color = HomeMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                    Text("JUGADOR LOCAL", color = HomeText, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                }
                                Surface(color = HomePanel, shape = RoundedCornerShape(30.dp), border = BorderStroke(1.dp, HomeGold.copy(alpha = .35f))) {
                                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Box(Modifier.size(7.dp).background(Color(0xFF9EBAA5), RoundedCornerShape(50)))
                                        Text("PROTOCOLO ACTIVO", color = HomeMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                                    }
                                }
                            }
                        }
                        item {
                            Surface(
                                color = Color(0xFF292F33),
                                shape = RoundedCornerShape(26.dp),
                                border = BorderStroke(1.dp, HomeGold.copy(alpha = .55f))
                            ) {
                                Box(Modifier.fillMaxWidth().heightIn(min = 340.dp)) {
                                    Box(Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 2.dp)) {
                                        HomeRealityMark(Modifier.size(220.dp), muted = true)
                                    }
                                    Box(
                                        Modifier.align(Alignment.TopEnd).padding(top = 28.dp, end = 18.dp)
                                            .size(9.dp).background(HomeGold.copy(alpha = .75f), RoundedCornerShape(50))
                                    )
                                    Column(
                                        Modifier.fillMaxWidth().padding(start = 21.dp, end = 21.dp, top = 25.dp, bottom = 21.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text("NÁCAR  /  EL UMBRAL", color = HomeGold, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 2.2.sp)
                                        Text("La realidad\nno tiene una\nsola forma.", color = HomeText, fontSize = 35.sp, lineHeight = 37.sp, fontWeight = FontWeight.Black)
                                        Text(
                                            "Reúne a tus Portadores. Construye tu estrategia. Decide qué lado de la realidad prevalece.",
                                            color = HomeMuted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.fillMaxWidth(.88f)
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Button(
                                            onClick = { section = "jugar" },
                                            modifier = Modifier.fillMaxWidth().height(56.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD8D5CC), contentColor = HomeInk),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text("▶   JUGAR AHORA", fontWeight = FontWeight.Black, letterSpacing = 1.3.sp, fontSize = 13.sp)
                                        }
                                        Text("DUELO LOCAL  ·  DOS JUGADORES  ·  UN DISPOSITIVO", color = HomeMuted, fontSize = 8.sp, letterSpacing = .8.sp)
                                    }
                                }
                            }
                        }
                        item {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("TU NÁCAR", color = HomeText, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
                                Text("RESUMEN DE CUENTA", color = HomeMuted, fontSize = 8.sp, letterSpacing = 1.sp)
                            }
                            Spacer(Modifier.height(9.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LobbyStat("CARTAS", allCards.size.toString(), Modifier.weight(1f), "CATÁLOGO")
                                LobbyStat("OBTENIDAS", collectionState.ownedPrintings.values.sum().toString(), Modifier.weight(1f), "IMPRESIONES")
                                LobbyStat("MAZO", deckCardIds.size.toString(), Modifier.weight(1f), "CARTAS")
                            }
                        }
                        item {
                            Text("ACCESO RÁPIDO", color = HomeText, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
                            Spacer(Modifier.height(9.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                LobbyModeTile("COLECCIÓN", "Explora tus cartas", "▤", Modifier.weight(1f)) { section = "coleccion" }
                                LobbyModeTile("SOBRES", "Abre y revela", "✦", Modifier.weight(1f)) { section = "sobres" }
                            }
                            Spacer(Modifier.height(9.dp))
                            LobbyModeTile("CONSTRUCTOR DE MAZOS", "Prepara tu estrategia antes del duelo", "♜", Modifier.fillMaxWidth()) { section = "mazo" }
                        }
                        item {
                            Surface(
                                color = Color(0xFFE2DFD7),
                                contentColor = HomeInk,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, HomeGold.copy(alpha = .55f))
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().clickable(onClick = onUpdates).padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("CENTRO DE ACTUALIZACIONES", color = Color(0xFF34393D), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                                        Text("NÁCAR · Versión 0.1.34", color = HomeInk, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                        Text("Consulta las novedades del juego.", color = Color(0xFF596166), fontSize = 10.sp)
                                    }
                                    Text("↗", color = Color(0xFF596166), fontSize = 26.sp)
                                }
                            }
                        }
                    }
                }
                "coleccion" -> {
                    val ownedTotal = collectionState.ownedPrintings.values.sum()
                    val uniqueOwned = collectionState.ownedPrintings.count { it.value > 0 }
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("ARCHIVO DE NÁCAR", color = HomeGold, fontWeight = FontWeight.Black, fontSize = 20.sp, letterSpacing = 1.sp)
                                Text("El registro de todas las entidades conocidas.", color = HomeMuted, fontSize = 10.sp)
                            }
                            HomeRealityMark(Modifier.size(43.dp), muted = true)
                        }
                        Spacer(Modifier.height(12.dp))
                        Surface(color = Color(0xFF2B3034), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, HomeGold.copy(alpha = .32f))) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(allCards.size.toString(), color = HomeText, fontSize = 23.sp, fontWeight = FontWeight.Black)
                                    Text("CARTAS EN CATÁLOGO", color = HomeMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .6.sp)
                                }
                                Box(Modifier.width(1.dp).height(38.dp).background(HomeMuted.copy(alpha = .25f)))
                                Column(Modifier.weight(1f)) {
                                    Text(uniqueOwned.toString(), color = HomeGold, fontSize = 23.sp, fontWeight = FontWeight.Black)
                                    Text("TIPOS OBTENIDOS", color = HomeMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .6.sp)
                                }
                                Box(Modifier.width(1.dp).height(38.dp).background(HomeMuted.copy(alpha = .25f)))
                                Column(Modifier.weight(1f)) {
                                    Text(ownedTotal.toString(), color = HomeText, fontSize = 23.sp, fontWeight = FontWeight.Black)
                                    Text("IMPRESIONES", color = HomeMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .6.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Buscar carta, dominio o habilidad", fontSize = 12.sp) },
                            leadingIcon = { Text("⌕", color = HomeGold, fontSize = 22.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = HomeText, unfocusedTextColor = HomeText,
                                focusedBorderColor = HomeGold, unfocusedBorderColor = HomeViolet.copy(alpha = .55f),
                                cursorColor = HomeGold
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("TODAS", "PORTADOR", "UNIDAD", "CRIATURA", "OBJETO").forEach { value ->
                                FilterChip(
                                    selected = filter == value,
                                    onClick = { filter = value },
                                    label = { Text(value, fontSize = 9.sp, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = HomeGold,
                                        selectedLabelColor = HomeInk,
                                        labelColor = HomeMuted
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true, selected = filter == value,
                                        borderColor = HomeViolet.copy(alpha = .45f),
                                        selectedBorderColor = HomeGold
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(7.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (search.isBlank()) "REGISTROS" else "RESULTADOS", color = HomeMuted, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                            Text("${filteredCards.size} CARTAS", color = HomeGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                            items(filteredCards, key = { it.id }) { card ->
                                val owned = collectionState.ownedPrintings.filterKeys { it.startsWith("${card.id}:") }.values.sum()
                                CardRow(card, owned) { selectedCard = card }
                            }
                        }
                    }
                }
                "sobres" -> {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("SOBRES DE NÁCAR", color = HomeGold, fontWeight = FontWeight.Black, fontSize = 21.sp, letterSpacing = 1.sp)
                        Text("Cada sobre contiene seis impresiones coleccionables. La rareza visual no modifica las estadísticas de combate.", color = HomeMuted, fontSize = 12.sp, lineHeight = 17.sp)
                        Surface(color = Color(0xFF454B4F), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, HomeGold.copy(alpha = .7f))) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Box(Modifier.fillMaxWidth().height(245.dp), contentAlignment = Alignment.Center) {
                                    Box(Modifier.fillMaxWidth(.82f).height(205.dp).background(Brush.radialGradient(listOf(Color(0xFF9C62C8).copy(alpha = .65f), Color.Transparent)), RoundedCornerShape(30.dp)))
                                    val packTilt by animateFloatAsState(targetValue = 0f, animationSpec = tween(650), label = "packTilt")
                                    Box(
                                        Modifier.width(148.dp).height(205.dp).graphicsLayer { rotationZ = packTilt; shadowElevation = 24.dp.toPx() }
                                            .background(Brush.linearGradient(listOf(Color(0xFF9AA4A5), Color(0xFF34393D), Color(0xFF202326))), RoundedCornerShape(18.dp))
                                            .padding(3.dp)
                                    ) {
                                        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF454B4F), Color(0xFF202326))), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("✦", color = HomeGold, fontSize = 32.sp)
                                                Text("NÁCAR", color = HomeGold, fontWeight = FontWeight.Black, fontSize = 25.sp, letterSpacing = 4.sp)
                                                Box(Modifier.fillMaxWidth(.7f).height(1.dp).background(HomeGold.copy(alpha = .8f)))
                                                Text("SEIS DESTINOS", color = HomeText, fontSize = 8.sp, letterSpacing = 2.sp)
                                                Text("SOBRE DE COLECCIÓN", color = HomeMuted, fontSize = 7.sp, letterSpacing = 1.sp)
                                            }
                                        }
                                    }
                                }
                                Text("EL PRÓXIMO DESCUBRIMIENTO PUEDE SER TUYO", color = HomeGold, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                Text("Seis cartas por sobre. Revela cada una y descubre su rareza y acabado. Apertura de prueba, sin costo de Fragmentos.", color = HomeMuted, fontSize = 11.sp, lineHeight = 16.sp)
                                Button(onClick = { openedPack = onOpenPack(); revealIndex = -1; packStage = "SEALED" }, modifier = Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = HomeGold, contentColor = HomeInk), shape = RoundedCornerShape(14.dp)) {
                                    Text("✦  ABRIR SOBRE  ✦", fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                                }
                            }
                        }
                        Surface(color = HomePanel, shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("PROBABILIDADES POR CARTA", color = HomeGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text("Vestigio 75.00% · Manifestación 19.00% · Ascendencia 5.50%", color = HomeText, fontSize = 10.sp)
                                Text("Trascendencia 0.45% · Singularidad 0.05%", color = HomeText, fontSize = 10.sp)
                            }
                        }
                    }
                }
                "mazo" -> {
                    Column(Modifier.weight(1f)) {
                        Text("CONSTRUCTOR DE MAZOS", color = HomeGold, fontWeight = FontWeight.Black, fontSize = 19.sp)
                        Text("Mazo de prueba editable · ${deckCardIds.size} cartas", color = HomeMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(9.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onDeckChange(starterDeck) }, modifier = Modifier.weight(1f)) { Text("Restaurar base", fontSize = 11.sp) }
                            OutlinedButton(onClick = { onDeckChange(emptyList()) }, modifier = Modifier.weight(1f)) { Text("Vaciar mazo", fontSize = 11.sp) }
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(allCards.filter { it.kind != CardKind.PORTADOR }, key = { it.id }) { card ->
                                val amount = counts[card.id] ?: 0
                                DeckEditorRow(card, amount,
                                    onAdd = { onDeckChange(deckCardIds + card.id) },
                                    onRemove = { onDeckChange(deckCardIds.toMutableList().also { it.remove(card.id) }) })
                            }
                        }
                    }
                }
                "jugar" -> {
                    Column(Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Text("PREPARAR PARTIDA", color = HomeGold, fontWeight = FontWeight.Black, fontSize = 20.sp)
                        Text("Selecciona los dos Portadores. Ambos jugadores usarán tu mazo actual.", color = HomeMuted, fontSize = 12.sp)
                        PlayerSetupPanel("JUGADOR 1", p1Name, { p1Name = it }, p1Leader, { p1Leader = it })
                        PlayerSetupPanel("JUGADOR 2", p2Name, { p2Name = it }, p2Leader, { p2Leader = it })
                        Surface(color = HomePanel, shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Cartas en el mazo", color = HomeText)
                                Text(deckCardIds.size.toString(), color = HomeGold, fontWeight = FontWeight.Black)
                            }
                        }
                        Button(onClick = { onStart(p1Name, p1Leader, p2Name, p2Leader, deckCardIds) },
                            enabled = deckCardIds.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(54.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HomeGold, contentColor = HomeInk)) {
                            Text("ENTRAR AL CAMPO", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        }
                        Text("Las reglas y estadísticas provisionales se mantienen sin cambios.", color = HomeMuted, fontSize = 10.sp)
                    }
                }
            }
        }
    }

    if (openedPack.isNotEmpty()) {
        Dialog(
            onDismissRequest = { openedPack = emptyList(); revealIndex = -1; packStage = "SEALED" },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val revealed = revealIndex >= 0
            val current = if (revealed) openedPack[revealIndex] else null
            val currentCard = current?.let { catalog[it.baseCardId] }
            val rarityColor = when (current?.rarity?.name) {
                "SINGULARIDAD" -> Color(0xFFFFD76A)
                "TRASCENDENCIA" -> Color(0xFFC18BFF)
                "ASCENDENCIA" -> Color(0xFF73D9F0)
                "MANIFESTACION" -> Color(0xFFB7A1E5)
                else -> HomeGold
            }
            val flip by animateFloatAsState(if (revealed) 0f else 90f, tween(520), label = "cardFlip")
            val cutMotion by animateFloatAsState(if (packStage == "CUTTING" || packStage == "OPENING" || packStage == "READY") 1f else 0f, tween(780), label = "cutMotion")
            val tearMotion by animateFloatAsState(if (packStage == "OPENING" || packStage == "READY") 1f else 0f, tween(900), label = "tearMotion")
            Box(
                Modifier.fillMaxSize().background(Color(0xF20A0711)).padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF454B4F), Color(0xFF202326))), RoundedCornerShape(26.dp))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("NÁCAR · APERTURA", color = HomeGold, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                        TextButton(onClick = { openedPack = emptyList(); revealIndex = -1; packStage = "SEALED" }) { Text("CERRAR", color = HomeMuted) }
                    }
                    Text(if (!revealed) "EL SOBRE ESTÁ SELLADO" else "CARTA ${revealIndex + 1} DE ${openedPack.size}", color = HomeText, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Box(
                        Modifier.fillMaxWidth().height(390.dp)
                            .pointerInput(packStage, revealed) {
                                if (!revealed && packStage == "SEALED") {
                                    var travel = 0f
                                    detectDragGestures(
                                        onDragStart = { travel = 0f },
                                        onDrag = { change, amount -> change.consume(); travel += amount.x },
                                        onDragEnd = { if (kotlin.math.abs(travel) > 90f) packStage = "CUTTING" }
                                    )
                                }
                            }.graphicsLayer {
                            rotationY = flip
                            rotationZ = if (!revealed) -2f + tearMotion * 5f else 0f
                            translationY = if (!revealed) tearMotion * 26f else 0f
                            scaleX = if (!revealed) 1f - tearMotion * .08f else 1f
                            cameraDistance = 18f * density
                        }.background(
                            if (!revealed) Brush.linearGradient(listOf(Color(0xFF9AA4A5), Color(0xFF34393D), Color(0xFF77838A)))
                            else Brush.linearGradient(listOf(rarityColor.copy(alpha = .95f), Color(0xFF20142D), Color(0xFF202326))),
                            RoundedCornerShape(22.dp)
                        ).padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(Modifier.fillMaxSize(), color = Color(0xFF34393D), shape = RoundedCornerShape(18.dp), border = BorderStroke(2.dp, if (revealed) rarityColor else HomeGold)) {
                            if (!revealed) {
                                Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text("✦", color = HomeGold, fontSize = 62.sp)
                                    Text("NÁCAR", color = HomeGold, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
                                    Text(if (packStage == "SEALED") "SELLO DE SEGURIDAD" else if (packStage == "CUTTING") "CORTE EN PROGRESO" else "ENVOLTURA ABIERTA", color = HomeText, fontSize = 11.sp, letterSpacing = 2.sp)
                                    Box(Modifier.fillMaxWidth(.76f).height(3.dp).background(HomeMuted.copy(alpha = .25f), RoundedCornerShape(5.dp))) {
                                        Box(Modifier.fillMaxWidth(cutMotion).fillMaxHeight().background(HomeGold, RoundedCornerShape(5.dp)))
                                    }
                                    if (packStage == "CUTTING") Text("✂", color = HomeGold, fontSize = 34.sp)
                                    Spacer(Modifier.height(18.dp))
                                    Text("6 CARTAS · 6 DESTINOS", color = HomeMuted, fontSize = 9.sp)
                                }
                            } else {
                                Column(Modifier.fillMaxSize().padding(15.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Text(currentCard?.kind?.name?.replace('_', ' ') ?: "CARTA", color = HomeMuted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                                    Box(Modifier.fillMaxWidth().weight(1f).background(Brush.radialGradient(listOf(rarityColor.copy(alpha = .35f), Color(0xFF454B4F))), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text("✦", color = rarityColor, fontSize = 58.sp)
                                            Text(currentCard?.name ?: "NÁCAR", color = HomeText, fontSize = 25.sp, fontWeight = FontWeight.Black, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                            Text(currentCard?.domain ?: "ENTIDAD DEL NÁCAR", color = rarityColor, fontSize = 10.sp, letterSpacing = 1.5.sp)
                                        }
                                    }
                                    Text(current?.rarity?.name?.replace('_', ' ') ?: "", color = rarityColor, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                                    Text(current?.finish?.name?.replace('_', ' ') ?: "", color = HomeMuted, fontSize = 9.sp)
                                    currentCard?.let { card ->
                                        Text("VIDA ${card.maxLife ?: "—"}   ATQ ${card.stats.attack}   DEF ${card.stats.defense}", color = HomeText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        if (!revealed && (packStage == "OPENING" || packStage == "READY")) {
                            Box(
                                Modifier.align(Alignment.TopCenter).fillMaxWidth(.92f).height(74.dp)
                                    .graphicsLayer {
                                        rotationX = -tearMotion * 112f
                                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f)
                                        translationY = -tearMotion * 34f
                                        cameraDistance = 22f * density
                                    }
                                    .background(Brush.verticalGradient(listOf(Color(0xFFC8B28D), Color(0xFF80694B))), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                            )
                            Box(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth(.92f).height(54.dp)
                                    .graphicsLayer {
                                        rotationX = tearMotion * 70f
                                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 0f)
                                        translationY = tearMotion * 24f
                                        cameraDistance = 22f * density
                                    }
                                    .background(Brush.verticalGradient(listOf(Color(0xFF454B4F), Color(0xFF202326))), RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                            )
                        }
                    }
                    Text(if (!revealed) "Tu sobre contiene seis impresiones." else "Una nueva impresión se ha añadido a tu colección.", color = HomeMuted, fontSize = 11.sp)
                    Button(
                        onClick = {
                            when {
                                packStage == "SEALED" -> packStage = "CUTTING"
                                packStage == "READY" && !revealed -> revealIndex = 0
                                revealed && revealIndex < openedPack.lastIndex -> revealIndex += 1
                                revealed -> { openedPack = emptyList(); revealIndex = -1; packStage = "SEALED"; section = "coleccion" }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HomeGold, contentColor = HomeInk),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Text(
                            when {
                                packStage == "SEALED" -> "DESLIZA SOBRE EL SELLO"
                                packStage == "CUTTING" -> "CORTANDO..."
                                packStage == "OPENING" -> "ABRIENDO..."
                                packStage == "READY" && !revealed -> "REVELAR PRIMERA CARTA"
                                revealIndex < openedPack.lastIndex -> "REVELAR SIGUIENTE  ·  ${openedPack.size - revealIndex - 1} RESTANTES"
                                else -> "VER MI COLECCIÓN"
                            },
                            fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = .6.sp
                        )
                    }
                    if (revealed) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            openedPack.indices.forEach { index ->
                                Box(Modifier.weight(1f).height(4.dp).background(if (index <= revealIndex) HomeGold else HomeMuted.copy(alpha = .25f), RoundedCornerShape(5.dp)))
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedCard != null) {
        val card = selectedCard!!
        AlertDialog(onDismissRequest = { selectedCard = null },
            containerColor = HomePanel,
            title = { Text(card.name, color = HomeGold, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${card.kind.name.replace('_', ' ')} · ${card.domain ?: "Sin dominio"}", color = HomeMuted, fontSize = 11.sp)
                    if (card.maxLife != null) Text("VIDA  ${card.maxLife}", color = HomeText, fontWeight = FontWeight.Bold)
                    Text("ATQ ${card.stats.attack}    DEF ${card.stats.defense}    HAB ${card.stats.skill}    ENE ${card.stats.energy}", color = HomeGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(card.description.ifBlank { "Sin descripción registrada." }, color = HomeText, fontSize = 13.sp)
                    Text("Habilidad: ${card.ability.name}", color = HomeMuted, fontSize = 10.sp)
                }
            },
            confirmButton = { TextButton(onClick = { selectedCard = null }) { Text("CERRAR", color = HomeGold) } })
    }
}


@Composable
private fun LobbyStat(label: String, value: String, modifier: Modifier = Modifier, caption: String) {
    Surface(
        modifier = modifier,
        color = HomePanel,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HomeViolet.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, color = HomeText, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Text(label, color = HomeGold, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .5.sp)
            Text(caption, color = HomeMuted, fontSize = 7.sp, letterSpacing = .5.sp)
        }
    }
}

@Composable
private fun LobbyModeTile(title: String, subtitle: String, symbol: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier,
        color = Color(0xFF30363A),
        shape = RoundedCornerShape(17.dp),
        border = BorderStroke(1.dp, HomeViolet.copy(alpha = .55f))
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(43.dp).background(HomeInk, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(symbol, color = HomeGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = HomeText, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = .7.sp)
                Text(subtitle, color = HomeMuted, fontSize = 9.sp)
            }
            Text("›", color = HomeGold, fontSize = 25.sp)
        }
    }
}

@Composable
private fun HomeRealityMark(modifier: Modifier = Modifier, muted: Boolean = false) {
    val line = if (muted) Color(0xFFB49A72).copy(alpha = .55f) else Color(0xFF77838A)
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize(.78f).graphicsLayer { rotationZ = 45f }) {
            Surface(Modifier.fillMaxSize(), color = Color.Transparent, shape = RoundedCornerShape(28.dp), border = BorderStroke(1.dp, line)) {}
        }
        Box(Modifier.fillMaxSize(.62f).graphicsLayer { rotationZ = 45f }) {
            Surface(Modifier.fillMaxSize(), color = Color.Transparent, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, line.copy(alpha = .75f))) {}
        }
        Box(Modifier.fillMaxSize(.38f).background(line.copy(alpha = .10f), RoundedCornerShape(50)))
        Box(Modifier.fillMaxSize(.18f).background(line.copy(alpha = .35f), RoundedCornerShape(50)))
    }
}

@Composable
private fun HomeFeatureTile(title: String, subtitle: String, mark: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(modifier = modifier, color = Color(0xFF34393D), shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0xFF77838A).copy(alpha = .55f))) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(mark, color = Color(0xFFB49A72), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text(title, color = Color(0xFFE5E2DA), fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = .5.sp)
                Text(subtitle, color = Color(0xFFB4B8B8), fontSize = 10.sp)
            }
            Text("↗", color = Color(0xFFD8D5CC), fontSize = 20.sp)
        }
    }
}

@Composable
private fun HomeStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = HomePanel, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, HomeGold.copy(alpha = .2f))) {
        Column(Modifier.padding(12.dp)) {
            Text(value, color = HomeGold, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Text(label, color = HomeMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HomeAction(title: String, description: String, action: String, onClick: () -> Unit) {
    Surface(color = HomePanel, shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, HomeGold.copy(alpha = .22f))) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = HomeGold, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text(description, color = HomeMuted, fontSize = 11.sp, lineHeight = 15.sp)
            }
            Text("›", color = HomeGold, fontSize = 28.sp)
        }
    }
}

@Composable
private fun CardRow(card: CardDefinition, amount: Int, onClick: () -> Unit) {
    val kindLabel = card.kind.name.replace('_', ' ')
    Surface(
        color = Color(0xFF2D3337),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, if (amount > 0) HomeGold.copy(alpha = .48f) else HomeViolet.copy(alpha = .38f))
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                Modifier.width(5.dp).height(62.dp).background(
                    Brush.verticalGradient(listOf(HomeGold.copy(alpha = .95f), HomeViolet.copy(alpha = .45f))),
                    RoundedCornerShape(5.dp)
                )
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(card.name, color = HomeText, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(kindLabel, color = HomeGold, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .6.sp)
                    Text("·", color = HomeMuted, fontSize = 9.sp)
                    Text(card.domain ?: "NÁCAR", color = HomeMuted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    if (card.kind == CardKind.OBJETO) card.description else "VIDA ${card.maxLife ?: "—"}   ·   ATQ ${card.stats.attack}   ·   DEF ${card.stats.defense}",
                    color = HomeText.copy(alpha = .78f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    color = if (amount > 0) HomeGold.copy(alpha = .16f) else HomeInk.copy(alpha = .65f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (amount > 0) HomeGold.copy(alpha = .6f) else HomeMuted.copy(alpha = .18f))
                ) {
                    Text(
                        if (amount > 0) "×$amount" else "—",
                        Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        color = if (amount > 0) HomeGold else HomeMuted,
                        fontWeight = FontWeight.Black, fontSize = 11.sp
                    )
                }
                Text(if (amount > 0) "OBTENIDA" else "NO OBTENIDA", color = HomeMuted, fontSize = 6.sp, fontWeight = FontWeight.Bold, letterSpacing = .4.sp)
            }
        }
    }
}

@Composable
private fun DeckEditorRow(card: CardDefinition, amount: Int, onAdd: () -> Unit, onRemove: () -> Unit) {
    Surface(color = HomePanel, shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(card.name, color = HomeText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(card.kind.name.replace('_', ' '), color = HomeMuted, fontSize = 9.sp)
            }
            TextButton(onClick = onRemove, enabled = amount > 0) { Text("−", color = HomeGold, fontSize = 19.sp) }
            Text(amount.toString(), color = HomeText, fontWeight = FontWeight.Black)
            TextButton(onClick = onAdd) { Text("+", color = HomeGold, fontSize = 19.sp) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSetupPanel(title: String, name: String, onName: (String) -> Unit, leader: String, onLeader: (String) -> Unit) {
    Surface(color = HomePanel, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, HomeGold.copy(alpha = .25f))) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = HomeGold, fontWeight = FontWeight.Black, fontSize = 10.sp, letterSpacing = 1.5.sp)
            OutlinedTextField(value = name, onValueChange = onName, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Nombre del jugador") })
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(value = homeLeaders.first { it.first == leader }.second, onValueChange = {}, readOnly = true,
                    modifier = Modifier.fillMaxWidth().menuAnchor(), label = { Text("Portador") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) })
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    homeLeaders.forEach { (id, label) -> DropdownMenuItem(text = { Text(label) }, onClick = { onLeader(id); expanded = false }) }
                }
            }
        }
    }
}
