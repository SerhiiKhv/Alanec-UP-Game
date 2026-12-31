class_name Ui
## Короткі заготовки для екранів, які будуються з даних.

## Точка макета старої версії (dp) у точках полотна 1300 × 600.
const DP := 1.528


static func dp(x: float) -> float:
	return x * DP


static func sp(x: float) -> int:
	return roundi(x * DP)


## Заголовок старої версії: Alegreya, золото, тінь. size у точках макета.
static func glow(words: String, size := 18, color := Tone.GOLD) -> Label:
	var l := Label.new()
	l.text = words
	l.add_theme_font_size_override("font_size", sp(size))
	l.add_theme_color_override("font_color", color)
	l.add_theme_color_override("font_shadow_color", Color(Tone.NIGHT, .9))
	l.add_theme_constant_override("shadow_offset_x", 0)
	l.add_theme_constant_override("shadow_offset_y", 3)
	l.add_theme_constant_override("shadow_outline_size", 6)
	return l


## Текст Roboto; розмір у точках макета. strong: напівжирний.
static func say(words: String, size := 13.0, color := Tone.IVORY, strong := false, wrap := true) -> Label:
	var l := label(words, sp(size), color)
	if strong:
		l.theme_type_variation = &"Strong"
	if wrap:
		l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		l.custom_minimum_size.x = 60
	return l


## Кнопка дії з рівною заливкою, як «Відступ» чи «Увійти в розлом».
static func fight(words: String, action: Callable, tone := Tone.CORE, picture := "", on := true) -> Button:
	var b := button(words, action, picture)
	b.custom_minimum_size.y = dp(44)
	b.disabled = not on
	b.add_theme_font_size_override("font_size", sp(13))
	for q: Array in [[&"normal", tone], [&"hover", tone], [&"pressed", tone.lightened(.14)], [&"hover_pressed", tone.lightened(.14)], [&"disabled", Tone.SLATE]]:
		var box := JewelBox.new()
		box.fill = PackedColorArray([q[1]])
		box.edge = PackedColorArray([Tone.BRONZE, Tone.RAISED, Tone.BRONZE]) if q[0] == &"disabled" else PackedColorArray([Tone.GOLD, Tone.OLD_GOLD, Tone.BRONZE, Tone.GOLD])
		box.radius = dp(10)
		box.content_margin_left = dp(12)
		box.content_margin_right = dp(12)
		box.content_margin_top = dp(8)
		box.content_margin_bottom = dp(8)
		b.add_theme_stylebox_override(q[0], box)
	b.add_theme_color_override("font_color", Color.WHITE)
	b.add_theme_color_override("font_disabled_color", Tone.ORCHID)
	return b


## Кнопки відповіді внизу праворуч.
static func answers(kids: Array) -> HBoxContainer:
	var line := row(kids, 18)
	line.alignment = BoxContainer.ALIGNMENT_END
	return line


## Табличка «‹ Назва» на картині: темна, із золотим краєм.
static func marker(words: String, action: Callable, picture := "") -> Button:
	var b := button(words, action, picture, &"Chip")
	b.custom_minimum_size.y = dp(38)
	b.add_theme_font_size_override("font_size", sp(14))
	b.add_theme_constant_override("icon_max_width", int(dp(22)))
	return b


## Назва мапи з підписом на темній тіні.
static func map_title(words: String, note := "") -> Control:
	var kids: Array = [glow(words, 19)]
	if note:
		kids.append(say(note, 12, Color.WHITE, true, false))
	var p := PanelContainer.new()
	var box := StyleBoxTexture.new()
	box.texture = fade(Color(Tone.TWILIGHT, .678), Color(Tone.TWILIGHT, 0))
	for m: Array in [["left", 12], ["right", 31], ["top", 4], ["bottom", 5]]:
		box.set("content_margin_" + m[0], float(m[1]))
	p.add_theme_stylebox_override("panel", box)
	p.mouse_filter = Control.MOUSE_FILTER_IGNORE
	p.add_child(column(kids, -4))
	return p


