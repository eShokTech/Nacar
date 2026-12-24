package com.nacar.engine

/**
 * Collection-only presentation rarity. It is deliberately independent from CardKind,
 * CardTag and the narrative meaning of a card in the NÁCAR universe.
 */
enum class CollectionRarity {
    VESTIGIO,
    MANIFESTACION,
    ASCENDENCIA,
    TRASCENDENCIA,
    SINGULARIDAD
}

/** Visual treatment of a collectible printing. A finish never changes combat statistics. */
enum class CardFinish {
    STANDARD,
    FULL_ART,
    ALTERNATE_ART,
    REVERSE_HOLO,
    HOLOGRAPHIC
}

/**
 * One collectible printing of a gameplay card.
 * Several printings may point to the same baseCardId.
 */
data class CardPrinting(
    val printingId: String,
    val baseCardId: String,
    val rarity: CollectionRarity = CollectionRarity.VESTIGIO,
    val finish: CardFinish = CardFinish.STANDARD
) {
    init {
        require(printingId.isNotBlank()) { "Printing ID cannot be blank" }
        require(baseCardId.isNotBlank()) { "Base card ID cannot be blank" }
        require(
            rarity != CollectionRarity.VESTIGIO || finish == CardFinish.STANDARD
        ) { "Vestigio defaults to the standard presentation" }
    }
}

/** Integer basis points avoid floating-point drift. The weights must total 10,000. */
data class PackOdds(
    val vestigio: Int = 7_500,
    val manifestacion: Int = 1_900,
    val ascendencia: Int = 550,
    val trascendencia: Int = 45,
    val singularidad: Int = 5
) {
    init {
        require(listOf(vestigio, manifestacion, ascendencia, trascendencia, singularidad).all { it >= 0 }) {
            "Pack odds cannot be negative"
        }
        require(totalBasisPoints == 10_000) { "Pack odds must total 10,000 basis points" }
    }

    val totalBasisPoints: Int
        get() = vestigio + manifestacion + ascendencia + trascendencia + singularidad

    fun weightFor(rarity: CollectionRarity): Int = when (rarity) {
        CollectionRarity.VESTIGIO -> vestigio
        CollectionRarity.MANIFESTACION -> manifestacion
        CollectionRarity.ASCENDENCIA -> ascendencia
        CollectionRarity.TRASCENDENCIA -> trascendencia
        CollectionRarity.SINGULARIDAD -> singularidad
    }
}

data class PackOpeningRecord(
    val openingId: String,
    val openedAtEpochMillis: Long,
    val printingIds: List<String>
) {
    init {
        require(openingId.isNotBlank())
        require(openedAtEpochMillis >= 0)
        require(printingIds.size == 6) { "A standard NÁCAR pack must contain exactly six cards" }
        require(printingIds.all { it.isNotBlank() })
    }
}

data class DuplicateConversion(
    val printingId: String,
    val fragmentsAwarded: Long,
    val convertedAtEpochMillis: Long
) {
    init {
        require(printingId.isNotBlank())
        require(fragmentsAwarded >= 0)
        require(convertedAtEpochMillis >= 0)
    }
}

/**
 * Immutable local collection state.
 * Inventory keys are printing IDs, never base card IDs, so alternate versions are counted separately.
 */
data class CollectionState(
    val fragments: Long = 0,
    val ownedPrintings: Map<String, Int> = emptyMap(),
    val packHistory: List<PackOpeningRecord> = emptyList(),
    val conversionHistory: List<DuplicateConversion> = emptyList()
) {
    init {
        require(fragments >= 0) { "Fragment balance cannot be negative" }
        require(ownedPrintings.keys.all { it.isNotBlank() })
        require(ownedPrintings.values.all { it >= 0 })
    }

    fun count(printingId: String): Int = ownedPrintings[printingId] ?: 0

    fun award(printingId: String, amount: Int = 1): CollectionState {
        require(printingId.isNotBlank())
        require(amount > 0)
        return copy(ownedPrintings = ownedPrintings + (printingId to (count(printingId) + amount)))
    }

    fun addFragments(amount: Long): CollectionState {
        require(amount >= 0)
        return copy(fragments = Math.addExact(fragments, amount))
    }

    fun spendFragments(amount: Long): CollectionState {
        require(amount > 0)
        require(fragments >= amount) { "Not enough Fragmentos de Nácar" }
        return copy(fragments = fragments - amount)
    }

    fun recordOpening(record: PackOpeningRecord): CollectionState {
        require(packHistory.none { it.openingId == record.openingId }) { "Pack opening already recorded" }
        return record.printingIds.fold(copy(packHistory = packHistory + record)) { state, printingId ->
            state.award(printingId)
        }
    }

    /** The 11th and later copies may be converted, but conversion is always an explicit player action. */
    fun convertExcessCopy(
        printingId: String,
        fragmentsAwarded: Long,
        convertedAtEpochMillis: Long
    ): CollectionState {
        require(count(printingId) > 10) { "Only copies beyond the first ten can be converted" }
        require(fragmentsAwarded >= 0)
        require(convertedAtEpochMillis >= 0)
        val remaining = count(printingId) - 1
        val updatedInventory = if (remaining == 0) ownedPrintings - printingId
            else ownedPrintings + (printingId to remaining)
        return copy(
            fragments = Math.addExact(fragments, fragmentsAwarded),
            ownedPrintings = updatedInventory,
            conversionHistory = conversionHistory + DuplicateConversion(
                printingId, fragmentsAwarded, convertedAtEpochMillis
            )
        )
    }
}
