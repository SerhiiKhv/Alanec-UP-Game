extends Control
## Майстерня анімацій. Запускається з редактора кнопкою «Анімації» і править battle/hero/clips.json та battle/foes/clips.json.

const HeroPuppet := preload("res://studio/hero_puppet.gd")
const FoePuppet := preload("res://studio/foe_puppet.gd")
const Timeline := preload("res://studio/timeline.gd")
const Overlay := preload("res://studio/overlay.gd")
const CAST := [["HERO", "Герой"], ["TANK", "Голем"], ["GRUNT", "Тінь"], ["BERSERK", "Берсерк"], ["ASSASSIN", "Привид"], ["BOSS", "Вартовий"], ["EMBER", "Таур"], ["FROST", "Мара"], ["HEALER", "Жрець"], ["MAGE", "Чаклун"]]
const SPEEDS := [[1.0, "×1"], [.5, "×0,5"], [.25, "×0,25"], [.1, "×0,1"]]
const HELP := "Тягни точки на персонажі. Ключ з'явиться сам у вибраний час.\nЗолоті точки повертають, зелені пересувають.\nКоліщатко наближає, права кнопка пересуває вид.\nПодвійний клік на доріжці додає ключ, Delete прибирає.\nПробіл: показ. Стрілки: на кадр. Ctrl+Z, Ctrl+S."

var battle: Battle
var puppet: RefCounted
var time := 0.0
var playing := false
## Куди зберігати; перевірка пише в окрему теку.
var folder := ""

var _view := SubViewport.new()
var _over := Overlay.new()
var _line := Timeline.new()
var _side := VBoxContainer.new()
var _top := HBoxContainer.new()
var _clips := OptionButton.new()
var _note := Label.new()
var _play: Button
var _loop := CheckBox.new()
var _dots := CheckBox.new()
var _speed := 1.0
var _undo: Array[Dictionary] = []
var _redo: Array[Dictionary] = []
var _dirty := {}


func _ready() -> void:
	get_window().content_scale_size = Vector2i(1600, 900)
	get_window().title = "Анімації"
	if DisplayServer.get_name() != "headless" and not get_window().is_embedded():
		get_window().mode = Window.MODE_MAXIMIZED
	set_anchors_preset(PRESET_FULL_RECT)
	var back := ColorRect.new()
	back.color = Color("100618")
	back.set_anchors_preset(PRESET_FULL_RECT)
	add_child(back)
	var frame := SubViewportContainer.new()
	frame.stretch = true
	frame.mouse_filter = MOUSE_FILTER_IGNORE
	_view.size_2d_override = Vector2i(1300, 600)
	_view.size_2d_override_stretch = true
	_view.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	frame.add_child(_view)
	_place(frame, Rect2(12, 64, 1204, 556))
	battle = preload("res://battle/colosseum.tscn").instantiate()
	var hud := battle.get_node("HudLayer")
	battle.remove_child(hud)
	hud.free()
	_view.add_child(battle)
	battle.set_process(false)
	_over.battle = battle
	_over.focus_mode = FOCUS_CLICK
	_place(_over, Rect2(12, 64, 1204, 556))
	_place(_line, Rect2(12, 632, 1204, 256))
	_top.add_theme_constant_override("separation", 8)
	_place(_top, Rect2(12, 10, 1576, 46))
	_side.add_theme_constant_override("separation", 8)
	var scroll := ScrollContainer.new()
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	_side.size_flags_horizontal = SIZE_EXPAND_FILL
	scroll.add_child(_side)
	_place(scroll, Rect2(1232, 64, 356, 824))
	_build_top()
	_line.sought.connect(seek)
	_line.chose.connect(choose)
	_line.lifted.connect(remember)
	_line.moved.connect(func(r: String, i: int, t: float) -> void:
		puppet.set_time(r, i, t)
		time = puppet.time_of(r, puppet.now()[r][i])
		_touch())
	_line.added.connect(func(r: String, t: float) -> void:
		remember()
		choose(r, puppet.add_key(r, t))
		_touch())
	_over.lifted.connect(func() -> void:
		playing = false
		_mark_play()
		remember())
	_over.dragged.connect(_pull)
	_over.zoomed.connect(func(by: float, at: Vector2) -> void:
		var z := clampf(battle._look.z * by, 1, 4)
		var k := 1 - battle._look.z / z
		battle._look = Vector3(lerpf(battle._look.x, at.x, k), lerpf(battle._look.y, at.y, k), z))
	_over.panned.connect(func(by: Vector2) -> void: battle._look += Vector3(by.x, by.y, 0))
	take("HERO")


func _place(c: Control, r: Rect2) -> void:
	c.position = r.position
	c.size = r.size
	add_child(c)


