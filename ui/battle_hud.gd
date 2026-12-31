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
var _title := Ui.label("", 34, Tone.GOLD, false)
var _title_tween: Tween

var _plates := Control.new()
var _taps := Control.new()
var _place := PanelContainer.new()
var _queue := HBoxContainer.new()
var _hero_box := PanelContainer.new()
var _note := Ui.text("", 20, Tone.IVORY)
var _orders := {}
var _ult: Ultimate
var _menu := MarginContainer.new()
var _hp := HealthBar.new()
var _mp := HealthBar.new()
var _state := Ui.text("", 17, Tone.FROST)
var _fast: Button


func _ready() -> void:
	theme = preload("res://ui/amethyst.tres")
	add_to_group("battle_hud")
	Screens.hush = true
	Sound.score("fight")
	Sound.around({"field": .5})
	battle.act_started.connect(_say)
	battle.hurt.connect(_hurt)
	battle.idle.connect(_refresh)
	for layer: Control in [_plates, _taps, _menu]:
		layer.set_anchors_preset(PRESET_FULL_RECT)
		layer.mouse_filter = MOUSE_FILTER_IGNORE
		add_child(layer)
	_plates.draw.connect(_draw_plates)
	_build_top()
	_build_bottom()
	_title.set_anchors_and_offsets_preset(PRESET_TOP_WIDE)
	_title.offset_top = 76
	_title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_title.add_theme_constant_override("outline_size", 10)
	_title.modulate.a = 0
	_title.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_title)
	_refresh()


func _exit_tree() -> void:
	Screens.hush = false


var _f: Dictionary:
	get: return battle.fight


# ---------------------------------------------------------------- будова

func _build_top() -> void:
	var top := Ui.row([], 10)
	top.set_anchors_and_offsets_preset(PRESET_TOP_WIDE)
	top.offset_left = 16
	top.offset_right = -16
	top.offset_top = 8
	top.mouse_filter = MOUSE_FILTER_IGNORE
	_place.size_flags_vertical = SIZE_SHRINK_BEGIN
	_place.custom_minimum_size.x = 250
	_queue.size_flags_horizontal = SIZE_EXPAND_FILL
	_queue.size_flags_vertical = SIZE_SHRINK_BEGIN
	_queue.alignment = BoxContainer.ALIGNMENT_CENTER
	_queue.add_theme_constant_override("separation", 6)
	_fast = Ui.button("×1", func() -> void:
		battle.speed = 1.6 if battle.speed == 1.0 else 1.0
		_fast.text = "×1" if battle.speed == 1.0 else "×1,6", "", &"Tab")
	top.add_child(_place)
	top.add_child(_queue)
	for b: Button in [_fast, Ui.button("Журнал", _log, "gem_book", &"Tab"), Ui.button("Відступ", _ask_retreat, "gem_back", &"Tab")]:
		b.size_flags_vertical = SIZE_SHRINK_BEGIN
		b.custom_minimum_size.y = 50
		top.add_child(b)
	add_child(top)


