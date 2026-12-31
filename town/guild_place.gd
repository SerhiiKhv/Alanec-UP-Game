class_name GuildPlace
extends Scenery
## Гільдія: замовлення на дошці, Лія, зведення про небезпеку.

var _sheet_of := ""


func _init() -> void:
	super("Гільдія", "guild_hall")
	again = []


static func bill(key: String) -> AtlasTexture:
	var t := AtlasTexture.new()
	t.atlas = Ui.tex("guild_bills")
	var i := War.order("contracts", key)
	t.region = Rect2(i % 3 * 300, i / 3 * 300, 300, 300)
	return t


static func _notices() -> Array:
	var g: Dictionary = Game.world.w.guild
	return Story.table().notices.filter(func(n: Dictionary) -> bool: return Realm.contract_active(n.key, g.week) or g.mail.get(n.key, 0) > 0)


## [стан, підпис]: 0 нагорода, 1 виконано, 2 закрито, 3 відкрито.
static func state(c: Dictionary) -> Array:
	var w := Game.world.w
	var due: int = w.guild.mail.get(c.key, 0)
	var n := Realm.contract_count(w, c.key)
	if due > 0:
		return [0, "Забрати нагороду%s" % (", їх %d" % due if due > 1 else "")]
	if n >= c.goal:
		return [1, "Нагороду отримано"]
	if not Realm.contract_unlocked(w, c, Game.life.rank):
		return [2, "Потрібно %d репутації" % c.need if c.need > w.guild.rep else "Потрібен ранг " + c.rank]
	return [3, "Виконано %d з %d" % [n, c.goal]]


func extras() -> Array:
	return [Ui.label("Репутація %d" % Game.world.w.guild.rep, 21, Tone.GOLD, false), Ui.button("Усі замовлення", _pick.bind("list"), "gem_scroll", &"Tab"), Ui.button("Зведення", _pick.bind("report"), "gem_report", &"Tab")]


func _pick(what: String) -> void:
	_sheet_of = "" if _sheet_of == what else what
	redraw()


func place() -> void:
	curio(Story.table().curios.guild)
	for n: Dictionary in _notices():
		var c := War.row("contracts", n.key)
		var st := state(c)
		var b := TextureButton.new()
		b.texture_normal = bill(n.key)
		b.ignore_texture_size = true
		b.stretch_mode = TextureButton.STRETCH_SCALE
		var a := on_art(n.x - n.w / 2, n.y - n.h / 2)
		b.position = a
		b.size = on_art(n.x + n.w / 2, n.y + n.h / 2) - a
		b.pivot_offset = b.size / 2
		b.rotation_degrees = n.angle
		b.modulate = Color(.62, .55, .66) if st[0] == 2 else Color.WHITE
		b.pressed.connect(_pick.bind(n.key))
		_spots.add_child(b)
		var tag := Ui.label(["Нагорода", "✓", c.rank if c.need <= Game.world.w.guild.rep else "◆", "%d/%d" % [Realm.contract_count(Game.world.w, c.key), c.goal]][st[0]], 17, [Tone.MINT, Tone.MINT, Tone.LILAC, Tone.GOLD][st[0]], false)
		tag.add_theme_constant_override("outline_size", 9)
		tag.add_theme_color_override("font_outline_color", Tone.NIGHT)
		tag.position = b.position + Vector2(6, b.size.y - 24)
		tag.mouse_filter = MOUSE_FILTER_IGNORE
		_spots.add_child(tag)
	tag("LIA").spot(.8, .7, "Лія", func() -> void: open(ResidentWindow.new("LIA")), Tone.GOLD, [["gem_book", Tone.MINT]] if Story.can_talk(Game.world.people(), "LIA") else [], "gem_hero")
	if _sheet_of == "list":
		var list: Array = [Ui.heading("gem_scroll", "Замовлення", "оновлення через " + _reset())]
		for n: Dictionary in _notices():
			var c := War.row("contracts", n.key)
			var pic := TextureRect.new()
			pic.texture = bill(n.key)
			pic.custom_minimum_size = Vector2(56, 56)
			pic.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
			var st := state(c)
			list.append(Ui.entry(pic, c.title, st[1], _pick.bind(n.key), Tone.MINT if st[0] < 2 else Tone.GOLD))
		sheet(list)
	elif _sheet_of == "report":
		sheet(_report())
	elif _sheet_of:
		sheet(_contract(War.row("contracts", _sheet_of)), .5)