func _build_top() -> void:
	var who := OptionButton.new()
	for q: Array in CAST:
		who.add_item(q[1])
	who.item_selected.connect(func(i: int) -> void: take(CAST[i][0]))
	_clips.item_selected.connect(func(i: int) -> void: pick(puppet.names()[i]))
	var speed := OptionButton.new()
	for q: Array in SPEEDS:
		speed.add_item(q[1])
	speed.item_selected.connect(func(i: int) -> void: _speed = SPEEDS[i][0])
	_loop.text = "По колу"
	_loop.button_pressed = true
	_dots.text = "Точки"
	_dots.button_pressed = true
	_dots.toggled.connect(func(on: bool) -> void: _over.active = on)
	_play = _button("Показати", toggle)
	_note.size_flags_horizontal = SIZE_EXPAND_FILL
	_note.clip_text = true
	_note.add_theme_font_size_override("font_size", 17)
	for c: Control in [who, _clips, _play, speed, _loop, _dots, _note, _button("Назад", undo), _button("Вперед", redo), _button("Зберегти", save)]:
		c.focus_mode = FOCUS_NONE
		c.custom_minimum_size.y = 42
		c.add_theme_font_size_override("font_size", 17)
		_top.add_child(c)
	who.custom_minimum_size.x = 140
	_clips.custom_minimum_size.x = 240
	_play.custom_minimum_size.x = 120


func _button(words: String, action: Callable) -> Button:
	var b := Button.new()
	b.text = words
	b.pressed.connect(action)
	return b


func say(words: String, tone := Tone.MINT) -> void:
	_note.text = words
	_note.add_theme_color_override("font_color", tone)


# ---------------------------------------------------------------- вибір

## На арені завжди двоє: герой і ворог. Правиться один із них.
func take(role: String) -> void:
	var foe := "TANK" if role == "HERO" else role
	var unit := func(id: String, r: String) -> Dictionary: return {"id": id, "role": r, "hp": 100, "maxHp": 100, "shield": 0, "charge": -1, "effects": []}
	var f := {"rift": {"type": "TRAINING"}, "units": [unit.call("hero", ""), unit.call("e1", foe)]}
	battle.fight = f
	battle._golem_up.clear()
	battle._line_up(f)
	battle.sync()
	battle.hero.play("")
	battle.hero.step(0)
	battle.foes[0].step(0, battle.hero.rig.home)
	puppet = HeroPuppet.new(battle) if role == "HERO" else FoePuppet.new(battle)
	_over.puppet = puppet
	_line.puppet = puppet
	_clips.clear()
	for n: String in puppet.names():
		_clips.add_item(puppet.title(n))
	_undo.clear()
	_redo.clear()
	pick(puppet.clip)
	say("Рухи спільні для семи ворогів із намальованих поз" if role not in ["HERO", "TANK", "GRUNT"] else "", Tone.DIM)


func pick(name_: String) -> void:
	puppet.clip = name_
	_clips.select(puppet.names().find(name_))
	time = 0
	_line.row = ""
	_line.key = -1
	_touch(false)


func choose(row: String, i: int) -> void:
	_line.row = row
	_line.key = i
	time = puppet.time_of(row, puppet.now()[row][i])
	playing = false
	_mark_play()
	_touch(false)


func seek(t: float) -> void:
	time = t
	playing = false
	_mark_play()
	puppet.show_at(time)


func toggle() -> void:
	playing = not playing
	if playing and time >= puppet.now().len - .02:
		time = 0
	puppet.show_at(time)
	_mark_play()


func _mark_play() -> void:
	_play.text = "Стоп" if playing else "Показати"


# ---------------------------------------------------------------- правки

func remember() -> void:
	_undo.append({"clip": puppet.clip, "data": puppet.now().duplicate(true)})
	if _undo.size() > 80:
		_undo.pop_front()
	_redo.clear()


func undo() -> void:
	_swap(_undo, _redo)


func redo() -> void:
	_swap(_redo, _undo)


func _swap(from: Array[Dictionary], to: Array[Dictionary]) -> void:
	if from.is_empty():
		return
	var q: Dictionary = from.pop_back()
	to.append({"clip": q.clip, "data": puppet.data[q.clip].duplicate(true)})
	puppet.data[q.clip] = q.data
	puppet.changed()
	if puppet.clip != q.clip:
		pick(q.clip)
	_line.key = -1
	_line.row = ""
	_touch()


func _pull(h: Dictionary, from: Vector2, to: Vector2) -> void:
	puppet.show_at(time)
	puppet.drag(h, from, to, time)
	_touch(true, false)


## Після будь-якої зміни: показати кадр, оновити поля.
func _touch(edited := true, panel := true) -> void:
	if edited:
		_dirty[puppet.file] = puppet.data
	puppet.show_at(time)
	_line.time = time
	if panel or _line.key < 0:
		_fill()


func drop() -> void:
	if _line.key < 0:
		return
	if puppet.now()[_line.row].size() < 3 and _line.row != "steps":
		say("На доріжці мають лишитися хоча б два ключі", Tone.PEACH)
		return
	remember()
	puppet.remove(_line.row, _line.key)
	_line.key = -1
	_touch()


