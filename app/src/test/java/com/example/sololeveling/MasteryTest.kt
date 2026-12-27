package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class MasteryTest {
    private val r=Rift("a",RiftType.NORMAL,6,0,Long.MAX_VALUE,101L)
    private val h=Fighter("hero",EnemyRole.HERO,500,500,500,500,atk=50.0,magic=50.0,defense=0.0,resist=0.0,
        speed=170.0,accuracy=1.0,dodge=0.0,crit=0.0)
    private val target=h.copy(id="e1_0",role=EnemyRole.GRUNT,hp=2000,maxHp=2000,speed=55.0)
    private val base=Fight(r,listOf(h,target),mapOf("m1" to 1,"m5" to 1,"m2" to 1),current="hero",heroTurns=1)
    private val gear=GearData(gold=100000,shards=500)
    private val bag=allMaterials(40)
    private val hero=HeroSource(6,0,0,0,0,CombatAttributes(),1,"E")

    @Test fun reactionsWorkInEitherOrderAndMatchPreview() {
        for(combo in Reaction.values()) for(order in listOf(listOf(combo.a,combo.b),listOf(combo.b,combo.a))){
            val f=base.copy(kit=Loadout(order))
            val one=BattleEngine.action(f,"attack")
            val enemy=one.foes.single()
            assertEquals(order.first(),enemy.mark)
            assertEquals(order.last(),one.basicType)
            assertEquals(combo,enemy.reaction(one.basicType))
            val preview=one.damageRange(enemy,null)
            val normal=one.damageRange(enemy.copy(mark=null),null)
            assertTrue(preview.first>normal.first)
            val two=BattleEngine.action(one,"attack")
            assertTrue(two.dealt-one.dealt in preview)
            assertNull(two.foes.single().mark)
            assertEquals(order,two.kit.runes)
            if(combo==Reaction.CURRENT)assertTrue(two.foes.single().has(Effect.SLOW))
            if(combo==Reaction.STEAM)assertEquals(35,two.energy)
        }
    }
    @Test fun magicIsTargetLocalAndPhysicalHitsDoNotConsumeMarks() {
        val other=target.copy(id="e1_1")
        val f=base.copy(units=listOf(h,target.imprint(DamageType.FIRE),other))
        assertEquals(DamageType.FIRE,BattleEngine.action(f,"attack").foes.first().mark)
        val ice=SkillBook.byId.getValue("m5")
        val text=f.skillText(ice,target.id)
        assertEquals(1,Regex("Реакція").findAll(text).count())
        val after=BattleEngine.action(f,"m5")
        assertNull(after.foes.first().mark)
        assertEquals(DamageType.WATER,after.foes.last().mark)
        val expires=f.copy(current=target.id,units=listOf(h,f.foes.first().copy(markTurns=1)))
        assertNull(BattleEngine.enemy(expires).foes.first().mark)
    }
    @Test fun bossEntersGuardOnceAndTelegraphsFuryFirst() {
        fun strike(hp:Int,turns:Int):Fight {
            val boss=target.copy(role=EnemyRole.BOSS,hp=hp,turns=turns)
            return BattleEngine.action(base.copy(units=listOf(h,boss)),"attack")
        }
        val start=strike(1310,1)
        assertEquals(2,start.foes.first().phase)
        assertEquals(120,start.foes.first().shield)
        val again=BattleEngine.action(start,"attack")
        assertTrue(again.foes.first().shield in 1..119)
        for(turn in 0..8) {
            val angry=strike(610,turn)
            val u=angry.foes.first()
            assertEquals(3,u.phase)
            assertEquals("Підготовка",BattleEngine.intent(u,angry))
            assertEquals("Потужний удар!",BattleEngine.intent(u.copy(turns=turn+1,charge=0),angry))
        }
        assertEquals(FightStatus.WON,strike(1,2).status)
    }
    @Test fun newEnemiesHaveCounterElementsLootAndBehaviors() {
        val pair=BattleEngine.enemies(r.copy(type=RiftType.RARE),1)
        assertEquals(listOf(EnemyRole.EMBER,EnemyRole.FROST),pair.map{it.role})
        assertEquals(setOf("FANG","ESSENCE"),dropsFor(pair.map{it.role}).keys)
        for(u in pair) {
            val fire=u.role==EnemyRole.EMBER
            assertEquals(if(fire)45 else -30,u.damageResist(DamageType.FIRE))
            assertEquals(if(fire)-30 else 45,u.damageResist(DamageType.WATER))
            val foe=u.copy(turns=if(fire)1 else 0,accuracy=1.0)
            val f=base.copy(current=u.id,units=listOf(h,foe))
            assertTrue(BattleEngine.enemy(f).hero.has(if(fire)Effect.BURN else Effect.SLOW))
        }
    }
    @Test fun recipesSpendExactCostAndRunesAreUnique() {
        for(f in Formula.values()) {
            val w=BattleWorld(materials=bag)
            assertNull(w.make(gear.copy(gold=f.cost-1),f))
            assertNull(w.copy(materials=emptyMap()).make(gear,f))
            assertNull(w.copy(battle=base).make(gear,f))
            val (next,state)=w.make(gear,f)!!
            assertEquals(gear.gold-f.cost,next.gold)
            assertEquals(bag.values.sum()-f.ingredients.values.sum(),state.materials.values.sum())
            assertEquals(1,state.artisan.count(f))
            if(f.rune)assertNull(state.make(next,f))
            else assertEquals(2,state.make(next,f)!!.second.artisan.count(f))
        }
    }
    @Test fun twoSocketsAndOnePotionNoConsumptionForTraining() {
        val a=Artisan(Formula.values().associate { it.name to 1 }).toggle(Formula.TIDE).toggle(Formula.FLAME).toggle(Formula.SPARK)
        assertEquals(a,a.toggle(Formula.SUN))
        fun kit(t:RiftType,armed:Boolean=true)=a.loadout(t,armed,CombatBuild(),CombatRecords())
        val trial=kit(RiftType.TRAINING)
        assertNull(trial.potion)
        assertEquals(a,a.consume(trial.potion))
        assertEquals(listOf(DamageType.WATER,DamageType.FIRE),trial.runes)
        assertTrue(kit(r.type,false).runes.isEmpty())
        val real=kit(r.type)
        assertEquals(30,BattleEngine.start(r,hero,CombatBuild(),kit=real).energy)
        val after=a.consume(real.potion)
        assertEquals(0,after.count(Formula.SPARK))
        assertNull(after.prepared)
        assertEquals(after,after.consume(real.potion))
    }
    @Test fun classRecipesRespectTierClassAndResources() {
        val allow=intArrayOf(2,3)
        for(model in 0..2)for(slot in 0..6) {
            val recipe=masterRecipe(gear,slot,1,3,model)
            assertNull(forge(gear,9,bag,recipe,allow))
            assertNull(forge(gear,10,bag,recipe,intArrayOf(2)))
            assertNull(forge(gear,10,bag,recipe.copy(shards=0),allow))
            assertNull(forge(gear.copy(shards=0),10,bag,recipe,allow))
            val (next,left)=forge(gear,10,bag,recipe,allow)!!
            assertEquals(3,next.items.single().family)
            assertEquals(105,next.items.single().quality)
            assertEquals(gear.shards-recipe.shards,next.shards)
            assertEquals(gear.gold-recipe.gold,next.gold)
            assertEquals(bag.values.sum()-recipe.quantity,left.values.sum())
            assertNull(forge(next,10,left,recipe,allow))
        }
    }
    @Test fun pathsUseLearnedRanksAndWinsNotQuestXp() {
        for(path in PathForm.values()) {
            val skill=SkillBook.byId.values.first { it.branch==path.branch }
            val b=CombatBuild(learned=mapOf(skill.id to 5))
            val a=Artisan(form=path)
            fun kit(wins:Int,bosses:Int)=a.loadout(r.type,true,b,CombatRecords(wins=wins,bosses=bosses))
            assertEquals(0,kit(2,0).tier)
            assertEquals(0,path.stage(CombatBuild(),CombatRecords(wins=100)))
            assertEquals(h,kit(2,0).apply(h))
            assertEquals(1,kit(10,0).tier)
            assertEquals(2,kit(10,1).tier)
            assertNotEquals(h,kit(3,0).apply(h))
            assertNotEquals(kit(3,0).apply(h),kit(10,1).apply(h))
        }
    }

    @Test fun everyLookUsesTheSameSnapshotForCombatAndAttackCue() {
        for (look in SetLook.values()) {
            val v=look.universal ?: look.family?.let { GearCatalog.variantFor(it,0) } ?: 0
            val kit=if(look==SetLook.PLAIN) emptyList() else (0..3).map {
                Item(it+1,it,look.tier ?: 0,100,eq=true,variant=v)
            }
            val battle=base.copy(kit=Loadout(outfit=kit))
            assertEquals(look.role,arenaActors(battle).first().artwork)
            val cmd=commandFor(battle,"attack",target.id)!!
            assertEquals(if (look.ranged) "MAGIC" else "MELEE",cmd.cue.kind)
            assertEquals(BattleEngine.action(battle,"attack",target.id).foes.first().hp,cmd.cue.afterHp[target.id])
        }
    }

    @Test fun awakeningKeepsAuraAndStageButRequiresMatchingGearForOutfit() {
        val keys=PathForm.values().map { path ->
            val parts=(0..3).map { Item(it,it,0,100,eq=true,variant=GearCatalog.variantFor(path.ordinal+2,0)) }
            val kit=Loadout(form=path,tier=1,outfit=parts)
            val plain=arenaActors(base.copy(kit=kit.copy(outfit=parts.take(3)))).first()
            assertEquals("PLAIN",plain.artwork)
            assertEquals(path.color,plain.aura)
            val one=arenaActors(base.copy(kit=kit)).first()
            val two=arenaActors(base.copy(kit=kit.copy(tier=2))).first()
            assertEquals("hero",two.id)
            assertEquals("HERO",two.role)
            assertEquals(0,one.radiance)
            assertTrue(two.radiance!=0)
            assertEquals("RISE_"+path.name,two.artwork)
            two.artwork
        }
        assertEquals(6,keys.toSet().size)
    }
}
