class_name BattleHud
extends Control
## Керування боєм: вибір цілі, дії, навички, предмети, черга ходів. Правила рахує Game.world.

const ORDERS := [["attack", "Атака", "order_blade"], ["defend", "Захист", "order_guard"], ["skills", "Навички", "order_spell"], ["items", "Предмети", "order_potion"]]

@export var battle: Battle

var _target := ""
var _panel_of := ""
var _chosen := ""
var _wait := .5
var _over := false
var _left := false
var _shown := {}
var _lag := {}
var _numbers: Array[Dictionary] = []
## Назва дії, поки її показують.
var _cue := ""
var _cue_tone := Tone.GOLD

var _plates := Control.new()
var _taps := Control.new()
var _place := PanelContainer.new()
var _queue := HBoxContainer.new()
var _caption := Button.new()
var _caption_words := Ui.glow("", 12, Tone.IVORY)
var _turn := Ui.glow("", 15)
var _orders := {}
var _ult: Ultimate
var _menu := BattleMenu.new()
var _hp := Vital.new(Tone.EMBER)
var _mp := Vital.new(Color("4c8fd9"))
var _state := Ui.glow("", 12, Tone.PEACH)


func _ready() -> void:
	theme = preload("res://ui/amethyst.tres")
	add_to_group("battle_hud")
	Screens.hush = true
	Sound.score("fight")
	Sound.around({"field": .5})
	battle.act_started.connect(_say)
	battle.hurt.connect(_hurt)
	battle.idle.connect(func() -> void:
		_cue = ""
		_refresh())
	var dusk := TextureRect.new()
	dusk.texture = _shade()
	dusk.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	for layer: Control in [dusk, _plates, _taps]:
		layer.set_anchors_preset(PRESET_FULL_RECT)
		layer.mouse_filter = MOUSE_FILTER_IGNORE
		add_child(layer)
	_plates.draw.connect(_draw_plates)
	_build_top()
	_build_bottom()
	_menu.set_anchors_preset(PRESET_FULL_RECT)
	_menu.applied.connect(_do)
	_menu.shut.connect(func() -> void:
		_panel_of = ""
		_show_menu())
	add_child(_menu)
	_refresh()


func _exit_tree() -> void:
	Screens.hush = false


static func _shade() -> GradientTexture2D:
	var g := GradientTexture2D.new()
	g.gradient = Gradient.new()
	g.gradient.offsets = PackedFloat32Array([0, .27, .68, 1])
	g.gradient.colors = PackedColorArray([Color(Tone.NIGHT, .6), Color(Tone.NIGHT, 0), Color(Tone.NIGHT, 0), Color(Tone.NIGHT, .85)])
	g.fill_to = Vector2(0, 1)
	g.width = 4
	g.height = 256
	return g


var _f: Dictionary:
	get: return battle.fight


# ---------------------------------------------------------------- будова

func _build_top() -> void:
	var box := JewelBox.new()
	box.fill = PackedColorArray([Color(Tone.NIGHT, .82), Color(Tone.TWILIGHT, .72)])
	box.edge = PackedColorArray([Tone.GOLD, Tone.BRONZE, Tone.GOLD])
	box.edge_width = 1.3
	box.radius = Ui.dp(12)
	box.right = Ui.dp(19)
	box.content_margin_left = Ui.dp(10)
	box.content_margin_right = Ui.dp(16)
	box.content_margin_top = Ui.dp(3)
	box.content_margin_bottom = Ui.dp(4)
	_place.add_theme_stylebox_override("panel", box)
	_place.position = Vector2(Ui.dp(18), Ui.dp(5))
	_place.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_place)
	_queue.set_anchors_preset(PRESET_CENTER_TOP)
	_queue.offset_top = Ui.dp(3)
	_queue.grow_horizontal = GROW_DIRECTION_BOTH
	_queue.add_theme_constant_override("separation", 0)
	_queue.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_queue)
	var tools := Ui.row([_tool("", _log), _tool("Відступ  →", _ask_retreat)], 7)
	(tools.get_child(0) as Button).icon = preload("res://ui/log.svg")
	(tools.get_child(0) as Button).tooltip_text = "Журнал"
	add_child(tools)
	tools.set_anchors_and_offsets_preset(PRESET_TOP_RIGHT, PRESET_MODE_MINSIZE)
	tools.grow_horizontal = GROW_DIRECTION_BEGIN
	tools.offset_right = -Ui.dp(14)
	tools.offset_top = Ui.dp(5)


static func _tool(words: String, action: Callable) -> Button:
	var b := Ui.marker(words, action)
	b.custom_minimum_size = Vector2(Ui.dp(42), Ui.dp(36))
	b.add_theme_font_size_override("font_size", Ui.sp(12))
	b.add_theme_constant_override("icon_max_width", 36)
	for c: StringName in [&"font_color", &"font_hover_color"]:
		b.add_theme_color_override(c, Tone.IVORY)
	return b


