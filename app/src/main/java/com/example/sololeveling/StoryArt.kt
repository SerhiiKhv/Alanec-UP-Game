package com.example.sololeveling

// A shot is tied to the original saved page, including during read-only journal playback.
internal enum class Shot(val art: Int) {
    LIBRARY(R.drawable.shore_library), WINDOW(R.drawable.shore_window), FISH(R.drawable.shore_fish),
    LADA(R.drawable.shore_lada), MOTHER(R.drawable.shore_mother), HERO(R.drawable.shore_hero),
    BRIDGE(R.drawable.chronicle_bridge), KNOTS(R.drawable.shore_knots), SCOUTS(R.drawable.shore_scouts),
    CAPITAL(R.drawable.shore_capital), SCOUT(R.drawable.shore_scout), OREST(R.drawable.shore_orest),
    SEVERYN(R.drawable.shore_severyn), RING(R.drawable.shore_ring), COUPLE(R.drawable.shore_couple),
    WRAITH(R.drawable.shore_wraith), BOOKS(R.drawable.shore_books), TWINS(R.drawable.shore_twins),
    STRANGERS(R.drawable.shore_strangers), SMILE(R.drawable.shore_smile), TAVERN(R.drawable.shore_tavern),
    DOOR(R.drawable.shore_door), HUG(R.drawable.shore_hug), MARKO(R.drawable.shore_marko),
    DRAWING(R.drawable.shore_drawing);

    companion object {
        private val library = listOf(LIBRARY,LADA,WINDOW,LADA,MOTHER,MOTHER,WINDOW,FISH,MOTHER,LADA,WINDOW,HERO)
        private val bridge = listOf(BRIDGE,KNOTS,OREST,SCOUTS,SCOUT,CAPITAL,SCOUT,COUPLE,HERO)
        private val ghost = listOf(OREST,WRAITH,WRAITH,SEVERYN,CAPITAL,BOOKS,BOOKS,COUPLE,CAPITAL)
        private val choice = listOf(KNOTS,HERO,OREST,SCOUT,CAPITAL,TWINS,TWINS,SCOUT,KNOTS)
        private val capital = listOf(STRANGERS,CAPITAL,RING,SEVERYN,SMILE,STRANGERS,DOOR,TAVERN,TAVERN,HERO,TAVERN)
        private val reflection = listOf(COUPLE,MARKO,SCOUT,HUG,DOOR,MARKO,DOOR,DOOR,MARKO,DRAWING,MARKO)

        fun forPage(scene: Int, line: Int, c: Chronicle): Shot = when (scene) {
            0 -> library[line]
            1 -> bridge.getOrNull(line) ?: when(c.episodes[1].beats[line].speaker) {
                "Орест" -> OREST
                "Ярина зі столиці" -> CAPITAL
                "Герой" -> HERO
                else -> SCOUTS
            }
            2 -> ghost[line]
            3 -> choice[line]
            4 -> if (c.knot == Knot.CAPITAL) capital[line] else reflection[line]
            else -> BRIDGE
        }
    }
}
