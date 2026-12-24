package com.nacar.engine

private var testsRun = 0
private val catalog = DefaultCards.catalog()

private fun assertTrue(value: Boolean, message: String = "Expected true") {
    if (!value) error(message)
}
private fun assertEquals(expected: Any?, actual: Any?, message: String = "") {
    if (expected != actual) error("$message expected=<$expected> actual=<$actual>")
}
private fun assertThrows(block: () -> Unit) {
    try { block() } catch (_: RuleViolation) { return }
    error("Expected RuleViolation")
}
private fun test(name: String, block: () -> Unit) {
    block()
    testsRun++
    println("PASS $name")
}

private fun setup(
    p1Leader: String = "luk",
    p2Leader: String = "bord",
    p1Deck: List<String> = emptyList(),
    p2Deck: List<String> = emptyList(),
    first: String = "p1",
    hand: Int = 0,
    draw: Int = 0,
    maxUnits: Int = 1,
    maxObjects: Int = 1,
    random: RandomSource = SequenceRandomSource(listOf(0))
): GameEngine {
    val rules = GameRules(
        startingHandSize = hand,
        drawAtTurnStart = draw,
        maxUnitsPlayedPerTurn = maxUnits,
        maxObjectsPlayedPerTurn = maxObjects
    )
    return GameEngine.start(
        MatchSetup(
            listOf(
                PlayerSetup("p1", "Jugador 1", p1Leader, p1Deck, leaderEntryChoice = if (p1Leader == "glar-iv") EntryChoice.DRAW_TWO else null),
                PlayerSetup("p2", "Jugador 2", p2Leader, p2Deck, leaderEntryChoice = if (p2Leader == "glar-iv") EntryChoice.DRAW_TWO else null)
            ),
            first
        ),
        catalog,
        rules,
        random
    )
}

private fun handCard(engine: GameEngine, playerId: String, definitionId: String): CardInstance =
    engine.playerView(playerId).hand.firstOrNull { it.definition.id == definitionId }
        ?: error("$definitionId not found in $playerId hand: ${engine.playerView(playerId).hand.map { it.definition.id }}")

private fun fieldCard(engine: GameEngine, playerId: String, definitionId: String): CardInstance =
    engine.playerView(playerId).units.firstOrNull { it.definition.id == definitionId }
        ?: error("$definitionId not found on $playerId field")

private fun ownNextTurn(engine: GameEngine) {
    engine.endTurn()
    engine.endTurn()
}