func _build_bottom() -> void:
	var low := Ui.row([], int(Ui.dp(7)))
	low.set_anchors_and_offsets_preset(PRESET_BOTTOM_WIDE)
	low.offset_left = Ui.dp(18)
	low.offset_right = -Ui.dp(12)
	low.offset_top = -Ui.dp(116)
	low.offset_bottom = -Ui.dp(6)
	low.grow_vertical = GROW_DIRECTION_BEGIN
	low.mouse_filter = MOUSE_FILTER_IGNORE
	_ult = Ultimate.new()
	_ult.pressed.connect(_do.bind("ultimate"))
	var me := Portrait.new(Ui.tex(Game.look.portrait), Ui.dp(60), true)
	me.mouse_filter = MOUSE_FILTER_STOP
	me.gui_input.connect(func(e: InputEvent) -> void:
		if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
			_states())
	var bars := Ui.column([_hp, _mp], int(Ui.dp(3)))
	bars.size_flags_vertical = SIZE_SHRINK_CENTER
	for k: StringName in [&"normal", &"hover", &"pressed", &"hover_pressed"]:
		var box := StyleBoxFlat.new()
		box.bg_color = Color(Tone.NIGHT, .863)
		box.set_corner_radius_all(9)
		_caption.add_theme_stylebox_override(k, box)
	_caption.size_flags_horizontal = SIZE_SHRINK_BEGIN
	_caption.focus_mode = FOCUS_NONE
	_caption.pressed.connect(func() -> void:
		var foe := _pick()
		if foe:
			_inspect(foe.id))
	var pad := MarginContainer.new()
	pad.set_anchors_preset(PRESET_FULL_RECT)
	pad.mouse_filter = MOUSE_FILTER_IGNORE
	for m: Array in [["left", 8], ["right", 8], ["top", 3], ["bottom", 4]]:
		pad.add_theme_constant_override("margin_" + m[0], m[1])
	_caption_words.mouse_filter = MOUSE_FILTER_IGNORE
	pad.add_child(_caption_words)
	_caption.add_child(pad)
	pad.minimum_size_changed.connect(func() -> void: _caption.custom_minimum_size = pad.get_combined_minimum_size())
	var mine := Ui.column([_caption, _state, Ui.row([me, bars, _ult], 6)], 3)
	mine.size_flags_stretch_ratio = .37
	mine.alignment = BoxContainer.ALIGNMENT_END
	mine.mouse_filter = MOUSE_FILTER_IGNORE
	var gap := Control.new()
	gap.size_flags_horizontal = SIZE_EXPAND_FILL
	gap.size_flags_stretch_ratio = .09
	gap.mouse_filter = MOUSE_FILTER_IGNORE
	var line := Ui.row([], 3)
	for q: Array in ORDERS:
		var b := Order.new(q[1], q[2], {"attack": Tone.WINE, "defend": Tone.SAPPHIRE, "skills": Tone.CORE, "items": Color("1f6a4d")}[q[0]], q[0] == "attack")
		b.pressed.connect(_order.bind(q[0]))
		_orders[q[0]] = b
		line.add_child(b)
	_turn.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var sign_ := Ui.row([Flourish.new(false), _turn, Flourish.new(true)], 11)
	var inset := MarginContainer.new()
	inset.add_theme_constant_override("margin_left", 42)
	inset.add_theme_constant_override("margin_right", 42)
	inset.mouse_filter = MOUSE_FILTER_IGNORE
	inset.add_child(sign_)
	var right := Ui.column([inset, line], 3)
	right.size_flags_stretch_ratio = .54
	right.alignment = BoxContainer.ALIGNMENT_END
	right.mouse_filter = MOUSE_FILTER_IGNORE
	for k: Control in [mine, gap, right]:
		low.add_child(k)
	add_child(low)


# ---------------------------------------------------------------- хід бою

func _pick() -> Dictionary:
	var u := Duel.unit(_f, _target)
	if u and u.hp > 0:
		return u
	var alive := Duel.foes(_f).filter(func(x: Dictionary) -> bool: return x.hp > 0)
	var threats := alive.filter(Duel.charging)
	threats.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return a.charge < b.charge)
	return threats[0] if threats else alive[0] if alive else {}


func _order(what: String) -> void:
	if what == "skills" or what == "items":
		_panel_of = "" if _panel_of == what else what
		_chosen = ""
		_show_menu()
	else:
		_do(what)


func _do(action: String) -> void:
	if battle.busy() or _over:
		return
	var turn := Game.world.act(action, _pick().get("id", ""))
	if turn.is_empty():
		Screens.say("Зараз ця дія недоступна")
		return
	_panel_of = ""
	_show_menu()
	battle.show_turn(turn)
	_refresh()


