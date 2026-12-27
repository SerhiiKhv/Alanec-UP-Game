package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class DistrictTest {
    private val now=1800000000000L
    private val day=20833L
    private val hero=HeroSource(7,0,0,0,0,CombatAttributes(attack=2.0),1,"E")
    private val wallet=GearData(gold=500)
    private val base=BattleWorld()
    private fun CityReceipt.order(service:Service,n:Int=0,at:Long=now)=world.transact(gear,7,day,at,CityOrder(service,n))
    private fun order(service:Service,n:Int=0)=base.transact(wallet,7,day,now,CityOrder(service,n))
    private fun fight(s:DistrictState)=BattleEngine.start(s.challenge(day,7,now)!!,hero,CombatBuild()).withCityRules(s)

    @Test fun savingsConserveGoldAndRejectInvalidTransfers(){
        assertNull(order(Service.DEPOSIT,-1))
        assertNull(order(Service.DEPOSIT,501))
        val account=order(Service.DEPOSIT,430)!!.order(Service.GOAL,900)!!
        assertEquals(70,account.gear.gold)
        assertNull(account.order(Service.WITHDRAW,431))
        val paid=account.order(Service.WITHDRAW,430)!!
        assertEquals(wallet,paid.gear)
        assertEquals(900,paid.world.district.goal)
        assertEquals(0,paid.world.district.bank)
        assertNull(base.copy(district=DistrictState(bank=Int.MAX_VALUE)).transact(wallet,7,day,now,CityOrder(Service.DEPOSIT,1)))
    }

    @Test fun gardenAndTavernRewardOnlyOnce(){
        val work=order(Service.TAKE,0)!!
        val plant=CityOrder(Service.PLANT,2,Crop.MOON)
        val full=work.world.transact(work.gear,7,day,now,plant)!!
        assertNull(full.world.transact(full.gear,7,day,now,plant))
        assertNull(full.order(Service.HARVEST,2,now+2*HOUR-1))
        assertNull(full.order(Service.CLAIM))
        val picked=full.order(Service.HARVEST,2,now+2*HOUR)!!
        assertNull(picked.order(Service.HARVEST,2,now+3*HOUR))
        val paid=picked.order(Service.CLAIM)!!
        assertEquals(5,paid.world.materials.countOf(MaterialDrop.ESSENCE))
        assertEquals(541,paid.gear.gold)
        assertNull(paid.order(Service.CLAIM))
        assertNull(paid.order(Service.TAKE,1))
        assertNotNull(paid.world.transact(paid.gear,7,day+1,now,CityOrder(Service.TAKE,1)))
    }

    @Test fun learnedSpellsAndMountsAreNotChargedAgain(){
        val bought=order(Service.MOUNT,1)!!
        assertEquals(0,bought.order(Service.MOUNT,0)!!.order(Service.MOUNT,1)!!.gear.gold)
        assertNull(bought.order(Service.MOUNT,2))
        val book=order(Service.SPELL,0)!!.order(Service.SPELL,2)!!.order(Service.SPELL,0)!!
        assertEquals(200,book.gear.gold)
        assertEquals(1,book.world.district.prepared)
        assertNull(book.order(Service.SPELL,-1))
    }

    @Test fun polishKeepsIdentityAndCapsQuality(){
        val blade=Item(10,0,0,118,eq=true)
        val gear=wallet.copy(items=listOf(blade))
        val world=base.copy(materials=allMaterials(6))
        val action=CityOrder(Service.POLISH,item=blade)
        assertNull(base.transact(gear,7,day,now,action))
        val tx=world.transact(gear,7,day,now,action)!!
        assertEquals(blade.copy(quality=120),tx.gear.items.single())
        assertEquals(4,tx.world.materials.countOf(MaterialDrop.FANG))
        assertNull(tx.world.transact(tx.gear,7,day,now,action))
        assertNull(tx.world.transact(tx.gear,7,day,now,action.copy(item=blade.polished)))
    }

    @Test fun blessingAndSpellsSkipTrainingAndExpire(){
        val s=order(Service.PRAY,0)!!.order(Service.SPELL,0)!!.world.district
        val arena=Rift("training",RiftType.TRAINING,7,now,Long.MAX_VALUE,1)
        val train=BattleEngine.start(arena,hero,CombatBuild())
        assertEquals(train,train.withCityRules(s))
        assertEquals(s,s.spend(arena))
        val r=arena.copy(type=RiftType.NORMAL)
        val real=BattleEngine.start(r,hero,CombatBuild())
        val buff=real.withCityRules(s)
        assertEquals(real.hero.atk*1.05,buff.hero.atk,0.001)
        assertEquals(real.energy+15,buff.energy)
        assertEquals(0,s.spend(r).spend(r).spend(r).prayer)
    }

    @Test fun threeRoundsOnePrizeAndNoXp(){
        var w=order(Service.TAKE,2)!!.world
        for(round in 1..3){
            val f=fight(w.district)
            assertEquals(round,f.rift.colRound)
            when(round){
                1->assertEquals(0,f.manaPotions+f.potions)
                2->assertTrue(f.energy>=30 && f.foes.all{it.shield>0})
                3->assertEquals(listOf(EnemyRole.EMBER,EnemyRole.FROST),f.foes.map{it.role})
            }
            val won=f.copy(status=FightStatus.WON)
            w=w.copy(battle=f).settleRound(won,day)!!
            assertTrue(w.district.done)
            assertEquals(if(round==3)140 else 0,w.result!!.gold)
            assertEquals(if(round==3)2 else 0,w.result!!.shards)
            assertEquals(0,w.result!!.xp)
            assertNull(w.settleRound(won,day))
            w=w.copy(result=null)
        }
        assertNull(w.district.challenge(day,7,now))
        assertEquals(1,w.district.challenge(day+1,7,now)!!.colRound)
    }

    @Test fun finalLossAndExpiredRound(){
        val s=DistrictState(arenaDay=day,wins=2)
        val f=fight(s)
        val w=base.copy(district=s,battle=f)
        assertNull(w.transact(wallet,7,day,now,CityOrder(Service.DEPOSIT,500)))
        val lost=w.settleRound(f.copy(status=FightStatus.RETREATED),day)!!
        assertEquals(3,lost.district.curse)
        assertEquals(0,lost.district.wins)
        val clean=lost.copy(result=null).transact(wallet,7,day,now,CityOrder(Service.CLEANSE))!!
        assertEquals(0,clean.world.district.curse)
        assertEquals(475,clean.gear.gold)
        assertEquals(0,w.settleRound(f.copy(status=FightStatus.WON),day+1)!!.result!!.gold)
    }
}
