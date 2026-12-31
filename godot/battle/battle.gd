class_name Battle
extends Node2D
## Постановка бою: хто діє, мить удару, камера, світло й порядок шарів.
## Координати сцени Stage: 1300 × 600, підлога під героєм на висоті 532.

signal act_started(title: String, color: Color)
signal hurt(who: Figure, amount: int, where: Vector2, color: Color, note: String)
signal idle

const MAX_HP := {"hero": 200, "golem": 150, "shade": 80}
const STEEL := Color(.62, .86, 1, 0)
const EMBER := Color(1, .46, .16, 0)
const SOUL := Color(.45, .92, 1, 0)
## Вогняні чаші на картині арени: x, y, розмір на аркуші завширшки 1300.
const BOWLS := [Vector3(59, 197, 34), Vector3(283, 234, 28), Vector3(470, 247, 22), Vector3(834, 247, 22), Vector3(1022, 234, 28), Vector3(1249, 198, 34)]
const LIGHTS := 5

static var spells := {"spear": FireSpear, "shards": IceShards, "spark": SparkBolt, "meteor": Meteor}

@onready var stage: Node2D = %Stage
@onready var backdrop: Sprite2D = %Backdrop
@onready var hero: Hero = %Hero
@onready var golem: Golem = %Golem
@onready var shade: Shade = %Shade
@onready var camera: Camera2D = %Camera
@onready var _caster: ShadowCaster = %ShadowCaster
@onready var _finish: ShaderMaterial = (%Finish as CanvasItem).material

var magic := Magic.new()
var hp := MAX_HP.duplicate()
var act := ""
var act_time := 0.0
var spell: Spell
var time := 0.0
var speed := 1.0
var bones := false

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
var _golem_up := [false, false]
var _trail: Array[Dictionary] = []
var _strike := {}
var _joy := false
var _clock := 0.0


func _ready() -> void:
	for n: String in ["Torches", "Ground", "Contact", "SpikesBack", "SpikesFront", "Front"]:
		_groups[n] = get_node("%" + n)
	golem.chunk_landed.connect(func(at: Vector2) -> void: magic.dust(at, 3))
	_caster.fighters = [hero, golem, shade]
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
	step(0.016)
	show_frame()


func _process(delta: float) -> void:
	step(minf(delta, 0.05) * speed)
	show_frame()


# ---------------------------------------------------------------- дії

func busy() -> bool:
	return not act.is_empty() or not golem.alive() or not shade.alive() or hero.playing()


## name: slash, spear, shards, spark, meteor, golem, shade, win
func perform(name: String) -> bool:
	if busy():
		return false
	_refill(name)
	act = name
	act_time = 0
	spell = null
	_joy = false
	var reach: float = (golem.home.x - hero.rig.home.x) / hero.rig.scale - HeroClips.DATA.slash.reach
	if spells.has(name):
		spell = spells[name].new()
		spell.b = self
		hero.play(spell.clip, reach)
		act_started.emit(spell.title, Color(spell.tint.lerp(Color.WHITE, .45), 1))
		sound("magic")
	else:
		var cream := Color(1, .886, .643)
		match name:
			"slash":
				hero.play("slash", reach)
				act_started.emit("Удар клинком", cream)
			"golem":
				golem.play("golemHit", true)
				act_started.emit("Кам’яний молот", cream)
			"shade":
				shade.play("shadeHit", true)
				act_started.emit("Удар із тіні", cream)
			"win":
				slay()
				shake = 0.7
				hero.play("cheer", reach)
				act_started.emit("Перемога", cream)
	return true


## Поки немає справжніх правил бою, здоров'я поповнюється, щоб показ не обривався.
func _refill(name: String) -> void:
	if hp.hero <= 46:
		hp.hero = MAX_HP.hero
	if hp.golem <= 46 and name != "meteor":
		hp.golem = MAX_HP.golem
	if hp.shade <= 26 and name != "meteor":
		hp.shade = MAX_HP.shade


func who(f: Figure) -> String:
	return "hero" if f == hero else "golem" if f == golem else "shade"


func damage(f: Figure, amount: int, color: Color, note := "") -> void:
	var id := who(f)
	hp[id] = maxi(0, hp[id] - amount)
	var at: Vector2 = f.center()
	hurt.emit(f, amount, at, Color(color.lerp(Color.WHITE, .42), 1), note)


