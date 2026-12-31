class_name Terrace
extends Node2D
## Головний екран. Предмети на терасі натискаються, кнопки дублюють їх.

@onready var valley: Valley = %Valley
@onready var _hud: Control = %Hud
@onready var _windows: Control = %Windows
@onready var _view: Node2D = %Camera

var _hints := false
var _looking := false
## Збільшення та зсув огляду, частки екрана.
var _zoom := 1.0
var _shift := Vector2.ZERO
var _fingers := {}
var _moved := false


func _ready() -> void:
	Game.changed.connect(_refresh)
	Game.weather_changed.connect(_weather)
	%Plate.gui_input.connect(_plate_tap)
	%Settings.pressed.connect(func() -> void: open(SettingsWindow.new()))
	%Bag.pressed.connect(func() -> void: open(BagWindow.new()))
	%Progress.pressed.connect(_profile.bind(2))
	%Skills.pressed.connect(func() -> void: Screens.open(SkillsWindow.new()))
	for q: Array in [["Квести", "gem_scroll", QuestsWindow], ["Столиця", "gem_castle", Capital], ["Локації", "gem_compass", Atlas]]:
		var b := Ui.button(q[0], func() -> void: Screens.open(q[2].new()), q[1])
		b.custom_minimum_size = Vector2(168, 62)
		b.name = q[0]
		%Ways.add_child(b)
	%Look.pressed.connect(_set_looking.bind(true))
	%Hints.pressed.connect(_toggle_hints)
	for s: Button in %Spots.get_children():
		s.pressed.connect(_touch.bind(s.name))
		s.draw.connect(_draw_hint.bind(s))
	Sound.score("home")
	_weather()
	_refresh()
	_return_to_fight()
	if Game.warning:
		Screens.say(Game.warning)
		Game.warning = ""
	if Game.newborn:
		Game.newborn = false
		GameWindow.ask(_windows, "Вітаю на терасі!", "Маєш прогрес у старій версії? Збережи його там у файл (Налаштування, Копії даних) і завантаж сюди. Стара гра лишиться незмінною.",
			"Вибрати файл", func() -> void: open(SettingsWindow.new(4)))
	elif Game.fields.reportPending and Game.fields.lastReport:
		Game.fields.reportPending = false
		Game.save()
		Screens.open(WeekWindow.new())


## Незакінчений бій чекає: одна кнопка повертає на арену.
func _return_to_fight() -> void:
	if not Game.world.w.fight:
		return
	var b := Ui.button("Повернутися до бою", func() -> void: Screens.go("colosseum"), "gem_swords")
	b.custom_minimum_size = Vector2(330, 62)
	b.name = "Fight"
	%Ways.add_child(b)
	%Ways.move_child(b, 0)


func open(w: GameWindow) -> void:
	if w is ProfileWindow:
		w.wants_bag.connect(func() -> void: open(BagWindow.new()))
	_windows.add_child(w)


func _profile(tab := 0) -> void:
	open(ProfileWindow.new(tab))