func _build_bottom() -> void:
	var low := Ui.row([], 14)
	low.set_anchors_and_offsets_preset(PRESET_BOTTOM_WIDE)
	low.offset_left = 16
	low.offset_right = -16
	low.offset_top = -108
	low.offset_bottom = -10
	low.grow_vertical = GROW_DIRECTION_BEGIN
	low.mouse_filter = MOUSE_FILTER_IGNORE
	_hp.custom_minimum_size = Vector2(210, 41)
	_hp.title = "Здоров'я"
	_hp.tone = Color("a51f3c")
	_mp.custom_minimum_size = Vector2(210, 41)
	_mp.title = "Мана"
	_mp.tone = Color("2a5cb8")
	_mp.tone_top = Color("7fb6ff")
	_ult = Ultimate.new()
	_ult.pressed.connect(_do.bind("ultimate"))
	var face := Ui.face(Game.look.portrait, 74)
	var me := Button.new()
	me.theme_type_variation = &"Quiet"
	me.custom_minimum_size = Vector2(78, 78)
	me.size_flags_vertical = SIZE_SHRINK_CENTER
	me.pressed.connect(_states)
	face.position = Vector2(2, 2)
	face.size = Vector2(74, 74)
	me.add_child(face)
	_state.add_theme_constant_override("outline_size", 6)
	_state.add_theme_color_override("font_outline_color", Tone.NIGHT)
	_hero_box.theme_type_variation = &"Board"
	_hero_box.size_flags_vertical = SIZE_SHRINK_END
	var slim := get_theme_stylebox(&"panel", &"Board").duplicate() as StyleBox
	slim.set_content_margin_all(12)
	slim.content_margin_left = 18
	_hero_box.add_theme_stylebox_override(&"panel", slim)
	var bars := Ui.column([_hp, _mp], 0)
	bars.custom_minimum_size.x = 214
	bars.size_flags_vertical = SIZE_SHRINK_CENTER
	_hero_box.add_child(Ui.row([me, bars, _ult], 10))
	_hero_box.custom_minimum_size.x = 440
	var mine := Ui.column([_state, _hero_box], 4)
	mine.size_flags_horizontal = SIZE_FILL
	mine.alignment = BoxContainer.ALIGNMENT_END
	mine.mouse_filter = MOUSE_FILTER_IGNORE
	low.add_child(mine)
	var line := Ui.row([], 9)
	for q: Array in ORDERS:
		var b := Order.new(q[1], q[2])
		b.pressed.connect(_order.bind(q[0]))
		_orders[q[0]] = b
		line.add_child(b)
	_note.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_note.add_theme_constant_override("outline_size", 7)
	_note.add_theme_color_override("font_outline_color", Tone.NIGHT)
	_note.max_lines_visible = 2
	var right := Ui.column([_note, line], 4)
	right.alignment = BoxContainer.ALIGNMENT_END
	right.mouse_filter = MOUSE_FILTER_IGNORE
	low.add_child(right)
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
		_hp.show_value(v.hp, maxf(_shown.hero, v.hp), v.most)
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
	_refresh()
	var won: bool = _f.status == "WON"
	Sound.play("reward" if won else "armor")
	if won:
		battle.hero.play("cheer", 0.0)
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
	GameWindow.ask(self, "Відступити?", words, "Відступити", retreat)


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
	var note := "Хід %d" % f.ht
	if f.rift.type == "DUNGEON":
		note = "%s, хід %d" % ["Кімната %d із 4" % (1 if f.wave == 1 else 4) if f.depthsV1 else "Хвиля %d із 2" % f.wave, f.ht]
	_place.add_child(Ui.column([Ui.text(BattleScenes.title(f), 21, Tone.GOLD), Ui.label(note, 17, Tone.DIM)], 0))
	Ui.clear(_queue)
	var turns := Duel.queue(f)
	for i in turns.size():
		var id: String = turns[i]
		var p := Ui.face(Game.look.portrait if id == "hero" else "face_" + String(Duel.unit(f, id).role).to_lower(), 54 if i == 0 else 44, true)
		p.modulate = Color.WHITE if i == 0 else Color(.82, .78, .88)
		_queue.add_child(p)
	var h := Duel.hero(f)
	_mp.show_value(h.mp, h.mp, h.maxMp)
	var words := []
	if h.shield > 0:
		words.append("Щит %d" % h.shield)
	for e: Dictionary in h.effects:
		words.append("%s %d" % [War.table().effects[e.type], e.turns])
	_state.text = ", ".join(words)
	_ult.show_state(f.energy, mine_ult(), Duel.ultimate(f))
	var fin: bool = foe and Duel.finishable(foe)
	var type := Duel.basic_type(f)
	var threats := Duel.foes(f).filter(func(u: Dictionary) -> bool: return u.hp > 0 and Duel.charging(u))
	(_orders.attack as Order).set_words("Добити" if fin else "Атака" if type == "PHYSICAL" else War.table().types[type], _range(Duel.damage_range(f, foe)) if foe else "")
	(_orders.defend as Order).set_words("Захист", "↓ " + _range(Duel.cast_range(f, threats[0], true)) if threats and threats[0].charge == 1 else "")
	for k: String in _orders:
		(_orders[k] as Button).disabled = not mine
	_note.add_theme_color_override("font_color", Tone.IVORY)
	if _over:
		_note.text = ""
	elif battle.busy():
		_note.text = ""
	elif threats:
		var u: Dictionary = threats[0]
		_note.add_theme_color_override("font_color", Tone.PEACH)
		_note.text = "%s: %s, %s, шкода %s\nСлабке місце: %s, щит %d" % [Duel.title(u), u_low(Duel.cast_title(u)), {1: "відповісти можна 1 хід", 2: "відповісти можна 2 ходи"}.get(int(u.charge), "зараз"), _range(Duel.cast_range(f, u)), War.table().types[Duel.weak_point(u)].to_lower(), u.shield]
	elif foe:
		_note.text = "%s. Ціль: %s%s" % ["Твій хід" if mine else "Хід ворога", Duel.title(foe), ", фаза " + Duel.phase_name(foe).get_slice(" · ", 0) if Duel.phase(foe) > 0 else ", щит %d" % foe.shield if foe.shield > 0 else ", готує: " + u_low(Duel.intent(f, foe))]
	if not mine and _panel_of:
		_panel_of = ""
	_show_menu()


