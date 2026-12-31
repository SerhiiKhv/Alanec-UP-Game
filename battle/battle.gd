class_name Battle
extends Node2D
## Постановка бою: показує кожен хід правил. Хто діє, мить удару, камера, світло й порядок шарів.
## Координати сцени Stage: 1300 × 600, підлога під героєм на висоті 532.

signal act_started(title: String, color: Color)
## amount 0: промах або лише підпис.
signal hurt(who: Figure, amount: int, where: Vector2, color: Color, note: String)
signal idle

const STEEL := Color(.62, .86, 1, 0)
const EMBER := Color(1, .46, .16, 0)
const SOUL := Color(.45, .92, 1, 0)
## Вогняні чаші на картині Колізею: x, y, розмір на аркуші завширшки 1300.
const BOWLS := [Vector3(59, 197, 34), Vector3(283, 234, 28), Vector3(470, 247, 22), Vector3(834, 247, 22), Vector3(1022, 234, 28), Vector3(1249, 198, 34)]
const LIGHTS := 5
## Розстановка за кількістю ворогів: x, y, розмір.
const SPOTS := [[], [Vector3(880, 534, 1.04)], [Vector3(800, 536, 1), Vector3(1085, 500, .95)], [Vector3(760, 542, .96), Vector3(948, 494, .86), Vector3(1140, 538, .95)],
	[Vector3(735, 543, .9), Vector3(890, 494, .8), Vector3(1040, 543, .9), Vector3(1195, 496, .81)], [Vector3(715, 547, .84), Vector3(842, 493, .74), Vector3(972, 547, .84), Vector3(1104, 494, .75), Vector3(1226, 547, .82)]]

static var spells := {"spear": FireSpear, "shards": IceShards, "spark": SparkBolt, "meteor": Meteor, "orbs": Orbs, "nova": Nova, "blessing": Blessing, "ward": Blessing, "bolt": FoeBolt}

@onready var stage: Node2D = %Stage
@onready var backdrop: Sprite2D = %Backdrop
@onready var hero: Hero = %Hero
@onready var camera: Camera2D = %Camera
@onready var _caster: ShadowCaster = %ShadowCaster
@onready var _finish: ShaderMaterial = (%Finish as CanvasItem).material
@onready var _line: Node2D = %Fighters

var magic := Magic.new()
## Стан, який зараз видно. Після кожного ходу збігається з правилами.
var fight := {}
var foes: Array[Foe] = []
var vital := {}
var cue := {}
## Кого накриває нинішня дія; перший — головна ціль.
var marks: Array[Foe] = []
var target: Foe
var by: Foe
var act := ""
var act_time := 0.0
var spell: Spell
var time := 0.0
var speed := 1.0

var freeze := 0.0
var slow := 1.0
var shake := 0.0
var dim := 0.0
var redden := 0.0
var white := 0.0

var _look := Vector3(650, 300, 1)
var _want := Vector3(650, 300, 1)
var _lamps: Array[Dictionary] = []
var _lights: Array[PointLight2D] = []
var _groups: Dictionary[String, FxGroup] = {}
var _planted := [true, true]
var _golem_up := {}
var _trail: Array[Dictionary] = []
var _strike := {}
var _clock := 0.0
var _given := {}
var _struck := false
var _next := {}
var _torches := true
var _living := LivingArt.new()
var _air := Color.WHITE


func _ready() -> void:
	for n: String in ["Torches", "Ground", "Contact", "SpikesBack", "SpikesFront", "Front"]:
		_groups[n] = get_node("%" + n)
	backdrop.add_sibling(_living)
	var glow := GradientTexture2D.new()
	glow.fill = GradientTexture2D.FILL_RADIAL
	glow.fill_from = Vector2(.5, .5)
	glow.fill_to = Vector2(1, .5)
	glow.width = 128
	glow.height = 128
	glow.gradient = Gradient.new()
	glow.gradient.offsets = PackedFloat32Array([0, .2, .4, .6, .8, 1])
	var tones := PackedColorArray()
	for u: float in [0, .2, .4, .6, .8, 1]:
		tones.append(Color.WHITE * pow(1 - u, 2))
	glow.gradient.colors = tones
	for i in LIGHTS:
		var l := PointLight2D.new()
		l.texture = glow
		l.enabled = false
		stage.add_child(l)
		_lights.append(l)
	if Game.world.w.fight:
		enter(Game.world.w.fight)
	step(0.016)
	show_frame()
	idle.emit()


func _process(delta: float) -> void:
	step(minf(delta, 0.05) * speed)
	show_frame()