static func _reset() -> String:
	return Dates.left((Game.world.w.guild.week + 1) * Realm.WEEK - 72 * Realm.HOUR - Game.now_ms())


func _contract(c: Dictionary) -> Array:
	var world := Game.world
	var g: Dictionary = world.w.guild
	var st := state(c)
	var live := Realm.contract_active(c.key, g.week)
	var n := Realm.contract_count(world.w, c.key)
	var pic := TextureRect.new()
	pic.texture = bill(c.key)
	pic.custom_minimum_size = Vector2(130, 130)
	pic.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	var kids: Array = [Ui.row([pic, Ui.column([Ui.text(c.title, 26, Tone.GOLD), Ui.text("Минулий тиждень" if not live else "Особливе замовлення" if c.need else "Ранг " + c.rank, 18, Tone.DIM), Ui.text(c.text, 21)], 4)], 14)]
	if live and st[0] != 2:
		kids.append(Pips.new(mini(n, c.goal), c.goal))
		if c.key == "CREST" and n < c.goal:
			var bits: int = g.progress.get("CREST", 0)
			var left: Array = War.table().regions.filter(func(r: Dictionary) -> bool: return bits & (1 << War.order("regions", r.key)) == 0).map(func(r: Dictionary) -> String: return r.short)
			kids.append(Ui.text("Залишилися: " + ", ".join(left), 19, Tone.LILAC))
		elif c.key == "RESCUE" and n == 1:
			kids.append(Ui.text("Залишилося відбити нашестя" if g.progress.get("RESCUE") == 1 else "Залишилося завершити патруль", 19, Tone.LILAC))
	kids.append(Ui.text("Нагорода: %s, +%d репутації" % [c.payout.replace(" · ", ", "), c.rep], 20, Tone.GOLD))
	if st[0] == 0:
		kids.append(Ui.off(Ui.button("Забрати нагороду", world.claim.bind(c.key), "gem_trophy"), world.w.fight != null))
	else:
		kids.append(Ui.text(st[1], 20, Tone.MINT if st[0] == 1 else Tone.IVORY))
	if live:
		kids.append(Ui.text("Оновлення через %s. Перемоги на карті зараховуються самі. Тренування й Далекі землі не враховуються." % _reset(), 18, Tone.DIM))
	kids.append(Ui.button("Згорнути", _pick.bind(""), "", &"Quiet"))
	return kids


func _report() -> Array:
	var world := Game.world
	var g: Dictionary = world.w.guild
	var now := Game.now_ms()
	var p: Variant = g.patrol
	var kids: Array = [Ui.heading("guild_crest", "Патруль гільдії")]
	if p and p.ends > now:
		kids.append(Ui.text("%s, ще %s" % [War.incident(p).title, Dates.left(p.ends - now)], 21))
		kids.append(Ui.button("До локації «%s»" % War.region(p).short, func() -> void: open(RegionPlace.new(War.region(p).key)), "gem_compass", &"Tab"))
	else:
		kids.append(Ui.text("Наступний патруль через " + Dates.left((g.day + 1) * Realm.DAY - now), 20, Tone.DIM))
	for r: Dictionary in War.table().regions:
		var d := Realm.danger(world.w, r.key)
		kids.append(Ui.fact("", r.short, "%d%%" % d, Tone.PEACH if d >= 75 else Tone.GOLD if d >= 40 else Tone.MINT))
		kids.append(Meter.new(d / 100.0, Tone.BATTLE_XP, 10))
	kids.append(Ui.text("Вища небезпека посилює ворогів патруля й збільшує здобич.", 18, Tone.DIM))
	kids.append(Ui.heading("gem_spark", "Зоряний пил", str(g.dust)))
	kids.append(Ui.text("За одну порцію пилу з елітного контракту обери еліксир.", 18, Tone.DIM))
	for f: Dictionary in War.table().formulas:
		if f.type == null:
			var n: int = world.w.alchemy.get(f.key, 0)
			kids.append(Ui.off(Ui.button("%s, є %d із 20" % [f.title, n], world.exchange_dust.bind(f.key), "", &"Tab"), world.w.fight != null or g.dust <= 0 or n >= 20))
	kids.append(Ui.text("Ранг визначає розвиток героя в реальному житті. Після 20 репутації відкриється особливе замовлення. Дошка оновлюється щопонеділка.", 18, Tone.DIM))
	kids.append(Ui.button("Згорнути", _pick.bind(""), "", &"Quiet"))
	return kids
