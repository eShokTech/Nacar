package com.nacar.engine

/**
 * Deterministic, UI-independent reducer for a two-player NÁCAR match.
 * All mutations are validated here so a future Android/web UI only sends commands.
 */
class GameEngine private constructor(
    private val catalog: CardCatalog,
    val rules: GameRules,
    private val random: RandomSource,
    players: List<PlayerState>,
    firstPlayerId: String
) {
    private val playersById = players.associateBy { it.id }
    private val playerOrder = players.map { it.id }
    private var instanceCounter = 0
    private val eventLog = mutableListOf<GameEvent>()
    private var activeId: String = firstPlayerId
    private var currentTurn: Int = 0
    private var currentPhase: TurnPhase = TurnPhase.MAIN
    private var winner: String? = null

    val turnNumber: Int get() = currentTurn
    val activePlayerId: String get() = activeId
    val phase: TurnPhase get() = currentPhase
    val winnerId: String? get() = winner

    init {
        require(playersById.size == 2)
    }

    companion object {
        fun start(
            setup: MatchSetup,
            catalog: CardCatalog,
            rules: GameRules = GameRules(),
            random: RandomSource = SeededRandomSource(1L)
        ): GameEngine {
            val players = setup.players.map { seed ->
                val leaderDef = catalog[seed.leaderCardId]
                if (leaderDef.kind != CardKind.PORTADOR) {
                    throw RuleViolation("The selected leader must be a Portador: ${leaderDef.name}")
                }
                val leader = CardInstance("${seed.id}-leader", leaderDef, seed.id).apply {
                    isLeader = true
                    summonedOnOwnerTurn = 0
                }
                val deck = seed.deckCardIds.mapIndexed { index, cardId ->
                    val def = catalog[cardId]
                    CardInstance("${seed.id}-deck-$index-${def.id}", def, seed.id)
                }.toMutableList()
                random.shuffle(deck)
                val state = PlayerState(
                    id = seed.id,
                    name = seed.name,
                    leaderId = leader.instanceId,
                    deck = deck,
                    hand = mutableListOf(),
                    discard = mutableListOf(),
                    field = mutableListOf(leader),
                    objects = mutableListOf()
                )
                state
            }
            val engine = GameEngine(catalog, rules, random, players, setup.firstPlayerId)
            players.forEach { engine.drawCards(it.id, rules.startingHandSize) }
            setup.players.forEach { seed ->
                val leader = engine.player(seed.id).leader()
                if (leader?.definition?.ability == AbilityId.GLAR_CONQUEROR_MIND) {
                    val choice = seed.leaderEntryChoice ?: throw RuleViolation("Glar IV as leader requires an entry choice")
                    engine.resolveGlarEntry(leader, choice, seed.leaderEntryTargetId, initialSetup = true)
                }
            }
            engine.beginTurn()
            engine.log("match_started", "Partida iniciada. ${engine.player(setup.firstPlayerId).name} comienza.")
            return engine
        }
    }

    /** Safe view for clients. A viewer only receives their own hand and their own stored card identity. */
    fun viewFor(viewerId: String): PublicGameView {
        player(viewerId)
        fun projection(card: CardInstance, faceDown: Boolean = false, placeholderId: String? = null): CardProjection = CardProjection(
            instanceId = if (faceDown) (placeholderId ?: "hidden-card") else card.instanceId,
            ownerId = card.ownerId,
            definitionId = if (faceDown) null else card.definition.id,
            name = if (faceDown) null else card.definition.name,
            kind = if (faceDown) null else card.definition.kind,
            currentLife = if (faceDown || card.isObject) null else card.currentLife,
            maxLife = if (faceDown) null else card.definition.maxLife,
            stats = if (faceDown) null else card.definition.stats,
            currentAttack = if (faceDown || card.isObject) null else card.currentAttack,
            currentDefense = if (faceDown || card.isObject) null else card.currentDefense,
            hasAttackedThisTurn = if (faceDown || card.isObject) null else card.hasAttackedThisTurn,
            canAttackNow = if (faceDown || card.isObject || card.ownerId != activeId || currentPhase != TurnPhase.MAIN || winner != null) false
                else player(card.ownerId).field.any { it.instanceId == card.instanceId } && canAttack(card, player(card.ownerId)),
            isFaceDown = faceDown,
            isLeader = !faceDown && card.isLeader,
            isIllusion = !faceDown && card.isIllusion,
            equippedToId = if (faceDown) null else card.equippedToId
        )
        val publicPlayers = playerOrder.map { id ->
            val p = player(id)
            PublicPlayerView(
                id = p.id,
                name = p.name,
                deckCount = p.deck.size,
                handCount = p.hand.size,
                hand = if (id == viewerId) p.hand.map { projection(it) } else emptyList(),
                discard = p.discard.map { projection(it) },
                units = p.field.map { projection(it) },
                objects = p.objects.map { obj ->
                    ObjectProjection(
                        card = projection(obj),
                        used = obj.bagUsed,
                        storedCard = obj.storedCard?.let { stored -> projection(stored, faceDown = id != viewerId, placeholderId = "${obj.instanceId}-stored") }
                    )
                },
                leaderId = p.leaderId
            )
        }
        return PublicGameView(currentTurn, activeId, currentPhase, winner, viewerId, publicPlayers, eventLog.toList())
    }

    fun events(): List<GameEvent> = eventLog.toList()

    /** Internal inspection helper for deterministic tests; never expose this object to a remote opponent. */
    internal fun playerView(playerId: String): PlayerView {
        val p = player(playerId)
        return PlayerView(p.id, p.name, p.deck.size, p.hand.toList(), p.discard.toList(), p.field.toList(), p.objects.toList(), p.leaderId)
    }

    private fun card(instanceId: String): CardInstance = findInstance(instanceId)
        ?: throw RuleViolation("Card instance not found: $instanceId")

    private fun drawCards(playerId: String, amount: Int): Int {
        require(amount >= 0)
        val p = player(playerId)
        var drawn = 0
        repeat(amount) {
            val next = p.deck.removeFirstOrNull() ?: return@repeat
            p.hand.add(next)
            drawn++
            log("draw", "${p.name} roba una carta.")
        }
        return drawn
    }

    fun playUnit(cardInstanceId: String, entryChoice: EntryChoice? = null, entryTargetId: String? = null): CardInstance {
        requireMainPhase()
        val owner = player(activeId)
        ensureCanPayUnitPlay(owner)
        val instance = owner.hand.firstOrNull { it.instanceId == cardInstanceId }
            ?: throw RuleViolation("That card is not in the active player's hand")
        if (instance.definition.kind == CardKind.OBJETO) throw RuleViolation("Use playObject for object cards")
        if (instance.definition.ability == AbilityId.GLAR_CONQUEROR_MIND && entryChoice == null) {
            throw RuleViolation("Glar IV requires an entry choice")
        }
        if (instance.definition.ability == AbilityId.GLAR_CONQUEROR_MIND && entryChoice == EntryChoice.REDUCE_TARGET_DEFENSE) {
            val validTarget = entryTargetId?.let { id -> opponentOf(activeId).field.any { it.instanceId == id } } ?: false
            if (!validTarget) throw RuleViolation("Choose an opposing unit for the DEF reduction")
        }

        owner.hand.remove(instance)
        instance.summonedOnOwnerTurn = owner.turnsTaken
        instance.hasAttackedThisTurn = false
        owner.field.add(instance)
        owner.unitsPlayedThisTurn++
        log("play_unit", "${owner.name} juega ${instance.definition.name}.", sourceId = instance.instanceId)

        when (instance.definition.ability) {
            AbilityId.GLAR_CONQUEROR_MIND -> resolveGlarEntry(instance, entryChoice!!, entryTargetId)
            AbilityId.ACOLYTE_CONTINUOUS_BLESSING -> {
                val simpleUnits = owner.field.count { it.instanceId != instance.instanceId && CardTag.SIMPLE_UNIT in it.definition.tags }
                instance.continuousBlessingActive = simpleUnits >= 2
                log(
                    "acolyte_condition",
                    if (instance.continuousBlessingActive) "Bendición Continua queda activa." else "Bendición Continua no se activa: faltan unidades simples.",
                    sourceId = instance.instanceId,
                    amount = simpleUnits
                )
            }
            else -> Unit
        }
        return instance
    }

    fun playObject(cardInstanceId: String, targetUnitId: String? = null): CardInstance {
        requireMainPhase()
        val owner = player(activeId)
        if (owner.objectsPlayedThisTurn >= rules.maxObjectsPlayedPerTurn) {
            throw RuleViolation("The object-play limit for this turn has been reached")
        }
        val instance = owner.hand.firstOrNull { it.instanceId == cardInstanceId }
            ?: throw RuleViolation("That object is not in the active player's hand")
        if (instance.definition.kind != CardKind.OBJETO) throw RuleViolation("This card is not an object")

        val needsCarrier = instance.definition.ability in setOf(
            AbilityId.DREAMCATCHER_IMMUNITY,
            AbilityId.CHRONORELOJ_PENDING_CHOICE,
            AbilityId.MIRROR_CUBE_PENDING_TEXT
        )
        if (needsCarrier) {
            val carrierId = targetUnitId ?: throw RuleViolation("This object must be equipped to a unit")
            val carrier = owner.field.firstOrNull { it.instanceId == carrierId }
                ?: throw RuleViolation("The equipment target must be an allied unit in play")
            instance.equippedToId = carrier.instanceId
        } else if (targetUnitId != null) {
            throw RuleViolation("This object does not attach to a unit")
        }

        owner.hand.remove(instance)
        owner.objects.add(instance)
        owner.objectsPlayedThisTurn++
        log("play_object", "${owner.name} juega ${instance.definition.name}.", sourceId = instance.instanceId, targetId = targetUnitId)
        return instance
    }

    /** Store one allied card with the Bolsa. Field cards retain their current life and lose equipment. */
    fun activateDimensionBag(bagId: String, cardToStoreId: String): CardInstance {
        requireMainPhase()
        val owner = player(activeId)
        val bag = owner.objects.firstOrNull { it.instanceId == bagId }
            ?: throw RuleViolation("The Bolsa must be on the active player's board")
        if (bag.definition.ability != AbilityId.DIMENSION_BAG) throw RuleViolation("This object is not the Bolsa")
        if (bag.bagUsed || bag.storedCard != null) throw RuleViolation("The Bolsa has already been used")

        val inHand = owner.hand.firstOrNull { it.instanceId == cardToStoreId }
        val inField = owner.field.firstOrNull { it.instanceId == cardToStoreId }
        val stored = inHand ?: inField ?: throw RuleViolation("Choose a card from your hand or your field")
        if (stored.isLeader) throw RuleViolation("Your leader cannot be stored")
        if (stored.isIllusion) throw RuleViolation("A temporary illusion cannot be stored")
        if (stored.definition.kind == CardKind.OBJETO) throw RuleViolation("The Bolsa stores a hand card or a unit, not an object")

        if (inHand != null) {
            owner.hand.remove(stored)
        } else {
            owner.field.remove(stored)
            stored.attackBonus = 0
            stored.attackBonusExpiresAfterOwnerTurn = null
            stored.defenseModifiers.clear()
            stored.hasAttackedThisTurn = false
            stored.cannotAttackUntilOwnerTurn = 0
            stored.plagueCountersByTarget.clear()
            stored.lastHonderoSupportOwnerTurn = 0
            stored.lastSektirActivationOwnerTurn = 0
            stored.continuousBlessingActive = false
            stored.rakkorFollowUpReady = false
            stored.rakkorFollowUpInProgress = false
            val attached = owner.objects.filter { it.equippedToId == stored.instanceId }
            attached.forEach {
                it.equippedToId = null
                owner.objects.remove(it)
                owner.discard.add(it)
                log("discard_equipment", "${it.definition.name} se descarta al guardar a su portador.", sourceId = it.instanceId)
            }
        }
        bag.storedCard = stored
        bag.bagUsed = true
        drawCards(owner.id, 1)
        log("bag_store", "La Bolsa almacena una carta boca abajo.", sourceId = bag.instanceId)
        return stored
    }

    /** The stored card returns to its owner's hand and the Bolsa is discarded. */
    fun retrieveDimensionBag(bagId: String, requestingPlayerId: String = activeId): CardInstance {
        if (winner != null || currentPhase == TurnPhase.FINISHED) {
            throw RuleViolation("The match has already finished")
        }
        // Retrieval is deliberately available during either player's turn, as defined for the Bolsa.
        val owner = playersById.values.firstOrNull { p -> p.objects.any { it.instanceId == bagId } }
            ?: throw RuleViolation("The Bolsa is not on its owner's board")
        if (requestingPlayerId != owner.id) {
            throw RuleViolation("Only the owner can recover the stored card")
        }
        val bag = owner.objects.first { it.instanceId == bagId }
        if (bag.definition.ability != AbilityId.DIMENSION_BAG) throw RuleViolation("This object is not the Bolsa")
        val stored = bag.storedCard ?: throw RuleViolation("The Bolsa has no stored card")
        bag.storedCard = null
        stored.summonedOnOwnerTurn = owner.turnsTaken
        owner.hand.add(stored)
        owner.objects.remove(bag)
        owner.discard.add(bag)
        log("bag_retrieve", "La carta almacenada vuelve a la mano; la Bolsa se descarta.", sourceId = bag.instanceId)
        return stored
    }

    /** Sektir creates one temporary copy of an allied unit. The copy disappears after its first action or at turn end. */
    fun activateSektir(sektirId: String, targetUnitId: String): CardInstance {
        requireMainPhase()
        val owner = player(activeId)
        val sektir = owner.field.firstOrNull { it.instanceId == sektirId }
            ?: throw RuleViolation("Sektir must be on the field")
        if (sektir.definition.ability != AbilityId.SEKTIR_MIRRORED_ILLUSION) throw RuleViolation("This unit cannot create an illusion")
        if (sektir.isIllusion) throw RuleViolation("An illusion cannot create another illusion")
        if (sektir.lastSektirActivationOwnerTurn == owner.turnsTaken) throw RuleViolation("Sektir has already used Realidad Espejada this turn")
        val target = owner.field.firstOrNull { it.instanceId == targetUnitId }
            ?: throw RuleViolation("Choose an allied unit in play")
        if (target.isIllusion) throw RuleViolation("An illusion cannot be copied")
        if (isIllusionImmune(target)) throw RuleViolation("The target is protected by Atrapasueños")
        val clone = target.copyAsIllusion(nextInstanceId(owner.id, "illusion"), currentTurn)
        clone.summonedOnOwnerTurn = owner.turnsTaken - 1
        owner.field.add(clone)
        sektir.lastSektirActivationOwnerTurn = owner.turnsTaken
        log("illusion_created", "Sektir crea una Ilusión de ${target.definition.name}.", sourceId = sektirId, targetId = clone.instanceId)
        return clone
    }

    fun attack(attackerId: String, targetId: String, additionalTargetId: String? = null): Int {
        requireMainPhase()
        val owner = player(activeId)
        val attacker = owner.field.firstOrNull { it.instanceId == attackerId }
            ?: throw RuleViolation("The attacker must be an allied unit in play")
        val targetOwner = opponentOf(activeId)
        val target = targetOwner.field.firstOrNull { it.instanceId == targetId }
            ?: throw RuleViolation("The target must be an opposing unit in play")
        val isRakkorFollowUp = attacker.definition.ability == AbilityId.RAKKOR_FEROCIOUS_CHARGE && attacker.rakkorFollowUpInProgress
        val canUseRakkorFollowUp = attacker.definition.ability == AbilityId.RAKKOR_FEROCIOUS_CHARGE && attacker.rakkorFollowUpReady
        if (!canAttack(attacker, owner) && !canUseRakkorFollowUp) throw RuleViolation("This unit cannot attack right now")
        if (attacker.definition.attackType == AttackType.MELEE && CardTag.FLYING in target.definition.tags) {
            attacker.hasAttackedThisTurn = true
            log("attack_evaded", "${target.definition.name} evita el ataque cuerpo a cuerpo gracias a Vuelo.", sourceId = attackerId, targetId = targetId)
            consumeIllusionActionIfNeeded(attacker, owner)
            return 0
        }

        val isHonderoReady = attacker.definition.ability == AbilityId.HONDERO_SUPPORT_SHOT &&
            owner.turnsTaken - attacker.lastHonderoSupportOwnerTurn >= 2
        if (additionalTargetId != null) {
            if (!isHonderoReady) throw RuleViolation("Hondero's additional shot is not ready")
            if (additionalTargetId == targetId) throw RuleViolation("Choose a different second target")
        }

        if (attacker.definition.ability == AbilityId.KRET_CORROSIVE_ESSENCE) {
            target.defenseModifiers.add(TimedDefenseModifier(2, currentTurn + 2))
            log("defense_reduced", "${target.definition.name} pierde 2 de Defensa hasta el inicio del siguiente turno de Kret.", sourceId = attackerId, targetId = targetId, amount = 2)
        }

        var bonusDamage = 0
        if (attacker.definition.ability == AbilityId.ROK_ODD_ROLL) {
            val dieRoll = random.nextInt(6) + 1
            if (dieRoll % 2 == 1) bonusDamage += 2
            log("dice_roll", "Rok obtiene $dieRoll en el dado.", sourceId = attackerId, amount = dieRoll)
        }
        if (attacker.definition.ability == AbilityId.BORD_BRUTAL_STRIKE && target.currentDefense < attacker.currentAttack) {
            bonusDamage += 2
            log("brutal_strike", "Golpe Brutal añade 2 de daño.", sourceId = attackerId, targetId = targetId, amount = 2)
        }

        val targetDamage = combatDamage(attacker.currentAttack, target.currentDefense, bonusDamage)
        attacker.hasAttackedThisTurn = true
        val dealt = applyDamage(target, targetDamage, attacker)
        log("attack", "${attacker.definition.name} ataca a ${target.definition.name}.", sourceId = attackerId, targetId = targetId, amount = dealt)
        if (winner != null) {
            consumeIllusionActionIfNeeded(attacker, owner)
            return dealt
        }

        if (attacker.definition.ability == AbilityId.WILD_INSTINCT && dealt > 0) {
            val allies = owner.field.filter { it.isAlive && !it.isIllusion }
            if (allies.isNotEmpty()) {
                val collateralTarget = allies[random.nextInt(allies.size)]
                val collateral = dealt / 2
                if (collateral > 0) {
                    applyDamage(collateralTarget, collateral, attacker)
                    log("wild_instinct", "Instinto Salvaje hiere a un aliado al azar.", sourceId = attackerId, targetId = collateralTarget.instanceId, amount = collateral)
                }
            }
        }
        if (winner != null) {
            consumeIllusionActionIfNeeded(attacker, owner)
            return dealt
        }

        if (additionalTargetId != null) {
            val second = targetOwner.field.firstOrNull { it.instanceId == additionalTargetId }
                ?: throw RuleViolation("The additional target must be an opposing unit still in play")
            val secondDamage = combatDamage(attacker.currentAttack, second.currentDefense, 0)
            val secondDealt = applyDamage(second, secondDamage, attacker)
            attacker.lastHonderoSupportOwnerTurn = owner.turnsTaken
            log("hondero_support", "Hondero alcanza a una segunda unidad con el mismo disparo.", sourceId = attackerId, targetId = second.instanceId, amount = secondDealt)
        }

        if (attacker.definition.ability == AbilityId.TUIQ_BATTLE_FURY) {
            attacker.cannotAttackUntilOwnerTurn = owner.turnsTaken + 2
            log("tuiq_exhausted", "Tuiq queda agotado y no podrá atacar durante su siguiente turno.", sourceId = attackerId)
        }

        if (attacker.definition.ability == AbilityId.RAKKOR_FEROCIOUS_CHARGE && target.currentLife <= 0 && !isRakkorFollowUp) {
            attacker.rakkorFollowUpReady = true
            log("rakkor_followup", "Rakkor puede realizar un segundo ataque tras derrotar a su objetivo.", sourceId = attackerId)
        }

        consumeIllusionActionIfNeeded(attacker, owner)
        return dealt
    }

    /** Can be called only after Rakkor defeated a target earlier this turn. */
    fun resolveRakkorSecondAttack(attackerId: String, targetId: String): Int {
        requireMainPhase()
        val rakkor = card(attackerId)
        if (rakkor.definition.ability != AbilityId.RAKKOR_FEROCIOUS_CHARGE || !rakkor.rakkorFollowUpReady) {
            throw RuleViolation("Rakkor has no follow-up attack available")
        }
        rakkor.rakkorFollowUpReady = false
        rakkor.rakkorFollowUpInProgress = true
        rakkor.hasAttackedThisTurn = false
        val dealt = try {
            attack(attackerId, targetId)
        } finally {
            rakkor.rakkorFollowUpInProgress = false
        }
        if (rakkor.isAlive) applyDamage(rakkor, 2, null)
        log("rakkor_recoil", "Después del segundo ataque, Rakkor recibe 2 de daño.", sourceId = attackerId, amount = 2)
        return dealt
    }

    fun lookAtEagleTopCard(eagleId: String): String? {
        requireMainPhase()
        val owner = player(activeId)
        val eagle = owner.field.firstOrNull { it.instanceId == eagleId }
            ?: throw RuleViolation("The Eagle must be on the field")
        if (eagle.definition.ability != AbilityId.EAGLE_FATE_SIGHT || eagleId !in owner.pendingEaglePeeks) {
            throw RuleViolation("Vista del Destino is not available yet")
        }
        return owner.deck.firstOrNull()?.definition?.id
    }

    fun resolveEaglePeek(eagleId: String, reshuffleDeck: Boolean) {
        requireMainPhase()
        val owner = player(activeId)
        if (eagleId !in owner.pendingEaglePeeks) throw RuleViolation("Vista del Destino is not pending")
        if (reshuffleDeck) random.shuffle(owner.deck)
        owner.pendingEaglePeeks.remove(eagleId)
        log("eagle_sight", if (reshuffleDeck) "El Águila Real decide barajar el mazo." else "El Águila Real deja la carta superior en su lugar.", sourceId = eagleId)
    }

    fun endTurn() {
        requireMainPhase()
        val endingPlayer = player(activeId)
        triggerAcolytesAfterOpponentTurn(endingPlayer.id)
        expireEndOfTurnEffects(endingPlayer)
        if (winner != null) {
            currentPhase = TurnPhase.FINISHED
            return
        }
        val nextIndex = (playerOrder.indexOf(activeId) + 1) % playerOrder.size
        activeId = playerOrder[nextIndex]
        beginTurn()
    }

    private fun beginTurn() {
        if (winner != null) {
            currentPhase = TurnPhase.FINISHED
            return
        }
        currentTurn++
        val active = player(activeId)
        active.turnsTaken++
        active.unitsPlayedThisTurn = 0
        active.objectsPlayedThisTurn = 0
        active.field.forEach { unit -> unit.hasAttackedThisTurn = false }
        playersById.values.flatMap { it.field }.forEach { unit ->
            val before = unit.defenseModifiers.size
            unit.defenseModifiers.removeAll { it.expiresAtGlobalTurn <= currentTurn }
            if (unit.defenseModifiers.size != before) {
                log("defense_restored", "La Defensa de ${unit.definition.name} recupera modificadores vencidos.", targetId = unit.instanceId)
            }
        }
        resolveTratStartTriggers(active)
        if (winner != null) {
            currentPhase = TurnPhase.FINISHED
            return
        }
        drawCards(active.id, rules.drawAtTurnStart)
        active.field.filter { it.definition.ability == AbilityId.EAGLE_FATE_SIGHT }.forEach { eagle ->
            if (active.turnsTaken % 3 == 0) {
                active.pendingEaglePeeks.add(eagle.instanceId)
                log("eagle_sight_ready", "Vista del Destino está disponible.", sourceId = eagle.instanceId)
            }
        }
        currentPhase = if (winner == null) TurnPhase.MAIN else TurnPhase.FINISHED
        log("turn_started", "Comienza el turno ${active.turnsTaken} de ${active.name}.")
    }

    private fun resolveTratStartTriggers(active: PlayerState) {
        active.field.filter { it.definition.ability == AbilityId.TRAT_PLAGUE_CYCLE && it.plagueCountersByTarget.isNotEmpty() }.toList().forEach { trat ->
            val pending = trat.plagueCountersByTarget.toMap()
            trat.plagueCountersByTarget.clear()
            var exploded = false
            pending.forEach { (targetId, counters) ->
                val target = playersById.values.flatMap { it.field }.firstOrNull { it.instanceId == targetId }
                if (target != null && target.isAlive && counters > 0) {
                    val applied = applyDamage(target, counters, trat)
                    if (applied > 0) exploded = true
                    log("plague_explosion", "Estallan los contadores de Plaga.", sourceId = trat.instanceId, targetId = targetId, amount = counters)
                    if (winner != null) return
                }
            }
            if (exploded && trat.isAlive) {
                applyDamage(trat, 1, null)
                log("plague_recoil", "Trat pierde 1 de vida después de hacer estallar la Plaga.", sourceId = trat.instanceId, amount = 1)
            }
        }
    }

    private fun triggerAcolytesAfterOpponentTurn(endingPlayerId: String) {
        val acolytes = playersById.values
            .filter { it.id != endingPlayerId }
            .flatMap { it.field }
            .filter { it.definition.ability == AbilityId.ACOLYTE_CONTINUOUS_BLESSING && it.continuousBlessingActive && it.isAlive }
        repeat(acolytes.size) {
            playersById.values.flatMap { it.field }.filter { it.isAlive }.forEach { unit ->
                heal(unit, 1)
            }
            log("acolyte_heal", "Bendición Continua cura 1 de vida a todas las unidades del campo.", amount = 1)
        }
    }

    private fun expireEndOfTurnEffects(endingPlayer: PlayerState) {
        endingPlayer.field.filter { it.rakkorFollowUpReady }.forEach { it.rakkorFollowUpReady = false }
        endingPlayer.field.filter { it.illusionExpiresAtGlobalTurn == currentTurn }.toList().forEach { illusion ->
            removeIllusion(endingPlayer, illusion)
        }
        endingPlayer.field.filter { it.attackBonusExpiresAfterOwnerTurn != null && endingPlayer.turnsTaken >= it.attackBonusExpiresAfterOwnerTurn!! }.forEach {
            it.attackBonus = 0
            it.attackBonusExpiresAfterOwnerTurn = null
        }
        // Expire turn-only DEF modifiers on either side at the end of the active player's turn.
        playersById.values.flatMap { it.field }.forEach { unit ->
            unit.defenseModifiers.removeAll { it.expiresAtGlobalTurn <= currentTurn }
        }
    }

    private fun resolveGlarEntry(glar: CardInstance, choice: EntryChoice, targetId: String?, initialSetup: Boolean = false) {
        val owner = player(glar.ownerId)
        val rival = opponentOf(glar.ownerId)
        when (choice) {
            EntryChoice.DRAW_TWO -> drawCards(owner.id, 2)
            EntryChoice.OPPONENT_DISCARDS_TWO -> repeat(2) {
                val discarded = rival.hand.removeFirstOrNull()
                if (discarded != null) rival.discard.add(discarded)
            }
            EntryChoice.REDUCE_TARGET_DEFENSE -> {
                val target = targetId?.let { id -> rival.field.firstOrNull { it.instanceId == id } }
                    ?: throw RuleViolation("Choose an opposing unit for the DEF reduction")
                target.defenseModifiers.add(TimedDefenseModifier(2, if (initialSetup) currentTurn + 2 else currentTurn))
            }
        }
        log("glar_choice", "Glar IV resuelve Mente Conquistadora: $choice.", sourceId = glar.instanceId, targetId = targetId)
    }

    private fun canAttack(unit: CardInstance, owner: PlayerState): Boolean {
        if (!unit.isAlive || unit.hasAttackedThisTurn) return false
        if (!rules.allowAttackOnSummonTurn && owner.turnsTaken <= unit.summonedOnOwnerTurn) return false
        if (owner.turnsTaken < unit.cannotAttackUntilOwnerTurn) return false
        return true
    }

    private fun combatDamage(attack: Int, defense: Int, bonusDamage: Int): Int {
        val reduction = defense / rules.defensePointsPerDamageReduction
        return (attack - reduction + bonusDamage).coerceAtLeast(rules.minCombatDamage)
    }

    /** Applies a known damage amount. Combat callers calculate DEF reduction before calling this. */
    private fun applyDamage(target: CardInstance, amount: Int, source: CardInstance?): Int {
        if (amount <= 0 || !target.isAlive) return 0
        val actual = minOf(amount, target.currentLife)
        target.currentLife = (target.currentLife - amount).coerceAtLeast(0)

        if (target.definition.ability == AbilityId.TUIQ_BATTLE_FURY && actual > 0) {
            val bonus = minOf(actual, (4 - target.attackBonus).coerceAtLeast(0))
            if (bonus > 0) {
                target.attackBonus += bonus
                val owner = player(target.ownerId)
                val expiry = owner.turnsTaken + if (activeId == owner.id) 0 else 1
                target.attackBonusExpiresAfterOwnerTurn = maxOf(target.attackBonusExpiresAfterOwnerTurn ?: expiry, expiry)
                log("tuiq_fury", "Tuiq gana +$bonus de Ataque por el daño recibido.", sourceId = target.instanceId, amount = bonus)
            }
        }
        if (target.definition.ability == AbilityId.TRAT_PLAGUE_CYCLE && source != null && actual > 0) {
            val counters = actual / 2
            if (counters > 0) {
                target.plagueCountersByTarget[source.instanceId] = (target.plagueCountersByTarget[source.instanceId] ?: 0) + counters
                log("plague_counter", "Trat coloca $counters contador(es) de Plaga en ${source.definition.name}.", sourceId = target.instanceId, targetId = source.instanceId, amount = counters)
            }
        }

        log("damage", "${target.definition.name} recibe $actual de daño.", sourceId = source?.instanceId, targetId = target.instanceId, amount = actual)
        if (target.currentLife <= 0) eliminate(target)
        return actual
    }

    private fun heal(target: CardInstance, amount: Int): Int {
        if (!target.isAlive || amount <= 0) return 0
        val maxLife = target.definition.maxLife ?: return 0
        val before = target.currentLife
        target.currentLife = (target.currentLife + amount).coerceAtMost(maxLife)
        val healed = target.currentLife - before
        if (healed > 0) log("heal", "${target.definition.name} recupera $healed de vida.", targetId = target.instanceId, amount = healed)
        return healed
    }

    private fun eliminate(target: CardInstance) {
        val owner = player(target.ownerId)
        if (target.isIllusion) {
            removeIllusion(owner, target)
            return
        }
        owner.field.remove(target)
        val attached = owner.objects.filter { it.equippedToId == target.instanceId }.toList()
        attached.forEach { obj ->
            obj.equippedToId = null
            owner.objects.remove(obj)
            owner.discard.add(obj)
            log("equipment_discarded", "${obj.definition.name} se descarta al caer su portador.", targetId = obj.instanceId)
        }
        owner.discard.add(target)
        log("unit_eliminated", "${target.definition.name} es eliminado.", targetId = target.instanceId)
        if (target.isLeader) {
            winner = opponentOf(owner.id).id
            currentPhase = TurnPhase.FINISHED
            log("match_won", "${opponentOf(owner.id).name} gana la partida.", targetId = target.instanceId)
        }
    }

    private fun removeIllusion(owner: PlayerState, illusion: CardInstance) {
        owner.field.remove(illusion)
        log("illusion_faded", "La Ilusión se desvanece.", targetId = illusion.instanceId)
    }

    private fun consumeIllusionActionIfNeeded(unit: CardInstance, owner: PlayerState) {
        if (unit.isIllusion) {
            unit.illusionActionsRemaining--
            if (unit.illusionActionsRemaining <= 0) removeIllusion(owner, unit)
        }
    }

    private fun isIllusionImmune(unit: CardInstance): Boolean = player(unit.ownerId).objects.any {
        it.equippedToId == unit.instanceId && it.definition.ability == AbilityId.DREAMCATCHER_IMMUNITY
    }

    private fun ensureCanPayUnitPlay(owner: PlayerState) {
        if (owner.unitsPlayedThisTurn >= rules.maxUnitsPlayedPerTurn) {
            throw RuleViolation("The unit-play limit for this turn has been reached")
        }
    }

    private fun requireMainPhase() {
        if (winner != null || currentPhase != TurnPhase.MAIN) throw RuleViolation("The match is not in the main phase")
    }

    private fun player(id: String): PlayerState = playersById[id] ?: throw RuleViolation("Unknown player: $id")
    private fun opponentOf(id: String): PlayerState = player(playerOrder.first { it != id })

    private fun findInstance(id: String): CardInstance? {
        playersById.values.forEach { p ->
            (p.deck + p.hand + p.discard + p.field + p.objects).forEach { card ->
                if (card.instanceId == id) return card
                if (card.storedCard?.instanceId == id) return card.storedCard
            }
        }
        return null
    }

    private fun nextInstanceId(ownerId: String, suffix: String): String {
        instanceCounter++
        return "$ownerId-$suffix-$instanceCounter"
    }

    private fun log(type: String, message: String, sourceId: String? = null, targetId: String? = null, amount: Int? = null) {
        eventLog.add(GameEvent(currentTurn, type, message, sourceId, targetId, amount))
    }
}