# ---------------------------------------------------------------- склад бою

func enter(f: Dictionary) -> void:
	fight = f
	_scene(f)
	_line_up(f)
	sync()


func _scene(f: Dictionary) -> void:
	var s := BattleScenes.of(f)
	var art := Places.art("cinema_" + String(s[0]))
	backdrop.texture = Ui.tex(art)
	_air = s[1]
	_torches = s[0] == "coliseum"
	var k := 1430.0 / backdrop.texture.get_width()
	backdrop.scale = Vector2(k, k)
	backdrop.position = Vector2(-65, -52 if _torches else -78)
	_living.fit(art, backdrop.texture.get_size(), backdrop.position, k)


func _line_up(f: Dictionary) -> void:
	for m in foes:
		m.queue_free()
	foes.clear()
	var units := Duel.foes(f)
	var shape: Material = hero.material
	var places := _places(units)
	for i in units.size():
		var u: Dictionary = units[i]
		var m: Foe = Golem.new() if u.role == "TANK" else Shade.new() if u.role == "GRUNT" else Posed.new(u.role)
		m.id = u.id
		m.role = u.role
		var spot := places[i]
		m.settle_at(Vector2(spot.x, spot.y - (0 if u.role != "GRUNT" else 4)), spot.z)
		var paint_ := (shape as ShaderMaterial).duplicate() as ShaderMaterial
		if m is Posed:
			paint_.set_shader_parameter(&"surface", (m as Posed).surface())
		else:
			m.paint = preload("res://battle/art/mobs.webp")
			paint_.set_shader_parameter(&"surface", preload("res://battle/art/mobs_n.webp"))
		m.material = paint_
		m.texture_filter = CanvasItem.TEXTURE_FILTER_LINEAR_WITH_MIPMAPS
		if m is Golem:
			(m as Golem).chunk_landed.connect(func(at: Vector2) -> void: magic.dust(at, 3))
			_golem_up[m] = [false, false]
		_line.add_child(m)
		foes.append(m)
		if u.hp <= 0:
			m.dead = Foe.GONE + 1
	var all: Array[Figure] = [hero]
	all.append_array(foes)
	_caster.fighters = all


## Велетні стають позаду, щоб нікого не затуляти.
static func _places(units: Array) -> Array[Vector3]:
	var free: Array = SPOTS[mini(units.size(), 5)].duplicate()
	var out: Array[Vector3] = []
	out.resize(units.size())
	for big: bool in [true, false]:
		for i in units.size():
			if (units[i].role in ["BOSS", "TANK"]) != big or free.is_empty():
				continue
			var k := 0
			for j in free.size():
				if big and free[j].y < free[k].y:
					k = j
			out[i] = free.pop_at(k)
	return out


func figure(id: String) -> Figure:
	if id == "hero":
		return hero
	for m in foes:
		if m.id == id:
			return m
	return null


## Видимі числа й тривалі стани беруться з правил.
func sync() -> void:
	vital.clear()
	for u: Dictionary in fight.units:
		vital[u.id] = {"hp": u.hp, "most": u.maxHp, "shield": u.shield}
		var m := figure(u.id) as Foe
		if m:
			m.frozen = u.hp > 0 and Duel.has(u, "FREEZE")
			m.stunned = u.hp > 0 and Duel.has(u, "STUN")
			m.charging = Duel.charging(u)
			if u.hp <= 0 and m.alive():
				m.die()


# ---------------------------------------------------------------- дії

func busy() -> bool:
	return not act.is_empty() or hero.playing()


## Хід правил {before, after, action, hits, target, enemy}.
func show_turn(turn: Dictionary) -> void:
	present(Cue.of(turn), turn.after)


func present(c: Dictionary, after: Dictionary) -> void:
	cue = c
	_next = after
	_given.clear()
	_struck = false
	act_time = 0
	spell = null
	marks.clear()
	by = figure(c.source) as Foe
	for id: String in c.targets:
		var m := figure(id) as Foe
		if m:
			marks.append(m)
	target = marks[0] if marks else foes[0] if foes else null
	act = c.show
	act_started.emit(c.title, Color(Color(c.tint).lerp(Color.WHITE, .5), 1))
	if act == "slash":
		var step_ := 0.0 if target is Golem else 74.0
		hero.play("slash", (target.home.x + step_ - hero.rig.home.x) / hero.rig.scale - HeroClips.DATA.slash.reach)
	elif spells.has(act):
		spell = spells[act].new()
		spell.b = self
		spell.tint = c.tint
		if act == "ward":
			spell.clip = "guard"
		if spell.clip:
			hero.play(spell.clip, 0.0)
		if act == "bolt":
			by.act("cast")
		sound("magic")
	elif by:
		by.act({"strike": "strike", "mend": "mend", "brace": "brace", "charge": "cast"}[act])