static func u_low(t: String) -> String:
	return t.to_lower().trim_suffix("!")


func mine_ult() -> bool:
	return not battle.busy() and not _over and Duel.can_ultimate(_f)


static func _range(v: Vector2i) -> String:
	return str(v.x) if v.x == v.y else "%d–%d" % [v.x, v.y]


func _say(text: String, color: Color) -> void:
	_title.text = text
	_title.add_theme_color_override("font_color", color)
	if _title_tween:
		_title_tween.kill()
	_title.pivot_offset = _title.size / 2
	_title.scale = Vector2.ONE * 1.2
	_title.modulate.a = 1
	_title_tween = create_tween()
	_title_tween.tween_property(_title, "scale", Vector2.ONE, .22).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	_title_tween.tween_interval(1.1)
	_title_tween.tween_property(_title, "modulate:a", 0, .4)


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
	var font := get_theme_font(&"font", &"Label")
	var chosen: String = _pick().get("id", "")
	for m in battle.foes:
		var v: Dictionary = battle.vital.get(m.id, {})
		if v.is_empty() or not m.alive():
			continue
		var u := Duel.unit(_f, m.id)
		var at := _top(m)
		var w: float = [190, 190, 190, 156, 124, 108][mini(battle.foes.size(), 5)]
		at.x = clampf(at.x, w / 2 + 8, size.x - w / 2 - 8)
		at.y = maxf(at.y, 96)
		var n := 18 if w > 150 else 15
		var box := Rect2(at.x - w / 2, at.y, w, 10)
		var on := m.id == chosen
		_plates.draw_string_outline(font, box.position + Vector2(0, -7), Duel.title(u), HORIZONTAL_ALIGNMENT_LEFT, w * .72, n, 7, Tone.NIGHT)
		_plates.draw_string(font, box.position + Vector2(0, -7), Duel.title(u), HORIZONTAL_ALIGNMENT_LEFT, w * .72, n, Tone.GOLD if on else Tone.IVORY)
		_plates.draw_string_outline(font, box.position + Vector2(0, -7), str(roundi(v.hp)), HORIZONTAL_ALIGNMENT_RIGHT, w, n, 7, Tone.NIGHT)
		_plates.draw_string(font, box.position + Vector2(0, -7), str(roundi(v.hp)), HORIZONTAL_ALIGNMENT_RIGHT, w, n, Tone.IVORY)
		_plates.draw_rect(box.grow(2.5), Color(Tone.GOLD, .95) if on else Color(.07, .02, .094, .9))
		_plates.draw_rect(box, Tone.NIGHT)
		var most := maxf(1, v.most)
		_plates.draw_rect(Rect2(box.position, Vector2(w * clampf(_shown.get(m.id, v.hp) / most, 0, 1), 10)), Color("ffe3a8"))
		_plates.draw_rect(Rect2(box.position, Vector2(w * v.hp / most, 10)), Color("a51f3c"))
		_plates.draw_rect(Rect2(box.position, Vector2(w * v.hp / most, 4)), Color("ff7a78"))
		var y := box.end.y + 4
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
			var c := Vector2(box.position.x - 24, box.position.y + 3)
			var pulse := .6 + .4 * sin(Time.get_ticks_msec() / 160.0)
			_plates.draw_circle(c, 17, Color(Tone.DANGER, pulse), true, -1, true)
			_plates.draw_string(font, c + Vector2(-20, 9), str(int(u.charge)) if u.charge > 0 else "!", HORIZONTAL_ALIGNMENT_CENTER, 40, 24, Color.WHITE)
		if on and not battle.busy():
			var g := battle.on_screen(m.home + Vector2(0, 4))
			var r := (g.y - at.y) * .3
			var ring := PackedVector2Array()
			for i in 41:
				ring.append(g + Vector2.from_angle(TAU * i / 40) * Vector2(r, r * .22))
			_plates.draw_polyline(ring, Color(Tone.GOLD, .85), 2.5, true)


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
	Ui.clear(_menu)
	_menu.mouse_filter = MOUSE_FILTER_IGNORE
	if _panel_of == "":
		return
	for m: Array in [["left", 480], ["right", 16], ["bottom", 190], ["top", 150]]:
		_menu.add_theme_constant_override("margin_" + m[0], m[1])
	var all := _choices(_panel_of == "items")
	var line := Ui.row([], 9)
	var picked := []
	for c: Array in all:
		if c[0] == _chosen:
			picked = c
	if picked.is_empty() and all:
		picked = all[0]
		_chosen = picked[0]
	for c: Array in all:
		var b := Button.new()
		b.theme_type_variation = &"Raised" if c[0] == _chosen else &"Tab"
		b.size_flags_horizontal = SIZE_EXPAND_FILL
		b.pressed.connect(func() -> void:
			if _chosen == c[0] and c[5] == "":
				_do(c[0])
			else:
				_chosen = c[0]
				_show_menu())
		var pic := Ui.icon(c[2], 58)
		pic.modulate.a = 1.0 if c[5] == "" else .45
		pic.size_flags_horizontal = SIZE_SHRINK_CENTER
		line.add_child(Ui.fit(b, Ui.column([pic, _mid(c[1], 17, Tone.IVORY), _mid(c[3], 17, Tone.FROST if c[5] == "" else Tone.PEACH)], 1), Vector2(6, 6)))
	var kids: Array = [line]
	if picked:
		kids.append(Ui.row([Ui.text(picked[4], 18), Ui.off(Ui.button(picked[5] if picked[5] else "Випити" if _panel_of == "items" else "Застосувати", _do.bind(picked[0]), "gem_check"), picked[5] != "")], 12))
	else:
		kids.append(Ui.text("Активні навички можна спорядити поза боєм.", 20))
	var box := Ui.panel(Ui.column(kids, 8), &"Board")
	box.size_flags_vertical = SIZE_SHRINK_END
	box.mouse_filter = MOUSE_FILTER_STOP
	_menu.add_child(box)


