class_name Capital
extends Scenery
## Столиця: уся панорама. Щипок наближає, палець рухає, ринкова площа відкривається з наближенням.

const MAX := 3.4
## Двері будинків на картині, частки ширини й висоти: сюди наближає камера перед входом.
const DOORS := {"palace": .205, "home": .75, "market": .47, "guild": .51, "coliseum": .25, "temple": .25}
const FOUNTAIN := Vector2(.307, .469)
const CARAVAN := Vector2(.306, .475)
const SKY := Vector3(1, 0, 0)

## Наближення та зсув камери: x масштаб, y і z зсув у точках екрана.
var _lens := SKY
var _market := false
## 0 місто, 1 ринкова площа.
var _mix := 0.0
var _travel := 0.0
var _going := ""
var _fingers := {}
var _moved := false
var _zoom := HBoxContainer.new()
var _hud_key := ""


func _init() -> void:
	super("Столиця", "capital", true)
	tab = 3
	again = []


## Вікно міського місця за його ключем.
static func door(key: String) -> GameWindow:
	match key:
		"guild":
			return GuildPlace.new()
		"home":
			return HousePlace.new()
		"caravan":
			return Shop.new(4)
	return Shop.new(key.to_int()) if key.begins_with("stall") else District.new(key)


## Чи чекає в місці щось готове.
static func waiting(key: String) -> bool:
	var w := Game.world.w
	var s: Dictionary = w.district
	match key:
		"guild":
			return w.guild.mail.values().any(func(n: int) -> bool: return n > 0)
		"garden":
			return Realm.ripe(w, Game.now_ms()) > 0
		"home":
			return w.estate.traveller and Game.now_ms() >= Realm.trip_end(w)
		"tavern":
			return s.done and s.job and s.jobDay == Game.today()
	return false


# ---------------------------------------------------------------- таблички й кнопки

func lead() -> Array:
	if _market:
		return [Ui.fight("‹ Столиця", _leave_market, Tone.TWILIGHT)]
	return [Ui.map_title("Столиця")]


func extras() -> Array:
	if _market:
		return [_meet(), Ui.fight("Місця", _directory, Tone.TWILIGHT)]
	return [_meet(), wallet(), Ui.fight("Місця", _directory, Tone.STONE)]


func _meet() -> Button:
	var q := Game.world.people()
	var left := 0
	var face := "MERCHANT"
	for g: Dictionary in Story.table().guests:
		if q.guests[g.slot] == "-":
			face = g.key if left == 0 else face
			left += 1
	var b := Button.new()
	b.theme_type_variation = &"Tab"
	b.custom_minimum_size.x = Ui.dp(114 if left else 102)
	b.pressed.connect(func() -> void: open(GuestsWindow.new()))
	var words := Ui.say("Зустрічі", 13, Tone.IVORY, false, false)
	words.size_flags_horizontal = SIZE_SHRINK_BEGIN
	var n := Ui.say(str(left) if left else "", 13, Tone.GOLD, true, false)
	return Ui.fit(b, Ui.row([FaceTile.portrait(TalkPanel.PORTRAITS[face], Ui.dp(31), true), words, n], 8), Vector2(9, 9))


func _directory() -> void:
	var w := GameWindow.new("Місця столиці")
	w.dress(Kind.ALERT, Ui.dp(460))
	var list := Ui.column([], 0)
	var all := [["meetings", "Зустрічі на площі", "›"], ["guild", "Гільдія", "›"], ["home", "Маєток", "›"], ["market", "Ринкова площа", "›"]]
	for i in 4:
		all.append(["stall%d" % i, Shop.STALLS[i][0], "›"])
	if Game.air.omen == Climate.Omen.CARAVAN:
		all.append(["caravan", "Караван", "›"])
	for k: String in District.PLACES:
		all.append([k, District.PLACES[k], {"library": "Хроніки", "coliseum": "Арена", "dark": "Зачинено", "palace": "Зачинено"}.get(k, "›")])
	for q: Array in all:
		var b := Button.new()
		b.theme_type_variation = &"Quiet"
		b.mouse_filter = MOUSE_FILTER_PASS
		b.pressed.connect(func() -> void:
			w.close()
			visit(q[0]))
		var note := Ui.say(q[2], 13, Tone.GOLD, false, false)
		note.size_flags_horizontal = SIZE_SHRINK_END
		list.add_child(Ui.fit(b, Ui.row([Ui.say(q[1], 15, Tone.LILAC if q[2] == "Зачинено" else Color.WHITE), note]), Vector2(4, 20)))
		var line := ColorRect.new()
		line.color = Color(Tone.LILAC, .14)
		line.custom_minimum_size.y = 1.5
		list.add_child(line)
	w.body.add_child(Ui.column([FitScroll.new(list, 380), Ui.answers([Ui.button("Закрити", w.close, "", &"Quiet")])], 14))
	open(w)


