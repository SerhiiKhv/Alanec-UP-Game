class_name BattleHud
extends Control
## Смужки здоров'я, назва дії, числа шкоди й кнопки пробної арени.

const NAMES := {"hero": "Герой", "golem": "Голем", "shade": "Тінь"}

@export var battle: Battle

var _shown := {}
var _lag := {}
var _numbers: Array[Dictionary] = []
var _title_tween: Tween
var _auto := false
var _next := 0.8
var _order := 0

@onready var _bars := {"hero": %HeroBar, "golem": %GolemBar, "shade": %ShadeBar}
@onready var _title: Label = %Title
@onready var _fps: Label = %Fps


func _ready() -> void:
	for b: Button in %Actions.get_children():
		b.pressed.connect(func() -> void: battle.perform(b.name))
	%Leave.pressed.connect(func() -> void: Screens.go("terrace"))
	Sound.score("fight")
	Sound.around({"field": .5})
	%Slow.toggled.connect(func(on: bool) -> void: battle.speed = .25 if on else 1.0)
	%Auto.toggled.connect(func(on: bool) -> void: _auto = on)
	battle.act_started.connect(_say)
	battle.hurt.connect(_hurt)
	for id: String in _bars:
		_shown[id] = float(battle.hp[id])
		_lag[id] = 0.0
	_title.modulate.a = 0


func _say(text: String, color: Color) -> void:
	_title.text = text
	_title.add_theme_color_override("font_color", color)
	if _title_tween:
		_title_tween.kill()
	_title.pivot_offset = _title.size / 2
	_title.scale = Vector2.ONE * 1.25
	_title.modulate.a = 1
	_title_tween = create_tween()
	_title_tween.tween_property(_title, "scale", Vector2.ONE, .22).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	_title_tween.tween_interval(1.1)
	_title_tween.tween_property(_title, "modulate:a", 0, .4)


## Серія влучань у ту саму ціль збирається в одне число, що росте.
func _hurt(f: Figure, amount: int, at: Vector2, color: Color, note: String) -> void:
	_lag[battle.who(f)] = .35
	for q in _numbers:
		if q.owner == f and q.age < .6 and q.amount > 0:
			q.amount += amount
			q.age = 0
			q.label.text = "−%d" % q.amount
			return
	_number(f, amount, "−%d" % amount, at + Vector2(0, -70), color, 52 if amount >= 40 else 42, 62)
	if note:
		_number(f, 0, note, at + Vector2(0, 4), color, 26, 24)


func _number(f: Figure, amount: int, text: String, at: Vector2, color: Color, size: int, rise: float) -> void:
	var l := Label.new()
	l.text = text
	l.add_theme_font_size_override("font_size", size)
	l.add_theme_color_override("font_color", color)
	l.add_theme_constant_override("outline_size", 9)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	l.size = Vector2(260, 70)
	l.pivot_offset = l.size / 2
	l.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(l)
	_numbers.append({"owner": f, "amount": amount, "at": at, "age": 0.0, "label": l, "rise": rise})


func _process(dt: float) -> void:
	for id: String in _bars:
		_lag[id] -= dt
		if _lag[id] <= 0:
			_shown[id] = lerpf(_shown[id], battle.hp[id], minf(1, dt * 8))
		(_bars[id] as HealthBar).show_value(battle.hp[id], maxf(_shown[id], battle.hp[id]), Battle.MAX_HP[id])
	for q in _numbers:
		q.age += dt
		var u: float = q.age / 1.15
		var l: Label = q.label
		l.position = battle.on_screen(q.at - Vector2(0, q.rise * Calc.ease_out(minf(u, 1)))) - l.size / 2
		l.scale = Vector2.ONE * (1 + (.9 * exp(-q.age * 17) if q.amount else 0.0))
		l.modulate.a = 1 - smoothstep(.62, 1.0, u)
		if u >= 1:
			l.queue_free()
	_numbers = _numbers.filter(func(q: Dictionary) -> bool: return q.age < 1.15)
	var busy := battle.busy()
	for b: Button in %Actions.get_children():
		b.disabled = busy
	_fps.text = "%d кадрів/с" % Engine.get_frames_per_second()
	if _auto and not busy:
		_next -= dt
		if _next < 0:
			_next = .7
			battle.perform(["slash", "golem", "spear", "shade", "shards", "spark", "golem", "meteor"][_order % 8])
			_order += 1
