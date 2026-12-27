#!/usr/bin/env python3
"""Original, offline raster skill art for Alanec Life-Up (Pillow, no external assets).
Each ID is assigned a semantic motif and palette, with a second emblem where useful.
"""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFilter
import math,hashlib,re,random

ROOT=Path(__file__).resolve().parent.parent
SRC=ROOT/"app/src/main/java/com/example/sololeveling"
OUT=ROOT/"build/skill-preview/drawable-nodpi"
# Skill ID, original motif, magical element / material, optional accent.
DATA={
'w1':('sword','steel','slash'),'w2':('cracked_shield','red','crack'),'w3':('sword','gold','crown'),'w4':('blades','red','star'),
'w5':('slash','steel','sword'),'w6':('slash','blood','drop'),'w7':('quake','earth','stone'),'w8':('blades','gold','vortex'),
'w9':('fist','steel','spark'),'w10':('hammer','earth','spark'),'w11':('horn','red','flag'),'w12':('sword','sun','sun'),
'm1':('lightning','violet','spark'),'m2':('spear','fire','flame'),'m3':('orb','violet','rune'),'m4':('meteor','fire','star'),
'm5':('crystals','ice','spark'),'m6':('snow','ice','crystal'),'m7':('chain','ice','snow'),'m8':('snow','ice','vortex'),
'm9':('orb','mana','drop'),'m10':('pulse','violet','orb'),'m11':('meditate','mana','moon'),'m12':('rift','violet','star'),
'x1':('dagger','steel','speed'),'x2':('dagger','shadow','drop'),'x3':('ghost','shadow','moon'),'x4':('hourglass','shadow','dagger'),
'x5':('eye','cyan','target'),'x6':('dagger','poison','drop'),'x7':('target','red','dagger'),'x8':('ghosts','shadow','vortex'),
'x9':('speed','cyan','spark'),'x10':('lightning','cyan','eye'),'x11':('needle','violet','lightning'),'x12':('moon','shadow','dagger'),
'g1':('barrier','mana','rune'),'g2':('shield','steel','crown'),'g3':('stone','earth','shield'),'g4':('castle','steel','star'),
'g5':('shield','red','impact'),'g6':('shield','gold','eye'),'g7':('fist','earth','mountain'),'g8':('castle','earth','quake'),
'g9':('anchor','steel','shield'),'g10':('mirror','ice','spark'),'g11':('shield','steel','chain'),'g12':('castle','gold','heart'),
'h1':('cross','heal','ray'),'h2':('heart','heal','vortex'),'h3':('aura','heal','cross'),'h4':('wings','sun','cross'),
'h5':('ray','sun','spark'),'h6':('heart','heal','pulse'),'h7':('ray','heal','spark'),'h8':('phoenix','sun','heart'),
'h9':('heart','blood','leaf'),'h10':('wave','mana','drop'),'h11':('shield','heal','cross'),'h12':('sun','sun','shield'),
't1':('target','gold','mark'),'t2':('cracked_shield','red','dagger'),'t3':('vortex','violet','eye'),'t4':('formation','red','crack'),
't5':('silence','shadow','moon'),'t6':('compass','gold','target'),'t7':('trap','earth','chain'),'t8':('stop','red','shield'),
't9':('scroll','gold','flag'),'t10':('flag','cyan','speed'),'t11':('formation','cyan','shield'),'t12':('compass','sun','crown'),
'q1':('sword','violet','rune'),'q2':('blades','cyan','orb'),'q3':('slash','mana','rune'),'q4':('sword','ice','crystal'),
's1':('pulse','shadow','orb'),'s2':('ghost','violet','spark'),'s3':('vortex','shadow','moon'),'s4':('eclipse','shadow','star'),
'l1':('shield','sun','cross'),'l2':('oath','gold','rune'),'l3':('spear','sun','ray'),'l4':('sun','gold','sword'),
'k1':('potion','heal','cross'),'k2':('cloud','poison','drop'),'k3':('flask','mana','crystal'),'k4':('alchemy','gold','flask'),
'b1':('axe','blood','impact'),'b2':('rage','fire','drop'),'b3':('vortex','blood','drop'),'b4':('broken_chain','red','crown'),
'z1':('hourglass','cyan','speed'),'z2':('wave','cyan','clock'),'z3':('clock','ice','chain'),'z4':('rift','cyan','clock'),
'y1':('orb','shadow','fang'),'y2':('fang','blood','drop'),'y3':('vortex','violet','rift'),'y4':('eclipse','violet','crack'),
'blood_will':('heart','blood','crown'),'mind':('mind','violet','star'),'unyielding':('shield','gold','chain'),
'abyss':('rift','shadow','fang'),'shadow_step':('foot','shadow','speed'),'will':('wings','violet','crown'),
'warden_mark':('rune','gold','shield'),'world_echo':('quake','violet','crown'),
'awakening':('rune','violet','star')
}
PALETTES={
'steel':(145,191,238),'red':(255,95,106),'blood':(236,49,89),'gold':(255,196,93),'sun':(255,226,137),
'earth':(221,147,86),'violet':(185,110,255),'shadow':(149,102,235),'mana':(78,171,255),
'ice':(135,229,255),'cyan':(84,222,234),'fire':(255,124,53),'poison':(130,231,88),'heal':(99,245,169)}
S=3;N=128*S
def mul(c,f):return tuple(min(255,round(v*f)) for v in c)
def mix(c,d,t):return tuple(round(a*(1-t)+b*t) for a,b in zip(c,d))
def polar(r,a,x=64,y=64):a=math.radians(a);return (x+r*math.cos(a),y+r*math.sin(a))
class Art:
 def __init__(self,col,seed):
  self.col=col;self.light=mix(col,(255,255,255),.68);self.dark=mul(col,.25);self.rng=random.Random(seed)
  self.img=Image.new('RGBA',(N,N));self.mark=Image.new('RGBA',(N,N));self.d=ImageDraw.Draw(self.mark)
 def coords(self,pts):return [(round(x*S),round(y*S)) for x,y in pts]
 def line(self,pts,w=3,fill=None):self.d.line(self.coords(pts),fill=fill or self.light,width=round(w*S),joint='curve')
 def poly(self,pts,fill=None,outline=None,w=2):
  self.d.polygon(self.coords(pts),fill=fill or self.col)
  if outline:self.line(pts+[pts[0]],w,outline)
 def ellipse(self,box,fill=None,outline=None,w=2):self.d.ellipse(tuple(round(v*S) for v in box),fill=fill,outline=outline,width=round(w*S))
 def arc(self,box,a,b,w=3,fill=None):self.d.arc(tuple(round(v*S) for v in box),a,b,fill=fill or self.light,width=round(w*S))
 def diamond(self,x,y,r,c=None):self.poly([(x,y-r),(x+r*.55,y),(x,y+r),(x-r*.55,y)],c or self.light)
 def star(self,x,y,r,points=4,c=None):
  self.poly([polar(r if i%2==0 else r*.28,-90+i*180/points,x,y) for i in range(points*2)],c or self.light)
 def ring(self,x,y,r,c=None,w=2):self.ellipse((x-r,y-r,x+r,y+r),outline=c or self.light,w=w)
 def sword(self,x=64,y=64,angle=38,length=71,width=14):
  a=math.radians(angle);f=lambda u,v:(x+u*math.cos(a)-v*math.sin(a),y+u*math.sin(a)+v*math.cos(a))
  # The local x-axis follows the weapon's length.
  pts=[(-length*.37,-width*.42),(length*.32,-width*.48),(length*.52,0),(length*.32,width*.48),(-length*.37,width*.42)]
  self.poly([f(u,v) for u,v in pts],self.col,self.light)
  self.poly([f(-length*.37,0),f(length*.52,0),f(length*.32,-width*.48),f(-length*.37,-width*.42)],self.light)
  self.line([f(-length*.38,-width*.9),f(-length*.38,width*.9)],5,self.light)
  self.line([f(-length*.40,0),f(-length*.62,0)],6,self.dark)
  self.line([f(-length*.42,0),f(-length*.60,0)],2,self.col)
  self.diamond(*f(-length*.66,0),4,self.light)
 def shield(self,cracked=False):
  pts=[(64,26),(94,38),(90,72),(81,91),(64,105),(47,91),(38,72),(34,38)]
  self.poly(pts,self.dark,self.light,3)
  self.poly([(64,34),(86,44),(82,71),(74,87),(64,96)],self.col)
  self.line([(64,34),(64,96)],3,self.light)
  self.diamond(64,63,13,self.light)
  if cracked:self.line([(64,30),(54,50),(70,62),(57,79),(67,99)],5,(18,12,27,255));self.line([(63,32),(53,50),(69,62),(56,79)],2,self.light)
 def heart(self):
  pts=[(64,99),(35,70),(29,53),(33,39),(44,32),(57,35),(64,44),(71,35),(84,32),(95,39),(99,53),(93,70)]
  self.poly(pts,self.col,self.light,3)
  self.line([(36,58),(48,58),(55,48),(64,73),(72,55),(92,55)],3,self.light)
 def ghost(self,x=64,y=64,k=1):
  f=lambda a,b:(x+(a-64)*k,y+(b-64)*k)
  self.poly([f(a,b) for a,b in [(64,25),(82,32),(92,52),(92,80),(105,100),(80,91),(72,97),(64,88),(50,97),(43,88),(26,100),(36,77),(36,52),(46,32)]],self.dark,self.light,2)
  self.poly([f(a,b) for a,b in [(64,29),(81,39),(86,56),(78,76),(64,88),(51,74),(42,54),(50,36)]],self.col)
  for a,b in [(55,51),(73,51)]:
   xx,yy=f(a,b);self.ellipse((xx-4*k,yy-5*k,xx+4*k,yy+4*k),self.light)
 def draw(self,m):
  c=self.col; l=self.light; d=self.dark
  if m=='sword':self.sword(angle=-43)
  elif m=='dagger':self.sword(angle=-52,length=51,width=17);self.arc((25,27,103,103),45,180,4,c)
  elif m=='blades':self.sword(angle=-43,length=56,width=12,x=60,y=66);self.sword(angle=-137,length=56,width=12,x=68,y=66);self.star(64,63,9,c=l)
  elif m=='slash':
   for i in range(3):self.poly([(25+i*5,84-i*13),(42+i*4,54-i*6),(83+i*4,35-i*2),(108,26+i*4),(82+i*3,52+i*4),(50,84-i*3),(28,96-i*6)],mix(c,l,i*.24),l,1)
  elif m in ('shield','cracked_shield'):self.shield(m=='cracked_shield')
  elif m=='fist':
   pts=[(35,71),(27,53),(34,40),(45,42),(47,31),(60,30),(64,42),(72,33),(83,38),(83,47),(95,49),(96,65),(81,78),(79,101),(42,101),(41,82)]
   self.poly(pts,c,l,3);self.line([(42,48),(54,56),(72,52),(81,58)],4,d);self.line([(42,80),(82,80)],4,l);self.poly([(43,84),(79,84),(76,101),(46,101)],d,l,2)
  elif m=='quake':
   self.poly([(64,24),(76,49),(103,62),(89,74),(101,91),(81,88),(64,105),(49,88),(27,94),(38,72),(23,59),(48,49)],d,l,2)
   self.line([(64,29),(55,53),(73,64),(57,83),(64,104)],6,l);self.line([(55,53),(36,58),(24,53)],3,c);self.line([(73,64),(97,69),(108,83)],3,c)
  elif m in ('hammer','axe'):
   self.line([(41,94),(78,39)],10,d);self.line([(41,91),(78,39)],5,l)
   pts=[(37,31),(55,16),(96,45),(83,65)] if m=='hammer' else [(56,31),(84,22),(103,29),(98,47),(86,67),(64,58),(69,44)]
   self.poly(pts,c,l,3)
   self.line([pts[0],pts[1],pts[2]],3,l)
  elif m=='horn':
   self.poly([(30,39),(46,55),(78,39),(95,24),(101,31),(91,54),(71,75),(46,81),(42,98),(29,97),(31,75)],c,l,3);self.ellipse((26,37,48,62),d,l,3)
   for a in range(-35,36,35):self.line([polar(37,a,54,58),polar(47,a,54,58)],3,l)
  elif m=='lightning':
   self.poly([(73,20),(38,66),(58,65),(47,105),(92,51),(70,53),(86,20)],c,l,2);self.line([(73,22),(48,62),(67,60),(54,90)],2,l)
  elif m in ('spear','needle'):
   self.line([(33,98),(86,37)],7,d);self.line([(33,98),(86,37)],3,l);self.poly([(73,45),(84,22),(105,19),(101,40),(81,57),(83,45)],c,l,2)
   if m=='needle':self.line([(31,96),(20,106)],2,l)
  elif m=='orb':
   self.ring(64,64,35,c,3);self.ring(64,64,27,l,2);self.ellipse((43,43,85,85),c,l,2)
   self.ellipse((47,46,67,64),l);self.arc((33,35,95,92),190,320,4,l)
   for a in (0,90,180,270):self.diamond(*polar(39,a),4,l)
  elif m=='meteor':
   self.poly([(29,22),(45,39),(64,40),(94,54),(104,74),(93,98),(70,107),(47,92),(42,70),(25,53)],c,l,2);self.ellipse((56,56,99,99),d,l,4)
   self.poly([(64,60),(83,64),(92,85),(72,92),(59,82)],c);self.line([(33,31),(61,61)],5,l)
  elif m in ('crystals','crystal'):
   for x,y,r in ([(64,60,36),(39,77,22),(88,78,23)] if m=='crystals' else [(64,64,40)]):
    self.poly([(x,y-r),(x+r*.45,y-r*.45),(x+r*.35,y+r*.55),(x,y+r),(x-r*.48,y+r*.25),(x-r*.42,y-r*.44)],c,l,2)
    self.poly([(x,y-r),(x+r*.45,y-r*.45),(x,y+r)],l);self.line([(x,y-r),(x,y+r)],2,l)
  elif m=='snow':
   for a in range(0,360,60):
    self.line([(64,64),polar(39,a)],4,l)
    x,y=polar(25,a)
    self.line([polar(13,a-55,x,y),(x,y),polar(13,a+55,x,y)],3,c)
    self.diamond(*polar(39,a),4,l)
   self.ring(64,64,10,c,3)
  elif m in ('chain','broken_chain'):
   self.arc((26,26,77,77),35,340,8,l);self.arc((51,51,102,102),210,515,8,c)
   if m=='broken_chain':
    self.line([(48,80),(79,48)],11,(17,11,25));self.star(64,63,17,c=l)
   else:self.line([(49,78),(79,49)],6,c)
  elif m=='pulse':
   for r,w in [(36,2),(25,3),(14,4)]:self.ring(64,64,r,c,w)
   self.star(64,64,16,c=l)
   self.line([(23,64),(39,64),(48,51),(60,77),(70,53),(84,64),(105,64)],4,l)
  elif m=='meditate':
   self.ellipse((55,29,73,47),l);self.poly([(58,47),(70,47),(78,68),(87,76),(96,90),(79,96),(64,89),(47,96),(32,90),(41,76),(50,68)],c,l,2)
   self.line([(44,61),(35,76),(50,78)],3,l);self.line([(84,61),(93,76),(78,78)],3,l);self.arc((27,20,101,99),200,340,3,c)
  elif m=='rift':
   self.ellipse((39,22,90,106),d,c,5);self.ellipse((47,29,82,98),mul(c,.13),l,3)
   for a in range(0,360,45):
    self.line([polar(40,a),polar(49,a+13)],3,c)
   self.line([(59,31),(70,48),(56,65),(70,80),(60,97)],3,l)
  elif m=='ghost':self.ghost()
  elif m=='ghosts':self.ghost(45,66,.65);self.ghost(84,66,.65);self.ghost(64,64,.8)
  elif m=='hourglass':
   self.line([(36,27),(92,27)],6,l);self.line([(36,101),(92,101)],6,l)
   self.poly([(43,31),(85,31),(80,48),(66,64),(80,80),(85,97),(43,97),(48,80),(62,64),(48,48)],d,l,3)
   self.poly([(48,39),(80,39),(64,57)],c);self.poly([(64,69),(48,94),(80,94)],c);self.line([(64,57),(64,69)],2,l)
  elif m=='eye':
   self.poly([(22,64),(39,45),(64,37),(89,45),(106,64),(89,83),(64,91),(39,83)],d,l,3);self.ellipse((47,47,81,81),c,l,3);self.ellipse((57,52,71,76),d,l,2);self.star(55,51,5)
  elif m=='target':
   for rr in (38,26,13):self.ring(64,64,rr,c,3)
   self.ring(64,64,6,l,3)
   for a in range(0,360,90):self.line([polar(29,a),polar(43,a)],4,l)
  elif m=='speed':
   for y,x in [(41,32),(64,21),(87,36)]:
    self.poly([(x,y-5),(73,y-5),(64,y-16),(106,y),(64,y+16),(73,y+5),(x+6,y+5)],c,l,2)
  elif m=='moon':
   self.ellipse((32,28,96,100),c,l,2);self.ellipse((51,24,103,80),d);self.arc((32,28,96,100),45,285,3,l);self.star(88,44,11,c=l)
  elif m=='barrier':
   for r in (39,29):self.ring(64,64,r,c,3)
   pts=[polar(31,i*60-90) for i in range(6)];self.poly(pts,d,l,3);self.ring(64,64,15,c,2);self.star(64,64,12,c=l)
  elif m=='stone':
   self.poly([(44,30),(83,28),(101,52),(91,86),(62,103),(30,82),(24,53)],c,l,3);self.poly([(44,30),(61,55),(83,28)],l);self.poly([(61,55),(91,86),(62,103)],d);self.line([(61,55),(42,70),(56,85),(62,103)],3,l)
  elif m=='castle':
   self.poly([(29,34),(42,34),(42,47),(54,47),(54,27),(74,27),(74,47),(86,47),(86,34),(99,34),(95,95),(33,95)],d,l,3)
   self.poly([(53,54),(75,54),(75,95),(53,95)],c,l,2);self.ellipse((59,68,69,82),d);self.line([(28,95),(100,95)],5,l)
  elif m=='anchor':
   self.ring(64,32,9,l,3);self.line([(64,41),(64,99)],7,l);self.line([(42,51),(86,51)],5,c);self.arc((30,45,98,102),0,180,6,l);self.poly([(30,72),(22,87),(38,87)],c,l,2);self.poly([(98,72),(90,87),(106,87)],c,l,2)
  elif m=='mirror':
   self.ellipse((37,25,91,94),d,l,4);self.ellipse((44,33,84,86),c,l,2);self.line([(49,70),(76,40)],4,l);self.line([(55,77),(81,51)],2,l);self.line([(64,93),(64,106)],7,l)
  elif m=='cross':
   self.poly([(54,26),(74,26),(74,54),(102,54),(102,74),(74,74),(74,102),(54,102),(54,74),(26,74),(26,54),(54,54)],c,l,3)
   self.ring(64,64,16,l,2)
  elif m=='heart':self.heart()
  elif m=='aura':
   for r in (38,28,18):self.ring(64,64,r,c,3)
   self.star(64,64,22,c=l)
   for a in range(0,360,60):self.star(*polar(34,a),6,c=l)
  elif m in ('wings','phoenix'):
   for sign in (-1,1):
    pts=[(64,68),(64+sign*17,33),(64+sign*39,23),(64+sign*36,45),(64+sign*26,69),(64+sign*17,89),(64,100)]
    self.poly(pts,c,l,2)
    for i in range(3):self.line([(64+sign*8,78-i*10),(64+sign*(29+i*3),48-i*6)],3,l)
   self.diamond(64,63,23,l)
   if m=='phoenix':self.poly([(64,41),(72,27),(76,39),(86,44),(69,48)],l)
  elif m=='ray':
   self.poly([(89,18),(106,36),(45,104),(24,80)],c,l,2);self.line([(95,23),(31,93)],8,l)
   for x,y in [(80,28),(44,84),(86,66)]:self.star(x,y,9,c=l)
  elif m=='wave':
   for j in range(3):
    pts=[(x,44+j*18+9*math.sin((x-20)/14)) for x in range(23,106,3)]
    self.line(pts,5,c if j!=1 else l)
   self.diamond(64,26,8,l)
  elif m=='sun':
   for a in range(0,360,30):self.line([polar(29,a),polar(43,a)],4,l)
   self.ellipse((37,37,91,91),c,l,3);self.ring(64,64,19,l,3);self.star(64,64,13,c=l)
  elif m=='vortex':
   for i in range(3):
    pts=[polar(7+q*.095,i*120+q*1.4) for q in range(0,351,6)]
    self.line(pts,5 if i==0 else 4,c if i else l)
   self.ellipse((56,56,72,72),d,l,2)
  elif m=='formation':
   for x,y in [(41,43),(87,43),(41,86),(87,86)]:self.diamond(x,y,13,c);self.ring(x,y,10,l,2)
   self.line([(30,64),(98,64)],3,l);self.poly([(86,54),(101,64),(86,74)],l)
  elif m=='silence':
   self.ellipse((29,29,99,99),d,c,4);self.poly([(42,53),(55,53),(72,40),(72,88),(55,75),(42,75)],c,l,2);self.line([(34,94),(94,34)],9,l);self.line([(34,94),(94,34)],3,d)
  elif m=='compass':
   self.ring(64,64,35,c,3);self.ring(64,64,29,l,2)
   for a in range(0,360,45):self.line([polar(30,a),polar(36,a)],3,l)
   self.poly([(64,26),(77,70),(64,102),(51,58)],c,l,2);self.poly([(64,26),(77,70),(64,64)],l)
  elif m=='trap':
   self.arc((26,29,102,105),0,180,7,c);self.arc((26,23,102,99),180,360,7,l)
   for x in range(36,99,15):self.poly([(x-5,53),(x+5,53),(x,65)],c,l,1);self.poly([(x-5,78),(x+5,78),(x,65)],c,l,1)
   self.ring(64,65,12,l,3)
  elif m=='stop':
   self.poly([polar(40,i*45+22.5) for i in range(8)],d,l,3);self.line([(39,64),(89,64)],12,c);self.line([(39,64),(89,64)],4,l)
  elif m=='scroll':
   self.poly([(38,28),(93,28),(84,90),(31,90)],c,l,2);self.ellipse((27,22,48,41),d,l,3);self.ellipse((78,79,99,100),d,l,3)
   for y in (46,57,68):self.line([(45,y),(76,y)],3,d)
   self.diamond(64,83,8,l)
  elif m=='flag':
   self.line([(40,24),(40,103)],6,l);self.poly([(44,29),(90,33),(102,45),(87,61),(44,54)],c,l,3);self.star(68,44,10,c=l)
  elif m=='eclipse':
   self.ring(64,64,38,c,5);self.ellipse((33,33,95,95),d,l,3);self.arc((22,22,106,106),-45,130,4,l);self.star(92,35,9,c=l)
  elif m=='oath':
   self.ring(64,64,36,c,3);self.poly([(31,42),(50,42),(65,63),(79,44),(97,46),(91,76),(76,93),(62,85),(48,93),(32,76)],c,l,3)
   self.line([(46,67),(62,56),(76,65),(62,81)],4,l)
  elif m in ('potion','flask'):
   if m=='potion':pts=[(54,27),(74,27),(74,44),(88,54),(94,72),(84,91),(64,99),(44,91),(34,72),(40,54),(54,44)]
   else:pts=[(54,29),(74,29),(74,55),(96,91),(84,100),(44,100),(32,91),(54,55)]
   self.poly(pts,d,l,3);self.poly([(41,69),(53,64),(70,70),(87,65),(84,89),(64,94),(45,89)],c,l,1)
   self.line([(54,26),(74,26)],7,c);self.ring(58,80,4,l,2);self.ring(72,73,3,l,2);self.line([(50,47),(44,59)],3,l)
  elif m=='cloud':
   for x,y,r in [(44,65,20),(68,48,22),(88,69,17),(66,77,24)]:self.ellipse((x-r,y-r,x+r,y+r),c,l,2)
   for x,y in [(41,94),(65,101),(91,92)]:self.diamond(x,y,6,l)
  elif m=='alchemy':
   self.ring(64,64,38,c,3);self.poly([polar(34,a) for a in (-90,30,150)],d,l,3);self.poly([polar(24,a) for a in (90,210,330)],c,l,2);self.ring(64,64,11,l,3);self.diamond(64,64,8)
  elif m=='rage':
   self.poly([(32,36),(50,41),(64,26),(78,41),(96,36),(92,81),(75,101),(53,101),(36,81)],d,l,3)
   self.poly([(38,53),(57,60),(51,70),(40,66)],c,l,1);self.poly([(90,53),(71,60),(77,70),(88,66)],c,l,1);self.poly([(49,82),(79,82),(74,93),(54,93)],l)
  elif m=='clock':
   self.ring(64,64,37,c,4);self.ring(64,64,30,l,2)
   for a in range(0,360,30):self.line([polar(25,a),polar(33,a)],2,l)
   self.line([(64,39),(64,65),(81,77)],5,l);self.ellipse((60,60,68,68),c)
  elif m=='fang':
   self.poly([(38,29),(67,39),(88,29),(91,51),(79,84),(65,103),(70,72),(60,55),(47,74),(42,95),(33,68),(28,43)],c,l,3)
   self.line([(39,41),(54,50),(47,74)],3,l)
  elif m=='mind':
   self.poly([(55,28),(74,28),(86,41),(88,57),(100,72),(88,78),(84,92),(64,92),(64,105),(39,105),(42,82),(30,67),(33,45),(43,33)],d,l,3)
   self.ring(59,53,18,c,3);self.star(59,53,12,c=l);self.line([(59,71),(59,86),(71,86)],3,l)
  elif m=='foot':
   self.poly([(42,92),(34,78),(45,59),(56,45),(65,37),(73,40),(75,52),(67,70),(80,80),(90,88),(84,98),(62,100)],c,l,3)
   for i in range(4):self.line([(22,45+i*11),(40-i*2,45+i*11)],3,l)
  else: # rune
   self.ring(64,64,36,c,3);self.ring(64,64,29,l,2)
   self.poly([polar(26,a) for a in (-90,-30,30,90,150,210)],d,l,2)
   self.star(64,64,25,c=c);self.diamond(64,64,14,l)
 def accent(self,a):
  # Small semantic seal in lower-right. Unlike text labels this remains legible at 48px.
  x,y=95,95
  self.ellipse((83,83,107,107),self.dark,self.light,1.5)
  if a in ('drop','blood','flame'):
   self.poly([(x,y-8),(x+5,y),(x+6,y+4),(x,y+8),(x-6,y+4),(x-5,y)],self.col,self.light,1)
  elif a in ('cross','shield','heart'):
   if a=='cross':self.line([(x,y-6),(x,y+6)],3);self.line([(x-6,y),(x+6,y)],3)
   elif a=='shield':self.poly([(x,y-7),(x+7,y-4),(x+6,y+3),(x,y+8),(x-6,y+3),(x-7,y-4)],self.col,self.light,1)
   else:self.poly([(x,y+7),(x-7,y-1),(x-5,y-6),(x,y-3),(x+5,y-6),(x+7,y-1)],self.light)
  elif a in ('crack','lightning','impact','quake'):
   self.line([(x+4,y-7),(x-4,y),(x+2,y),(x-3,y+7)],2.5)
  elif a in ('dagger','sword','needle'):
   self.line([(x-5,y+6),(x+5,y-6)],3);self.line([(x-6,y+1),(x,y+6)],2)
  elif a in ('clock','target','compass','orb'):
   self.ring(x,y,6,self.light,1.5);self.line([(x,y-4),(x,y),(x+3,y+2)],1.5)
  elif a in ('speed','ray','flag'):
   self.line([(x-7,y-4),(x+2,y-4),(x+7,y),(x+2,y+4),(x-7,y+4)],2)
  elif a in ('chain','vortex','pulse','rift'):
   self.arc((x-7,y-7,x+4,y+4),0,320,2);self.arc((x-4,y-4,x+7,y+7),0,320,2,self.col)
  elif a in ('moon','eye'):
   self.ellipse((x-6,y-6,x+6,y+6),self.col,self.light,1);self.ellipse((x-1,y-6,x+7,y+2),self.dark)
  elif a in ('crown','mountain','stone','crystal'):
   self.poly([(x-7,y+5),(x-5,y-5),(x,y),(x+5,y-5),(x+7,y+5)],self.col,self.light,1)
  else:self.star(x,y,7,c=self.light)
 def finish(self,kind):
  # Deep radial jewel background bounded by a circular original insignia.
  c=self.col
  bg=self.img
  px=bg.load()
  for y in range(N):
   for x in range(N):
    xx=x/S-64;yy=y/S-64;rr=math.hypot(xx,yy)
    if rr<=62:
     fall=max(0,1-rr/62)
     light=max(0,1-math.hypot(xx+15,yy+21)/80)
     rgb=mix((12,9,24),mul(c,.43),fall*.72+light*.20)
     px[x,y]=(*rgb,min(255,round((62-rr)*S*255)))
  dd=ImageDraw.Draw(bg)
  def e(r,color,w=1):dd.ellipse(tuple(round(v*S) for v in (64-r,64-r,64+r,64+r)),outline=color,width=round(w*S))
  e(59,(*mul(c,.55),255),2);e(54,(*mul(c,.30),255),1)
  for i in range(12):
   a=i*30;pts=self.coords([polar(55,a),polar(59,a)])
   dd.line(pts,fill=(*mul(c,.75),255),width=S)
  # Controlled unique particles, do not compete with the main symbol.
  for _ in range(20):
   a=self.rng.uniform(0,360);r=self.rng.uniform(38,52);x,y=polar(r,a);rr=self.rng.uniform(.45,1.25)
   dd.ellipse(tuple(round(v*S) for v in (x-rr,y-rr,x+rr,y+rr)),fill=(*mul(c,.7),self.rng.randint(80,160)))
  # Halo from the central motif, followed by crisp art.
  glow=self.mark.filter(ImageFilter.GaussianBlur(4*S))
  bg=Image.alpha_composite(bg,glow);bg=Image.alpha_composite(bg,self.mark)
  dr=ImageDraw.Draw(bg)
  if kind=='p':
   for x in (58,70):dr.polygon(self.coords([(x,113),(x+3,117),(x,121),(x-3,117)]),fill=(*c,255))
  elif kind=='u':
   dr.polygon(self.coords([polar(7,a,64,115) for a in range(-90,270,60)]),fill=(*self.light,255))
  else:dr.ellipse((61*S,113*S,67*S,119*S),fill=(*c,255))
  return bg.resize((128,128),Image.Resampling.LANCZOS)

