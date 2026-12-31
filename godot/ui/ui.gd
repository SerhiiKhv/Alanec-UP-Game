class_name Ui
## Короткі заготовки для екранів, які будуються з даних.

## Точка макета старої версії (dp) у точках полотна 1300 × 600.
const DP := 1.528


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
	b.custom_minimum_size.y = 58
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
	var title := label(words, 26, Tone.GOLD, false)
	title.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	var line := TextureRect.new()
	line.texture = fade(Tone.OLD_GOLD, Color(Tone.OLD_GOLD, .05))
	line.custom_minimum_size.y = 2
	line.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	line.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	line.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	var kids := [icon(picture, 36), title, line]
	if note:
		var n := label(note, 19)
		n.size_flags_horizontal = Control.SIZE_SHRINK_END
		kids.append(n)
	return row(kids)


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
