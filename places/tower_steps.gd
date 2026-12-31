class_name TowerSteps
extends ScrollContainer
## Сходи вежі: внизу перший поверх, угорі ті, що чекають попереду.

var _now := 1


func _init(now: int, pick: Callable) -> void:
	_now = now
	horizontal_scroll_mode = SCROLL_MODE_DISABLED
	var list := Ui.column([], 0)
	for n in range(now + 4, 0, -1):
		list.add_child(Landing.new(n, now, pick))
	add_child(list)


func _ready() -> void:
	await get_tree().process_frame
	await get_tree().process_frame
	scroll_vertical = int(get_child(0).size.y - Landing.RISE * maxi(4, _now + 2))


class Landing:
	extends Control
	const RISE := 136.0
	var _n := 1
	var _tone := Tone.DIM
	var _done := false


	func _init(n: int, now: int, pick: Callable) -> void:
		_n = n
		_done = n < now
		var boss := n % 5 == 0
		_tone = Tone.GOLD if n == now else Tone.MINT if _done else Tone.PEACH if boss else Tone.DIM
		custom_minimum_size.y = RISE
		mouse_filter = MOUSE_FILTER_PASS
		var b := Button.new()
		b.theme_type_variation = &"Raised" if n == now else &"Tab"
		b.mouse_filter = MOUSE_FILTER_PASS
		if n != now:
			b.pressed.connect(pick.bind(n))
		var kids: Array = [Ui.column([Ui.say("Поверх %d" % n, 13, _tone, true, false), Ui.say(("✓ Пройдено" if _done else "Ви тут" if n == now else "Закрито") + (" · Бос" if boss else ""), 11, _tone, false, false)], 0)]
		if n == now or boss:
			kids.push_front(Ui.icon("face_hero" if n == now else "face_boss", Ui.dp(32)))
		Ui.fit(b, Ui.row(kids, 8), Vector2(12, 8))
		var left := n % 2 == 1
		b.set_anchors_and_offsets_preset(PRESET_BOTTOM_LEFT if left else PRESET_BOTTOM_RIGHT)
		b.offset_left = 0.0 if left else -Ui.dp(140)
		b.offset_right = Ui.dp(140) if left else 0.0
		b.offset_top = -RISE / 10 - Ui.dp(46)
		b.offset_bottom = -RISE / 10
		add_child(b)


	func _draw() -> void:
		var left := _n % 2 == 1
		var h := RISE / 10
		var w := size.x
		for i in 10:
			var x := w * ((.21 if left else .79) + (1 if left else -1) * .058 * i)
			var y := RISE - h * (i + 1)
			for k in 3:
				draw_rect(Rect2(x - w * .115 + w * .23 * k / 3, y, w * .23 / 3 + 1, h + 1), [Tone.STONE, Tone.BRONZE.darkened(.2), Tone.SLATE][k])
			draw_line(Vector2(x - w * .115, y), Vector2(x + w * .115, y), Tone.GOLD if _done else Color(_tone, .65), 1.5)
		var at := 0.0 if left else w * .57
		draw_rect(Rect2(at, RISE - h, w * .43, h), Tone.SLATE)
		draw_line(Vector2(at, RISE - h), Vector2(at + w * .43, RISE - h), _tone, 3)
