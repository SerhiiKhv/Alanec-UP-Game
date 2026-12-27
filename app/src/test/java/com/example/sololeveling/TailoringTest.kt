package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class TailoringTest {
    @Test fun eighthSlotCanCoexistWithAllEarlierSlots() {
        val original=(0..6).map { Item(it+1,it,0,100,eq=true) }
        val bag=GearData(items=original+Item(8,7,0,100),nextId=9)
        val g=equipItem(bag,8,1).let { it.g }
        assertEquals(8,g.items.worn().size)
        assertEquals(original,g.items.worn().take(7))
        assertEquals(g,GearData.decode(g.encode()))
        assertEquals(8,GearInfo.slotNames.size)
        assertEquals(.12,GearCatalog.setBonus(8),0.0)
        assertEquals(SetLook.NOVICE,g.items.activeLook())
    }
    @Test fun armorMerchantAndForge() {
        val stock=(1L..60L).flatMap{shopOffers(it,4,intArrayOf(2),intArrayOf(2))}.filter{it.slot==7}
        assertTrue(stock.isNotEmpty())
        assertTrue(stock.all{it.vendor==MarketStock.ARMORY})
        for(tier in 0..4) {
            val recipe=craftRecipe(GearData(),7,tier)
            assertEquals(MaterialDrop.PLATE,recipe.material)
            assertNotNull(temperRecipe(recipe.item))
            for(family in 2..14) for(model in 0..2) {
                val piece=masterRecipe(GearData(),7,tier,family,model).item.copy(eq=true)
                assertEquals(family,piece.family)
                assertTrue(piece.name.isNotBlank())
                assertTrue(piece.artResource()!=0)
                computeBonuses(listOf(piece),10)
            }
        }
    }
}
