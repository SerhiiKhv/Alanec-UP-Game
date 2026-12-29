package com.example.sololeveling

// The same slot policy drives the live portrait, the fitting room and the saved battle.
internal fun List<Item>.worn() = filter { it.eq && it.slot in GearInfo.slotNames.indices && it.tier in 0..4 }
    .distinctBy { it.slot }.sortedBy { it.slot }
internal fun List<Item>.previewWith(piece: Item) =
    (filterNot { it.slot==piece.slot } + piece.copy(eq=true)).worn()

internal const val LOOK_THRESHOLD = 4

// Older saves have no outfit snapshot. Only those fights use the current items.
internal fun Loadout.battleLook(fallback:List<Item> = emptyList()) =
    cosmetic ?: (outfit ?: fallback).activeLook()

/** One entry per set. Only appearance depends on this mapping, never combat stats. */
internal enum class SetLook(val role:String, val face:Int, val idle:Int, val ranged:Boolean=false,
                            val tier:Int?=null, val family:Int?=null, val scene:PathForm?=null, val universal:Int?=null) {
    PLAIN("PLAIN",R.drawable.portrait_plain,R.drawable.alanec_hero),
    NOVICE("HERO",R.drawable.portrait_novice,R.drawable.dress_novice,tier=0),
    HUNTER("HUNTER",R.drawable.portrait_hunter,R.drawable.dress_hunter,tier=1),
    WARDEN("WARDEN",R.drawable.portrait_warden,R.drawable.dress_warden,tier=2),
    NOCTURNE("NOCTURNE",R.drawable.portrait_nocturne,R.drawable.dress_nocturne,tier=3),
    MONARCH("MONARCH",R.drawable.portrait_monarch,R.drawable.dress_monarch,tier=4),
    WARRIOR("RISE_BLADE",R.drawable.portrait_warrior,R.drawable.dress_warrior,family=2,scene=PathForm.BLADE),
    MAGE("RISE_STAR",R.drawable.portrait_mage,R.drawable.dress_mage,ranged=true,family=3,scene=PathForm.STAR),
    ASSASSIN("RISE_VEIL",R.drawable.portrait_assassin,R.drawable.dress_assassin,family=4,scene=PathForm.VEIL),
    GUARD("RISE_AEGIS",R.drawable.portrait_guard,R.drawable.dress_guard,family=5,scene=PathForm.AEGIS),
    HEALER("RISE_LIGHT",R.drawable.portrait_healer,R.drawable.dress_healer,ranged=true,family=6,scene=PathForm.LIGHT),
    TACTIC("RISE_WIND",R.drawable.portrait_tactic,R.drawable.dress_tactic,ranged=true,family=7,scene=PathForm.WIND),
    SPELLBLADE("SPELLBLADE",R.drawable.portrait_spellblade,R.drawable.dress_spellblade,family=8),
    SHADOW("SHADOW",R.drawable.portrait_shadow,R.drawable.dress_shadow,true,family=9),
    PALADIN("PALADIN",R.drawable.portrait_paladin,R.drawable.dress_paladin,family=10),
    ALCHEMIST("ALCHEMIST",R.drawable.portrait_alchemist,R.drawable.dress_alchemist,true,family=11),
    BERSERKER("BERSERKER",R.drawable.portrait_berserker,R.drawable.dress_berserker,family=12),
    TIME("TIME",R.drawable.portrait_time,R.drawable.dress_time,true,family=13),
    ABYSS("ABYSS",R.drawable.portrait_abyss,R.drawable.dress_abyss,family=14),
    VOYAGER("VOYAGER",R.drawable.portrait_voyager,R.drawable.dress_voyager,universal=1),
    TIMBER("TIMBER",R.drawable.portrait_timber,R.drawable.dress_timber,universal=2),
    LANCE("LANCE",R.drawable.portrait_lance,R.drawable.dress_lance,universal=3),
    DUNE("DUNE",R.drawable.portrait_dune,R.drawable.dress_dune,universal=4),
    DUELIST("DUELIST",R.drawable.portrait_duelist,R.drawable.dress_duelist,universal=5),
    FORGE("FORGE",R.drawable.portrait_forge,R.drawable.dress_forge,universal=6),
    SAGE("SAGE",R.drawable.portrait_sage,R.drawable.dress_sage,universal=7,ranged=true),
    FROSTWAND("FROSTWAND",R.drawable.portrait_frostwand,R.drawable.dress_frostwand,universal=8,ranged=true),
    VIPER("VIPER",R.drawable.portrait_viper,R.drawable.dress_viper,universal=9),
    SCRIBE("SCRIBE",R.drawable.portrait_scribe,R.drawable.dress_scribe,universal=10,ranged=true);

    val title:String get()=when {
        universal!=null -> GearCatalog.universalName(universal)
        tier!=null -> GearInfo.setNames[tier]
        family!=null -> GearCatalog.setName(family)
        else -> "Мандрівник"
    }
    companion object {
        private val byVariant=values().filter { it.universal!=null }.associateBy { it.universal }
        private val byTier=values().filter { it.tier!=null }.associateBy { it.tier }
        private val byFamily=values().filter { it.family!=null }.associateBy { it.family }
        fun of(item:Item):SetLook? = when {
            item.variant==0 -> byTier[item.tier]
            item.variant in 1..10 -> byVariant[item.variant]
            item.variant in 11..GearCatalog.MAX_VARIANT -> byFamily[item.family]
            else -> null
        }
    }
}

internal fun List<Item>.lookCounts() = worn().filterNot { it.broken }
    .mapNotNull { SetLook.of(it) }.groupingBy { it }.eachCount()

internal fun List<Item>.activeLook():SetLook {
    // worn() sorts by slot. A 4+4 tie therefore picks the weapon's set even after reordering the bag.
    val best=lookCounts().maxByOrNull { it.value }
    return if(best!=null && best.value>=LOOK_THRESHOLD) best.key else SetLook.PLAIN
}
