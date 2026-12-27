#!/usr/bin/env python3
"""Approximate balance simulation, NOT an Android/actual Kotlin runtime.
Mirrors current fixed tiers, gear pressure, gauge, defense, critical/dodge, potions,
one basic skill, ultimate, and common boss/elite intents. No full skill tree/statuses.
"""
import random
from math import floor
from statistics import mean
DIFF={
 'normal':(1,1,0,1),'rare':(1.22,1.20,.70,.50),
 'elite':(1.78,1.32,.75,.13),'boss':(1.63,1.40,1,.17),
 'world':(1.83,1.55,1.20,.13),'anomaly':(1.93,1.75,1.35,.10),
}
TIERS=(0,10,25,45,70)
MAIN=(2,4,7,11,16);SEC=(0,1,2,4,6)
def run(level,kind,seed,loadout):
    rng=random.Random(seed)
    # Illustrative real-stat distribution, not an estimate of a particular user's stats.
    quests=(97*(level-1)+3*(level-1)*level/2)/18
    st=10+floor(.35*quests/5);en=10+floor(.25*quests/5);inte=10+floor(.40*quests/5)
    tier=max(i for i,m in enumerate(TIERS) if level>=m)
    base=MAIN[tier]*2;sec=SEC[tier]
    if loadout=='naked':ga=gd=gm=0
    elif loadout=='starter':ga=2;gd=gm=0
    elif loadout=='equipped':ga=gd=base+sec;gm=base+2*sec
    else:ga=gd=(base+sec)*1.4;gm=(base+2*sec)*1.4
    am,dm,target,naked=DIFF[kind]
    goal=base*target
    ratio=min(max(ga,gm*.75)/goal,gd/goal,1) if goal else 1
    factor=naked+(1-naked)*ratio
    maxhp=round(100+en*12+level*8+gd*10);hp=maxhp;maxmp=round(40+inte*6+level*2+gm*4);mp=maxmp
    energy=0;pots=2;cd=0;turns=0
    atk=(10+st*2.5+ga*4.5)*factor
    speed=min(280,100+(st+en+10)//3*2);defense=en*1.5+gd*5
    boss=kind in ('boss','world','anomaly')
    el=min(100,level+int(kind in ('elite','boss','anomaly')))
    if boss:
        roles=['boss']+(['grunt'] if el>=15 and kind!='world' else [])
    elif kind=='elite':roles=[rng.choice(['tank','assassin','berserk'])]
    else:
        n=1+rng.randrange(2 if level<=3 else 3 if level<15 else 5)
        roles=[rng.choice(['grunt','tank','assassin','mage','healer','berserk']) if level>3 else 'grunt' for _ in range(n)]
    reference=100+en*12+level*8+(base+sec)*10
    if level==99 and kind in ('elite','boss','anomaly'):
        reference=100+(10+(97*99+3*99*100//2)//360)*12+100*8+(base+sec)*10
    solo={'grunt':75,'assassin':60,'mage':65,'healer':70,'berserk':80,'tank':90}
    def percent(r):
        if r=='boss':return {'boss':280,'world':460,'anomaly':610}[kind]
        if kind=='elite':return {'assassin':130,'berserk':155,'tank':180}[r]
        return solo[r]+(30 if kind=='rare' else 0)
    modifiers={'grunt':(1,1,1),'tank':(.7,1.8,.8),'assassin':(1.15,.65,1.4),'mage':(1.18,.7,1),'healer':(.6,1,1.05),'berserk':(1.15,.8,1.05),'boss':(1.6 if kind=='world' else 1.35,1.4,.9)}
    n=len(roles);gf=[1,.8,.65,.55,.45][n-1];ga2=[1,.65,.5,.4,.35][n-1]
    early=max(0,(25-el)/24)
    early_atk={'boss':.35,'world':.60,'anomaly':.80}.get(kind,0)
    baseatk=(14+2.1*el+.010*el*el)*(1+early*early_atk)
    eh=[floor(reference*percent(r)*(1 if r=='boss' else gf)/100+.5) for r in roles]
    ea=[baseatk*modifiers[r][0]*am*ga2 for r in roles]
    ed=[(8+el*1.1)*modifiers[r][1]*dm/(1+.008*(el-1)) for r in roles]
    es=[min(220,(85+el*.65)*modifiers[r][2]) for r in roles]
    foes=eh.copy();times=[10000/speed]+[10000/s for s in es];et=[0]*n;block=False;shields=[0]*n
    def damage(a,d,m=1,crit=.1):return round(a*m*max(.2,100/(100+d))*rng.uniform(.95,1.05)*(1.55 if rng.random()<crit else 1))
    def hit(j,amount):
        nonlocal energy
        absorb=min(shields[j],amount);shields[j]-=absorb;foes[j]-=amount-absorb
        if foes[j]<=0:times[j+1]=float('inf');energy=min(100,energy+10)
    while hp>0 and any(h>0 for h in foes) and turns<35:
        i=min(range(n+1),key=lambda i:times[i])
        if i==0:
            turns+=1;block=False;mp=min(maxmp,mp+max(1,floor(maxmp*.03+.5)))
            j=next(j for j,h in enumerate(foes) if h>0)
            if energy>=100:
                energy=0
                if rng.random()<(.90 if roles[j]=='assassin' else .95):hit(j,damage(atk,ed[j],2.6))
                if not any(h>0 for h in foes):break
                j=next(j for j,h in enumerate(foes) if h>0)
            heavy=any(r=='boss' and foes[k]>0 and et[k]%3==2 and times[k+1]<times[0]+10000/speed for k,r in enumerate(roles))
            if hp<maxhp*.38 and pots:hp=min(maxhp,hp+maxhp*.35);pots-=1
            elif heavy:block=True;energy=min(100,energy+10);mp=min(maxmp,mp+floor(maxmp*.05+.5))
            else:
                trained=loadout=='trained'
                cost=12 if trained else 15
                mult=(1.55*1.48 if trained else 1.55) if mp>=cost and cd<=0 else 1
                if mult>1:mp-=cost;cd=1 if trained else 2;energy=min(100,energy+20)
                else:energy=min(100,energy+15)
                if rng.random()<(0.90 if roles[j]=='assassin' else .95):hit(j,damage(atk,ed[j],mult))
            cd-=1;times[0]+=10000/speed
        else:
            j=i-1;r=roles[j];t=et[j]
            if r=='tank' and t%3==1:shields[j]=min(eh[j]//2,shields[j]+eh[j]//5)
            elif r=='healer' and t%2==0 and any(0<h<eh[k]*.5 for k,h in enumerate(foes)):
                k=min((k for k,h in enumerate(foes) if h>0),key=lambda k:foes[k]/eh[k]);foes[k]=min(eh[k],foes[k]+round(eh[k]*.17))
            elif r!='boss' or t%3!=1:
                m=(2.5 if foes[j]<eh[j]*.5 else 2.15) if r=='boss' and t%3==2 else 1.35 if r=='berserk' and foes[j]<eh[j]*.5 else 1
                df=(inte*.8+en*.5+gd*3.8) if r=='mage' else defense
                if rng.random()<.95-.002*((st+en+10)//3):hp-=damage(ea[j],df,m,.05+.001*el)*(.5 if block else 1);energy=min(100,energy+5)
            et[j]+=1;times[i]+=10000/es[j]
    return hp>0 and all(h<=0 for h in foes),turns

if __name__=='__main__':
    print('APPROXIMATE, 200 trials per cell, tactical block/potions, basic skill at rank 1 except trained (upgraded gear + rank 5)')
    print('Level/loadout | regular | rare | elite | boss | world | anomaly')
    for level in (1,4,10,25,45,70,100):
        for gear in ('starter','equipped','upgraded','trained'):
            results=[]
            for k in ('normal','rare','elite','boss','world','anomaly'):
                rr=[run(level,k,seed,gear) for seed in range(200)]
                results.append(f'{mean(w for w,_ in rr):.0%}')
            print(f'{level:3} {gear:8} | '+' | '.join(f'{r:>4}' for r in results))
