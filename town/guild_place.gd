class_name GuildPlace
extends Scenery
## Гільдія: замовлення на дошці, Лія, зведення про небезпеку.

var _sheet_of := ""
## Куди веде «Закрити» з окремого замовлення.
var _back := ""


func _init() -> void:
	super("Гільдія", "guild")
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
	var g: Dictionary = Game.world.w.guild
	var due: int = g.mail.values().reduce(func(a: int, b: int) -> int: return a + b, 0)
	var kids: Array = [Ui.icon("rank_" + Game.life.rank.to_lower(), Ui.dp(25)), Ui.say("Репутація · %d" % g.rep, 14, Tone.GOLD, false, false)]
	if due:
		kids.append(Ui.say("Нагороди · %d" % due, 13, Tone.MINT, false, false))
	return [Ui.badge(Ui.row(kids, 12))]


func _pick(what: String) -> void:
	_back = "list" if _sheet_of == "list" and what else ""
	_sheet_of = what
	redraw()


func place() -> void:
	var live := _notices().map(func(n: Dictionary) -> String: return n.key)
	for b: GuildBill in view.get_node(^"Bills").get_children():
		b.visible = String(b.name) in live
		if not b.visible:
			continue
		var c := War.row("contracts", b.name)
		var st := state(c)
		b.mark(["✦", "✓", c.rank if c.need <= Game.world.w.guild.rep else "◆", "%d/%d" % [Realm.contract_count(Game.world.w, c.key), c.goal]][st[0]], [Tone.MINT, Tone.MINT, Tone.LILAC, Tone.GOLD][st[0]], st[0] == 2)
		if not b.pressed.is_connected(_pick):
			b.pressed.connect(_pick.bind(String(b.name)))
	plate("LIA", func() -> void: open(ResidentWindow.new("LIA")))
	var left := Ui.marker("Замовлення · " + _reset(), _pick.bind("list"))
	var right := Ui.column([talk_button("LIA"), Ui.marker("Лія · Зведення", _pick.bind("report"))], 6)
	right.get_child(0).size_flags_horizontal = SIZE_SHRINK_END
	right.get_child(1).size_flags_horizontal = SIZE_SHRINK_END
	pin(left, PRESET_BOTTOM_LEFT, 12)
	pin(right, PRESET_BOTTOM_RIGHT, 12)
	if _sheet_of == "list":
		var list: Array = []
		for n: Dictionary in _notices():
			var c := War.row("contracts", n.key)
			var pic := TextureRect.new()
			pic.texture = bill(n.key)
			pic.custom_minimum_size = Vector2(56, 56)
			pic.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
			var st := state(c)
			list.append(Ui.entry(pic, c.title, st[1], _pick.bind(n.key), Tone.MINT if st[0] < 2 else Tone.GOLD))
		sheet("Замовлення · " + _reset(), list, _pick.bind(""), Kind.READING)
	elif _sheet_of == "report":
		sheet("Зведення гільдії", _report(), _pick.bind(""), Kind.READING)
	elif _sheet_of:
		var c := War.row("contracts", _sheet_of)
		sheet(c.title, _contract(c), _pick.bind(_back), Kind.READING)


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
	var kids: Array = [Ui.row([pic, Ui.column([Ui.text("Минулий тиждень" if not live else "Особливе замовлення" if c.need else "Ранг " + c.rank, 21, Tone.LILAC), Ui.say(c.text, 17, Tone.IVORY, true)], 9)], 14)]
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
	return kids
