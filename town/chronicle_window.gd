class_name ChronicleWindow
extends LiveWindow
## «Два береги»: ілюстрація, репліка, вибір; журнал прочитаних сцен.

const SHOTS := {
	"library": ["library", "lada", "window", "lada", "mother", "mother", "window", "fish", "mother", "lada", "window", "hero"],
	"bridge": ["bridge", "knots", "orest", "scouts", "scout", "capital", "scout", "couple", "hero"],
	"ghost": ["orest", "wraith", "wraith", "severyn", "capital", "books", "books", "couple", "capital"],
	"choice": ["knots", "hero", "orest", "scout", "capital", "twins", "twins", "scout", "knots"],
	"CAPITAL": ["strangers", "capital", "ring", "severyn", "smile", "strangers", "door", "tavern", "tavern", "hero", "tavern"],
	"REFLECTION": ["couple", "marko", "scout", "hug", "door", "marko", "door", "door", "marko", "drawing", "marko"]}

var _journal := false
var _review := -1
var _page := 0


func _init() -> void:
	super("Два береги")
	dress(Kind.PAGE)
	bare = true
	full = true
	again = []


static func shot(c: Dictionary, scene: int, line: int) -> String:
	var key: String = ["library", "bridge", "ghost", "choice", c.knot][scene]
	var all: Array = SHOTS[key]
	var name_: String = all[line] if line < all.size() else {"Орест": "orest", "Ярина зі столиці": "capital", "Герой": "hero"}.get(Story.episodes(c)[scene].beats[line].who, "scouts")
	return "chronicle_bridge" if name_ == "bridge" else "shore_" + name_


## Скільки рядків сцени вже прочитано.
static func _read_lines(c: Dictionary, scene: int) -> int:
	return Story.episodes(c)[scene].beats.size() if scene < c.scene else c.line if scene == c.scene and scene < 5 else 0


func build() -> Control:
	var world := Game.world
	var c := world.story()
	if _review >= 0:
		return _paper(_reading(c), "‹ Назад", "ПЕРЕГЛЯД", "%d / %d" % [_page + 1, _read_lines(c, _review)])
	if _journal or Story.finished(c):
		return _paper(_book(c), "‹ Бібліотека" if Story.finished(c) else "‹ Назад", "Хроніки героя", "Глава I")
	var b := Story.beat(c)
	var acts := []
	match b.ask:
		"NEXT":
			acts.append(Ui.button(b.go, world.turn_page.bind("next"), "gem_book"))
		"QUESTION":
			for i in 2:
				var t: Dictionary = Story.table().witnesses[i]
				acts.append(Ui.entry(Ui.face(["shore_orest", "shore_capital"][i], 62), t.question, "", world.turn_page.bind(t.key), Tone.GOLD, &"Raised"))
		"GHOST":
			var free: bool = not world.w.fight and not world.w.result
			acts.append(Ui.text("Линва ще тримається. Можна змінити спорядження й спробувати знову." if c.retry else "Спроби необмежені." if free else "Спершу заверши розпочатий бій.", 19, Tone.DIM))
			acts.append(Ui.off(Ui.button("Повторити бій" if c.retry else b.go, func() -> void:
				if world.ghost():
					Screens.go("colosseum"), "gem_swords"), not free))
		"KNOT":
			for i in 2:
				var k: Dictionary = Story.table().knots[i]
				acts.append(Ui.entry(Ui.face(["shore_marko", "shore_severyn"][i], 62), k.choice, "", _confirm.bind(k), Tone.GOLD, &"Raised"))
			acts.append(Ui.button("Перечитати розмову", _show.bind(c.scene), "", &"Quiet"))
	return _paper(_view(c, c.scene, c.line, b, acts), "‹ Пауза", "ТЕСТ" if world.w.twoShoresTestV1 else "ДВА БЕРЕГИ")


## Смужка вгорі: вихід, назва, журнал або номер сторінки.
func _paper(inside: Control, back: String, title: String, count := "") -> Control:
	var name_ := Ui.say(title, 15, Tone.IVORY, true, false)
	name_.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var left := Ui.button(back, close, "", &"Quiet")
	var right: Control = Ui.say(count, 13, Tone.DIM, false, false)
	if count:
		(right as Label).horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	else:
		right = Ui.button("Журнал", func() -> void:
			_journal = true
			fresh(), "", &"Quiet")
	for c: Control in [left, right]:
		c.size_flags_horizontal = SIZE_SHRINK_BEGIN
		c.custom_minimum_size.x = Ui.dp(100)
	inside.size_flags_vertical = SIZE_EXPAND_FILL
	return Ui.column([Ui.row([left, name_, right]), inside], 2)


