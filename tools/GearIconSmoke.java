package com.example.sololeveling;

import java.util.HashSet;
import java.util.Set;

public final class GearIconSmoke {
    public static void main(String[] args) {
        Set<String> names = new HashSet<>();
        int count = 0;
        for (int tier=0;tier<5;tier++) for (int slot=0;slot<8;slot++) {
            if (GearIconCatalog.shapeIndex(0,slot) != -1) throw new AssertionError("legacy");
            for (int v=1;v<=GearCatalog.MAX_VARIANT;v++) {
                String art = GearIconCatalog.resourceName(v,slot);
                if (art.isEmpty()) throw new AssertionError("missing art");
                names.add(art);
                if (slot != 0 && GearIconCatalog.shapeIndex(v,slot) != GearCatalog.equipmentShapeIndex(v))
                    throw new AssertionError("art/name mismatch");
                count++;
            }
        }
        if (names.size()!=95 || count!=1960) throw new AssertionError(names.size()+" art, "+count+" items");
        if (!GearIconCatalog.resourceName(14,0).equals("gear_art_staff")
            || !GearIconCatalog.resourceName(15,0).equals("gear_art_wand")
            || !GearIconCatalog.resourceName(17,0).equals("gear_art_daggers"))
            throw new AssertionError("mage/assassin weapon mismatch");
        System.out.println("PASS: "+count+" gear entries use "+names.size()+" distinct shape assets.");
    }
}
