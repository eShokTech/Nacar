package com.nacar.engine

data class TimedDefenseModifier(val amount: Int, val expiresAtGlobalTurn: Int)

class CardInstance(
    val instanceId: String,
    val definition: CardDefinition,
    val ownerId: String,
    currentLife: Int = definition.maxLife ?: 0,
    var summonedOnOwnerTurn: Int = 0
) {
    var currentLife: Int = currentLife
        internal set
    var attackBonus: Int = 0
        internal set
    var attackBonusExpiresAfterOwnerTurn: Int? = null
        internal set
    internal val defenseModifiers: MutableList<TimedDefenseModifier> = mutableListOf()
    var hasAttackedThisTurn: Boolean = false
        internal set
    var cannotAttackUntilOwnerTurn: Int = 0
        internal set
    var lastHonderoSupportOwnerTurn: Int = 0
        internal set
    var lastSektirActivationOwnerTurn: Int = 0
        internal set
    internal val plagueCountersByTarget: MutableMap<String, Int> = mutableMapOf()
    var rakkorFollowUpReady: Boolean = false
        internal set
    var rakkorFollowUpInProgress: Boolean = false
        internal set
    var isIllusion: Boolean = false
        internal set
    var illusionExpiresAtGlobalTurn: Int? = null
        internal set
    var illusionActionsRemaining: Int = 0
        internal set
    var continuousBlessingActive: Boolean = false
        internal set
    var equippedToId: String? = null
        internal set
    var bagUsed: Boolean = false
        internal set
    var storedCard: CardInstance? = null
        internal set
    var isLeader: Boolean = false
        internal set

    val currentAttack: Int get() = (definition.stats.attack + attackBonus).coerceAtLeast(0)
    val currentDefense: Int get() = (definition.stats.defense - defenseModifiers.sumOf { it.amount }).coerceAtLeast(0)
    val isAlive: Boolean get() = definition.kind != CardKind.OBJETO && currentLife > 0
    val isObject: Boolean get() = definition.kind == CardKind.OBJETO

    internal fun copyAsIllusion(newId: String, turn: Int): CardInstance {
        val clone = CardInstance(newId, definition, ownerId, currentLife, summonedOnOwnerTurn)
        clone.attackBonus = attackBonus
        clone.defenseModifiers.addAll(defenseModifiers)
        clone.isIllusion = true
        clone.illusionExpiresAtGlobalTurn = turn
        clone.illusionActionsRemaining = 1
        return clone
    }

    override fun toString(): String = "${definition.name}[$instanceId, vida=$currentLife]"
}

class PlayerState internal constructor(
    val id: String,
    val name: String,
    val leaderId: String,
    internal val deck: MutableList<CardInstance>,
    internal val hand: MutableList<CardInstance>,
    internal val discard: MutableList<CardInstance>,
    internal val field: MutableList<CardInstance>,
    internal val objects: MutableList<CardInstance>
) {
    internal var unitsPlayedThisTurn: Int = 0
    internal var objectsPlayedThisTurn: Int = 0
    internal var turnsTaken: Int = 0
    internal val pendingEaglePeeks: MutableSet<String> = mutableSetOf()

    fun deckIds(): List<String> = deck.map { it.definition.id }
    fun handCards(): List<CardInstance> = hand.toList()
    fun discardCards(): List<CardInstance> = discard.toList()
    fun fieldUnits(): List<CardInstance> = field.toList()
    fun fieldObjects(): List<CardInstance> = objects.toList()
    fun leader(): CardInstance? = field.firstOrNull { it.instanceId == leaderId }
}

data class PlayerView(
    val id: String,
    val name: String,
    val deckCount: Int,
    val hand: List<CardInstance>,
    val discard: List<CardInstance>,
    val units: List<CardInstance>,
    val objects: List<CardInstance>,
    val leaderId: String
)

data class GameView(
    val turn: Int,
    val activePlayerId: String,
    val phase: TurnPhase,
    val winnerId: String?,
    val players: List<PlayerView>,
    val events: List<GameEvent>
)

/** Public projection for a client. Hidden hands, decks and face-down stored cards are redacted. */
data class CardProjection(
    val instanceId: String,
    val ownerId: String,
    val definitionId: String?,
    val name: String?,
    val kind: CardKind?,
    val currentLife: Int?,
    val maxLife: Int?,
    val stats: CardStats?,
    val currentAttack: Int?,
    val currentDefense: Int?,
    val hasAttackedThisTurn: Boolean?,
    val canAttackNow: Boolean?,
    val isFaceDown: Boolean,
    val isLeader: Boolean,
    val isIllusion: Boolean,
    val equippedToId: String?
)

data class ObjectProjection(
    val card: CardProjection,
    val used: Boolean,
    val storedCard: CardProjection?
)

data class PublicPlayerView(
    val id: String,
    val name: String,
    val deckCount: Int,
    val handCount: Int,
    val hand: List<CardProjection>,
    val discard: List<CardProjection>,
    val units: List<CardProjection>,
    val objects: List<ObjectProjection>,
    val leaderId: String
)

data class PublicGameView(
    val turn: Int,
    val activePlayerId: String,
    val phase: TurnPhase,
    val winnerId: String?,
    val viewerId: String,
    val players: List<PublicPlayerView>,
    val events: List<GameEvent>
)