func _process(dt: float) -> void:
	_move_numbers(dt)
	_plates.queue_redraw()
	_follow()
	for id: String in battle.vital:
		_lag[id] = _lag.get(id, 0.0) - dt
		var now: float = battle.vital[id].hp
		if not _shown.has(id):
			_shown[id] = now
		if _lag[id] <= 0:
			_shown[id] = lerpf(_shown[id], now, minf(1, dt * 8))
	if battle.vital.has("hero"):
		var v: Dictionary = battle.vital.hero
		_hp.show_value(v.hp, v.most)
	if battle.busy() or _over or _f.is_empty():
		return
	_wait -= dt
	if _wait > 0:
		return
	var f: Variant = Game.world.w.fight
	if not f or _f.status != "ACTIVE":
		_finish()
	elif f.wave != _f.wave or Duel.foes(f).any(func(u: Dictionary) -> bool: return battle.figure(u.id) == null):
		_wait = .5
		battle.enter(f)
		_shown.clear()
		_refresh()
	elif not is_same(f, _f):
		# Кімната підземелля змінила стан поза ходом.
		battle.fight = f
		battle.sync()
		_refresh()
	elif Duel.in_chamber(f):
		if not Screens.windows.any(func(w: Control) -> bool: return w is DepthsRooms):
			Screens.open(DepthsRooms.new())
		_wait = .3
	elif not Duel.hero_turn(f):
		var turn := Game.world.enemy_turn()
		if turn:
			battle.show_turn(turn)
			_refresh()
		_wait = .16


func _finish() -> void:
	_over = true
	_cue = ""
	_refresh()
	var won: bool = _f.status == "WON"
	Sound.play("reward" if won else "armor")
	if won:
		battle.hero.play("cheer")
		_say("Перемога", Tone.GOLD)
		await get_tree().create_timer(1.5).timeout
	else:
		await get_tree().create_timer(.4).timeout
	if Game.world.w.result:
		Screens.open(ResultWindow.new(leave))
	else:
		leave()


func leave() -> void:
	if _left:
		return
	_left = true
	Screens.hush = false
	Screens.go("terrace")


func _ask_retreat() -> void:
	if _over:
		leave()
		return
	var r: Dictionary = _f.rift
	var words := "Ти втратиш одну спробу."
	if War.on_bridge(r):
		words = "Можна змінити спорядження й повернутися до бою без штрафу."
	elif War.cup(r) == 3:
		words = "Серія обнулиться. Тінь арени зменшить атаку й магію на 5% на три бої."
	elif War.cup(r) > 0:
		words = "Доведеться почати серію спочатку."
	elif r.type == "TRAINING":
		words = "Тренування завершиться."
	elif r.trail:
		words = "Спробу вже витрачено. Цей етап залишиться доступним."
	GameWindow.ask(self, "Відступити?", words, "Відступ", retreat, true, "Продовжити")


func retreat() -> void:
	if Game.world.w.fight:
		Game.world.act("retreat")
	_over = true
	if Game.world.w.result:
		Screens.open(ResultWindow.new(leave))
	else:
		leave()


# ---------------------------------------------------------------- що видно

func _refresh() -> void:
	if _f.is_empty():
		return
	var f := _f
	var mine := Duel.hero_turn(f) and not battle.busy() and not _over
	var foe := _pick()
	Ui.clear(_place)
	var note := "%s  ·  Хід %d" % ["Кімната %d/4" % (1 if f.wave == 1 else 4) if f.depthsV1 else "Хвиля %d/%d" % [f.wave, 2 if f.rift.type == "DUNGEON" else 1], f.ht]
	_place.add_child(Ui.column([Ui.glow(BattleScenes.title(f), 16, Tone.IVORY), Ui.glow(note, 12, Tone.PEACH)], -4))
	_place.reset_size()
	Ui.clear(_queue)
	var turns := Duel.queue(f)
	for i in mini(turns.size(), 3 if size.x < Ui.dp(890) else 5):
		var id: String = turns[i]
		if i > 0:
			var next := Ui.glow("›", 16, Tone.PEACH)
			next.custom_minimum_size.x = Ui.dp(14)
			next.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			next.size_flags_vertical = SIZE_SHRINK_CENTER
			_queue.add_child(next)
		_queue.add_child(Portrait.new(Ui.tex(Game.look.portrait if id == "hero" else "face_" + String(Duel.unit(f, id).role).to_lower()), Ui.dp(40), i == 0))
	var h := Duel.hero(f)
	_mp.show_value(h.mp, h.maxMp)
	var words := []
	if h.shield > 0:
		words.append("Щит %d" % h.shield)
	for e: Dictionary in h.effects:
		words.append("%s %d" % [War.table().effects[e.type], e.turns])
	_state.text = " · ".join(words)
	_state.visible = words.size() > 0
	_ult.show_state(f.energy, mine_ult())
	var fin: bool = foe and Duel.finishable(foe)
	var type := Duel.basic_type(f)
	var threats := Duel.foes(f).filter(func(u: Dictionary) -> bool: return u.hp > 0 and Duel.charging(u))
	(_orders.attack as Order).set_words("Добити" if fin else "Атака" if type == "PHYSICAL" else War.table().types[type], _range(Duel.damage_range(f, foe)) if foe else "")
	(_orders.defend as Order).set_words("Захист", "↓ " + _range(Duel.cast_range(f, threats[0], true)) if threats and threats[0].charge == 1 else "")
	for k: String in _orders:
		(_orders[k] as Button).disabled = not mine
	_caption_words.add_theme_color_override("font_color", Tone.IVORY)
	_caption.visible = not _over and not foe.is_empty()
	if threats and not battle.busy():
		var u: Dictionary = threats[0]
		_caption_words.add_theme_color_override("font_color", Tone.PEACH)
		_caption_words.text = "%s · %d х. · %s\nСлабкість · %s   Щит %d" % [Duel.cast_title(u), u.charge, _range(Duel.cast_range(f, u)), War.table().types[Duel.weak_point(u)], u.shield]
	elif mine_ult():
		var ult := Duel.ultimate(f)
		_caption_words.add_theme_color_override("font_color", Tone.PEACH)
		_caption_words.text = ult.name if ult else "Пробудження"
	elif foe:
		_caption_words.text = " · ".join([Duel.phase_name(foe) if Duel.phase(foe) > 0 else Duel.title(foe), "Щит %d" % foe.shield if foe.shield > 0 else Duel.intent(f, foe)] + ([War.table().types[foe.mark]] if foe.mark else []))
	_caption.reset_size()
	if _cue == "":
		_turn.text = "ВАШ ХІД" if Duel.hero_turn(f) else "ХІД ВОРОГА"
		_cue_tone = Tone.GOLD if Duel.hero_turn(f) else Tone.PEACH
		_turn.add_theme_color_override("font_color", _cue_tone)
	if not mine and _panel_of:
		_panel_of = ""
	_show_menu()


