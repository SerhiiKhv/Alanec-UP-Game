class_name CurioWindow
extends GameWindow
## Розповідь про річ: збільшений шматок картини ліворуч, слова праворуч.

var _view: Texture2D
var _all: Array[PlaceSign] = []
var _at := 0


func _init(view: PlaceView, chosen: PlaceSign) -> void:
	super("")
	dress(Kind.ALERT, Ui.dp(610))
	high = Ui.dp(300)
	_view = view.picture.texture
	for s in view.signs():
		if s.story:
			_all.append(s)
	_at = _all.find(chosen)
	_fill()


func _fill() -> void:
	Ui.clear(body)
	var s := _all[_at]
	var art := _view.get_size()
	var part := Vector2(art.x * .34, art.x * .34 * 1.15)
	if part.y > art.y * .56:
		part *= art.y * .56 / part.y
	var t := AtlasTexture.new()
	t.atlas = _view
	t.region = Rect2((s._home - part / 2).clamp(Vector2.ZERO, art - part), part)
	var pic := TextureRect.new()
	pic.texture = t
	pic.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	pic.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	pic.size_flags_horizontal = SIZE_EXPAND_FILL
	pic.size_flags_stretch_ratio = .75
	pic.clip_contents = true
	pic.custom_minimum_size.y = Ui.dp(230)
	var low := Ui.answers([Ui.button("Закрити", close, "", &"Quiet")])
	if _all.size() > 1:
		low = Ui.answers([Ui.button("%d / %d   ›" % [_at + 1, _all.size()], func() -> void:
			_at = (_at + 1) % _all.size()
			_fill(), "", &"Quiet")] + low.get_children().map(func(k: Node) -> Node:
				low.remove_child(k)
				return k))
	body.add_child(Ui.row([pic, Ui.column([Ui.scroll(Ui.column([Ui.say(s.title, 18, Tone.GOLD, true), Ui.say(s.story, 14)], 10)), low])], 20))