static func _mid(words: String, n: int, tone: Color) -> Label:
	var l := Ui.text(words, n, tone)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	return l


func _log() -> void:
	var w := GameWindow.new("Журнал битви", 900)
	var lines: Array = _f.log.duplicate()
	lines.reverse()
	w.body.add_child(Ui.scroll(Ui.column(lines.map(func(s: String) -> Control: return Ui.text(s, 20)), 7)))
	add_child(w)


## Герой і всі вороги одним списком.
func _states() -> void:
	var w := GameWindow.new("Стан бою", 1000)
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


## Кнопка дії з малюнком і підказкою шкоди.
class Order:
	extends Button
	static var _lit := ShaderMaterial.new()
	var _words := ""
	var _hint := ""
	var _art: Texture2D
	var _pic := TextureRect.new()


	func _init(words: String, art: String) -> void:
		_words = words
		_art = Ui.tex(art)
		_lit.shader = preload("res://shaders/lit_icon.gdshader")
		_pic.texture = _art
		_pic.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		_pic.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT
		_pic.position = Vector2(10, 4)
		_pic.size = Vector2(68, 70)
		_pic.mouse_filter = MOUSE_FILTER_IGNORE
		_pic.material = _lit
		add_child(_pic)
		size_flags_horizontal = SIZE_EXPAND_FILL
		custom_minimum_size = Vector2(120, 78)
		focus_mode = FOCUS_NONE


	func set_words(words: String, hint: String) -> void:
		if words != _words or hint != _hint:
			_words = words
			_hint = hint
			queue_redraw()


	func _draw() -> void:
		var a := .45 if disabled else 1.0
		var k := 70.0 / _art.get_height()
		_pic.modulate.a = a
		var font := get_theme_font(&"font", &"Button")
		var x := 16 + _art.get_width() * k
		var w := size.x - x - 6
		draw_string(font, Vector2(x, size.y / 2 + (0 if _hint else 7)), _words, HORIZONTAL_ALIGNMENT_LEFT, w, 21, Color(Tone.IVORY, a))
		if _hint:
			draw_string(font, Vector2(x, size.y / 2 + 24), _hint, HORIZONTAL_ALIGNMENT_LEFT, w, 18, Color(Tone.GOLD, a))


