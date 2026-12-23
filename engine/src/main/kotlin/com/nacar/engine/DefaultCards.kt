package com.nacar.engine

/** Cards whose identities, stats and effects were defined clearly enough in the prototype conversations. */
object DefaultCards {
    fun catalog(): CardCatalog = CardCatalog(listOf(
        // Portadores: the eight-character starting cast.
        CardDefinition("luk", "Luk", CardKind.PORTADOR, 15, CardStats(4, 4, 3, 5), "Eldoria", "Nómada. Huella del Caminante pendiente de reglas espaciales.", AbilityId.LUK_WALKER_PENDING_SPATIAL_RULES, setOf(CardTag.HERO)),
        CardDefinition("rok", "Rok", CardKind.PORTADOR, 15, CardStats(4, 3, 4, 4), "Eldoria", "Golpe de Fortuna: al obtener un resultado impar en el dado, inflige +2 de daño en ese ataque.", AbilityId.ROK_ODD_ROLL, setOf(CardTag.HERO)),
        CardDefinition("sektir", "Sektir", CardKind.PORTADOR, 15, CardStats(3, 3, 5, 4), "Eldoria", "Realidad Espejada: crea una Ilusión de un aliado; copia sus estadísticas y habilidad, y se desvanece al resolver una acción o al final del turno.", AbilityId.SEKTIR_MIRRORED_ILLUSION, setOf(CardTag.HERO)),
        CardDefinition("tuiq", "Tuiq", CardKind.PORTADOR, 15, CardStats(4, 4, 3, 4), "Eldoria", "Furia de Combate: por cada punto de daño recibido gana +1 ATQ, hasta +4. Después de atacar, no puede atacar durante su siguiente turno.", AbilityId.TUIQ_BATTLE_FURY, setOf(CardTag.HERO)),
        CardDefinition("bord", "Bord", CardKind.PORTADOR, 15, CardStats(4, 2, 2, 3), "Bajos Fondos", "Golpe Brutal: si la Defensa del objetivo es menor que el Ataque de Bord, ese ataque inflige +2 de daño.", AbilityId.BORD_BRUTAL_STRIKE, setOf(CardTag.VILLAIN)),
        CardDefinition("kret", "Kret", CardKind.PORTADOR, 18, CardStats(5, 3, 4, 4), "Abisal", "Esencia Corrosiva: al atacar, el objetivo pierde 2 de Defensa hasta el inicio del siguiente turno de Kret.", AbilityId.KRET_CORROSIVE_ESSENCE, setOf(CardTag.VILLAIN)),
        CardDefinition("trat", "Trat", CardKind.PORTADOR, 13, CardStats(3, 2, 4, 3), "Plaga", "Ciclo de Plaga: cuando recibe daño, coloca en el atacante contadores iguales a la mitad del daño. Al inicio de tu turno, estallan e infligen 1 de daño por contador; después Trat pierde 1 de vida.", AbilityId.TRAT_PLAGUE_CYCLE, setOf(CardTag.VILLAIN)),
        CardDefinition("glar-iv", "Glar IV", CardKind.PORTADOR, 18, CardStats(4, 5, 3, 4), "Imperio", "Mente Conquistadora: al entrar, elige robar 2 cartas, hacer descartar hasta 2 cartas al rival o reducir en 2 la Defensa de una unidad rival este turno.", AbilityId.GLAR_CONQUEROR_MIND, setOf(CardTag.VILLAIN)),

        // Simple units. They are support pieces, not alternate protagonists.
        CardDefinition("caballero", "Caballero", CardKind.UNIDAD, 8, CardStats(3, 3), "Eldoria", "Guerrero de armadura cerrada, entrenado para proteger y mantener el orden en Eldoria.", tags = setOf(CardTag.SIMPLE_UNIT)),
        CardDefinition("tirador", "Tirador", CardKind.UNIDAD, 8, CardStats(3, 2), "Eldoria", "Especialista en ataques a distancia, preciso y eficaz en el campo de batalla.", tags = setOf(CardTag.SIMPLE_UNIT), attackType = AttackType.RANGED),
        CardDefinition("guardian", "Guardián", CardKind.UNIDAD, 8, CardStats(2, 4), "Eldoria", "Combatiente defensivo que sostiene la línea y protege a sus aliados.", tags = setOf(CardTag.SIMPLE_UNIT)),
        CardDefinition("hondero", "Hondero", CardKind.UNIDAD, 8, CardStats(2, 2), "Eldoria", "Tiro de Apoyo: una vez cada 2 turnos propios, al atacar puede elegir una segunda unidad rival para recibir también el daño del disparo.", AbilityId.HONDERO_SUPPORT_SHOT, setOf(CardTag.SIMPLE_UNIT), AttackType.RANGED),
        CardDefinition("acolito", "Acólito", CardKind.UNIDAD, 8, CardStats(1, 2), "Eldoria", "Bendición Continua: si al jugarlo ya controlas al menos 2 unidades simples, después de cada turno rival cura 1 de vida a todas las unidades de ambos bandos.", AbilityId.ACOLYTE_CONTINUOUS_BLESSING, setOf(CardTag.SIMPLE_UNIT)),

        // Creatures defined to a playable prototype level.
        CardDefinition("lobo-salvaje", "Lobo Salvaje", CardKind.CRIATURA, 8, CardStats(4, 2), "Eldoria", "Instinto Salvaje: al atacar, una unidad aliada al azar recibe la mitad del daño infligido por ese ataque.", AbilityId.WILD_INSTINCT, setOf(CardTag.WILD)),
        CardDefinition("jabali-salvaje", "Jabalí Salvaje", CardKind.CRIATURA, 8, CardStats(4, 4), "Eldoria", "Instinto Salvaje: al atacar, una unidad aliada al azar recibe la mitad del daño infligido por ese ataque.", AbilityId.WILD_INSTINCT, setOf(CardTag.WILD)),
        CardDefinition("aguila-real", "Águila Real", CardKind.CRIATURA, 8, CardStats(3, 3), "Eldoria", "Vista del Destino: cada 3 turnos propios mira la carta superior y decide dejarla o barajar el mazo. Vuelo: los ataques cuerpo a cuerpo no le hacen daño.", AbilityId.EAGLE_FATE_SIGHT, setOf(CardTag.FLYING)),
        CardDefinition("rakkor", "Rakkor", CardKind.CRIATURA, 18, CardStats(6, 3, 3, 4), "Eldoria", "Embestida Feroz: si derrota a un objetivo al atacar, puede atacar una segunda vez; después de ese segundo ataque recibe 2 de daño.", AbilityId.RAKKOR_FEROCIOUS_CHARGE),

        // Objects: all four were named; only fully specified effects are executable in this phase.
        CardDefinition("cronoreloj", "Cronoreloj", CardKind.OBJETO, description = "Objeto de alteración temporal. Su elección de habilidad/persona aún requiere definición exacta.", ability = AbilityId.CHRONORELOJ_PENDING_CHOICE),
        CardDefinition("cubo-espejo", "Cubo Espejo", CardKind.OBJETO, description = "Objeto de alteración de realidad. Efecto final pendiente de definición.", ability = AbilityId.MIRROR_CUBE_PENDING_TEXT),
        CardDefinition("bolsa-dimensiones", "Bolsa de Dimensiones", CardKind.OBJETO, description = "Al activarla, guarda una carta de la mano o del campo boca abajo y roba 1. La carta del campo conserva su vida actual y pierde sus objetos equipados. Al recuperar la carta en un turno posterior, vuelve a tu mano y la Bolsa se descarta. Solo almacena una carta por activación.", ability = AbilityId.DIMENSION_BAG),
        CardDefinition("atrapasuenos", "Atrapasueños", CardKind.OBJETO, description = "Mientras esté equipado, el portador es inmune a Ilusión.", ability = AbilityId.DREAMCATCHER_IMMUNITY)
    ))
}
