class_name Terrace
extends Node2D
## Головний екран. Предмети на терасі натискаються, кнопки дублюють їх.

@onready var valley: Valley = %Valley
@onready var _hud: Control = %Hud
@onready var _layer: CanvasLayer = $HudLayer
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
	%Quests.pressed.connect(Screens.visit.bind(1))
	%Bag.pressed.connect(func() -> void: open(BagWindow.new()))
	%Skills.pressed.connect(func() -> void: open(SkillsWindow.new()))
	%Progress.pressed.connect(func() -> void: open(ProgressWindow.new()))
	%City.pressed.connect(Screens.visit.bind(3))
	%Map.pressed.connect(Screens.visit.bind(2))
	%Manor.pressed.connect(Screens.visit.bind(3, "home"))
	%Look.pressed.connect(_set_looking.bind(true))
	%Hints.pressed.connect(_toggle_hints)
	for s: Button in %Spots.get_children():
		s.pressed.connect(_touch.bind(s.name))
		s.draw.connect(_draw_hint.bind(s))
	Sound.score("home")
	_weather()
	_refresh()
	if Game.warning:
		Screens.say(Game.warning)
		Game.warning = ""
	if Game.newborn:
		Game.newborn = false
		GameWindow.ask(Screens.host(), "Вітаю на терасі!", "Маєш прогрес у старій версії? Збережи його там у файл (Налаштування, Копії даних) і завантаж сюди. Стара гра лишиться незмінною.",
			"Вибрати файл", func() -> void: open(SettingsWindow.new(4)))
	elif Game.fields.reportPending and Game.fields.lastReport:
		Game.fields.reportPending = false
		Game.save()
		Screens.open(WeekWindow.new())


func open(w: GameWindow) -> void:
	Screens.open(w)


## Поки терасу закриває сторінка, вона не малюється.
func rest(on: bool) -> void:
	if visible == on:
		visible = not on
		_layer.visible = not on
		valley.set_process(not on)


## «Назад» спершу завершує огляд або гасить підказки.
func step_back() -> bool:
	var preview := get_tree().get_first_node_in_group("terrace_preview")
	if preview:
		preview.queue_free()
	elif _looking:
		_set_looking(false)
	elif _hints:
		_toggle_hints()
	else:
		return false
	return true


func _profile() -> void:
	open(ProfileWindow.new())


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
			Screens.visit(4)
		"Map":
			Screens.visit(2)
		"Book":
			Screens.visit(1)
		"Castle":
			Screens.visit(3)
		"Telescope":
			_set_looking(true, Vector3(-.44, .28, 2.45))
		"Lantern":
			_preview()
		"Flags":
			_pennants()
		"Trophy":
			open(TrophiesWindow.new())


## Вимпели на поручні й за що їх дають.
func _pennants() -> void:
	var w := GameWindow.new("Прапори тераси", Ui.dp(440), Ui.dp(230))
	var own := Heraldry.earned()
	var list := Ui.column([], 18)
	for q: Array in [[0, "Доблесть", "Здобути першу перемогу", Tone.RAISED], [1, "Мандри", "Завершити експедицію", Color("1f6a4d")], [2, "Гармонія", "Завершити ідеальний день", Tone.WINE]]:
		var dot := Control.new()
		dot.custom_minimum_size = Vector2(26, 26)
		dot.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		dot.draw.connect(func() -> void:
			dot.draw_circle(Vector2(13, 13), 12, q[3], true, -1, true)
			dot.draw_arc(Vector2(13, 13), 12, 0, TAU, 32, Tone.GOLD, 1.5, true))
		list.add_child(Ui.row([dot, Ui.column([Ui.say(q[1] + ("  ·  Здобуто" if own.has(q[0]) else ""), 16, Tone.GOLD), Ui.say(q[2], 13)], 0)], 15))
	w.body.add_child(list)
	open(w)


## Ліхтар: приміряти образ, час доби, погоду й явище. Спорядження не змінюється.
func _preview() -> void:
	var p := TerracePreview.new(self)
	_set_looking(true)
	_layer.add_child(p)
	p.set_anchors_and_offsets_preset(Control.PRESET_CENTER_RIGHT, Control.PRESET_MODE_MINSIZE, 12)
	p.tree_exiting.connect(func() -> void:
		_weather()
		_refresh()
		_set_looking(false))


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
	var show_: Variant = Game.world.w.estate.display
	var spots: Control = %Spots
	(spots.get_node("Flags") as Button).visible = not Heraldry.earned().is_empty()
	(spots.get_node("Trophy") as Button).visible = show_ != null
	var keep: Sprite2D = %Keepsake
	keep.visible = show_ != null
	if show_ != null:
		keep.texture = Ui.tex(TrophiesWindow.art(show_))
		keep.scale = Vector2.ONE * 82 / keep.texture.get_height()
	var left := Game.days.left()
	(%Quests as Orb).badge = str(left)
	(%Map as Orb).badge = "!" if Game.world.w.fight and not War.in_city(Game.world.w.fight.rift) else ""
	(%City as Orb).badge = "!" if Game.world.w.fight and War.in_city(Game.world.w.fight.rift) else ""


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

func _set_looking(on: bool, lens := Vector3(0, 0, 1.12)) -> void:
	_looking = on
	_fingers.clear()
	_moved = false
	var t := create_tween().set_parallel().set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	t.tween_property(_hud, "modulate:a", 0.0 if on else 1.0, .25)
	t.tween_method(_lens, Vector3(_shift.x, _shift.y, _zoom), lens if on else Vector3(0, 0, 1), .4)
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
			if _fingers.is_empty() and not _moved and not get_tree().get_first_node_in_group("terrace_preview"):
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