## Чи влучить дія в цього бійця.
func lands(f: Figure) -> bool:
	return not cue.loss.get(id_of(f), {}).get("miss", false)


static func id_of(f: Figure) -> String:
	return (f as Foe).id if f is Foe else "hero"


## Частка всієї шкоди дії для цієї цілі. Сума часток дає рівно те, що порахували правила.
func strike(f: Figure, share: float, color: Color) -> void:
	var id := id_of(f)
	var loss: Dictionary = cue.loss.get(id, {})
	if loss.is_empty():
		return
	var at: Vector2 = f.center()
	var tone := Color(color.lerp(Color.WHITE, .42), 1)
	var was: float = _given.get(id, 0.0)
	if loss.miss:
		if was == 0:
			_given[id] = 1.0
			hurt.emit(f, 0, at, Color(.82, .9, 1), "Ухилення")
			if f is Foe:
				(f as Foe).act("dodge")
			else:
				hero.play("dodge")
		return
	var now := minf(1, was + share)
	_given[id] = now
	var shield := roundi(loss.shield * now) - roundi(loss.shield * was)
	var hp := roundi(loss.hp * now) - roundi(loss.hp * was)
	vital[id].shield = maxi(0, vital[id].shield - shield)
	vital[id].hp = maxi(0, vital[id].hp - hp)
	var note: String = "\n".join(loss.notes) if was == 0 else ""
	if hp > 0:
		hurt.emit(f, hp, at, Color(1, .84, .35) if loss.crit else tone, note)
	elif shield > 0:
		hurt.emit(f, 0, at, Color(.6, .85, 1), "Щит −%d" % shield + ("\n" + note if note else ""))
	elif note:
		hurt.emit(f, 0, at, tone, note)
	if vital[id].hp == 0 and now >= .999 and f is Foe and (f as Foe).alive():
		slay(f as Foe)


func slay(m: Foe) -> void:
	m.die()
	var c := m.center()
	shake = maxf(shake, .7)
	magic.ring(Vector2(m.at.x, m.at.y), 220, Color(m.tone, 0), .5, .22)
	if m is Golem:
		sound("impact")
		return
	magic.smoke(c + Vector2(0, 40), 16, Color(.26, .18, .40), Vector2(70, 110), .5, 34, 120, 1.8, 70, 130)
	for i in 24:
		magic.ember(c + Vector2(randf_range(-80, 80), randf_range(-90, 150)), Vector2(randf_range(-60, 60), -randf_range(40, 150)), randf_range(1.2, 3.4), randf_range(.5, 1.6), Color(m.tone, 0))


func focus(at: Vector2, zoom: float) -> void:
	_want = Vector3(at.x, at.y, zoom)


func light(at: Vector2, height: float, radius: float, color: Color, power: float) -> void:
	if power > .02:
		_lamps.append({"at": at, "z": height, "r": radius, "c": color, "p": power})


func sound(name: String) -> void:
	var player := get_node_or_null("Audio/" + name) as AudioStreamPlayer
	if player:
		player.pitch_scale = randf_range(.94, 1.06)
		player.play()


# ---------------------------------------------------------------- влучання

func fire_hit(m: Foe, at: Vector2) -> void:
	var g := m.at.y
	if lands(m):
		m.act("hurt")
		m.burn = 1.15
		m.flash = .34
		m.spark = Color(1, .80, .52)
		freeze = .09
	shake = maxf(shake, 1.15)
	white = .26
	sound("impact")
	magic.burst(at, 165, "fire", .78)
	magic.burst(at + Vector2(-26, 40), 110, "fire", .6)
	magic.pulse(at, 430, Magic.HOT, 3, .75, 90)
	magic.wave(at, 1, .5)
	magic.ring(at, 200, Color(1, .75, .4, 0), .32)
	magic.sparks(at, 46, Magic.HOT, 860, 1, 4, g + 6)
	magic.chips(at, 14, Magic.Kind.ROCK, 620, 10, g + 4)
	magic.smoke(at - Vector2(0, 10), 12, Color(.17, .11, .11), Vector2(60, 50), .55, 36, 120, 1.6, 90, 150)
	magic.decal("scorch", Vector2(m.at.x, g + 2), 150, 2.6)
	magic.ring(Vector2(m.at.x, g), 260, Color(1, .55, .2, 0), .45, .22)