func place() -> void:
	for s: Dictionary in Story.table().sites:
		var ripe: bool = s.key == "garden" and waiting("garden")
		plate(s.key, visit.bind(s.key), Tone.MINT if ripe else Color.TRANSPARENT, [["", Tone.MINT if ripe else Tone.GOLD]] if waiting(s.key) else [])
		if ripe:
			view.sign_of("garden").icon = preload("res://art/pin/pin_harvest.webp")
	for i in 4:
		plate("stall%d" % i, visit.bind("stall%d" % i))
	var tier := War.order("homes", Game.world.w.estate.homeTier)
	var house: Sprite2D = view.get_node(^"Picture/House")
	house.texture = load("res://art/wide/wide_house%d.webp" % tier)
	house.scale = Vector2.ONE * 1774 * (.077 + .013 * tier) / house.texture.get_width()
	house.offset.y = -house.texture.get_height() / 2.0
	if _market and Game.air.omen == Climate.Omen.CARAVAN:
		var b := Ui.fight("Караван", visit.bind("caravan"), Tone.TWILIGHT, "pin_bag")
		pin(b, PRESET_CENTER_TOP, Ui.dp(5))
	_hud_key = ""


## Знизу ліворуч: віддалити, до центру, наблизити.
func _controls() -> void:
	var key := "" if _market else "far" if _lens == SKY else "near"
	if key == _hud_key:
		return
	_hud_key = key
	if _zoom.get_parent():
		_zoom.get_parent().queue_free()
	_zoom = HBoxContainer.new()
	if key == "":
		return
	_zoom.add_theme_constant_override("separation", 0)
	for q: Array in [["−", _scale_by.bind(.8)], ["Огляд", Callable()] if key == "far" else ["⌖", _home], ["+", _scale_by.bind(1.25)]]:
		var b := Ui.button(q[0], q[1] if q[1].is_valid() else _home, "", &"Quiet")
		b.custom_minimum_size = Vector2(Ui.dp(44), Ui.dp(42))
		b.add_theme_font_size_override("font_size", Ui.sp(11 if q[0] == "Огляд" else 19))
		b.add_theme_color_override("font_color", Color.WHITE if q[0] == "Огляд" else Tone.PEACH)
		_zoom.add_child(b)
	var p := Ui.badge(_zoom, &"Zoom")
	pin(p, PRESET_BOTTOM_LEFT, Ui.dp(7))


# ---------------------------------------------------------------- камера

func _wide() -> float:
	return maxf(maxf(Ui.dp(576), size.x), size.y * 2)


func _clamp(c: Vector3) -> Vector3:
	var z := clampf(c.x, 1, MAX)
	var room := (Vector2(_wide(), _wide() / 2) * z - size) / 2
	return Vector3(z, clampf(c.y, -room.x, room.x), clampf(c.z, -room.y, room.y))


## Точка картини (частки) на екрані.
func _point(c: Vector3, p: Vector2) -> Vector2:
	return size / 2 + Vector2(c.y, c.z) + (p - Vector2(.5, .5)) * Vector2(_wide(), _wide() / 2) * c.x


func _gesture(c: Vector3, at: Vector2, by: Vector2, factor: float) -> Vector3:
	var z := clampf(c.x * factor, 1, MAX)
	var s := Vector2(c.y, c.z)
	s += by + (at - size / 2 - s) * (1 - z / c.x)
	return _clamp(Vector3(z, s.x, s.y))


func _towards(p: Vector2, z: float, height: float) -> Vector3:
	var at := _point(Vector3(z, 0, 0), p)
	return _clamp(Vector3(z, size.x / 2 - at.x, size.y * height - at.y))


func _market_lens() -> Vector3:
	return _towards(FOUNTAIN, maxf(1, minf(3, minf(size.x / (_wide() * .265), size.y / (_wide() / 2 * .262)))), .446)


func _entrance(key: String) -> Vector2:
	if key == "caravan":
		return CARAVAN
	var at := view.sign_of(key)._home / view.area()
	return at + Vector2(0, -.01) if key.begins_with("stall") else Vector2(at.x, DOORS.get(key, at.y + .04))


func _now() -> Vector3:
	var c := _clamp(_lens).lerp(_market_lens(), _mix)
	if _going:
		var z := minf(MAX, maxf(3.3 if _going.begins_with("stall") or _going == "caravan" else 2.08, c.x * 1.32))
		c = c.lerp(_towards(_entrance(_going), z, .54), _travel)
	return c


func frame_view() -> void:
	var c := _now()
	view.set_lens(_wide() * c.x / view.area().x, size / 2 + Vector2(c.y, c.z))
	var near := c.x >= 1.56 and not _market
	var out := clampf(1 - _travel * 3, 0, 1)
	for s in view.signs():
		var stall := s.look == 3
		s.named = near
		s.modulate.a = (clampf((_mix - .6) * 2.5, 0, 1) if stall else clampf(1 - _mix * 3, 0, 1)) * out
		s.visible = s.modulate.a > .02 and stall == (_mix > .5)
	for bar: Control in [_bar, _over]:
		bar.visible = _going == ""
	_controls()