def main():
 OUT.mkdir(parents=True,exist_ok=True)
 text=(SRC/'BattleSkills.kt').read_text()
 skills={id:(kind,name) for kind,id,name in re.findall(r'\b([apu])\("([a-z0-9_]+)","([^"]+)"',text)}
 assert len(skills)==108, len(skills)
 assert set(DATA)==set(skills)|{'awakening'}, (set(skills)-set(DATA),set(DATA)-set(skills))
 for id,(motif,palette,accent) in DATA.items():
  seed=int.from_bytes(hashlib.sha256(id.encode()).digest()[:8],'big')
  art=Art(PALETTES[palette],seed);art.draw(motif);art.accent(accent);art.finish(skills.get(id,('u',''))[0]).save(OUT/f'skill_{id}.png',optimize=True)
 code=['package com.example.sololeveling','','/** Original semantic icon for every skill, kept keyed by stable skill ID. */','internal fun skillIconResource(id:String):Int = when(id) {']
 for id in skills:code.append(f'    "{id}" -> R.drawable.skill_{id}')
 code+=['    else -> R.drawable.skill_awakening','}','']
 (OUT.parent/'SkillIcons.kt').write_text('\n'.join(code))
 print('Generated',len(DATA),'individual skill icons')
if __name__=='__main__':main()
