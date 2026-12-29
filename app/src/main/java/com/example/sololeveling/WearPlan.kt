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
internal enum class SetLook(val role:String, val face:Int, val idle:Int=0, val ranged:Boolean=false,
                            val tier:Int?=null, val family:Int?=null, val scene:PathForm?=null, val universal:Int?=null) {
    PLAIN("PLAIN",R.drawable.set_face_plain,R.drawable.wear_base),
    NOVICE("HERO",R.drawable.face_hero,tier=0),
    HUNTER("HUNTER",R.drawable.set_face_hunter,R.drawable.set_hunter,tier=1),
    WARDEN("WARDEN",R.drawable.set_face_warden,R.drawable.set_warden,tier=2),
    NOCTURNE("NOCTURNE",R.drawable.set_face_nocturne,R.drawable.set_nocturne,tier=3),
    MONARCH("MONARCH",R.drawable.set_face_monarch,R.drawable.set_monarch,tier=4),
    WARRIOR("RISE_BLADE",R.drawable.rise_face_0,family=2,scene=PathForm.BLADE),
    MAGE("RISE_STAR",R.drawable.rise_face_1,ranged=true,family=3,scene=PathForm.STAR),
    ASSASSIN("RISE_VEIL",R.drawable.rise_face_2,family=4,scene=PathForm.VEIL),
    GUARD("RISE_AEGIS",R.drawable.rise_face_3,family=5,scene=PathForm.AEGIS),
    HEALER("RISE_LIGHT",R.drawable.rise_face_4,ranged=true,family=6,scene=PathForm.LIGHT),
    TACTIC("RISE_WIND",R.drawable.rise_face_5,ranged=true,family=7,scene=PathForm.WIND),
    SPELLBLADE("SPELLBLADE",R.drawable.set_face_spellblade,R.drawable.set_spellblade,family=8),
    SHADOW("SHADOW",R.drawable.set_face_shadow,R.drawable.set_shadow,true,family=9),
    PALADIN("PALADIN",R.drawable.set_face_paladin,R.drawable.set_paladin,family=10),
    ALCHEMIST("ALCHEMIST",R.drawable.set_face_alchemist,R.drawable.set_alchemist,true,family=11),
    BERSERKER("BERSERKER",R.drawable.set_face_berserker,R.drawable.set_berserker,family=12),
    TIME("TIME",R.drawable.set_face_time,R.drawable.set_time,true,family=13),
    ABYSS("ABYSS",R.drawable.set_face_abyss,R.drawable.set_abyss,family=14),
    VOYAGER("VOYAGER",R.drawable.set_face_voyager,R.drawable.set_voyager,universal=1),
    TIMBER("TIMBER",R.drawable.set_face_timber,R.drawable.set_timber,universal=2),
    LANCE("LANCE",R.drawable.set_face_lance,R.drawable.set_lance,universal=3),
    DUNE("DUNE",R.drawable.set_face_dune,R.drawable.set_dune,universal=4),
    DUELIST("DUELIST",R.drawable.set_face_duelist,R.drawable.set_duelist,universal=5),
    FORGE("FORGE",R.drawable.set_face_forge,R.drawable.set_forge,universal=6),
    SAGE("SAGE",R.drawable.set_face_sage,R.drawable.set_sage,universal=7,ranged=true),
    FROSTWAND("FROSTWAND",R.drawable.set_face_frostwand,R.drawable.set_frostwand,universal=8,ranged=true),
    VIPER("VIPER",R.drawable.set_face_viper,R.drawable.set_viper,universal=9),
    SCRIBE("SCRIBE",R.drawable.set_face_scribe,R.drawable.set_scribe,universal=10,ranged=true);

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
