class_name RewardWindow
extends GameWindow
## Нагорода або повідомлення: промениста печатка, що здобуто, речі.


## moments: [назва, пояснення, малюнок, колір]; notes: [назва, текст, річ]; gain: що додалося.
func _init(moments: Array, notes: Array, gain: Dictionary) -> void:
	var titled := notes.filter(func(n: Array) -> bool: return n[0] != "")
	var title: String = moments[0][0] if moments else titled[0][0] if titled else "Повідомлення"
	var plain := moments.is_empty() and titled.is_empty() and gain.is_empty()
	super(title, 860, 300 if plain else 420)
	dress(Kind.ALERT, Ui.dp(460))
	var items := notes.filter(func(n: Array) -> bool: return n[2] != null).map(func(n: Array) -> Item: return n[2])
	var kids := []
	if not plain:
		var words := []
		if moments:
			words.append(Ui.text(moments[0][1], 24, Color.WHITE))
		if gain:
			words.append(gains(gain))
		var seal := Seal.new(moments[0][2] if moments else _icon(title), moments[0][3] if moments else Tone.GOLD, items[0] if items and moments.is_empty() else null, 170)
		if words.is_empty() and notes:
			words.append(Ui.text(notes[0][1], 22))
			notes = notes.slice(1)
		kids.append(Ui.row([seal, _middle(Ui.column(words, 12))], 20))
	for m: Array in moments.slice(1):
		kids.append(Ui.row([Seal.new(m[2], m[3], null, 84), _middle(Ui.column([Ui.label(m[0], 22, Tone.GOLD, false), Ui.text(m[1], 19)], 0))], 14))
	if items.size() > 1 or (items and moments):
		var line := Ui.row([])
		for i: Item in items:
			line.add_child(GearTile.new(i, 86))
		kids.append(line)
	for n: Array in notes:
		if n[1]:
			kids.append(Ui.text(n[1], 21))
	var s := Ui.scroll(Ui.column(kids, 12))
	body.add_child(Ui.column([s, Ui.button("Продовжити", close, "gem_check")], 12))


static func _middle(c: Control) -> Control:
	c.size_flags_vertical = SIZE_SHRINK_CENTER
	return c


static func _icon(title: String) -> String:
	return {"Ідеальний день": "ach_perfect_day", "Боса подолано": "ach_boss_hunter", "Іспит складено": "exam_pass", "Спорядження": "gem_bag", "Здобич": "gem_bag",
		"Експедицію завершено": "gem_compass", "Контракт виконано": "guild_crest", "Відкриття": "skill_awakening"}.get(title, "gem_trophy")


## XP, золото, уламки, воля в один рядок.
static func gains(gain: Dictionary) -> HFlowContainer:
	var flow := HFlowContainer.new()
	flow.add_theme_constant_override("h_separation", 22)
	flow.size_flags_horizontal = SIZE_EXPAND_FILL
	flow.mouse_filter = MOUSE_FILTER_IGNORE
	for q: Array in [["xp", "gem_crystal", "+%d XP", Tone.LILAC], ["fight", "gem_swords", "+%d бойового XP", Tone.PEACH], ["gold", "gem_coin", "+%d", Tone.GOLD], ["shards", "gem_shards", "+%d", Tone.LILAC], ["will", "gem_spark", "+%d волі", Tone.MINT]]:
		if gain.get(q[0], 0) > 0:
			var l := Ui.label(q[2] % gain[q[0]], 24, q[3], false)
			l.size_flags_horizontal = SIZE_SHRINK_BEGIN
			var r := Ui.row([Ui.icon(q[1], 34), l], 7)
			r.size_flags_horizontal = SIZE_SHRINK_BEGIN
			flow.add_child(r)
	return flow


## Печатка з променями, що спалахує один раз.
class Seal:
	extends Control
	var _tone := Tone.GOLD
	var _age := 0.0


	func _init(picture: String, tone: Color, item: Item, side: float) -> void:
		_tone = tone
		custom_minimum_size = Vector2(side, side)
		size_flags_vertical = SIZE_SHRINK_CENTER
		mouse_filter = MOUSE_FILTER_IGNORE
		if not Game.armory.effects:
			_age = 1
		var inside: Control
		if item:
			inside = GearTile.new(item, side * .5)
			(inside as GearTile).detailed = false
			inside.mouse_filter = MOUSE_FILTER_IGNORE
		else:
			inside = Ui.icon(picture, side * .5)
		inside.position = Vector2.ONE * side * .25
		inside.size = Vector2.ONE * side * .5
		add_child(inside)


	func _process(dt: float) -> void:
		_age = minf(1, _age + dt / .85)
		queue_redraw()
		if _age >= 1:
			set_process(false)


	func _draw() -> void:
		var c := size / 2
		var r := size.x / 2
		var flare := sin(_age * PI)
		draw_texture_rect(Ui.halo(), Rect2(Vector2.ZERO, size), false, Color(_tone, .5))
		for i in 16:
			var way := Vector2.from_angle(TAU * i / 16 + _age * .2)
			var far := r * ((.89 if i % 2 == 0 else .78) + .08 * flare)
			draw_line(c + way * r * .6, c + way * far, Color(_tone, .5 + .5 * flare), 1.8, true)
			if i % 2 == 0:
				draw_circle(c + way * far, 2.5, _tone, true, -1, true)
			if _age < 1:
				draw_circle(c + way * r * (.55 + .44 * _age), 2, Color(Tone.IVORY, flare), true, -1, true)
		draw_circle(c, r * .62, Tone.NIGHT.lightened(.05), true, -1, true)
		draw_arc(c, r * .62, 0, TAU, 60, Tone.OLD_GOLD, 2.4, true)
		draw_arc(c, r * .56, 0, TAU, 60, Color(_tone, .5), 1.2, true)