static func u_low(t: String) -> String:
	return t.to_lower().trim_suffix("!")


func mine_ult() -> bool:
	return not battle.busy() and not _over and Duel.can_ultimate(_f)


static func _range(v: Vector2i) -> String:
	return str(v.x) if v.x == v.y else "%d–%d" % [v.x, v.y]


## Назва дії стає на місце напису «ВАШ ХІД».
func _say(text: String, _color: Color) -> void:
	_cue = text
	_turn.text = text
	_turn.add_theme_color_override("font_color", _cue_tone)


# ---------------------------------------------------------------- вороги

func _top(m: Foe) -> Vector2:
	return battle.on_screen(m.home - Vector2(0, m.tall() + 16))


## Кнопки над постатями: дотик обирає ціль, повторний показує подробиці.
func _follow() -> void:
	while _taps.get_child_count() < battle.foes.size():
		var b := Button.new()
		b.flat = true
		b.focus_mode = FOCUS_NONE
		for s: StringName in [&"normal", &"hover", &"pressed", &"hover_pressed", &"disabled", &"focus"]:
			b.add_theme_stylebox_override(s, StyleBoxEmpty.new())
		b.pressed.connect(_tap.bind(_taps.get_child_count()))
		_taps.add_child(b)
	for i in _taps.get_child_count():
		var b := _taps.get_child(i) as Button
		var m: Foe = battle.foes[i] if i < battle.foes.size() else null
		b.visible = m != null and m.alive() and not battle.busy()
		if b.visible:
			var a := _top(m)
			var c := battle.on_screen(m.home)
			var w := (c.y - a.y) * .5
			b.position = Vector2(c.x - w / 2, a.y - 30)
			b.size = Vector2(w, c.y - a.y + 36)


func _tap(i: int) -> void:
	var id := battle.foes[i].id
	if _pick().get("id") == id and _target == id:
		_inspect(id)
	_target = id
	_refresh()


func _inspect(id: String) -> void:
	add_child(FoeWindow.new(_f, id))