func save() -> void:
	if _dirty.is_empty():
		say("Змін немає", Tone.DIM)
		return
	var bad: String = puppet.trouble()
	if bad:
		say(bad, Tone.PEACH)
		return
	for path: String in _dirty:
		if not Motions.save(path if folder.is_empty() else folder.path_join(path.md5_text() + ".json"), _dirty[path]):
			say("Не вдалося записати файл", Tone.DANGER)
			return
	_dirty.clear()
	say("Збережено. Запусти гру, рух уже новий")


# ---------------------------------------------------------------- поля праворуч

func _fill() -> void:
	for c in _side.get_children():
		c.queue_free()
	var c: Dictionary = puppet.now()
	_head(puppet.title(puppet.clip))
	_number("Тривалість, с", c.len, .2, 6, .05, func(v: float) -> void: c.len = v)
	if c.hit > 0 and c.hit < c.len:
		_number("Мить удару, с", c.hit, .05, c.len, .01, func(v: float) -> void: c.hit = v)
	if c.has("reach"):
		_number("Відстань удару", c.reach, 250, 650, 1, func(v: float) -> void: c.reach = v)
	if _line.key >= 0 and _line.key < c[_line.row].size():
		var row := _line.row
		var i := _line.key
		var name_: String = puppet.rows().filter(func(q: Array) -> bool: return q[0] == row)[0][1]
		_head("%s, %.2f с" % [name_, puppet.time_of(row, c[row][i])])
		for q: Array in puppet.fields(row, i):
			if q[2] is Array:
				_choice(q[0], puppet.read(row, i, q[1]), q[2], func(v: Variant) -> void: puppet.write(row, i, q[1], v))
			else:
				_number(q[0], puppet.read(row, i, q[1]), q[2], q[3], q[4], func(v: float) -> void: puppet.write(row, i, q[1], v))
		_side.add_child(_button("Прибрати ключ", drop))
	var spare: Array = puppet.spare()
	if spare:
		var add := OptionButton.new()
		add.add_item("Додати доріжку…")
		for q: Array in spare:
			add.add_item(q[1])
		add.item_selected.connect(func(k: int) -> void:
			if k > 0:
				remember()
				puppet.add_row(spare[k - 1][0])
				_touch())
		_side.add_child(add)
	_head("Як користуватись")
	var help := Label.new()
	help.text = HELP
	help.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	help.add_theme_font_size_override("font_size", 16)
	help.add_theme_color_override("font_color", Tone.DIM)
	_side.add_child(help)


func _head(words: String) -> void:
	var l := Label.new()
	l.text = words
	l.add_theme_font_size_override("font_size", 21)
	l.add_theme_color_override("font_color", Tone.GOLD)
	_side.add_child(l)


func _line_of(words: String, c: Control) -> void:
	var l := Label.new()
	l.text = words
	l.size_flags_horizontal = SIZE_EXPAND_FILL
	l.add_theme_font_size_override("font_size", 17)
	var box := HBoxContainer.new()
	c.custom_minimum_size = Vector2(150, 40)
	c.add_theme_font_size_override("font_size", 17)
	box.add_child(l)
	box.add_child(c)
	_side.add_child(box)


func _number(words: String, v: float, low: float, high: float, step: float, put: Callable) -> void:
	var s := SpinBox.new()
	s.min_value = low
	s.max_value = high
	s.step = step
	s.allow_greater = true
	s.allow_lesser = true
	s.value = v
	s.value_changed.connect(func(x: float) -> void:
		remember()
		put.call(x)
		_touch(true, false))
	_line_of(words, s)


func _choice(words: String, v: Variant, list: Array, put: Callable) -> void:
	var o := OptionButton.new()
	for i in list.size():
		o.add_item(list[i][1])
		if str(list[i][0]) == str(v) or (v is float and list[i][0] is int and int(v) == list[i][0]):
			o.select(i)
	o.item_selected.connect(func(i: int) -> void:
		remember()
		put.call(list[i][0])
		_touch())
	_line_of(words, o)


# ---------------------------------------------------------------- показ

func _process(dt: float) -> void:
	if playing:
		time += dt * _speed
		if time >= puppet.now().len:
			time = 0.0
			playing = _loop.button_pressed
			_mark_play()
			puppet.show_at(0)
		else:
			puppet.advance(dt * _speed)
	else:
		puppet.show_at(time)
	battle.show_frame()
	_line.time = time
	_line.queue_redraw()
	_over.queue_redraw()


func _unhandled_key_input(e: InputEvent) -> void:
	if not e.is_pressed():
		return
	var k := e as InputEventKey
	match k.keycode:
		KEY_SPACE:
			toggle()
		KEY_LEFT:
			seek(maxf(0, time - 1.0 / 30))
		KEY_RIGHT:
			seek(minf(puppet.now().len, time + 1.0 / 30))
		KEY_DELETE:
			drop()
		KEY_Z:
			if k.ctrl_pressed:
				if k.shift_pressed:
					redo()
				else:
					undo()
		KEY_S:
			if k.ctrl_pressed:
				save()