func ice_hit(m: Foe, at: Vector2) -> void:
	if lands(m):
		m.frost = minf(1.25, m.frost + .62)
		m.hold = .95
		if not m.playing() or m.t > .2:
			m.act("hurt")
		m.flash = .24
		m.spark = Color(.80, .94, 1)
		magic.freeze(m, m.home.y / 534 * (1.0 if m is Golem else .8))
	freeze = .03
	shake = maxf(shake, .5)
	sound("armor")
	magic.pulse(at, 300, Magic.COLD, 2.3, .3)
	magic.ring(at, 96, Color(.6, .9, 1, 0), .26)
	magic.sparks(at, 14, Magic.COLD, 560, .7, 3.2, m.at.y + 4, -PI / 2, TAU, 700)
	magic.chips(at, 7, Magic.Kind.ICE, 480, 9, m.at.y + 4)
	magic.smoke(at, 5, Color(.72, .90, 1), Vector2(26, 24), .34, 20, 70, .9)
	magic.burst(at, 70, "ice", .42)
	magic.ring(m.at, 160, Magic.COLD, .4, .22)


## Спалах будь-якої стихії.
func magic_hit(m: Figure, at: Vector2, tint: Color, ramp: String, power := 1.0) -> void:
	var g := m.ground
	if m is Foe and lands(m):
		(m as Foe).act("hurt")
		(m as Foe).flash = .3 * power
		(m as Foe).spark = Color(tint.lerp(Color.WHITE, .5), 1)
	freeze = maxf(freeze, .05 * power)
	shake = maxf(shake, .65 * power)
	white = maxf(white, .12 * power)
	sound("impact")
	magic.burst(at, 130 * power, ramp, .7)
	magic.burst(at + Vector2(-20, 34), 86 * power, ramp, .55)
	magic.pulse(at, 380 * power, tint, 2.5, .55, 90)
	magic.wave(at, .7 * power, .45)
	magic.ring(at, 170 * power, tint, .32)
	magic.ring(Vector2(m.center().x, g), 230 * power, tint, .45, .22)
	magic.sparks(at, int(32 * power), tint, 760, .9, 3.6, g + 6)
	magic.smoke(at, 7, Color(tint.r * .2, tint.g * .16, tint.b * .22), Vector2(50, 44), .45, 34, 110, 1.4, 70, 120)


## Клинок героя.
func _steel(m: Foe) -> void:
	var at := m.center() + Vector2(-46 if m is Golem else -22, 14)
	var g := m.at.y
	var tint: Color = cue.tint
	freeze = .13 if cue.heavy else .095
	shake = maxf(shake, 1.1 if cue.heavy else .75)
	white = .2 if cue.heavy else .10
	if lands(m):
		m.act("hurt")
		m.flash = .36
		m.spark = Color(1, .90, .74)
	strike(m, 1, tint)
	sound("blade")
	magic.pulse(at, 240, tint, 1.7, .26, 60)
	magic.ring(at, 104, Color(.8, .62, .36, 0), .22)
	magic.sparks(at, 44, tint, 1050, .75, 3.4, g + 6, .5, 2.1)
	if m is Golem:
		magic.chips(at, 12, Magic.Kind.ROCK, 480, 9, g + 4)
	magic.smoke(at, 5, Color(.50, .42, .42), Vector2(20, 26), .38, 18, 66, .8)
	if cue.heavy:
		magic.wave(at, .9, .5)
		magic.ring(Vector2(m.at.x, g), 260, tint, .5, .22)
	_strike = {"age": 0.0, "at": at, "c": Color(1, .80, .48, 0)}
	for other in marks:
		if other != m:
			magic_hit(other, other.center(), tint, cue.ramp, .45)
			strike(other, 1, tint)


