extends Control
## Спільне для майстерень: вікно, кнопки й поля праворуч.

var _side := VBoxContainer.new()
var _top := HBoxContainer.new()
var _note := Label.new()


func _frame(title: String) -> void:
	get_window().content_scale_size = Vector2i(1600, 900)
	get_window().title = title
	if DisplayServer.get_name() != "headless" and not get_window().is_embedded():
		get_window().mode = Window.MODE_MAXIMIZED
	set_anchors_preset(PRESET_FULL_RECT)
	var back := ColorRect.new()
	back.color = Color("100618")
	back.set_anchors_preset(PRESET_FULL_RECT)
	add_child(back)
	_top.add_theme_constant_override("separation", 8)
	_place(_top, Rect2(12, 10, 1576, 46))
	_side.add_theme_constant_override("separation", 8)
	var scroll := ScrollContainer.new()
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	_side.size_flags_horizontal = SIZE_EXPAND_FILL
	scroll.add_child(_side)
	_place(scroll, Rect2(1232, 64, 356, 824))
	_note.size_flags_horizontal = SIZE_EXPAND_FILL
	_note.clip_text = true


## Вікно з картинкою гри 1300 × 600.
func _screen(view: SubViewport) -> void:
	var frame := SubViewportContainer.new()
	frame.stretch = true
	frame.mouse_filter = MOUSE_FILTER_IGNORE
	view.size_2d_override = Vector2i(1300, 600)
	view.size_2d_override_stretch = true
	view.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	frame.add_child(view)
	_place(frame, Rect2(12, 64, 1204, 556))


func _tools(list: Array) -> void:
	for c: Control in list:
		c.focus_mode = FOCUS_NONE
		c.custom_minimum_size.y = 42
		c.add_theme_font_size_override("font_size", 17)
		_top.add_child(c)


func _place(c: Control, r: Rect2) -> void:
	c.position = r.position
	c.size = r.size
	add_child(c)


func _button(words: String, action: Callable) -> Button:
	var b := Button.new()
	b.text = words
	b.pressed.connect(action)
	return b


func say(words: String, tone := Tone.MINT) -> void:
	_note.text = words
	_note.add_theme_color_override("font_color", tone)


## Запам'ятати стан перед зміною.
func remember() -> void:
	pass


func _touch(_edited := true, _panel := true) -> void:
	pass


func _wipe() -> void:
	for c in _side.get_children():
		c.queue_free()


func _head(words: String) -> void:
	var l := Label.new()
	l.text = words
	l.add_theme_font_size_override("font_size", 21)
	l.add_theme_color_override("font_color", Tone.GOLD)
	_side.add_child(l)


func _hint(words: String) -> void:
	var l := Label.new()
	l.text = words
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	l.add_theme_font_size_override("font_size", 16)
	l.add_theme_color_override("font_color", Tone.DIM)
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