## Кільце енергії: повне вмикає ультимативну навичку.
class Ultimate:
	extends Button
	var _energy := 0
	var _open := false
	var _icon: Texture2D
	var _t := 0.0


	func _init() -> void:
		flat = true
		focus_mode = FOCUS_NONE
		custom_minimum_size = Vector2(92, 84)
		size_flags_vertical = SIZE_SHRINK_CENTER
		for s: StringName in [&"normal", &"hover", &"pressed", &"hover_pressed", &"disabled", &"focus"]:
			add_theme_stylebox_override(s, StyleBoxEmpty.new())


	func show_state(energy: int, open: bool, s: Dictionary) -> void:
		_energy = energy
		_open = open
		disabled = not open
		_icon = Ui.tex(Realm.skill_icon(s.id) if s else "skill_awakening")
		queue_redraw()


	func _process(dt: float) -> void:
		_t += dt
		if _open:
			queue_redraw()


	func _draw() -> void:
		var c := size / 2
		if _open:
			var r := 57 + 6 * sin(_t * 5)
			draw_texture_rect(Ui.halo(), Rect2(c - Vector2.ONE * r, Vector2.ONE * r * 2), false, Color(1, .8, .4, .9))
		draw_circle(c, 40, Tone.NIGHT, true, -1, true)
		if _icon:
			draw_texture_rect(_icon, Rect2(c - Vector2.ONE * 28, Vector2.ONE * 56), false, Color(1, 1, 1, 1.0 if _open else .5))
		draw_arc(c, 39, 0, TAU, 60, Tone.STONE, 7, true)
		draw_arc(c, 39, -PI / 2, -PI / 2 + TAU * _energy / 100, 60, Tone.GOLD if _open else Tone.VIOLET, 7, true)
		if not _open:
			var font := get_theme_font(&"font", &"Label")
			draw_string_outline(font, c + Vector2(-40, 9), "%d%%" % _energy, HORIZONTAL_ALIGNMENT_CENTER, 80, 24, 8, Tone.NIGHT)
			draw_string(font, c + Vector2(-40, 9), "%d%%" % _energy, HORIZONTAL_ALIGNMENT_CENTER, 80, 24, Tone.IVORY)