## Удар ворога зброєю.
func _hero_hit(m: Foe) -> void:
	var big: bool = cue.heavy or m is Golem
	var y := hero.rig.home.y
	var at := (m as Golem).fist[0] + Vector2(14, 0) if m is Golem else hero.center() + Vector2(16, -6)
	var tint := Color(m.tone, 0)
	freeze = .11 if big else .07
	shake = maxf(shake, 1.35 if big else .6)
	white = .14 if big else .07
	strike(hero, 1, tint)
	if not lands(hero):
		freeze = 0
		return
	hero.play("hurtBig" if big else "hurtSmall")
	sound("impact" if big else "blade")
	magic.pulse(at, 300 if big else 230, tint, 1.6, .32, 70)
	magic.ring(at, 140 if big else 96, tint, .26)
	magic.sparks(at, 34 if big else 26, tint, 820, .7, 3.2, y + 8, PI, 2.5)
	magic.smoke(at, 6, Color(.24, .18, .28), Vector2(30, 40), .4, 34, 90, .9)
	if big:
		magic.wave(at, .9, .5)
		magic.ring(Vector2(at.x + 20, y), 330, tint, .5, .2)
		magic.chips(Vector2(at.x + 10, y - 16), 14, Magic.Kind.ROCK, 600, 11, y + 8)
		for i in 18:
			magic.dust(Vector2(at.x + 20 + randf_range(-60, 60), y + randf_range(-4, 8)), 1, 1 if i % 2 else -1)
	if m is Golem:
		magic.cracks(Vector2(at.x + 40, y), 190)
	_strike = {"age": 0.0, "at": at, "c": tint}


## Лікування, щит чи накопичення сили ворога.
func _foe_aid(m: Foe) -> void:
	var tint: Color = cue.tint
	var c := m.center()
	for x in foes:
		if act == "mend" and x.alive() and cue.loss.get(x.id, {}).get("hp", 0) < 0:
			c = x.center()
			hurt.emit(x, cue.loss[x.id].hp, c, Color(.5, 1, .7), "")
	sound("magic")
	magic.pulse(c, 320, tint, 1.8, .6)
	magic.ring(c, 150, tint, .5)
	magic.ring(Vector2(c.x, m.at.y), 220, tint, .6, .22)
	for i in 26:
		magic.ember(c + Vector2(randf_range(-80, 80), randf_range(-60, 150)), Vector2(0, -randf_range(40, 170)), randf_range(1.4, 3.4), randf_range(.5, 1.2), tint)


# ---------------------------------------------------------------- час

## Мить удару завжди потрапляє рівно в кадр, хоч би яка була частота.
func _until(t: float, hit: float, d: float) -> float:
	return hit - t + .0001 if t < hit and t + d >= hit else -1.0


func step(dt: float) -> void:
	_clock += dt
	shake = maxf(0, shake - dt * 2.5)
	white *= exp(-dt * 11)
	slow += (1 - slow) * (1 - exp(-dt * 2.4))
	_look += (_want - _look) * Vector3(1 - exp(-dt * 4.4), 1 - exp(-dt * 4.4), 1 - exp(-dt * 5))
	if not _strike.is_empty():
		_strike.age += dt
		if _strike.age > .26:
			_strike = {}
	# Під час зупинки кадру завмирають лише бійці, іскри ще трохи летять.
	if freeze > 0:
		freeze -= dt
		magic.step(dt * .22)
		return
	var d := dt * slow
	var event := Callable()
	var cut := -1.0
	if act == "slash" and hero.clip_name == "slash":
		cut = _until(hero.t, HeroClips.DATA.slash.hit, d)
		event = _steel.bind(target)
	elif by and by.playing() and not _struck and act != "bolt":
		cut = _until(by.t, by.beat(), d * (.04 if by.hold > 0 else 1.0))
		event = _hero_hit.bind(by) if act == "strike" else _foe_aid.bind(by)
	if cut >= 0:
		d = cut
		_struck = true
	time += d
	_living.step(d)
	_lamps.clear()
	_want = Vector3(650, 300, 1)
	if spell == null:
		dim *= exp(-d * 4)
		redden *= exp(-d * 4)
	hero.step(d)
	for m in foes:
		m.step(d, hero.rig.home)
	if cut >= 0:
		event.call()
	if not act.is_empty():
		act_time += d
		_direct(d)
	_footfalls()
	_remember_blades()
	_afterglow(d)
	magic.step(d)


## Камера й кінець дії.
func _direct(d: float) -> void:
	var t := act_time
	if spell:
		spell.step(t, d)
		if t >= spell.length and not hero.playing() and (by == null or not by.playing()):
			_end()
		return
	match act:
		"slash":
			focus(Vector2(clampf(hero.to_stage(hero.pose.pelvis).x + 150, 470, 900), 322), 1.075 if t < 1.15 else 1.02)
			if not hero.playing():
				_end()
		"strike":
			var hit := by.beat() if by.playing() else 0.0
			focus(Vector2(lerpf(by.home.x - 130, 450, smoothstep(hit * .35, hit, t)) if t < hit + .55 else 600.0, 323), 1.07 if t < hit + .45 else 1.0)
			if not by.playing() and not hero.playing():
				_end()
		_:
			focus(Vector2(by.home.x - 90 if by else 650.0, 318), 1.06)
			if by == null or not by.playing():
				_end()


