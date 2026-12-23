package com.nacar.engine

/** Core, UI-independent model for the NÁCAR prototype. */

enum class CardKind { PORTADOR, UNIDAD, CRIATURA, OBJETO }
enum class AttackType { MELEE, RANGED, EFFECT }
enum class CardTag { HERO, VILLAIN, SIMPLE_UNIT, WILD, FLYING }
enum class AbilityId {
    NONE,
    LUK_WALKER_PENDING_SPATIAL_RULES,
    ROK_ODD_ROLL,
    SEKTIR_MIRRORED_ILLUSION,
    TUIQ_BATTLE_FURY,
    BORD_BRUTAL_STRIKE,
    KRET_CORROSIVE_ESSENCE,
    TRAT_PLAGUE_CYCLE,
    GLAR_CONQUEROR_MIND,
    WILD_INSTINCT,
    EAGLE_FATE_SIGHT,
    HONDERO_SUPPORT_SHOT,
    ACOLYTE_CONTINUOUS_BLESSING,
    RAKKOR_FEROCIOUS_CHARGE,
    GOLEM_GUARDIAN_PENDING_FORMATION,
    GOPA_HEALING_PENDING_TEXT,
    HUMMINGBIRD_PENDING_TEXT,
    CHRONORELOJ_PENDING_CHOICE,
    MIRROR_CUBE_PENDING_TEXT,
    DIMENSION_BAG,
    DREAMCATCHER_IMMUNITY
}

enum class EntryChoice { DRAW_TWO, OPPONENT_DISCARDS_TWO, REDUCE_TARGET_DEFENSE }
enum class TurnPhase { MAIN, FINISHED }

data class CardStats(
    val attack: Int = 0,
    val defense: Int = 0,
    val skill: Int = 0,
    val energy: Int = 0
) {
    init {
        require(attack >= 0 && defense >= 0 && skill >= 0 && energy >= 0) {
            "Card stats cannot be negative"
        }
    }
}

data class CardDefinition(
    val id: String,
    val name: String,
    val kind: CardKind,
    val maxLife: Int? = null,
    val stats: CardStats = CardStats(),
    val domain: String? = null,
    val description: String = "",
    val ability: AbilityId = AbilityId.NONE,
    val tags: Set<CardTag> = emptySet(),
    val attackType: AttackType = AttackType.MELEE
) {
    init {
        require(id.isNotBlank())
        require(name.isNotBlank())
        require(maxLife == null || maxLife > 0)
        require(kind == CardKind.OBJETO || maxLife != null) {
            "A unit/creature/character must define maxLife"
        }
        require(kind != CardKind.OBJETO || maxLife == null) {
            "Objects do not use life in the prototype"
        }
    }
}

class CardCatalog(definitions: Collection<CardDefinition>) {
    private val byId = definitions.associateBy { it.id }

    init {
        require(byId.size == definitions.size) { "Duplicate card IDs in catalog" }
    }

    operator fun get(id: String): CardDefinition =
        byId[id] ?: throw RuleViolation("Unknown card definition: $id")

    fun all(): List<CardDefinition> = byId.values.toList()
}

data class GameRules(
    val startingHandSize: Int = 5,
    val drawAtTurnStart: Int = 1,
    val maxUnitsPlayedPerTurn: Int = 1,
    val maxObjectsPlayedPerTurn: Int = 1,
    val allowAttackOnSummonTurn: Boolean = false,
    /** Every complete pair of DEF reduces incoming combat damage by one. */
    val defensePointsPerDamageReduction: Int = 2,
    val minCombatDamage: Int = 0
) {
    init {
        require(startingHandSize >= 0)
        require(drawAtTurnStart >= 0)
        require(maxUnitsPlayedPerTurn >= 0)
        require(maxObjectsPlayedPerTurn >= 0)
        require(defensePointsPerDamageReduction > 0)
        require(minCombatDamage >= 0)
    }
}

data class PlayerSetup(
    val id: String,
    val name: String,
    val leaderCardId: String,
    val deckCardIds: List<String>,
    val leaderEntryChoice: EntryChoice? = null,
    val leaderEntryTargetId: String? = null
) {
    init {
        require(id.isNotBlank() && name.isNotBlank())
        require(leaderCardId.isNotBlank())
    }
}

data class MatchSetup(
    val players: List<PlayerSetup>,
    val firstPlayerId: String
) {
    init {
        require(players.size == 2) { "A NÁCAR prototype match requires exactly two players" }
        require(players.map { it.id }.distinct().size == 2) { "Player IDs must be unique" }
        require(players.any { it.id == firstPlayerId }) { "First player must be in the match" }
    }
}

data class GameEvent(
    val turn: Int,
    val type: String,
    val message: String,
    val sourceId: String? = null,
    val targetId: String? = null,
    val amount: Int? = null
)

class RuleViolation(message: String) : IllegalStateException(message)

interface RandomSource {
    fun nextInt(bound: Int): Int

    fun <T> shuffle(items: MutableList<T>) {
        for (i in items.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            val tmp = items[i]
            items[i] = items[j]
            items[j] = tmp
        }
    }
}

class SeededRandomSource(seed: Long) : RandomSource {
    private val random = java.util.Random(seed)
    override fun nextInt(bound: Int): Int = random.nextInt(bound)
}

/** A predictable source useful for deterministic tests and replay. */
class SequenceRandomSource(private val values: List<Int>) : RandomSource {
    private var cursor = 0
    override fun nextInt(bound: Int): Int {
        require(bound > 0)
        val raw = if (values.isEmpty()) 0 else values[cursor++ % values.size]
        return Math.floorMod(raw, bound)
    }
}
