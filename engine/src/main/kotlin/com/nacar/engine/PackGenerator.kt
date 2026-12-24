package com.nacar.engine

/** Generates six-card collection packs without changing gameplay card definitions. */
object PackGenerator {
    fun openStandardPack(
        catalog: CardCatalog,
        random: RandomSource,
        odds: PackOdds = PackOdds()
    ): List<CardPrinting> {
        val cards = catalog.all()
        require(cards.isNotEmpty()) { "The card catalog is empty" }

        return List(6) {
            val roll = random.nextInt(odds.totalBasisPoints)
            val rarity = when {
                roll < odds.vestigio -> CollectionRarity.VESTIGIO
                roll < odds.vestigio + odds.manifestacion -> CollectionRarity.MANIFESTACION
                roll < odds.vestigio + odds.manifestacion + odds.ascendencia -> CollectionRarity.ASCENDENCIA
                roll < odds.vestigio + odds.manifestacion + odds.ascendencia + odds.trascendencia -> CollectionRarity.TRASCENDENCIA
                else -> CollectionRarity.SINGULARIDAD
            }
            val baseCard = cards[random.nextInt(cards.size)]
            val finish = when (rarity) {
                CollectionRarity.VESTIGIO -> CardFinish.STANDARD
                CollectionRarity.MANIFESTACION -> CardFinish.REVERSE_HOLO
                CollectionRarity.ASCENDENCIA -> CardFinish.HOLOGRAPHIC
                CollectionRarity.TRASCENDENCIA -> CardFinish.FULL_ART
                CollectionRarity.SINGULARIDAD -> CardFinish.ALTERNATE_ART
            }
            CardPrinting(
                printingId = "${baseCard.id}:${rarity.name}:${finish.name}",
                baseCardId = baseCard.id,
                rarity = rarity,
                finish = finish
            )
        }.sortedBy { it.rarity.ordinal }
    }
}