func _end() -> void:
	act = ""
	spell = null
	if not _next.is_empty():
		for id: String in cue.loss:
			var f := figure(id)
			if f and _given.get(id, 0.0) < 1 and (cue.loss[id].hp > 0 or cue.loss[id].miss):
				strike(f, 1, cue.tint)
		if _next.wave != fight.wave:
			for m in foes:
				if m.alive():
					slay(m)
			fight = _next
			_next = {}
			idle.emit()
			return
		fight = _next
		_next = {}
		sync()
	idle.emit()


## Пил з-під ноги саме в мить, коли вона стає на підлогу.
func _footfalls() -> void:
	var feet := [hero.pose.foot_n, hero.pose.foot_f]
	var run := hero.clip_name in ["slash", "hurtBig"]
	for i in 2:
		var f: HeroPose.Foot = feet[i]
		if not _planted[i] and not f.moving:
			magic.dust(hero.to_stage(Vector2(f.x + (16 if i else -4), 0)) + Vector2(0, 2), 6 if run else 3)
			if run:
				shake = maxf(shake, .22)
		_planted[i] = not f.moving
	for m: Golem in _golem_up:
		if not is_instance_valid(m) or not m.alive():
			continue
		for i in 2:
			var up := m.ch(["footLy", "footRy"][i]) < -3
			if _golem_up[m][i] and not up:
				magic.dust(m.at + Vector2(55 if i else -75, 2), 6)
				shake = maxf(shake, .4)
			_golem_up[m][i] = up


func _remember_blades() -> void:
	if by and by.attacking:
		if by is Golem and by.t > .84 and by.t < 1.10:
			_trail.append({"a": (by as Golem).fist[0], "b": (by as Golem).fist[1], "t": time, "c": Color(.85, .42, .15, 0)})
		elif by is Shade and by.t > .68 and by.t < .98:
			_trail.append({"a": (by as Shade).blade[0], "b": (by as Shade).blade[1], "t": time, "c": Color(.30, .80, .90, 0)})
		elif by is Posed and by.t > .66 and by.t < .86:
			var e := (by as Posed).edge((by.t - .66) / .16)
			_trail.append({"a": e[0], "b": e[1], "t": time, "c": Color(by.tone * .85, 0)})
	_trail = _trail.filter(func(q: Dictionary) -> bool: return time - q.t < .15)


## Стани, що тривають, і рідкі іскри над ареною.
func _afterglow(d: float) -> void:
	for m in foes:
		if m.gone():
			continue
		var c := m.center()
		if m.burn > 0:
			if randf() < d * 30 * m.burn:
				magic.flame(c + Vector2(randf_range(-80, 80), randf_range(-70, 150)), randf_range(30, 58), "torch", randf_range(.42, .66), 2, 40)
				magic.ember(c + Vector2(randf_range(-90, 90), randf_range(-90, 140)), Vector2(randf_range(-30, 30), -randf_range(60, 170)), randf_range(1.2, 3), randf_range(.4, .9))
			light(c + Vector2(-30, 40), 80, 230, Magic.HOT, m.burn * (1 + .3 * sin(time * 37)))
		if m.charging and m.alive():
			var tint := Color(m.tone, 0)
			light(c, 80, 240, tint, .9 + .35 * sin(time * 11))
			if randf() < d * 46:
				magic.gather(c + Vector2(0, -30), randf_range(90, 190), randf_range(1.6, 3.8), tint)
		var u := Duel.unit(fight, m.id)
		if u and m.alive():
			for e: Dictionary in u.effects:
				var tone: Color = {"BURN": Magic.HOT, "POISON": Color(.55, .95, .2, 0), "BLEED": Color(1, .2, .25, 0), "SILENCE": Color(.7, .4, 1, 0), "STUN": Magic.GOLD, "BREACH": Color(.5, .85, 1, 0)}.get(e.type, Color.TRANSPARENT)
				if tone.r + tone.g + tone.b > 0 and randf() < d * 9:
					magic.ember(c + Vector2(randf_range(-60, 60), randf_range(-120, 130)), Vector2(randf_range(-10, 10), randf_range(20, 70) if e.type == "BLEED" else -randf_range(30, 90)), randf_range(1.4, 3), randf_range(.5, 1.1), tone)
	if randf() < d * 6:
		magic.ember(Vector2(randf() * 1300, randf_range(432, 612)), Vector2(randf_range(-16, 16), -randf_range(22, 62)), randf_range(1, 2), randf_range(3, 6), Color(_air.r, _air.g * .75, _air.b * .5, 0) if _air.r > _air.b else Color(_air * .8, 0))