func _draw_plates() -> void:
	if _f.is_empty():
		return
	var font := get_theme_font(&"font", &"Strong")
	var chosen: String = _pick().get("id", "")
	if not battle.busy() and Duel.hero_turn(_f) and battle.hero:
		_ring(battle.hero.home, 230, Tone.VIOLET)
	for m in battle.foes:
		var v: Dictionary = battle.vital.get(m.id, {})
		if v.is_empty() or not m.alive():
			continue
		var u := Duel.unit(_f, m.id)
		var at := _top(m)
		var w: float = [156, 156, 156, 140, 118, 100][mini(battle.foes.size(), 5)]
		at.x = clampf(at.x, w / 2 + 8, size.x - w / 2 - 8)
		at.y = maxf(at.y, 118)
		var n := 18 if w > 130 else 15
		var tall := 21.0 if w > 130 else 18.0
		var box := Rect2(at.x - w / 2, at.y - tall, w, tall)
		var on := m.id == chosen
		var name_at := box.position + Vector2(-20, -6)
		_plates.draw_string_outline(font, name_at, Duel.title(u), HORIZONTAL_ALIGNMENT_CENTER, w + 40, n, 6, Color(Tone.NIGHT, .85))
		_plates.draw_string(font, name_at, Duel.title(u), HORIZONTAL_ALIGNMENT_CENTER, w + 40, n, Tone.GOLD if on else Tone.IVORY)
		if on:
			var c := Vector2(at.x, box.position.y - 34)
			_plates.draw_polyline(PackedVector2Array([c + Vector2(-9, -5), c + Vector2(0, 4), c + Vector2(9, -5)]), Tone.GOLD, 2.6, true)
		_plates.draw_rect(box.grow(1.5), Tone.GOLD if on else Color(Tone.BRONZE, .9))
		_plates.draw_rect(box, Tone.NIGHT)
		var most := maxf(1, v.most)
		_plates.draw_rect(Rect2(box.position, Vector2(w * clampf(_shown.get(m.id, v.hp) / most, 0, 1), tall)), Color("ffe3a8"))
		_plates.draw_rect(Rect2(box.position, Vector2(w * v.hp / most, tall)), Color("b3203f"))
		_plates.draw_rect(Rect2(box.position, Vector2(w * v.hp / most, tall * .45)), Color("cf3a55"))
		var count := "%d/%d" % [roundi(v.hp), roundi(most)]
		_plates.draw_string_outline(font, Vector2(box.position.x, box.end.y - tall * .2), count, HORIZONTAL_ALIGNMENT_CENTER, w, n - 2, 5, Color(Tone.NIGHT, .8))
		_plates.draw_string(font, Vector2(box.position.x, box.end.y - tall * .2), count, HORIZONTAL_ALIGNMENT_CENTER, w, n - 2, Color.WHITE)
		var y := box.end.y + 3
		if v.shield > 0:
			_plates.draw_rect(Rect2(box.position.x, y, w * minf(1, v.shield / most * 2.5), 5), Tone.FROST)
			y += 6
		var words := []
		if u.shield > 0:
			words.append("Щит %d" % v.shield)
		if u.mark:
			words.append("◆ " + War.table().types[u.mark])
		for e: Dictionary in u.effects:
			words.append("%s %d" % [War.table().effects[e.type], e.turns])
		for line: String in words.slice(0, 2):
			_plates.draw_string_outline(font, Vector2(box.position.x, y + 15), line, HORIZONTAL_ALIGNMENT_CENTER, w, 15, 6, Tone.NIGHT)
			_plates.draw_string(font, Vector2(box.position.x, y + 15), line, HORIZONTAL_ALIGNMENT_CENTER, w, 15, Tone.FROST)
			y += 17
		if Duel.charging(u) and not battle.busy():
			var c := Vector2(box.position.x - 22, box.get_center().y)
			var pulse := .6 + .4 * sin(Time.get_ticks_msec() / 160.0)
			_plates.draw_circle(c, 16, Color(Tone.DANGER, pulse), true, -1, true)
			_plates.draw_string(font, c + Vector2(-20, 8), str(int(u.charge)) if u.charge > 0 else "!", HORIZONTAL_ALIGNMENT_CENTER, 40, 22, Color.WHITE)
		if on:
			_ring(m.home, m.tall() * .62, Tone.GOLD if not battle.busy() else Tone.FROST)


## Коло під ногами: ціль або той, чий хід. Далекий край тонший, бо його закривають ноги.
func _ring(home: Vector2, wide: float, tone: Color) -> void:
	var c := battle.on_screen(home + Vector2(0, 4))
	var r := (battle.on_screen(home + Vector2(wide / 2, 4)).x - c.x)
	for q: Array in [[1.0, 2.4, .9], [.84, 1.3, .55]]:
		for half in 2:
			var arc := PackedVector2Array()
			for i in 25:
				arc.append(c + Vector2.from_angle(PI * i / 24 + PI * half) * Vector2(r, r * .2) * q[0])
			_plates.draw_polyline(arc, Color(tone, q[2] * (1.0 if half == 0 else .4)), q[1], true)


# ---------------------------------------------------------------- числа шкоди

## Серія влучань у ту саму ціль збирається в одне число, що росте.
func _hurt(f: Figure, amount: int, at: Vector2, color: Color, note: String) -> void:
	_lag[Battle.id_of(f)] = .35
	if amount != 0:
		var merged := false
		for q in _numbers:
			if q.owner == f and q.age < .6 and q.amount > 0 and amount > 0:
				q.amount += amount
				q.age = 0
				q.label.text = "−%d" % q.amount
				merged = true
		if not merged:
			_number(f, amount, ("−%d" if amount > 0 else "+%d") % absi(amount), at + Vector2(0, -70), color, 50, 62)
	var i := 0
	for line in note.split("\n", false):
		_number(f, 0, line, at + Vector2(0, 4 + 30 * i), color, 25, 24)
		i += 1


func _number(f: Figure, amount: int, text: String, at: Vector2, color: Color, size_: int, rise: float) -> void:
	var l := Label.new()
	l.text = text
	l.add_theme_font_size_override("font_size", size_)
	l.add_theme_color_override("font_color", color)
	l.add_theme_constant_override("outline_size", 9)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	l.size = Vector2(300, 70)
	l.pivot_offset = l.size / 2
	l.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(l)
	_numbers.append({"owner": f, "amount": amount, "at": at, "age": 0.0, "label": l, "rise": rise})