func slay() -> void:
	golem.die()
	shade.die()
	hp.golem = 0
	hp.shade = 0
	var c := shade.center()
	magic.smoke(c + Vector2(0, 40), 18, Color(.26, .18, .40), Vector2(70, 110), .5, 34, 120, 1.8, 70, 130)
	for i in 26:
		magic.ember(c + Vector2(randf_range(-80, 80), randf_range(-90, 170)), Vector2(randf_range(-60, 60), -randf_range(40, 150)), randf_range(1.2, 3.4), randf_range(.5, 1.6), Color(.3, .9, 1, 0))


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
	m.play("golemHurt" if m == golem else "shadeHurt")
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
	m.frost = minf(1.25, m.frost + .62)
	m.hold = .95
	if not m.playing() or m.t > .2:
		m.play("golemHurt" if m == golem else "shadeHurt")
	m.flash = .24
	m.spark = Color(.80, .94, 1)
	freeze = .03
	shake = maxf(shake, .5)
	sound("armor")
	magic.pulse(at, 300, Magic.COLD, 2.3, .3)
	magic.ring(at, 96, Color(.6, .9, 1, 0), .26)
	magic.sparks(at, 14, Magic.COLD, 560, .7, 3.2, m.at.y + 4, -PI / 2, TAU, 700)
	magic.chips(at, 7, Magic.Kind.ICE, 480, 9, m.at.y + 4)
	magic.smoke(at, 5, Color(.72, .90, 1), Vector2(26, 24), .34, 20, 70, .9)
	magic.burst(at, 70, "ice", .42)
	var wide := 1.0 if m == golem else .8
	magic.freeze(m, wide)
	magic.ring(m.at, 190 * wide, Magic.COLD, .4, .22)


func _hit_golem() -> void:
	var at := golem.center() + Vector2(-46, 20)
	var g := golem.at.y
	freeze = .095
	shake = maxf(shake, .75)
	white = .10
	golem.play("golemHurt")
	golem.flash = .36
	golem.spark = Color(1, .90, .74)
	damage(golem, 34, Color(1, .78, .4))
	sound("blade")
	magic.pulse(at, 240, Magic.GOLD, 1.7, .26, 60)
	magic.ring(at, 104, Color(.8, .62, .36, 0), .22)
	magic.sparks(at, 44, Magic.GOLD, 1050, .75, 3.4, g + 6, .5, 2.1)
	magic.chips(at, 12, Magic.Kind.ROCK, 480, 9, g + 4)
	magic.smoke(at, 5, Color(.50, .42, .42), Vector2(20, 26), .38, 18, 66, .8)
	_strike = {"age": 0.0, "at": at, "c": Color(1, .80, .48, 0)}


func _hit_by_golem() -> void:
	var at := golem.fist[0] + Vector2(14, 0)
	var y := hero.rig.home.y
	freeze = .11
	shake = maxf(shake, 1.35)
	white = .14
	hero.play("hurtBig")
	damage(hero, 46, EMBER)
	sound("impact")
	magic.pulse(at, 300, EMBER, 1.7, .36, 80)
	magic.wave(at, .9, .5)
	magic.ring(at, 140, Color(.9, .55, .3, 0), .28)
	magic.ring(Vector2(at.x + 20, y), 330, Color(1, .7, .4, 0), .5, .2)
	magic.cracks(Vector2(at.x + 40, y), 190)
	magic.sparks(at, 34, EMBER, 820, .7, 3.2, y + 8, PI, 2.6)
	magic.chips(Vector2(at.x + 10, y - 16), 16, Magic.Kind.ROCK, 600, 11, y + 8)
	for i in 20:
		magic.dust(Vector2(at.x + 20 + randf_range(-60, 60), y + randf_range(-4, 8)), 1, 1 if i % 2 else -1)
	_strike = {"age": 0.0, "at": at, "c": Color(1, .62, .30, 0)}


func _hit_by_shade() -> void:
	var at := hero.center() + Vector2(16, -6)
	freeze = .07
	shake = maxf(shake, .6)
	white = .07
	hero.play("hurtSmall")
	damage(hero, 28, SOUL)
	sound("blade")
	magic.pulse(at, 230, Color(.35, .9, 1, 0), 1.5, .28, 60)
	magic.ring(at, 96, Color(.35, .7, .8, 0), .24)
	magic.sparks(at, 28, SOUL, 800, .6, 3.2, INF, PI, 2.2)
	magic.smoke(at, 6, Color(.24, .16, .36), Vector2(30, 40), .45, 34, 90, .9)
	_strike = {"age": 0.0, "at": at, "c": SOUL}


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
	match act:
		"slash":
			cut = _until(hero.t, HeroClips.DATA.slash.hit, d) if hero.clip_name == "slash" else -1.0
			event = _hit_golem
		"golem":
			cut = _until(golem.t, FoeClips.DATA.golemHit.hit, d) if golem.attacking else -1.0
			event = _hit_by_golem
		"shade":
			cut = _until(shade.t, FoeClips.DATA.shadeHit.hit, d) if shade.attacking else -1.0
			event = _hit_by_shade
	if cut >= 0:
		d = cut
	time += d
	_lamps.clear()
	_want = Vector3(650, 300, 1)
	if spell == null:
		dim *= exp(-d * 4)
		redden *= exp(-d * 4)
	hero.step(d)
	golem.step(d, hero.rig.home)
	shade.step(d, hero.rig.home)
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
		if t >= spell.length and not hero.playing():
			if act == "meteor" and not _joy:
				_joy = true
				hero.play("cheer")
				act_started.emit("Перемога", Color(1, .886, .643))
			else:
				_end()
		return
	match act:
		"slash":
			focus(Vector2(clampf(hero.to_stage(hero.pose.pelvis).x + 150, 470, 760), 322), 1.075 if t < 1.15 else 1.02)
			if not hero.playing():
				_end()
		"golem":
			focus(Vector2(lerpf(700, 470, smoothstep(.3, 1.0, t)) if t < 1.6 else 600.0, 325), 1.06 if t < 1.5 else 1.0)
			if not golem.playing():
				_end()
		"shade":
			focus(Vector2(lerpf(820, 440, smoothstep(.4, .84, t)) if t < 1.4 else 600.0, 322), 1.07 if t < 1.3 else 1.0)
			if not shade.playing():
				_end()
		_:
			if not hero.playing():
				_end()