func close() -> void:
	if _review >= 0:
		_review = -1
		fresh()
	elif _journal and not Story.finished(Game.world.story()):
		_journal = false
		fresh()
	else:
		super()


func _confirm(k: Dictionary) -> void:
	GameWindow.ask(get_parent(), k.title, k.choice + "? " + ("Це рішення діятиме лише в тестовому проходженні." if Game.world.w.twoShoresTestV1 else "Після підтвердження змінити рішення вже не вдасться."), "Підтвердити", Game.world.turn_page.bind(k.key))


func _show(scene: int) -> void:
	_review = scene
	_page = 0
	fresh()


func _view(c: Dictionary, scene: int, line: int, b: Dictionary, acts: Array) -> Control:
	var e: Dictionary = Story.episodes(c)[scene]
	var pic := StoryPicture.new(shot(c, scene, line))
	pic.size_flags_stretch_ratio = .887
	var under := Ui.panel(Ui.column([Ui.say(e.place, 14, Tone.PEACH), Ui.glow(e.title, 20, Tone.IVORY), Pips.new(scene + 1, 5, Tone.PEACH)], 5), &"Purse")
	under.set_anchors_and_offsets_preset(PRESET_BOTTOM_WIDE)
	under.grow_vertical = GROW_DIRECTION_BEGIN
	under.mouse_filter = MOUSE_FILTER_IGNORE
	pic.add_child(under)
	var words := []
	if b.who:
		words.append(Ui.say(b.who, 16, {"Напис на склі": Tone.FROST, "Ярина з мосту": Tone.FROST}.get(b.who, Tone.PEACH), true))
	words.append(Ui.say(b.text, 18))
	words.append_array(acts)
	return Ui.row([pic, Ui.panel(Ui.scroll(Ui.column(words, 15)), &"Page")], 0)


func _reading(c: Dictionary) -> Control:
	var n := _read_lines(c, _review)
	_page = clampi(_page, 0, maxi(0, n - 1))
	var line := Ui.row([Ui.off(Ui.button("Назад", func() -> void:
		_page -= 1
		fresh(), "gem_back", &"Tab"), _page == 0), Ui.wide(Ui.button("Далі" if _page < n - 1 else "Закрити перегляд", func() -> void:
		if _page < n - 1:
			_page += 1
		else:
			_review = -1
		fresh(), "gem_book"))])
	return _view(c, _review, _page, Story.episodes(c)[_review].beats[_page], [line])


func _book(c: Dictionary) -> Control:
	var world := Game.world
	var testing: bool = world.w.twoShoresTestV1 != ""
	var over := Story.finished(c)
	var cover := "chronicle_bridge" if not over else "shore_tavern" if c.knot == "CAPITAL" else "shore_drawing"
	var left := [Ui.picture(cover, 190), Ui.text("Тестове проходження" if testing else "Главу завершено" if over else "Сцена %d із 5" % (c.scene + 1), 22, Tone.PEACH), Pips.new(5 if over else c.scene + 1, 5, Tone.PEACH)]
	if c.knot:
		var k := Story.row("knots", c.knot)
		left.append(Ui.panel(Ui.column([Ui.text(k.title, 22, Tone.GOLD), Ui.text("Твоє рішення: " + k.choice.to_lower(), 19, Tone.LILAC)] + ([Ui.text(k.end, 20)] if over else []))))
	if over and not testing:
		left.append(FishSketch.new())
	if not over:
		left.append(Ui.button("Продовжити главу", func() -> void:
			_journal = false
			fresh(), "gem_book"))
	if testing:
		left.append(Ui.button("До основної історії", _test.bind(false), "", &"Tab"))
	left.append(Ui.button("Почати тест заново" if testing else "Перепройти главу для проби", _test.bind(true), "", &"Quiet"))
	left.append(Ui.text("Пробне проходження зберігається окремо. Основний сюжет і нагороди не зміняться.", 17, Tone.DIM))
	var right := [Ui.heading("gem_scroll", "Прочитані сцени")]
	var all := Story.episodes(c)
	for i in all.size():
		if _read_lines(c, i) > 0:
			right.append(Ui.entry(Ui.face(shot(c, i, 0), 78), all[i].title, "Сцена %d, %s" % [i + 1, all[i].place], _show.bind(i), Tone.PEACH))
	if right.size() == 1:
		right.append(Ui.text("Тут з'являться діалоги, твоє рішення та його наслідок.", 20, Tone.DIM))
	if over:
		right.append(Ui.text("Першу главу завершено. Далі «Ніж розвідника».", 20, Tone.GOLD))
	return panes(left, right, .85)