## Золото й уламки.
static func wallet() -> HBoxContainer:
	var kids: Array = []
	for q: Array in [["gem_coin", Game.gear.gold, Tone.GOLD], ["gem_shards", Game.gear.shards, Tone.LILAC]]:
		var n := say(str(q[1]), 13, q[2], true, false)
		n.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
		n.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		kids.append(row([icon(q[0], dp(20)), n], 6))
	var line := row(kids, 14)
	line.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	return line


## Есенція волі: веде до сторінки «Сила волі».
static func will() -> Button:
	var b := button("%d ›" % Realm.will_balance(Game.world.w), func() -> void: Screens.open(WillWindow.new()), "will_flame")
	b.theme_type_variation = &"Will"
	b.custom_minimum_size.y = dp(44)
	b.add_theme_constant_override("icon_max_width", int(dp(30)))
	b.add_theme_font_size_override("font_size", sp(15))
	return b


## Тонка лінія, що гасне з обох боків.
static func fade3(color: Color) -> GradientTexture2D:
	var g := GradientTexture2D.new()
	g.gradient = Gradient.new()
	g.gradient.offsets = PackedFloat32Array([0, .5, 1])
	g.gradient.colors = PackedColorArray([Color(color, 0), color, Color(color, 0)])
	g.width = 128
	g.height = 2
	return g


## Дрібні малюнки лишаються в пам'яті: їх малюють у _draw, де ніхто більше їх не тримає.
static var _small := {}


static func tex(name: String) -> Texture2D:
	if _small.has(name):
		return _small[name]
	var base := "res://art/%s/%s" % [name.get_slice("_", 0), name]
	for ext: String in [".webp", ".png", ".svg"]:
		if ResourceLoader.exists(base + ext):
			var t: Texture2D = load(base + ext)
			if t.get_width() <= 300:
				_small[name] = t
			return t
	push_error("Немає малюнка " + name)
	return null


## calm: звичайний текст Roboto; без calm — Alegreya.
static func label(text: String, size := 20, color := Tone.IVORY, calm := true) -> Label:
	var l := Label.new()
	l.text = text
	if calm:
		l.theme_type_variation = &"Calm"
	l.add_theme_font_size_override("font_size", size)
	l.add_theme_color_override("font_color", color)
	l.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	return l


## Абзац, що переноситься.
static func text(words: String, size := 19, color := Tone.IVORY) -> Label:
	var l := label(words, size, color)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	l.custom_minimum_size.x = 60
	return l


static func icon(name: String, size: float) -> TextureRect:
	var t := TextureRect.new()
	t.texture = tex(name) if name else null
	t.custom_minimum_size = Vector2(size, size)
	t.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	t.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	t.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	t.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return t


static func button(words: String, action: Callable, picture := "", style := &"") -> Button:
	var b := Button.new()
	b.text = words
	b.theme_type_variation = style
	b.custom_minimum_size.y = dp(46) if style == &"" else 58.0
	# Палець, що починає гортати з кнопки чи панелі, має доходити до списку.
	b.mouse_filter = Control.MOUSE_FILTER_PASS
	if picture:
		b.icon = tex(picture)
	b.pressed.connect(action)
	return b


static func row(kids: Array, gap := 10) -> HBoxContainer:
	return _fill(HBoxContainer.new(), kids, gap)


static func column(kids: Array, gap := 10) -> VBoxContainer:
	return _fill(VBoxContainer.new(), kids, gap)


static func _fill(box: BoxContainer, kids: Array, gap: int) -> BoxContainer:
	box.add_theme_constant_override("separation", gap)
	box.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	for k: Control in kids:
		box.add_child(k)
	return box