func _end() -> void:
	act = ""
	spell = null
	if hp.golem == 0:
		hp.golem = MAX_HP.golem
	if hp.shade == 0:
		hp.shade = MAX_HP.shade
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
		var up := golem.ch(["footLy", "footRy"][i]) < -3
		if _golem_up[i] and not up:
			magic.dust(golem.at + Vector2(55 if i else -75, 2), 6)
			shake = maxf(shake, .4)
		_golem_up[i] = up


func _remember_blades() -> void:
	if golem.attacking and golem.t > .84 and golem.t < 1.10:
		_trail.append({"a": golem.fist[0], "b": golem.fist[1], "t": time, "c": Color(.85, .42, .15, 0)})
	elif shade.attacking and shade.t > .68 and shade.t < .98:
		_trail.append({"a": shade.blade[0], "b": shade.blade[1], "t": time, "c": Color(.30, .80, .90, 0)})
	_trail = _trail.filter(func(q: Dictionary) -> bool: return time - q.t < .15)


## Ворог, що горить чи розвіюється, і рідкі іскри над ареною.
func _afterglow(d: float) -> void:
	for m: Foe in [golem, shade]:
		if m.burn > 0 and randf() < d * 30 * m.burn:
			var c := m.center()
			magic.flame(c + Vector2(randf_range(-105, 105), randf_range(-70, 150)), randf_range(30, 58), "torch", randf_range(.42, .66), 2, 40)
			magic.ember(c + Vector2(randf_range(-100, 100), randf_range(-90, 140)), Vector2(randf_range(-30, 30), -randf_range(60, 170)), randf_range(1.2, 3), randf_range(.4, .9))
	if golem.burn > 0:
		light(golem.center() + Vector2(-30, 40), 80, 230, Magic.HOT, golem.burn * (1 + .3 * sin(time * 37)))
	if shade.dead >= 0 and shade.dead < .9 and randf() < d * 40:
		magic.smoke(shade.center() + Vector2(randf_range(-60, 80), randf_range(-60, 170)), 1, Color(.26, .18, .40), Vector2(30, 20), .42, 34, 90, 1.2, 70, 120)
	if randf() < d * 6:
		magic.ember(Vector2(randf() * 1300, randf_range(432, 612)), Vector2(randf_range(-16, 16), -randf_range(22, 62)), randf_range(1, 2), randf_range(3, 6), Color(1, .66, .30, 0))


# ---------------------------------------------------------------- показ

func show_frame() -> void:
	hero.refresh()
	golem.refresh()
	shade.refresh()
	_caster.queue_redraw()
	_order()
	_show_lights()
	var figures := clampf(1 - dim * .8, .3, 1)
	for f: Figure in [hero, golem, shade]:
		f.look(&"ambient", Color(figures, figures, figures))
	hero.look(&"tint", Color(1.16, 1.13, 1.12))
	golem.apply_look()
	shade.apply_look()
	var dark := clampf(1 - dim * 1.35, .2, 1)
	var back := backdrop.material as ShaderMaterial
	back.set_shader_parameter(&"ambient", Color(dark * .80, dark * .74, dark * .84))
	back.set_shader_parameter(&"glow", .08 + .04 * sin(time * 7.3))
	_show_effects()
	_show_camera()


func _order() -> void:
	var line: Array[Figure] = [shade, golem, hero]
	if act == "shade":
		line = [golem, hero, shade]
	elif act == "golem":
		line = [shade, hero, golem]
	var first := golem.get_parent()
	for i in 3:
		first.move_child(line[i], i)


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
	for i in BOWLS.size():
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
	var gone := 1.0 if golem.alive() else Calc.clamp01(1 - golem.dead * 2)
	if gone > 0:
		spot.call(golem.at + Vector2(-78, 3), 92, .75 * gone)
		spot.call(golem.at + Vector2(62, 1), 88, .75 * gone)
		spot.call(golem.at, 200, .4 * gone)
	spot.call(shade.at + Vector2(6, 3), 120, .5 * shade.alpha * (1 - Calc.clamp01(shade.dead)))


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
		g.ribbon("edge").edge(inner, outer, age, Magic._light(Magic.VOLT if act == "spark" else Magic.HOT if act == "meteor" else STEEL, k))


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
