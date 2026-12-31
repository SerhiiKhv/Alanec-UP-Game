class_name BattleMenu
extends Control
## Навички й предмети в бою. Три вигляди: посередині, збоку, смужка внизу.

signal applied(key: String)
signal shut

const FILE := "user://battle_menu.cfg"

var _layout := 3
var _pick := ""
var _last := []


func _init() -> void:
	mouse_filter = MOUSE_FILTER_IGNORE
	var c := ConfigFile.new()
	if c.load(FILE) == OK:
		_layout = clampi(c.get_value("menu", "look", 3), 1, 3)


func hide_all() -> void:
	Ui.clear(self)
	_pick = ""


## Рядки [ключ, назва, малюнок, ціна, опис, чому не можна].
func show_choices(items: bool, all: Array, mana: String, health: String) -> void:
	_last = [items, all, mana, health]
	Ui.clear(self)
	var chosen := all.filter(func(c: Array) -> bool: return c[0] == _pick)
	if chosen.is_empty():
		chosen = all.filter(func(c: Array) -> bool: return c[5] == "")
	var now: Array = chosen[0] if chosen else all[0] if all else []
	_pick = now[0] if now else ""
	var veil := ColorRect.new()
	veil.color = Color(0, 0, 0, .18 if _layout == 3 else .42)
	veil.set_anchors_preset(PRESET_FULL_RECT)
	veil.gui_input.connect(func(e: InputEvent) -> void:
		if e is InputEventMouseButton and e.pressed:
			shut.emit())
	add_child(veil)
	var room: Vector2 = [Vector2(minf(Ui.dp(820), size.x * .92), size.y * .82), Vector2(size.x * .5, size.y - Ui.dp(20)), Vector2(size.x - Ui.dp(32), size.y * .47)][_layout - 1]
	var box := JewelBox.new()
	box.fill = PackedColorArray([Color(Tone.SLATE, .98), Color(Tone.NIGHT, .988)])
	box.edge = PackedColorArray([Tone.GOLD, Tone.BRONZE, Tone.PEACH])
	box.edge_width = 1.5
	box.radius = Ui.dp(14)
	for m: Array in [["left", 20], ["right", 20], ["top", 6], ["bottom", 10]]:
		box.set("content_margin_" + m[0], float(m[1]))
	var p := PanelContainer.new()
	p.add_theme_stylebox_override("panel", box)
	p.size = room
	p.position = [(size - room) / 2, Vector2(size.x - room.x - Ui.dp(14), Ui.dp(10)), Vector2(Ui.dp(16), size.y - room.y - Ui.dp(8))][_layout - 1]
	add_child(p)
	var name_ := Ui.glow("Предмети" if items else "Навички", 18)
	name_.size_flags_horizontal = SIZE_EXPAND_FILL
	var have := Ui.say(health if items and _pick != "mana" else mana, 12, Tone.FROST, false, false)
	have.size_flags_horizontal = SIZE_SHRINK_END
	var line := TextureRect.new()
	line.texture = Ui.fade3(Color(Tone.GOLD, .75))
	line.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	line.custom_minimum_size.y = 1.5
	var words := Ui.column([], 0)
	if now:
		if now[5]:
			words.add_child(Ui.glow(now[5], 12, Tone.PEACH))
		words.add_child(Ui.say("%s  ·  %s" % [now[1], String(now[4]).replace("\n", "  ·  ")], 12))
	else:
		words.add_child(Ui.say("Активні навички можна спорядити поза боєм.", 13))
	var go := Ui.fight("Випити" if items else "Застосувати", func() -> void: applied.emit(_pick), Tone.RAISED, "", not now.is_empty() and now[5] == "")
	go.custom_minimum_size = Vector2(Ui.dp(142), Ui.dp(40))
	go.size_flags_vertical = SIZE_SHRINK_CENTER
	var about := Ui.scroll(words)
	var low: Control = Ui.column([about, go], 6) if _layout == 2 else Ui.row([about, go], 12)
	low.size_flags_vertical = SIZE_EXPAND_FILL
	p.add_child(Ui.column([Ui.row([name_, have, _control("Вигляд %d" % _layout, _next_look), _control("×", shut.emit)], 9), line, _cards(all, room), low], 6))


func _cards(all: Array, room: Vector2) -> Control:
	var slim := _layout == 3
	var side := _layout == 2
	var gap := int(Ui.dp(6))
	var tall := maxf(Ui.dp(52), room.y * .31) if slim else room.y * (.45 if side else .48)
	var kids: Array = []
	for c: Array in all:
		var on: bool = c[0] == _pick
		var b := Button.new()
		b.focus_mode = FOCUS_NONE
		b.mouse_filter = MOUSE_FILTER_PASS
		b.size_flags_horizontal = SIZE_EXPAND_FILL
		for k: StringName in [&"normal", &"hover", &"pressed", &"hover_pressed"]:
			var box := JewelBox.new()
			box.fill = PackedColorArray([Tone.MULBERRY, Color("241036")] if on else [Tone.SLATE, Tone.TWILIGHT])
			box.edge = PackedColorArray([Tone.GOLD if on else Tone.RAISED])
			box.edge_width = 2.3 if on else 1.5
			box.radius = Ui.dp(8)
			b.add_theme_stylebox_override(k, box)
		b.pressed.connect(func() -> void:
			_pick = c[0]
			show_choices.callv(_last))
		var art := Ui.icon(c[2], Ui.dp(36) if slim else Ui.dp(56))
		art.modulate.a = 1.0 if c[5] == "" else .5
		var title := Ui.glow(c[1], 12 if slim else 13, Tone.IVORY)
		title.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		title.size_flags_horizontal = SIZE_EXPAND_FILL
		var cost := Ui.say(c[3], 12, Tone.FROST if c[5] == "" else Tone.PEACH, false, false)
		if slim:
			var both := Ui.column([title, cost], -3)
			both.size_flags_vertical = SIZE_SHRINK_CENTER
			Ui.fit(b, Ui.row([art, both], 8), Vector2(8, 4))
			b.custom_minimum_size.x = Ui.dp(142)
		else:
			title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			cost.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			art.size_flags_horizontal = SIZE_SHRINK_CENTER
			Ui.fit(b, Ui.column([art, title, cost], 0), Vector2(6, 6))
			b.custom_minimum_size.x = Ui.dp(112)
		b.size_flags_vertical = SIZE_EXPAND_FILL
		kids.append(b)
	var s := ScrollContainer.new()
	s.custom_minimum_size.y = tall
	s.size_flags_horizontal = SIZE_EXPAND_FILL
	if side:
		s.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
		s.add_child(Ui.grid(2, kids, gap))
	else:
		s.vertical_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
		s.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_SHOW_NEVER
		var r := Ui.row(kids, gap)
		r.size_flags_vertical = SIZE_EXPAND_FILL
		s.add_child(r)
	return s


func _next_look() -> void:
	_layout = _layout % 3 + 1
	var c := ConfigFile.new()
	c.set_value("menu", "look", _layout)
	c.save(FILE)
	show_choices.callv(_last)


static func _control(words: String, action: Callable) -> Button:
	var b := Ui.marker(words, action)
	b.custom_minimum_size = Vector2(Ui.dp(40), Ui.dp(34))
	b.add_theme_font_size_override("font_size", Ui.sp(18 if words == "×" else 12))
	return b