func _test(on: bool) -> void:
	var words := "Ти знову пройдеш діалоги, бій і вибір фіналу. Основне проходження збережеться." if on else "Тестове проходження буде видалено. Ти повернешся до основного сюжету."
	GameWindow.ask(get_parent(), "Почати главу спочатку?" if on else "Завершити тест?", words, "Почати" if on else "Повернутися", func() -> void:
		_journal = false
		_review = -1
		Game.world.story_test(on))


## Ілюстрація, що повільно наближається.
class StoryPicture:
	extends Control
	var _pic := TextureRect.new()
	var _t := 0.0


	func _init(art: String) -> void:
		clip_contents = true
		size_flags_horizontal = SIZE_EXPAND_FILL
		size_flags_vertical = SIZE_EXPAND_FILL
		mouse_filter = MOUSE_FILTER_IGNORE
		_pic.texture = Ui.tex(art)
		_pic.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		_pic.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
		_pic.set_anchors_preset(PRESET_FULL_RECT)
		_pic.mouse_filter = MOUSE_FILTER_IGNORE
		add_child(_pic)
		modulate.a = 0


	func _process(dt: float) -> void:
		_t += dt
		modulate.a = minf(1, _t * 4)
		_pic.pivot_offset = size * Vector2(.5, .35)
		_pic.scale = Vector2.ONE * (1 + .05 * (1 - exp(-_t * .12)))


## Малюнок Марка: рибка на чотирьох кривих ніжках.
class FishSketch:
	extends Control


	func _init() -> void:
		custom_minimum_size.y = 170
		mouse_filter = MOUSE_FILTER_IGNORE


	func _curve(points: Array) -> PackedVector2Array:
		var c := Curve2D.new()
		for p: Array in points:
			c.add_point(p[0], p[1], p[2])
		return c.tessellate(4, 3)


	func _draw() -> void:
		draw_style_box(_paper(), Rect2(Vector2.ZERO, size))
		var ink := Color("5b3420")
		var k := 1.55
		draw_set_transform(Vector2(size.x / 2 - 85 * k, 14), 0, Vector2.ONE * k)
		var o := Vector2.ZERO
		for line: PackedVector2Array in [_curve([[Vector2(42, 39), o, Vector2(28, -36)], [Vector2(152, 37), Vector2(-23, -33), Vector2(-20, 27)], [Vector2(42, 39), Vector2(34, 34), o]]),
				_curve([[Vector2(42, 39), o, o], [Vector2(14, 55), o, Vector2(5, -11)], [Vector2(14, 21), Vector2(5, 12), o], [Vector2(42, 39), o, o]]),
				_curve([[Vector2(110, 14), o, Vector2(-10, 17)], [Vector2(118, 58), Vector2(-15, -12), o]]), _curve([[Vector2(133, 42), o, Vector2(3, 3)], [Vector2(147, 41), Vector2(-6, 3), o]]),
				PackedVector2Array([Vector2(66, 23), Vector2(77, 5), Vector2(94, 13)]), PackedVector2Array([Vector2(88, 34), Vector2(68, 44), Vector2(83, 49), Vector2(90, 42)])]:
			draw_polyline(line, ink, 2.3, true)
		for q: Array in [[61, 52, -7], [80, 59, 6], [103, 61, -5], [123, 56, 9]]:
			draw_polyline(PackedVector2Array([Vector2(q[0], q[1]), Vector2(q[0] + q[2], 71), Vector2(q[0] - q[2], 84), Vector2(q[0] - q[2] + 8, 83)]), ink, 2.3, true)
		draw_circle(Vector2(127, 30), 3, ink, true, -1, true)


	static func _paper() -> StyleBoxFlat:
		var s := StyleBoxFlat.new()
		s.bg_color = Tone.GOLD.darkened(.08)
		s.set_corner_radius_all(12)
		return s