static func panel(inside: Control, style := &"") -> PanelContainer:
	var p := PanelContainer.new()
	p.theme_type_variation = style
	p.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	p.mouse_filter = Control.MOUSE_FILTER_PASS
	p.add_child(inside)
	return p


## Мала смужка з написом чи числом, не ширша за свій вміст.
static func badge(inside: Control, style := &"Badge") -> PanelContainer:
	var p := panel(inside, style)
	p.size_flags_horizontal = Control.SIZE_SHRINK_END
	p.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	return p


static func scroll(inside: Control) -> ScrollContainer:
	var s := ScrollContainer.new()
	s.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	s.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	s.size_flags_vertical = Control.SIZE_EXPAND_FILL
	inside.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	s.add_child(inside)
	return s


## Заголовок розділу: іконка, назва, золота лінія, підпис.
static func heading(picture: String, words: String, note := "") -> HBoxContainer:
	var title := glow(words, 17)
	title.text_overrun_behavior = TextServer.OVERRUN_NO_TRIMMING
	title.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	var line := TextureRect.new()
	line.texture = fade(Tone.OLD_GOLD, Color(Tone.OLD_GOLD, .08))
	line.custom_minimum_size.y = 1.5
	line.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	line.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	line.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	var kids := [icon(picture, dp(23)), title, line]
	if note:
		var n := say(note, 12, Tone.IVORY, true, false)
		n.size_flags_horizontal = Control.SIZE_SHRINK_END
		kids.append(n)
	return row(kids, 11)


static func fade(from: Color, to: Color) -> GradientTexture2D:
	var g := GradientTexture2D.new()
	g.gradient = Gradient.new()
	g.gradient.set_color(0, from)
	g.gradient.set_color(1, to)
	g.width = 64
	g.height = 4
	return g


## М'яке біле сяйво; колір і силу дає той, хто малює.
static var _halo: GradientTexture2D


static func halo() -> GradientTexture2D:
	if _halo == null:
		_halo = GradientTexture2D.new()
		_halo.fill = GradientTexture2D.FILL_RADIAL
		_halo.fill_from = Vector2(.5, .5)
		_halo.fill_to = Vector2(1, .5)
		_halo.gradient = Gradient.new()
		_halo.gradient.set_color(0, Color.WHITE)
		_halo.gradient.set_color(1, Color(1, 1, 1, 0))
	return _halo


static func clear(node: Node) -> void:
	for k in node.get_children():
		node.remove_child(k)
		k.queue_free()


## Портрет у золотій рамці.
static func face(name: String, size: float, round_ := false) -> Control:
	var f := FacePlate.new()
	f.picture = tex(name)
	f.round_frame = round_
	f.custom_minimum_size = Vector2(size, size)
	f.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	return f


## Ряд вкладок. Обрана лишається натиснутою, pick отримує її номер.
static func tabs(names: Array, now: int, pick: Callable, wide := true) -> HBoxContainer:
	var line := row([], 7)
	for i in names.size():
		var b := button(names[i], pick.bind(i), "", &"Tab")
		b.toggle_mode = true
		b.set_pressed_no_signal(i == now)
		b.pressed.connect(func() -> void: b.set_pressed_no_signal(i == now))
		b.custom_minimum_size.y = dp(44)
		if wide:
			b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		line.add_child(b)
	return line


## Те саме, але з перенесенням на новий рядок.
static func chips(names: Array, now: int, pick: Callable) -> HFlowContainer:
	var flow := HFlowContainer.new()
	for i in names.size():
		var b := button(names[i], pick.bind(i), "", &"Tab")
		b.toggle_mode = true
		b.set_pressed_no_signal(i == now)
		b.pressed.connect(func() -> void: b.set_pressed_no_signal(i == now))
		b.custom_minimum_size.y = 46
		flow.add_child(b)
	return flow


static func wide(c: Control) -> Control:
	c.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	return c


static func off(b: Button, when: bool) -> Button:
	b.disabled = when
	return b