func _scale_by(factor: float) -> void:
	_lens = _gesture(_clamp(_lens), size / 2, Vector2.ZERO, factor)
	if factor > 1 and _reaches(_lens, Vector2.INF):
		_enter_market()
	frame_view()


func _home() -> void:
	_glide("_lens", SKY, .3)


func _glide(what: String, to: Variant, time: float) -> Tween:
	var t := create_tween().set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN_OUT)
	t.tween_method(func(v: Variant) -> void:
		set(what, v)
		frame_view(), get(what), to, time)
	return t


## Ринок відкривається, коли наближають саме його або фонтан опинився посередині.
func _reaches(c: Vector3, focus: Vector2) -> bool:
	if c.x < 1.36:
		return false
	var f := _point(c, FOUNTAIN)
	var off := (f - size / 2).abs()
	if off.x <= size.x * .126 and off.y <= size.y * .24:
		return true
	off = (f - focus).abs()
	return off.x <= _wide() * c.x * .084 and off.y <= _wide() / 2 * c.x * .108


func _enter_market() -> void:
	if not _market:
		_market = true
		_fingers.clear()
		redraw()
		_glide("_mix", 1.0, .5)


func _leave_market() -> void:
	_market = false
	redraw()
	_glide("_mix", 0.0, .5)


func close() -> void:
	if _market:
		_leave_market()
	elif _lens != SKY:
		_home()
	else:
		super()


## Дотик до місця: камера під'їжджає до дверей, потім відкривається саме місце.
func visit(key: String) -> void:
	if _going or _moved:
		return
	match key:
		"meetings":
			open(GuestsWindow.new())
			return
		"market":
			_enter_market()
			return
		"garden" when Game.world.w.fight == null and waiting("garden"):
			Game.world.city("HARVEST")
			return
	_going = key
	Sound.play("door")
	await _glide("_travel", 1.0, .39).finished
	open(door(key))


## Після повернення камера відходить від дверей.
func _notification(what: int) -> void:
	if what == NOTIFICATION_VISIBILITY_CHANGED and is_visible_in_tree() and _going and _travel >= 1:
		var t := _glide("_travel", 0.0, .35)
		t.tween_callback(func() -> void:
			_going = ""
			frame_view())


# ---------------------------------------------------------------- пальці

func _input(e: InputEvent) -> void:
	if not is_visible_in_tree() or Screens.windows.is_empty() or Screens.windows[-1] != self or _going:
		return
	if e is InputEventScreenTouch:
		if e.pressed:
			if _fingers.is_empty():
				_moved = false
			if get_global_rect().has_point(e.position):
				_fingers[e.index] = e.position
		else:
			_fingers.erase(e.index)
	elif e is InputEventScreenDrag and _fingers.has(e.index):
		var from: Vector2 = _fingers[e.index]
		if not _moved and e.position.distance_to(from) < 12:
			return
		_moved = true
		_fingers[e.index] = e.position
		var others := _fingers.keys().filter(func(k: int) -> bool: return k != e.index)
		var origin := get_global_rect().position
		if others.is_empty():
			if not _market:
				_drag(e.position - origin, e.position - from, 1)
		else:
			var o: Vector2 = _fingers[others[0]]
			_drag((e.position + o) / 2 - origin, (e.position - from) / 2, e.position.distance_to(o) / maxf(20, from.distance_to(o)))


func _drag(at: Vector2, by: Vector2, factor: float) -> void:
	if _market:
		if factor < .985:
			_leave_market()
		return
	_lens = _gesture(_clamp(_lens), at, by, factor)
	frame_view()
	if _reaches(_lens, at if factor > 1 else Vector2.INF):
		_enter_market()


func _gui_input(e: InputEvent) -> void:
	if not e is InputEventMouseButton or _going:
		return
	if e.pressed and e.button_index in [MOUSE_BUTTON_WHEEL_UP, MOUSE_BUTTON_WHEEL_DOWN]:
		_drag(e.position, Vector2.ZERO, 1.12 if e.button_index == MOUSE_BUTTON_WHEEL_UP else 1 / 1.12)
	elif not e.pressed and e.button_index == MOUSE_BUTTON_LEFT and not _moved:
		_tap(e.position)


## Натискаються й самі будинки, а на ринку — вода у фонтані.
func _tap(at: Vector2) -> void:
	var p := (at - view.position) / view.scale / view.area()
	if _market:
		if ((p - FOUNTAIN) * Vector2(1, .5)).length() < .036:
			(view.get_node(^"Picture/Life") as CapitalLife).splash()
		return
	for s in view.signs():
		if s.look == 3:
			continue
		var c := s._home / view.area()
		var foot := .69 if s.name == &"home" else c.y - .035 if s.look == 1 else c.y
		if absf(p.x - c.x) < .0775 and absf(p.y - foot) < .085:
			visit(s.name)
			return
