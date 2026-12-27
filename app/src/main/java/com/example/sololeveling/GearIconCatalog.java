package com.example.sololeveling;

/** Pure mapping from stable gear IDs to the corresponding illustrated item shape.
 *  The art mapping does not affect stats, rarity, drops, or save files.
 */
public final class GearIconCatalog {
    private GearIconCatalog() {}
    public static final String[] WEAPON_ART = {
        "sword","axe","hammer","staff","wand",
        "grimoire","daggers","rapier","claws","sword_shield",
        "mace","pike","censer","spear","saber",
        "crossbow","glaive","shadow_blade","hammer_shield","vials",
        "great_axe","great_sword","clock_wand","scythe","heavy_hammer"
    };
    private static final int[] UNIVERSAL_WEAPONS = {0,1,13,14,7,2,3,4,6,5};
    private static final int[][] CLASS_WEAPONS = {
        {0,1,2}, {3,4,5}, {6,7,8}, {9,10,11}, {4,12,3},
        {13,14,15}, {0,16,7}, {3,17,5}, {18,0,3}, {19,4,17},
        {20,21,24}, {22,17,3}, {23,3,5}
    };

    public static int shapeIndex(int variant, int slot) {
        int f = GearCatalog.family(variant);
        if (f == GearCatalog.LEGACY || slot < 0 || slot > 7) return -1;
        if (slot != 0) return GearCatalog.equipmentShapeIndex(variant);
        int i = GearCatalog.variantNumber(variant) - 1;
        return f == GearCatalog.UNIVERSAL ? UNIVERSAL_WEAPONS[i] : CLASS_WEAPONS[f-2][i];
    }

    public static String resourceName(int variant, int slot) {
        int i = shapeIndex(variant,slot);
        if (i < 0) return "";
        if (slot == 7) return "trousers_" + i;
        if (slot == 0) return "gear_art_" + WEAPON_ART[i];
        return "gear_art_slot" + slot + "_" + i;
    }
}