fun main() {
    test("match setup creates two leaders, initial hands and first draw") {
        val engine = setup(p1Deck = List(10) { "caballero" }, p2Deck = List(10) { "guardian" }, hand = 5, draw = 1)
        assertEquals(1, engine.turnNumber)
        assertEquals("p1", engine.activePlayerId)
        assertEquals(6, engine.playerView("p1").hand.size)
        assertEquals(5, engine.playerView("p2").hand.size)
        assertEquals(1, engine.playerView("p1").units.count { it.isLeader })
    }

    test("public field projection reports attack readiness without marking hand cards ready") {
        val engine = setup(p1Deck = listOf("caballero", "tirador"), hand = 2)
        val caballero = handCard(engine, "p1", "caballero")
        val tirador = handCard(engine, "p1", "tirador")
        engine.playUnit(caballero.instanceId)
        var view = engine.viewFor("p1").players.first { it.id == "p1" }
        assertEquals(false, view.units.first { it.instanceId == caballero.instanceId }.canAttackNow)
        assertEquals(false, view.hand.first { it.instanceId == tirador.instanceId }.canAttackNow)
        ownNextTurn(engine)
        view = engine.viewFor("p1").players.first { it.id == "p1" }
        assertEquals(true, view.units.first { it.instanceId == caballero.instanceId }.canAttackNow)
        assertEquals(3, view.units.first { it.instanceId == caballero.instanceId }.currentAttack)
        assertEquals(3, view.units.first { it.instanceId == caballero.instanceId }.currentDefense)
    }

    test("only active player can play and unit limit is enforced") {
        val engine = setup(p1Deck = listOf("caballero", "tirador"), p2Deck = listOf("caballero"), hand = 2)
        val first = handCard(engine, "p1", "caballero")
        val rivalCard = handCard(engine, "p2", "caballero")
        engine.playUnit(first.instanceId)
        assertThrows { engine.playUnit(handCard(engine, "p1", "tirador").instanceId) }
        assertThrows { engine.playUnit(rivalCard.instanceId) }
    }

    test("newly played unit cannot attack until its next owner turn") {
        val engine = setup(p1Deck = listOf("caballero"), hand = 1)
        val unit = handCard(engine, "p1", "caballero")
        engine.playUnit(unit.instanceId)
        assertThrows { engine.attack(unit.instanceId, fieldCard(engine, "p2", "bord").instanceId) }
        ownNextTurn(engine)
        val damage = engine.attack(unit.instanceId, fieldCard(engine, "p2", "bord").instanceId)
        assertEquals(2, damage) // ATQ 3 minus floor(DEF 2 / 2)
    }

    test("Rok adds two damage only on an odd d6 result") {
        val engine = setup(p1Leader = "rok", p2Leader = "bord", random = SequenceRandomSource(listOf(0)))
        val target = fieldCard(engine, "p2", "bord")
        val before = target.currentLife
        val damage = engine.attack(fieldCard(engine, "p1", "rok").instanceId, target.instanceId)
        assertEquals(5, damage) // (4 ATQ - 1 DEF reduction) + 2 for die result 1
        assertEquals(before - 5, target.currentLife)
        assertTrue(engine.events().any { it.type == "dice_roll" && it.amount == 1 })
    }

    test("wild instinct redirects half the actual damage to a random ally") {
        val engine = setup(p1Deck = listOf("lobo-salvaje"), hand = 1, random = SequenceRandomSource(listOf(0)))
        val wolf = handCard(engine, "p1", "lobo-salvaje")
        engine.playUnit(wolf.instanceId)
        ownNextTurn(engine)
        val enemy = fieldCard(engine, "p2", "bord")
        val leader = fieldCard(engine, "p1", "luk")
        val leaderBefore = leader.currentLife
        val damage = engine.attack(wolf.instanceId, enemy.instanceId)
        assertEquals(3, damage)
        assertEquals(leaderBefore - 1, leader.currentLife)
        assertTrue(engine.events().any { it.type == "wild_instinct" && it.amount == 1 })
    }

    test("Kret reduces target defense until the start of Kret's next turn") {
        val engine = setup(p1Leader = "kret", p2Leader = "bord")
        val kret = fieldCard(engine, "p1", "kret")
        val bord = fieldCard(engine, "p2", "bord")
        engine.attack(kret.instanceId, bord.instanceId)
        assertEquals(0, bord.currentDefense)
        engine.endTurn() // opponent's turn; debuff remains
        assertEquals(0, bord.currentDefense)
        engine.endTurn() // Kret's next turn; debuff expires
        assertEquals(3, engine.turnNumber)
        assertEquals(2, bord.currentDefense)
    }

    test("Trat stores half damage as plague and detonates it on its owner's next turn") {
        val engine = setup(p1Deck = listOf("caballero"), p2Leader = "trat", hand = 1)
        val caballero = handCard(engine, "p1", "caballero")
        engine.playUnit(caballero.instanceId)
        ownNextTurn(engine)
        val trat = fieldCard(engine, "p2", "trat")
        engine.attack(caballero.instanceId, trat.instanceId)
        assertEquals(1, trat.plagueCountersByTarget[caballero.instanceId])
        engine.endTurn() // Trat's turn begins: one counter explodes, then Trat loses 1.
        assertEquals(7, caballero.currentLife)
        assertEquals(10, trat.currentLife)
        assertTrue(engine.events().any { it.type == "plague_explosion" })
    }

    test("Eagle ignores melee attacks and Vista del Destino becomes available every third owner turn") {
        val engine = setup(p1Deck = listOf("caballero"), p2Deck = listOf("aguila-real", "tirador"), first = "p2", hand = 1, draw = 0, random = SequenceRandomSource(listOf(1)))
        val eagle = handCard(engine, "p2", "aguila-real")
        engine.playUnit(eagle.instanceId)
        engine.endTurn() // p1 t1
        val caballero = handCard(engine, "p1", "caballero")
        engine.playUnit(caballero.instanceId)
        engine.endTurn() // p2 t2
        engine.endTurn() // p1 t2
        val lifeBefore = eagle.currentLife
        engine.attack(caballero.instanceId, eagle.instanceId)
        assertEquals(lifeBefore, eagle.currentLife)
        engine.endTurn() // p2 t3: Vista del Destino is ready
        assertEquals("tirador", engine.lookAtEagleTopCard(eagle.instanceId))
        engine.resolveEaglePeek(eagle.instanceId, reshuffleDeck = true)
        assertTrue(engine.events().any { it.type == "eagle_sight" })
    }

    test("Atrapasueños makes its equipped carrier immune to Sektir's illusion") {
        val engine = setup(p1Leader = "sektir", p1Deck = listOf("atrapasuenos"), hand = 1, maxObjects = 2)
        val sektir = fieldCard(engine, "p1", "sektir")
        val dreamcatcher = handCard(engine, "p1", "atrapasuenos")
        engine.playObject(dreamcatcher.instanceId, sektir.instanceId)
        assertThrows { engine.activateSektir(sektir.instanceId, sektir.instanceId) }
        assertEquals(1, engine.playerView("p1").units.size)
    }

    test("Sektir creates an illusion that disappears after its first action") {
        val engine = setup(p1Leader = "sektir", p1Deck = listOf("caballero"), hand = 1)
        val sektir = fieldCard(engine, "p1", "sektir")
        val ally = handCard(engine, "p1", "caballero")
        engine.playUnit(ally.instanceId)
        ownNextTurn(engine)
        val illusion = engine.activateSektir(sektir.instanceId, ally.instanceId)
        assertTrue(illusion.isIllusion)
        assertEquals(ally.currentLife, illusion.currentLife)
        val enemy = fieldCard(engine, "p2", "bord")
        engine.attack(illusion.instanceId, enemy.instanceId)
        assertTrue(engine.playerView("p1").units.none { it.instanceId == illusion.instanceId })
        assertThrows { engine.activateSektir(sektir.instanceId, ally.instanceId) }
    }

    test("Bag stores a hand card, draws one, and is discarded when the card returns") {
        val engine = setup(p1Leader = "luk", p1Deck = listOf("bolsa-dimensiones", "caballero", "atrapasuenos", "tirador"), hand = 3, maxObjects = 2, random = SequenceRandomSource(listOf(3, 2, 1)))
        val leader = fieldCard(engine, "p1", "luk")
        val bag = handCard(engine, "p1", "bolsa-dimensiones")
        val caballero = handCard(engine, "p1", "caballero")
        val dreamcatcher = handCard(engine, "p1", "atrapasuenos")
        engine.playObject(dreamcatcher.instanceId, leader.instanceId)
        // A unit deployed on the previous owner turn is used here only to test field storage.
        // Move the unit into play by keeping one free unit-play action on the next own turn.
        engine.playObject(bag.instanceId)
        val deckBefore = engine.playerView("p1").deckCount
        engine.activateDimensionBag(bag.instanceId, caballero.instanceId)
        assertTrue(bag.storedCard?.instanceId == caballero.instanceId)
        assertEquals(deckBefore - 1, engine.playerView("p1").deckCount)
        assertThrows { engine.activateDimensionBag(bag.instanceId, caballero.instanceId) }
        engine.retrieveDimensionBag(bag.instanceId, requestingPlayerId = "p1")
        assertTrue(engine.playerView("p1").hand.any { it.instanceId == caballero.instanceId })
        assertTrue(engine.playerView("p1").discard.any { it.instanceId == bag.instanceId })
        assertTrue(engine.playerView("p1").objects.none { it.instanceId == bag.instanceId })
        assertTrue(engine.events().any { it.type == "bag_store" })
    }

    test("Bag can retrieve its stored card during the opponent's turn") {
        val engine = setup(p1Deck = listOf("bolsa-dimensiones", "caballero"), hand = 2, draw = 0)
        val bag = handCard(engine, "p1", "bolsa-dimensiones")
        val caballero = handCard(engine, "p1", "caballero")
        engine.playObject(bag.instanceId)
        engine.activateDimensionBag(bag.instanceId, caballero.instanceId)
        engine.endTurn()
        assertEquals("p2", engine.activePlayerId)
        assertThrows { engine.retrieveDimensionBag(bag.instanceId, requestingPlayerId = "p2") }
        engine.retrieveDimensionBag(bag.instanceId, requestingPlayerId = "p1")
        assertTrue(engine.playerView("p1").hand.any { it.instanceId == caballero.instanceId })
        assertTrue(engine.playerView("p1").discard.any { it.instanceId == bag.instanceId })
    }

    test("public view hides rival hand and face-down Bag contents") {
        val engine = setup(p1Deck = listOf("bolsa-dimensiones", "caballero", "tirador"), p2Deck = listOf("tirador"), hand = 3, draw = 0)
        val bag = handCard(engine, "p1", "bolsa-dimensiones")
        val caballero = handCard(engine, "p1", "caballero")
        engine.playObject(bag.instanceId)
        engine.activateDimensionBag(bag.instanceId, caballero.instanceId)
        val opponentView = engine.viewFor("p2")
        val p1View = opponentView.players.first { it.id == "p1" }
        assertTrue(p1View.hand.isEmpty())
        assertEquals(1, p1View.handCount)
        val stored = p1View.objects.first { it.card.definitionId == "bolsa-dimensiones" }.storedCard
        assertTrue(stored?.isFaceDown == true)
        assertEquals(null, stored?.definitionId)
        assertEquals(null, stored?.name)
    }

    test("Bag stores a damaged field unit, preserves its life and discards its equipment") {
        val engine = setup(p1Deck = listOf("caballero", "atrapasuenos", "bolsa-dimensiones"), hand = 3, maxObjects = 2)
        val caballero = handCard(engine, "p1", "caballero")
        engine.playUnit(caballero.instanceId)
        engine.playObject(handCard(engine, "p1", "atrapasuenos").instanceId, caballero.instanceId)
        val bag = handCard(engine, "p1", "bolsa-dimensiones")
        engine.playObject(bag.instanceId)
        engine.endTurn() // opponent attacks the Caballero
        val rival = fieldCard(engine, "p2", "bord")
        engine.attack(rival.instanceId, caballero.instanceId)
        val lifeAtStorage = caballero.currentLife
        engine.endTurn() // return to p1
        engine.activateDimensionBag(bag.instanceId, caballero.instanceId)
        assertEquals(lifeAtStorage, bag.storedCard?.currentLife)
        assertTrue(engine.playerView("p1").discard.any { it.definition.id == "atrapasuenos" })
        engine.retrieveDimensionBag(bag.instanceId)
        assertEquals(lifeAtStorage, engine.playerView("p1").hand.first { it.instanceId == caballero.instanceId }.currentLife)
    }

    test("Hondero can damage a second enemy on every second owner turn") {
        val engine = setup(p1Deck = listOf("hondero"), p2Deck = listOf("caballero"), hand = 1, draw = 0)
        val hondero = handCard(engine, "p1", "hondero")
        engine.playUnit(hondero.instanceId)
        engine.endTurn()
        val enemyUnit = handCard(engine, "p2", "caballero")
        engine.playUnit(enemyUnit.instanceId)
        engine.endTurn()
        val leader = fieldCard(engine, "p2", "bord")
        val beforeLeader = leader.currentLife
        val beforeUnit = enemyUnit.currentLife
        engine.attack(hondero.instanceId, leader.instanceId, enemyUnit.instanceId)
        assertTrue(leader.currentLife < beforeLeader)
        assertTrue(enemyUnit.currentLife < beforeUnit)
        assertTrue(engine.events().any { it.type == "hondero_support" })
    }

    test("Acolyte only activates with two allied simple units and heals all units after a rival turn") {
        val engine = setup(p1Deck = listOf("caballero", "tirador", "acolito"), p2Leader = "glar-iv", hand = 3, draw = 0)
        val caballero = handCard(engine, "p1", "caballero")
        engine.playUnit(caballero.instanceId)
        engine.endTurn() // p2 turn 1
        val rivalLeader = fieldCard(engine, "p2", "glar-iv")
        engine.attack(rivalLeader.instanceId, caballero.instanceId)
        engine.endTurn() // p1 turn 2
        val tirador = handCard(engine, "p1", "tirador")
        engine.playUnit(tirador.instanceId)
        engine.endTurn() // p2 turn 2
        engine.endTurn() // p1 turn 3
        val acolito = handCard(engine, "p1", "acolito")
        engine.playUnit(acolito.instanceId)
        assertTrue(acolito.continuousBlessingActive)
        engine.endTurn() // p2 turn 3
        engine.attack(rivalLeader.instanceId, caballero.instanceId)
        engine.endTurn() // Acolyte heals everyone after the rival's turn
        assertEquals(3, caballero.currentLife)
        assertTrue(engine.events().any { it.type == "acolyte_heal" })
    }

    test("Tuiq gains attack when damaged and cannot attack on his next owner turn after attacking") {
        val engine = setup(p1Leader = "tuiq", p2Leader = "bord", first = "p2")
        val tuiq = fieldCard(engine, "p1", "tuiq")
        val bord = fieldCard(engine, "p2", "bord")
        engine.attack(bord.instanceId, tuiq.instanceId)
        assertEquals(2, tuiq.attackBonus)
        engine.endTurn() // Tuiq's owner turn 1
        engine.attack(tuiq.instanceId, bord.instanceId)
        engine.endTurn() // Bord turn 2
        engine.endTurn() // Tuiq owner turn 2: exhausted
        assertThrows { engine.attack(tuiq.instanceId, bord.instanceId) }
        assertEquals(0, tuiq.attackBonus)
    }

    test("Rakkor earns one follow-up attack only after defeating a unit, then takes 2 damage") {
        val weakTarget = CardDefinition("weak-target", "Objetivo Débil", CardKind.UNIDAD, 4, CardStats(1, 0))
        val expandedCatalog = CardCatalog(DefaultCards.catalog().all() + weakTarget)
        val engine = GameEngine.start(
            MatchSetup(
                listOf(
                    PlayerSetup("p1", "Jugador 1", "luk", listOf("rakkor")),
                    PlayerSetup("p2", "Jugador 2", "bord", listOf("weak-target"))
                ),
                "p1"
            ),
            expandedCatalog,
            GameRules(startingHandSize = 1, drawAtTurnStart = 0),
            SequenceRandomSource(listOf(0))
        )
        val rakkor = handCard(engine, "p1", "rakkor")
        engine.playUnit(rakkor.instanceId)
        engine.endTurn() // p2
        val weak = handCard(engine, "p2", "weak-target")
        engine.playUnit(weak.instanceId)
        engine.endTurn() // p1 turn 2
        engine.attack(rakkor.instanceId, weak.instanceId)
        assertTrue(engine.playerView("p2").units.none { it.instanceId == weak.instanceId })
        val lifeBeforeSecond = rakkor.currentLife
        val rivalLeader = fieldCard(engine, "p2", "bord")
        engine.resolveRakkorSecondAttack(rakkor.instanceId, rivalLeader.instanceId)
        assertEquals(lifeBeforeSecond - 2, rakkor.currentLife)
        assertTrue(rivalLeader.currentLife < 18)
    }

    test("Glar as starting leader resolves its entry ability before the first turn") {
        val engine = setup(p1Leader = "glar-iv", p1Deck = List(8) { "caballero" }, p2Deck = List(8) { "tirador" }, hand = 2)
        assertTrue(engine.events().any { it.type == "glar_choice" })
        assertEquals(4, engine.playerView("p1").hand.size) // 2 initial + 2 from Mente Conquistadora; turn draw is for p1 only
    }

    test("Glar requires an entry choice and resolves the chosen mode") {
        val engine = setup(p1Deck = listOf("glar-iv"), hand = 1)
        val glar = handCard(engine, "p1", "glar-iv")
        assertThrows { engine.playUnit(glar.instanceId) }
        val glarAgain = handCard(engine, "p1", "glar-iv")
        engine.playUnit(glarAgain.instanceId, EntryChoice.DRAW_TWO)
        assertTrue(engine.events().any { it.type == "glar_choice" })
    }

    test("defeating a leader ends the match") {
        val engine = setup(p1Leader = "rok", p2Leader = "bord", random = SequenceRandomSource(listOf(0)))
        val enemy = fieldCard(engine, "p2", "bord")
        enemy.currentLife = 1
        engine.attack(fieldCard(engine, "p1", "rok").instanceId, enemy.instanceId)
        assertEquals("p1", engine.winnerId)
        assertEquals(TurnPhase.FINISHED, engine.phase)
        assertThrows { engine.endTurn() }
    }


    test("collection printings keep alternate art separate from the base card") {
        val normal = CardPrinting("luk-standard", "luk")
        val fullArt = CardPrinting("luk-full-art", "luk", CollectionRarity.TRASCENDENCIA, CardFinish.FULL_ART)
        val state = CollectionState().award(normal.printingId, 2).award(fullArt.printingId)
        assertEquals(2, state.count("luk-standard"))
        assertEquals(1, state.count("luk-full-art"))
        assertEquals(0, state.count("luk"))
        assertEquals(normal.baseCardId, fullArt.baseCardId)
    }

    test("collection pack odds preserve approved rare probabilities in basis points") {
        val odds = PackOdds()
        assertEquals(10_000, odds.totalBasisPoints)
        assertEquals(45, odds.weightFor(CollectionRarity.TRASCENDENCIA))
        assertEquals(5, odds.weightFor(CollectionRarity.SINGULARIDAD))
    }

    test("a standard pack opening records six printings and awards each one") {
        val cards = listOf("luk-standard", "rok-standard", "caballero", "tirador", "luk-standard", "kret-standard")
        val opening = PackOpeningRecord("pack-001", 1_800_000_000_000, cards)
        val state = CollectionState(fragments = 100).recordOpening(opening)
        assertEquals(1, state.packHistory.size)
        assertEquals(2, state.count("luk-standard"))
        assertEquals(1, state.count("kret-standard"))
        assertEquals(100L, state.fragments)
    }

    test("copies are retained through ten and only excess copies can be converted") {
        val tenCopies = CollectionState().award("luk-standard", 10)
        var blocked = false
        try {
            tenCopies.convertExcessCopy("luk-standard", 3, 100)
        } catch (_: IllegalArgumentException) {
            blocked = true
        }
        assertTrue(blocked, "The first ten copies must not be convertible")
        val elevenCopies = tenCopies.award("luk-standard")
        val converted = elevenCopies.convertExcessCopy("luk-standard", 7, 200)
        assertEquals(10, converted.count("luk-standard"))
        assertEquals(7L, converted.fragments)
        assertEquals(1, converted.conversionHistory.size)
    }

    test("fragment balance supports earning and spending without negative balance") {
        val funded = CollectionState().addFragments(150)
        val afterPurchase = funded.spendFragments(100)
        assertEquals(50L, afterPurchase.fragments)
        var blocked = false
        try {
            afterPurchase.spendFragments(51)
        } catch (_: IllegalArgumentException) {
            blocked = true
        }
        assertTrue(blocked, "Cannot spend more fragments than the balance")
    }


    test("standard pack generator returns six collection printings without changing gameplay catalog") {
        val before = catalog.all()
        val pack = PackGenerator.openStandardPack(catalog, SequenceRandomSource(listOf(0)))
        assertEquals(6, pack.size)
        assertTrue(pack.all { it.baseCardId in before.map(CardDefinition::id) })
        assertTrue(pack.all { it.rarity == CollectionRarity.VESTIGIO })
        assertEquals(before, catalog.all())
    }

    test("standard pack generator can produce each configured rarity at exact roll boundaries") {
        val odds = PackOdds()
        val boundaries = listOf(0, 7_500, 9_400, 9_950, 9_995)
        val expected = listOf(
            CollectionRarity.VESTIGIO,
            CollectionRarity.MANIFESTACION,
            CollectionRarity.ASCENDENCIA,
            CollectionRarity.TRASCENDENCIA,
            CollectionRarity.SINGULARIDAD
        )
        boundaries.zip(expected).forEach { (roll, rarity) ->
            val pack = PackGenerator.openStandardPack(
                catalog,
                SequenceRandomSource(listOf(roll, 0)),
                odds
            )
            assertEquals(rarity, pack.first().rarity)
        }
    }

    println("\n$testsRun engine tests passed")
}