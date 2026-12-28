package com.example.sololeveling

/** Chapter one. Positions are local to a scene. Keep the saved line order stable. */
internal data class Chronicle(
    val scene: Int = 0,
    val line: Int = 0,
    val first: Witness? = null,
    val knot: Knot? = null,
    val retry: Boolean = false
) {
    val finished get() = scene == 5
    val hasDrawing get() = finished
    val episodes get() = listOf(
        TwoShores.library, first?.let(TwoShores::interview) ?: TwoShores.bridge,
        TwoShores.ghost, TwoShores.choice
    ) + listOfNotNull(when (knot) {
        Knot.CAPITAL -> TwoShores.capital
        Knot.REFLECTION -> TwoShores.reflection
        null -> null
    })
    val current get() = episodes.getOrNull(scene)?.beats?.getOrNull(line)
    val atGhost get() = current?.prompt == Prompt.GHOST

    fun advance(): Chronicle {
        if (current?.prompt != Prompt.NEXT) return this
        return if (line == episodes[scene].beats.lastIndex) copy(scene = scene+1, line = 0)
        else copy(line = line+1)
    }

    fun ask(who: Witness) = if (current?.prompt == Prompt.QUESTION && first == null)
        copy(first = who, line = line+1) else this

    fun confirm(value: Knot) = if (current?.prompt == Prompt.KNOT && knot == null)
        copy(knot = value, scene = 4, line = 0) else this

    // Reading old pages never calls advance, settlement or reward logic.
    fun journal(index: Int): List<Beat> {
        if (index !in episodes.indices || index > scene) return emptyList()
        val pages = episodes[index].beats
        return (if (index == scene) pages.take(line) else pages).mapNotNull {
            when (it.prompt) {
                Prompt.NEXT -> it
                Prompt.GHOST -> Beat("", "Привида переможено.")
                Prompt.KNOT -> knot?.let { k -> Beat("Герой", k.choice) }
                Prompt.QUESTION -> null
            }
        }
    }

    fun encode() = listOf(scene, line, first?.name ?: "-", knot?.name ?: "-", if (retry) 1 else 0).joinToString("|")

    companion object {
        fun decode(raw: String): Chronicle {
            if (raw.isEmpty()) return Chronicle()
            val p = raw.split('|')
            require(p.size == 5 && p[4] in listOf("0","1"))
            val state = Chronicle(p[0].toInt(), p[1].toInt(),
                p[2].takeUnless { it == "-" }?.let(Witness::valueOf),
                p[3].takeUnless { it == "-" }?.let(Knot::valueOf), p[4] == "1")
            with(state) {
                require(if (finished) line == 0 else current != null)
                require((first != null) == (scene > 1 || scene == 1 && line >= TwoShores.bridge.beats.size))
                require((knot != null) == (scene >= 4))
                require(!retry || atGhost)
            }
            return state
        }
    }
}

internal const val BRIDGE_FIGHT = "chronicle:bridge"
internal val Rift.onBridge get() = type == RiftType.TRAINING && id == BRIDGE_FIGHT

// Use the city's non-consuming rules. A single early-game ghost stays accessible to every build.
internal fun BattleWorld.beginBridge(hero: HeroSource, kit: Loadout, now: Long): BattleWorld {
    if (battle != null || result != null || !chronicle.atGhost) return this
    val encounter = Rift(BRIDGE_FIGHT, RiftType.TRAINING, hero.level.coerceIn(1, 4), now, Long.MAX_VALUE, now)
    return copy(battle = BattleEngine.start(encounter, hero, build, kit = kit), chronicle = chronicle.copy(retry = false))
}

internal fun BattleWorld.resolveBridge(f: Fight): BattleWorld {
    if (!f.rift.onBridge || battle?.rift != f.rift || !chronicle.atGhost) return this
    return when (f.status) {
        FightStatus.ACTIVE -> copy(battle = f)
        FightStatus.WON -> copy(battle = null, chronicle = chronicle.copy(line = chronicle.line+1, retry = false))
        FightStatus.LOST, FightStatus.RETREATED -> copy(battle = null, chronicle = chronicle.copy(retry = true))
    }
}