## Поле вводу. kind: 0 текст, 1 ціле число, 2 число з комою.
static func field(words: String, hint: String, limit: int, kind := 0, changed := Callable()) -> LineEdit:
	var f := LineEdit.new()
	f.text = words
	f.placeholder_text = hint
	f.max_length = limit
	f.custom_minimum_size.y = 58
	f.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	f.virtual_keyboard_type = [LineEdit.KEYBOARD_TYPE_DEFAULT, LineEdit.KEYBOARD_TYPE_NUMBER, LineEdit.KEYBOARD_TYPE_NUMBER_DECIMAL][kind]
	f.text_changed.connect(func(t: String) -> void:
		if kind > 0:
			var fine := ""
			for c in t:
				if c.is_valid_int() or (kind == 2 and c in ",."):
					fine += c
			if fine != t:
				var at := f.caret_column
				f.text = fine
				f.caret_column = at - 1
		if changed.is_valid():
			changed.call(f.text))
	f.text_submitted.connect(func(_t: String) -> void: f.release_focus())
	return f


## Рядок списку, що відкриває щось: малюнок, назва, пояснення, стрілка.
static func entry(picture: Control, title: String, note: String, action: Callable, accent := Tone.DIM, style := &"Tab") -> Button:
	var b := Button.new()
	b.theme_type_variation = style
	b.mouse_filter = Control.MOUSE_FILTER_PASS
	b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	b.pressed.connect(action)
	var words := column([text(title, 21)], 0)
	if note:
		words.add_child(text(note, 18, accent))
	words.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	var kids: Array = [picture, words] if picture else [words]
	var arrow := label("›", 32, Tone.GOLD, false)
	arrow.size_flags_horizontal = Control.SIZE_SHRINK_END
	kids.append(arrow)
	return fit(b, row(kids, 12))


## Кладе вміст у кнопку й дає їй висоту цього вмісту.
static func fit(b: Button, inside: Control, pad := Vector2(12, 7)) -> Button:
	var m := MarginContainer.new()
	m.set_anchors_preset(Control.PRESET_FULL_RECT)
	for q: Array in [["left", pad.x], ["right", pad.x], ["top", pad.y], ["bottom", pad.y]]:
		m.add_theme_constant_override("margin_" + q[0], int(q[1]))
	m.add_child(inside)
	_let_through(m)
	b.add_child(m)
	var grow := func() -> void: b.custom_minimum_size.y = maxf(52, m.get_combined_minimum_size().y)
	m.minimum_size_changed.connect(grow)
	grow.call()
	return b


static func _let_through(node: Node) -> void:
	if node is Control:
		(node as Control).mouse_filter = Control.MOUSE_FILTER_IGNORE
	for k in node.get_children():
		_let_through(k)


## Пари «назва: значення» в рядок із великим числом праворуч.
static func fact(picture: String, name: String, value: String, tone := Tone.IVORY) -> HBoxContainer:
	var v := label(value, 21, tone, false)
	v.size_flags_horizontal = Control.SIZE_SHRINK_END
	var kids := [label(name, 20, Tone.LILAC), v]
	if picture:
		kids.push_front(icon(picture, 30))
	return row(kids)


## Сітка однакових карток.
static func grid(columns: int, kids: Array, gap := 10) -> GridContainer:
	var g := GridContainer.new()
	g.columns = columns
	g.add_theme_constant_override("h_separation", gap)
	g.add_theme_constant_override("v_separation", gap)
	g.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	for k: Control in kids:
		k.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		g.add_child(k)
	return g


## Велика картинка, що заповнює відведене місце.
static func picture(name: String, height: float) -> TextureRect:
	var t := TextureRect.new()
	t.texture = tex(name)
	t.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	t.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	t.custom_minimum_size.y = height
	t.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	t.mouse_filter = Control.MOUSE_FILTER_IGNORE
	t.clip_contents = true
	return t