# ---------------------------------------------------------------- показ

func show_frame() -> void:
	hero.refresh()
	for m in foes:
		m.refresh()
	_caster.queue_redraw()
	_order()
	_show_lights()
	var figures := clampf(1 - dim * .8, .3, 1)
	var shine := Color(figures, figures, figures) * Color.WHITE.lerp(_air, .3)
	hero.look(&"ambient", shine)
	hero.look(&"tint", Color(1.16, 1.13, 1.12))
	for m in foes:
		m.look(&"ambient", shine)
		m.apply_look()
	var dark := clampf(1 - dim * 1.35, .2, 1)
	_living.dimmed = dark
	var back := backdrop.material as ShaderMaterial
	back.set_shader_parameter(&"ambient", Color(dark * .80, dark * .74, dark * .84) if _torches else Color(dark, dark, dark) * .84)
	back.set_shader_parameter(&"glow", .08 + .04 * sin(time * 7.3))
	_show_effects()
	_show_camera()


## Ближчі до глядача стоять попереду, а той, хто діє, попереду за всіх.
func _order() -> void:
	var line := _caster.fighters.duplicate()
	line.sort_custom(func(a: Figure, b: Figure) -> bool: return _rank(a) < _rank(b))
	for i in line.size():
		_line.move_child(line[i], i)


func _rank(f: Figure) -> float:
	var front := (f == by and act == "strike") or (f == hero and by == null)
	return (f as Foe).home.y + (100 if front else 0) if f is Foe else 532.5 + (50 if front else 0)


func _show_lights() -> void:
	var all := _lamps.duplicate()
	for q in magic.pulses:
		var u := 1 - q.age / q.life
		all.append({"at": q.at, "z": q.height, "r": q.radius, "c": q.color, "p": q.power * u * u})
	for q in magic.bolts:
		all.append({"at": q.to, "z": 70.0, "r": 190.0, "c": q.color, "p": 1.5 * randf() + .5})
	all.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return a.p * a.r > b.p * b.r)
	for i in LIGHTS:
		var l := _lights[i]
		l.enabled = i < all.size()
		if l.enabled:
			var q: Dictionary = all[i]
			l.position = q.at
			l.height = q.z
			l.color = Color(q.c, 1)
			l.energy = q.p
			l.texture_scale = q.r * 2.3 / 64.0


func _show_effects() -> void:
	FxGroup.tick(time)
	for g: FxGroup in _groups.values():
		g.begin()
	var k := backdrop.scale.x * backdrop.texture.get_width() / 1300.0
	for i in BOWLS.size() if _torches else 0:
		var b: Vector3 = BOWLS[i]
		var at := Vector2(b.x, b.y) * k + backdrop.position
		_groups.Torches.flame("torch", 2, at - Vector2(0, b.z * .55 * k - 3), Vector2(b.z * .98, b.z * 1.02) * k, 0, 0, i * 1.7 + .3, .72)
		_groups.Torches.light("dot").on_floor(at - Vector2(0, 6), b.z * 3.2 * k, 0, Color(.34, .15, .04, 0), 1)
	magic.draw_ground(_groups.Ground)
	if spell:
		spell.under(act_time, _groups.Ground)
	_contact(_groups.Contact)
	magic.draw_spikes(_groups.SpikesBack, false)
	magic.draw_spikes(_groups.SpikesFront, true)
	var front := _groups.Front
	_sword_trail(front)
	_foe_trail(front)
	if spell:
		spell.over(act_time, front)
	magic.draw_front(front)
	if not _strike.is_empty():
		var u: float = _strike.age / .26
		var a := pow(1 - u, 1.6)
		var r := 138 * (1 - u * .4)
		front.light("star").quad(_strike.at, Vector2(r, r), .5, Magic._light(_strike.c, a))
		front.light("star").quad(_strike.at, Vector2(r, r) * .5, 1.285, Magic._light(Color.WHITE, a * .8))
	for g: FxGroup in _groups.values():
		g.finish()


