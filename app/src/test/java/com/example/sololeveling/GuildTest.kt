package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class GuildTest {
    private val now=20825L*GUILD_DAY
    private val hero=HeroSource(6,0,0,0,0,CombatAttributes(attack=3.0),2,"E")
    private fun start(r:Rift)=BattleEngine.start(r,hero,CombatBuild())
    private fun active(t:Long=now):BattleWorld {
        val w=BattleWorld().withGuild(t,hero.level)
        return w.copy(battle=start(w.guild.patrol!!))
    }
    private fun win(f:Fight)=f.copy(units=listOf(f.hero)+f.foes.map { it.copy(hp=0) },status=FightStatus.WON)
    private fun clear(type:RiftType)=win(start(Rift("test",type,4,now,now+GUILD_DAY,81L)))

    @Test fun rotationHasFiveRegionsAndIndependentClocks(){
        val w=BattleWorld().refresh(now,6)
        val fresh=w.withGuild(now,6)
        assertEquals(w.rifts,fresh.rifts)
        assertEquals(w.invasion,fresh.invasion)
        assertEquals(w.next,fresh.next)
        assertEquals(fresh,fresh.withGuild(now+HOUR,6))
        assertEquals(Region.values().toSet(),(0..4).map { w.withGuild(now+it*GUILD_DAY,6).guild.patrol!!.region }.toSet())
        assertEquals(1,fresh.events.count { it.incident!=null })
    }
    @Test fun riskIsBoundedAndRaisesLootAndHealth(){
        val a=active().guild
        val b=a.advance(now+GUILD_DAY*500,6)
        assertEquals(100,b.danger(Region.CAVE))
        assertEquals(b,b.advance(now,6))
        val r=a.patrol!!
        val high=b.patrol!!
        assertEquals(high.region,r.region)
        assertTrue(high.patrolGold>r.patrolGold && high.patrolAmount>r.patrolAmount)
        assertTrue(start(high).foes.first().maxHp>start(r).foes.first().maxHp)
        assertTrue(start(active(now+3*GUILD_DAY).guild.patrol!!).foes.first().shield>0)
    }
    @Test fun attemptsCannotBeRefilledByReload(){
        var w=active()
        repeat(3){
            val f=w.battle!!
            w=w.finishPatrol(f.copy(status=FightStatus.RETREATED),"S",now)!!.copy(result=null).withGuild(now,6)
            assertEquals(2-it,w.guild.patrol?.attempts ?: 0)
            assertTrue(w.guild.pending.isEmpty())
            if(it<2)w=w.copy(battle=start(w.guild.patrol!!))
        }
        assertNull(w.withGuild(now+HOUR,6).guild.patrol)
        assertNotNull(w.withGuild(now+GUILD_DAY,6).guild.patrol)
    }
    @Test fun suspendedPatrolSurvivesMidnightOnce(){
        val w=active()
        val f=w.battle!!
        val later=now+GUILD_DAY*3
        val held=w.withGuild(later,10)
        assertEquals(f.rift,held.guild.patrol)
        assertNull(held.finishPatrol(f.copy(status=FightStatus.WON),"E",later))
        val resolved=held.finishPatrol(win(f),"E",later)!!
        assertNull(resolved.finishPatrol(win(f),"E",later))
        assertEquals(1,resolved.guild.due(Contract.PATROL))
        assertEquals(w.records,resolved.records)
        assertEquals(f.rift.patrolGold,resolved.result!!.gold)
        assertNotEquals(f.rift.id,resolved.withGuild(later,10).guild.patrol!!.id)
    }
    @Test fun oneClaimAcrossWeeklyReset(){
        val w=active()
        val won=w.finishPatrol(win(w.battle!!),"E",now)!!
        val next=won.withGuild(guildReset(won.guild.week),6)
        assertEquals(0,next.guild.count(Contract.PATROL))
        val g=GearData()
        val paid=next.claimContract(Contract.PATROL,g,6,0,intArrayOf())!!
        assertEquals(3,paid.gear.shards)
        assertNull(paid.world.claimContract(Contract.PATROL,paid.gear,6,0,intArrayOf()))
        assertEquals(10,paid.world.guild.rep)
        assertEquals(3,won.guild.count(Contract.GHOST))
        assertEquals(0,won.guild.count(Contract.RIFTS))
    }
    @Test fun reputationDoesNotUnlockHeroRanks(){
        val board=Guild(rep=4000).advance(now,6)
        val trained=board.record(clear(RiftType.TRAINING),"S",now)
        assertEquals(board,trained)
        assertEquals(0,board.record(clear(RiftType.WORLD),"E",now).due(Contract.WORLD))
        assertEquals(1,board.record(clear(RiftType.WORLD),"A",now).due(Contract.WORLD))
        assertEquals(1,board.record(clear(RiftType.ELITE),"C",now).due(Contract.ELITE))
        assertEquals(0,board.record(clear(RiftType.NORMAL).copy(status=FightStatus.LOST),"S",now).count(Contract.RIFTS))
    }
    @Test fun cleanDungeonForbidsBothPotionsAndPreparedAlchemy(){
        val f=clear(RiftType.DUNGEON)
        val board=Guild().advance(now,6)
        for(attempt in listOf(f.copy(potions=1),f.copy(manaPotions=0),f.copy(kit=f.kit.copy(potion=Formula.RAGE))))
            assertEquals(0,board.record(attempt,"B",now).due(Contract.PURE))
        assertEquals(1,board.record(f,"B",now).due(Contract.PURE))
    }
    @Test fun exchangeIsSingleUseAndCannotPurchaseRunes(){
        val w=BattleWorld(guild=Guild(pending=mapOf("ELITE" to 1)))
        val paid=w.claimContract(Contract.ELITE,GearData(),6,0,intArrayOf())!!
        assertNull(paid.world.exchangeDust(Formula.FLAME))
        val spent=paid.world.exchangeDust(Formula.BARK)!!
        assertEquals(1,spent.artisan.count(Formula.BARK))
        assertNull(spent.exchangeDust(Formula.BARK))
    }
    @Test fun relicIsUniqueAndCanGoAboveFireplace(){
        var board=Guild()
        for(i in 0..4)board=board.record(win(active(now+i*GUILD_DAY).battle!!),"S",now)
        assertEquals(1,board.due(Contract.CREST))
        val w=BattleWorld(guild=board)
        val paid=w.claimContract(Contract.CREST,GearData(),100,0,intArrayOf())!!
        assertEquals(GUILD_CREST,paid.world.estate.exhibit(GUILD_CREST,w.records).display)
        val again=paid.world.copy(guild=board).claimContract(Contract.CREST,paid.gear,100,0,intArrayOf())!!
        assertEquals(20,again.gear.shards)
        assertEquals(setOf(GUILD_CREST),again.world.estate.relics)
    }
    @Test fun artifactLevelCappedAndRunesDoNotDuplicate(){
        val w=BattleWorld(guild=Guild(pending=mapOf("WORLD" to 1,"PURE" to 2)))
        val a=w.claimContract(Contract.WORLD,GearData(),4,GearCatalog.ANY,intArrayOf())!!
        assertTrue(GearInfo.minLevel[a.gear.items.single().tier]<=4)
        val b=a.world.claimContract(Contract.PURE,a.gear,4,0,intArrayOf())!!
        val c=b.world.claimContract(Contract.PURE,a.gear,4,0,intArrayOf())!!
        assertEquals(2,c.world.artisan.stock.size)
    }
}