func _move_numbers(dt: float) -> void:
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


# ---------------------------------------------------------------- навички й предмети

## Рядки [ключ, назва, малюнок, ціна, опис, чому не можна].
func _choices(items: bool) -> Array:
	var f := _f
	var h := Duel.hero(f)
	var foe := _pick()
	var out := []
	if items:
		var extra := []
		if f.pet:
			var p := War.row("pets", f.pet)
			extra.append("%s: %s" % [p.title, p.benefit[clampi(f.petRank - 1, 0, 2)]])
		if f.potion:
			extra.append("%s: %s" % [War.row("formulas", f.potion).title, War.row("formulas", f.potion).effect])
		if f.runes:
			extra.append("Черга рун: " + " → ".join(f.runes.map(func(t: String) -> String: return War.table().types[t])))
		var more := "".join(extra.map(func(s: String) -> String: return "\n" + s))
		out.append(["potion", "Зілля здоров'я", "skill_k1", "є %d" % f.pots, "Відновлює 35% найбільшого здоров'я." + more, "Зілля закінчилося" if f.pots <= 0 else "Здоров'я повне" if h.hp >= h.maxHp else ""])
		out.append(["mana", "Зілля мани", "skill_m9", "є %d" % f.manaPots, "Відновлює 40% найбільшої мани." + more, "Зілля закінчилося" if f.manaPots <= 0 else "Мана повна" if h.mp >= h.maxMp else ""])
		return out
	if foe and foe.shield > 0:
		out.append([Duel.BREAK, "Пробиття щита", "skill_w2", "%d MP" % Duel.BREAK_COST, "%s, шкода %s, щит %d. Без промаху, подвійна шкода по щиту. Злам зриває підготовку." % [Duel.title(foe), _range(Duel.sunder_range(f, foe)), foe.shield], Duel.break_reason(f, foe)])
	for s: Dictionary in Duel.of_kind(f, "ACTIVE"):
		var lv: int = f.skills[s.id]
		var why := ""
		if Duel.remaining(f, s.id) > 0:
			why = "Перезарядка, ходів %d" % Duel.remaining(f, s.id)
		elif Duel.has(h, "SILENCE"):
			why = "Мовчання"
		elif h.mp < War.mana(s, lv):
			why = "Недостатньо мани"
		var words := War.describe(s, lv, true).replace(" · ", ", ")
		if s.mult > 0 and foe:
			words = "%s, шкода %s%s. " % [War.table().types[s.type], _range(Duel.damage_range(f, foe, s)), " кожному" if s.all else ""] + words
		out.append([s.id, s.name, Realm.skill_icon(s.id), "%d MP" % War.mana(s, lv), words, why])
	return out


func _show_menu() -> void:
	if _panel_of == "":
		_menu.hide_all()
		return
	var h := Duel.hero(_f)
	_menu.show_choices(_panel_of == "items", _choices(_panel_of == "items"), "%d / %d MP" % [h.mp, h.maxMp], "%d / %d HP" % [h.hp, h.maxHp])


func _log() -> void:
	var w := GameWindow.new("Журнал битви")
	w.dress(GameWindow.Kind.DIALOG)
	var lines: Array = _f.log.duplicate()
	lines.reverse()
	var pace := Ui.tabs(["Звичайна швидкість", "Швидше"], int(battle.speed > 1), func(i: int) -> void: battle.speed = 1.6 if i else 1.0)
	w.body.add_child(Ui.column([pace, Ui.scroll(Ui.column(lines.map(func(s: String) -> Control: return Ui.panel(Ui.say(s, 13, Tone.LILAC))), 9))], 12))
	add_child(w)


## Герой і всі вороги одним списком.
func _states() -> void:
	var w := GameWindow.new("Цілі та стан")
	w.dress(GameWindow.Kind.DIALOG)
	var list := []
	for u: Dictionary in _f.units:
		var words := []
		if u.shield > 0:
			words.append("щит %d" % u.shield)
		for e: Dictionary in u.effects:
			words.append("%s, ходів %d" % [War.table().effects[e.type].to_lower(), e.turns])
		if u.id != "hero" and u.hp > 0:
			words.append(Duel.intent(_f, u).to_lower())
		var pic := Ui.icon(Game.look.portrait if u.id == "hero" else "face_" + u.role.to_lower(), 64)
		var part := Meter.new(float(u.hp) / u.maxHp, [Color("a51f3c"), Color("ff7a78")], 13)
		list.append(Ui.panel(Ui.row([pic, Ui.column([Ui.fact("", Duel.title(u), "%d / %d" % [u.hp, u.maxHp] if u.hp > 0 else "переможений"), part, Ui.text(", ".join(words), 18, Tone.FROST)], 3)], 12)))
	w.body.add_child(Ui.scroll(Ui.column(list)))
	add_child(w)