## Щільна тінь просто під опорою: зникає, коли нога в повітрі.
func _contact(g: FxGroup) -> void:
	var spot := func(at: Vector2, r: float, a: float) -> void:
		g.solid("shadow").on_floor(at, r, 0, Color(1, 1, 1, a), .21)
	var feet := [hero.pose.foot_n, hero.pose.foot_f]
	for i in 2:
		var f: HeroPose.Foot = feet[i]
		spot.call(hero.to_stage(Vector2(f.x + (16 if i else -4), 0)) + Vector2(0, 1), 46 + f.lift * .25, Calc.clamp01(1 - f.lift / 70) * .85)
	spot.call(hero.to_stage(Vector2(hero.pose.advance, 0)), 120, .42)
	for m in foes:
		if m.gone():
			continue
		var left := 1.0 if m.alive() else Calc.clamp01(1 - m.dead / Foe.GONE)
		var k := m.home.y / 534 * (m.size / .585 if m is Golem else 1.0)
		if m is Golem:
			spot.call(m.at + Vector2(-78, 3) * k, 92 * k, .75 * left)
			spot.call(m.at + Vector2(62, 1) * k, 88 * k, .75 * left)
			spot.call(m.at, 200 * k, .4 * left)
		elif m is Shade:
			spot.call(m.at + Vector2(6, 3), 120, .5 * (m as Shade).alpha * left)
		else:
			spot.call(m.at + Vector2(0, 2), 130, .7 * left)


## Слід меча рахується з самого кліпу: 20 проміжних положень, тому дуга завжди гладенька.
func _sword_trail(g: FxGroup) -> void:
	var c := hero.clip()
	if not c.has("swing") or hero.t < c.swing[0] or hero.t > c.swing[1]:
		return
	const GAP := .0062
	var inner := PackedVector2Array()
	var outer := PackedVector2Array()
	var age := PackedFloat32Array()
	for i in 21:
		var t := hero.t - i * GAP
		if t < c.swing[0] - .02:
			break
		var p := hero.rig.solve(t, hero.time - i * GAP, hero.calm)
		outer.append(p.root * p.tip)
		inner.append(p.root * p.mid)
		age.append(1 - i / 20.0)
	if outer.size() < 3:
		return
	var v := maxf(outer[0].distance_to(outer[1]), outer[1].distance_to(outer[2]) * .8) / GAP
	var k := Calc.clamp01((v - 1050) / 1900)
	if k > 0:
		g.ribbon("edge").edge(inner, outer, age, Magic._light(Magic.VOLT if act == "spark" else Magic.HOT if act == "meteor" else STEEL if cue.is_empty() or cue.tint == Magic.GOLD else cue.tint, k))


func _foe_trail(g: FxGroup) -> void:
	var n := _trail.size()
	if n < 3:
		return
	var inner := PackedVector2Array()
	var outer := PackedVector2Array()
	var age := PackedFloat32Array()
	for i in n - 1:
		var q := [_trail[maxi(0, i - 1)], _trail[i], _trail[i + 1], _trail[mini(n - 1, i + 2)]]
		for j in 4:
			var u := j / 4.0
			outer.append((q[1].a as Vector2).cubic_interpolate(q[2].a, q[0].a, q[3].a, u))
			inner.append((q[1].b as Vector2).cubic_interpolate(q[2].b, q[0].b, q[3].b, u))
			age.append(1 - Calc.clamp01((time - lerpf(q[1].t, q[2].t, u)) / .15))
	g.ribbon("edge").edge(inner, outer, age, _trail[0].c)


func _show_camera() -> void:
	var s := shake * shake
	var z := _look.z * (1 + .012 * s)
	camera.zoom = Vector2(z, z)
	var half := Vector2(650, 300) / z
	var at := stage.transform * Vector2(_look.x, _look.y)
	camera.position = at.clamp(half, Vector2(1300, 600) - half) + Vector2(
			(sin(_clock * 71) + .6 * sin(_clock * 113 + 1)) * 6 * s,
			(sin(_clock * 89 + 2) + .6 * sin(_clock * 131)) * 5 * s)
	camera.force_update_scroll()
	var rings: Array[Vector4] = [Vector4.ZERO, Vector4.ZERO]
	var last := magic.waves.slice(-2)
	for i in last.size():
		var u: float = last[i].age / last[i].life
		var p := on_screen(last[i].at) / Vector2(1300, 600)
		rings[i] = Vector4(p.x, p.y, .05 + .62 * last[i].power * Calc.ease_out(u), .030 * last[i].power * pow(1 - u, 1.6))
	_finish.set_shader_parameter(&"ring_a", rings[0])
	_finish.set_shader_parameter(&"ring_b", rings[1])
	_finish.set_shader_parameter(&"red", redden)
	_finish.set_shader_parameter(&"wash", Vector3(.22, .18, .13) * white)


## Точка сцени -> точка екрана 1300 × 600.
func on_screen(p: Vector2) -> Vector2:
	return (stage.transform * p - camera.position) * camera.zoom + Vector2(650, 300)