func _plate_tap(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.button_index == MOUSE_BUTTON_LEFT and not e.pressed:
		_profile()


func _touch(what: String) -> void:
	match what:
		"Hero":
			_profile()
		"Rack":
			open(BagWindow.new())
		"Crest":
			_profile(3)
		"Map":
			Screens.open(Atlas.new())
		"Book":
			Screens.open(QuestsWindow.new())
		"Castle":
			Screens.open(Capital.new())


func _refresh() -> void:
	(%Face as FacePlate).picture = Ui.tex(Game.look.portrait)
	%Name.text = "%s · %d" % [Game.hero_name, Game.life.level]
	(%Life as Meter).value = float(Game.life.inside) / Game.life.need
	(%Fight as Meter).value = float(Game.fight.inside) / Game.fight.need
	%Gold.text = str(Game.gear.gold)
	%Shards.text = str(Game.gear.shards)
	valley.hero.sparkle = Game.armory.effects
	if valley.hero.key != Game.look.key:
		valley.hero.key = Game.look.key
	var fresh := Game.armory.fresh.size()
	(%Bag as Orb).badge = str(fresh) if fresh else ""
	var left := Game.days.left()
	(%Ways.get_node("Квести") as Button).text = "Квести, %d" % left if left else "Квести"


func _weather() -> void:
	valley.relight(Game.air)
	Sound.terrace(Game.air)


# ---------------------------------------------------------------- підказки

func _toggle_hints() -> void:
	_hints = not _hints
	for s: Button in %Spots.get_children():
		s.queue_redraw()


func _draw_hint(s: Button) -> void:
	if not _hints:
		return
	var c := s.size / 2
	var r := s.size / 2 * 1.1
	s.draw_texture_rect(Ui.halo(), Rect2(c - r, r * 2), false, Color(1, .8, .45, .55))
	s.draw_circle(c, 26, Color("522565"), true, -1, true)
	s.draw_arc(c, 26, 0, TAU, 40, Tone.GOLD, 2.6, true)
	for k: Vector2 in [Vector2(14, 3.5), Vector2(3.5, 14)]:
		s.draw_colored_polygon(PackedVector2Array([c - Vector2(k.x, 0), c + Vector2(0, k.y), c + Vector2(k.x, 0), c - Vector2(0, k.y)]), Tone.GOLD)


# ---------------------------------------------------------------- огляд без кнопок

func _set_looking(on: bool) -> void:
	_looking = on
	_fingers.clear()
	_moved = false
	var t := create_tween().set_parallel().set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	t.tween_property(_hud, "modulate:a", 0.0 if on else 1.0, .25)
	t.tween_method(_lens, Vector3(_shift.x, _shift.y, _zoom), Vector3(0, 0, 1.12 if on else 1.0), .4)
	_hud.visible = true
	if on:
		await t.finished
		_hud.visible = not _looking
	for s: Button in %Spots.get_children():
		s.mouse_filter = Control.MOUSE_FILTER_IGNORE if on else Control.MOUSE_FILTER_STOP


func _lens(v: Vector3) -> void:
	_zoom = v.z
	_shift = Vector2(v.x, v.y)
	var screen := Vector2(1300, 600)
	_view.scale = Vector2.ONE * _zoom
	_view.position = screen / 2 + _shift * screen - screen / 2 * _zoom


func _move_lens(at: Vector2, by: Vector2, factor: float) -> void:
	var screen := Vector2(1300, 600)
	var z := clampf(_zoom * factor, 1, 2.6)
	var limit := (z - 1) / 2
	var s := (at / screen - Vector2(.5, .5)) * (1 - z / _zoom) + _shift * z / _zoom + by / screen
	_lens(Vector3(clampf(s.x, -limit, limit), clampf(s.y, -limit, limit), z))


func _unhandled_input(e: InputEvent) -> void:
	if not _looking:
		return
	if e is InputEventScreenTouch:
		if e.pressed:
			_fingers[e.index] = e.position
			_moved = _moved and _fingers.size() > 1
		else:
			_fingers.erase(e.index)
			if _fingers.is_empty() and not _moved:
				_set_looking(false)
	elif e is InputEventScreenDrag:
		_moved = _moved or e.relative.length() > 3
		var others := _fingers.keys().filter(func(k: int) -> bool: return k != e.index)
		_fingers[e.index] = e.position
		if others.is_empty():
			_move_lens(e.position, e.relative, 1)
		else:
			var o: Vector2 = _fingers[others[0]]
			var before := maxf(20, (e.position - e.relative).distance_to(o))
			_move_lens((e.position + o) / 2, e.relative / 2, e.position.distance_to(o) / before)
	elif e is InputEventMouseButton and e.pressed and e.button_index in [MOUSE_BUTTON_WHEEL_UP, MOUSE_BUTTON_WHEEL_DOWN]:
		_move_lens(e.position, Vector2.ZERO, 1.12 if e.button_index == MOUSE_BUTTON_WHEEL_UP else 1 / 1.12)