## Портрет у ромбі.
class Portrait:
	extends Control
	var _art: Texture2D
	var _on := false


	func _init(art: Texture2D, side: float, on: bool) -> void:
		_art = art
		_on = on
		custom_minimum_size = Vector2(side, side)
		size_flags_vertical = SIZE_SHRINK_CENTER
		mouse_filter = MOUSE_FILTER_IGNORE


	func _draw() -> void:
		var h := size / 2
		var points := PackedVector2Array([Vector2(h.x, 1), Vector2(size.x - 1, h.y), Vector2(h.x, size.y - 1), Vector2(1, h.y)])
		draw_colored_polygon(points, Color(Tone.NIGHT, .9))
		var uv := PackedVector2Array()
		for p in points:
			uv.append(p / size)
		draw_colored_polygon(points, Color.WHITE, uv, _art)
		points.append(points[0])
		draw_polyline(points, Tone.GOLD if _on else Tone.BRONZE, 3 if _on else 1.6, true)


## Смужка здоров'я чи мани з гострими кінцями й числом посередині.
class Vital:
	extends Control
	var _tone := Color.WHITE
	var _now := 0.0
	var _most := 1.0


	func _init(tone: Color) -> void:
		_tone = tone
		custom_minimum_size = Vector2(120, Ui.dp(19))
		mouse_filter = MOUSE_FILTER_IGNORE


	func show_value(now: float, most: float) -> void:
		if now != _now or most != _most:
			_now = now
			_most = maxf(1, most)
			queue_redraw()


	func _shape(w: float) -> PackedVector2Array:
		var e := size.y * .47
		return PackedVector2Array([Vector2(0, e), Vector2(e, 0), Vector2(size.x - e, 0), Vector2(size.x, e), Vector2(size.x - e, size.y), Vector2(e, size.y)]) if w >= size.x else \
			PackedVector2Array([Vector2(0, e), Vector2(minf(e, w), e - minf(e, w)), Vector2(w, 0), Vector2(w, size.y), Vector2(minf(e, w), e + minf(e, w) * (size.y - e) / e)])


	func _draw() -> void:
		draw_colored_polygon(_shape(size.x), Color(Tone.NIGHT, .863))
		var w := size.x * clampf(_now / _most, 0, 1)
		if w > 1:
			var part := _shape(minf(w, size.x - size.y * .47) if w < size.x else w)
			var ink := PackedColorArray()
			for p in part:
				ink.append(_tone.lerp(Color(_tone, .48), p.y / size.y))
			draw_polygon(part, ink)
		var line := _shape(size.x)
		line.append(line[0])
		draw_polyline(line, Tone.OLD_GOLD, 1.5, true)
		var font := get_theme_font(&"font", &"Label")
		var words := "%d / %d" % [roundi(_now), roundi(_most)]
		draw_string_outline(font, Vector2(0, size.y * .72), words, HORIZONTAL_ALIGNMENT_CENTER, size.x, 18, 5, Color(Tone.NIGHT, .7))
		draw_string(font, Vector2(0, size.y * .72), words, HORIZONTAL_ALIGNMENT_CENTER, size.x, 18, Color.WHITE)


## Золота лінія з ромбом обабіч напису.
class Flourish:
	extends Control
	var _back := false


	func _init(back: bool) -> void:
		_back = back
		size_flags_horizontal = SIZE_EXPAND_FILL
		size_flags_vertical = SIZE_SHRINK_CENTER
		custom_minimum_size.y = 15
		mouse_filter = MOUSE_FILTER_IGNORE


	func _draw() -> void:
		if _back:
			draw_set_transform(Vector2(size.x, 0), 0, Vector2(-1, 1))
		var y := size.y / 2
		var x := size.x * .84
		var r := y * .74
		draw_polyline_colors(PackedVector2Array([Vector2(0, y), Vector2(x - r, y)]), PackedColorArray([Color(Tone.PEACH, 0), Tone.PEACH]), 1.5, true)
		draw_polyline(PackedVector2Array([Vector2(x - r, y), Vector2(x, y - r), Vector2(x + r, y), Vector2(x, y + r), Vector2(x - r, y)]), Tone.PEACH, 1.5, true)
		draw_line(Vector2(x + r, y), Vector2(size.x, y), Tone.PEACH, 1.5, true)


## Скошена кнопка дії: малюнок, назва, підказка шкоди.
class Order:
	extends Button
	var _words := ""
	var _hint := ""
	var _tone := Tone.CORE
	var _main := false
	var _pic := TextureRect.new()
	static var _soft: ShaderMaterial


	func _init(words: String, art: String, tone: Color, main: bool) -> void:
		_words = words
		_tone = tone
		_main = main
		if _soft == null:
			_soft = ShaderMaterial.new()
			_soft.shader = preload("res://shaders/order.gdshader")
		_pic.texture = Ui.tex(art)
		_pic.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		_pic.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		_pic.mouse_filter = MOUSE_FILTER_IGNORE
		_pic.material = _soft
		add_child(_pic)
		size_flags_horizontal = SIZE_EXPAND_FILL
		custom_minimum_size = Vector2(120, Ui.dp(88))
		focus_mode = FOCUS_NONE
		for s: StringName in [&"normal", &"hover", &"pressed", &"hover_pressed", &"disabled", &"focus"]:
			add_theme_stylebox_override(s, StyleBoxEmpty.new())
		resized.connect(_lay)


	func _lay() -> void:
		_pic.position = Vector2(3, 0)
		_pic.size = Vector2(size.x, size.y * (.64 if _hint else .73))


	func set_words(words: String, hint: String) -> void:
		if words != _words or hint != _hint:
			_words = words
			_hint = hint
			_lay()
			queue_redraw()


	func _draw() -> void:
		var a := .64 if disabled else 1.0
		self_modulate.a = a
		_pic.modulate.a = a
		var w := size.x
		var h := size.y
		var d := w * .135
		var r := h * .075
		var lit := _main and not disabled
		if lit:
			draw_texture_rect(Ui.halo(), Rect2(-w * .23, h / 2 - w * .73, w * 1.46, w * 1.46), false, Color(1, .75, .35, .6))
		var points := PackedVector2Array([Vector2(d + r, 0), Vector2(w - r, 0), Vector2(w, r), Vector2(w - d, h - r), Vector2(w - d - r, h), Vector2(r, h), Vector2(0, h - r), Vector2(d, r)])
		draw_colored_polygon(points, Tone.TWILIGHT)
		var ink := PackedColorArray()
		for p in points:
			ink.append(Color(_tone, .34).lerp(Color(Tone.NIGHT, .863), p.y / h))
		draw_polygon(points, ink)
		if is_pressed():
			draw_colored_polygon(points, Color(Tone.GOLD, .14))
		points.append(points[0])
		draw_polyline(points, Tone.GOLD if lit else Tone.OLD_GOLD, 3 if lit else 1.6, true)
		var x := w * .075
		var k := Ui.dp(3)
		var y := h - k * 1.6
		draw_polyline(PackedVector2Array([Vector2(x - k, y - k * 2.8), Vector2(x - k * .6, y - k * .9), Vector2(x + k * .4, y - k * .8), Vector2(x + k, y), Vector2(x + k * 1.6, y + k * .5), Vector2(x + k * 4, y)]), Tone.PEACH, 1.2, true)
		draw_circle(Vector2(x, y), k * .45, Tone.PEACH, true, -1, true)
		var font := get_theme_font(&"font", &"Label")
		draw_string(font, Vector2(-4, h - (30 if _hint else 11)), _words, HORIZONTAL_ALIGNMENT_CENTER, w, 20, Tone.IVORY)
		if _hint:
			draw_string(font, Vector2(-4, h - 9), _hint, HORIZONTAL_ALIGNMENT_CENTER, w, 18, Tone.GOLD)


## Коло енергії: повне вмикає ультимативну навичку.
class Ultimate:
	extends Button
	var _energy := 0
	var _open := false
	var _t := 0.0


	func _init() -> void:
		flat = true
		focus_mode = FOCUS_NONE
		custom_minimum_size = Vector2(Ui.dp(54), Ui.dp(54))
		size_flags_vertical = SIZE_SHRINK_CENTER
		tooltip_text = "Ультимативна навичка"
		for s: StringName in [&"normal", &"hover", &"pressed", &"hover_pressed", &"disabled", &"focus"]:
			add_theme_stylebox_override(s, StyleBoxEmpty.new())


	func show_state(energy: int, open: bool) -> void:
		_energy = energy
		_open = open
		disabled = not open
		queue_redraw()


	func _process(dt: float) -> void:
		_t += dt
		if _open:
			queue_redraw()


	func _draw() -> void:
		var c := size / 2
		var r := size.x / 2 - 3
		var g := size.x * (.75 + (.05 * sin(_t * 5) if _open else 0.0))
		draw_texture_rect(Ui.halo(), Rect2(c - Vector2.ONE * g, Vector2.ONE * g * 2), false, Color(1, .8, .4, .9) if _open else Color(Tone.VIOLET, .7))
		draw_circle(c, r, Tone.NIGHT, true, -1, true)
		draw_texture_rect(Ui.halo(), Rect2(c - Vector2.ONE * r, Vector2.ONE * r * 2), false, Color(Tone.CORE, .9))
		draw_arc(c, r, 0, TAU, 60, Tone.OLD_GOLD, 2.3, true)
		if _energy > 0:
			draw_arc(c, r - 6, -PI / 2, -PI / 2 + TAU * _energy / 100, 60, Tone.GOLD if _open else Tone.VIOLET, 4.5, true)
		var font := get_theme_font(&"font", &"Label")
		draw_string(font, Vector2(0, c.y + 6), "Ульта" if _open else "%d%%" % _energy, HORIZONTAL_ALIGNMENT_CENTER, size.x, 18, Tone.GOLD if _open else Tone.IVORY)
