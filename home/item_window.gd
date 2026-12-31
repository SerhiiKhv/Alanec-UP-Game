class_name ItemWindow
extends GameWindow
## Одна річ: опис, порівняння з одягненою, дії.

var _id := 0
var _page := VBoxContainer.new()
var _trying := false


func _init(item: Item) -> void:
	super("ПРЕДМЕТ")
	dress(Kind.ALERT, Ui.dp(560))
	_id = item.id
	_page.add_theme_constant_override("separation", 12)
	body.add_child(_page)
	_fill()
	Game.changed.connect(_fill)


func _fill() -> void:
	Ui.clear(_page)
	var i := Game.gear.find(_id)
	if i == null:
		close()
		return
	rename("ПРИМІРКА" if _trying else "ПРЕДМЕТ")
	var turn := Ui.button("Опис" if _trying else "Огляд без речі" if i.worn else "Приміряти", func() -> void:
		_trying = not _trying
		_fill(), "", &"Quiet")
	_page.add_child(FitScroll.new(_try(i) if _trying else _card_of(i), 390))
	_page.add_child(Ui.answers([turn, Ui.button("Закрити", close, "", &"Quiet")]))


func _card_of(i: Item) -> Control:
	var tone: Color = Tone.TIERS[i.tier]
	var tile := GearTile.new(i, Ui.dp(64))
	tile.level = Game.life.level
	tile.mouse_filter = MOUSE_FILTER_IGNORE
	tile.size_flags_vertical = SIZE_SHRINK_CENTER
	var words := Ui.column([Ui.say(i.title(), 16, tone, true), Ui.say("%s · %s%s" % [Item.TIERS[i.tier], Item.SLOTS[i.slot], " · одягнено" if i.worn else ""], 12, Tone.DIM),
		Ui.say("Якість %d%%%s" % [i.quality, "  ·  покращення +%d" % i.upgrade if i.upgrade else ""], 12, Tone.DIM)], 1)
	words.size_flags_vertical = SIZE_SHRINK_CENTER
	var kids: Array = [Ui.row([tile, words], 15)]
	kids.append_array(_facts(i))
	if i.tier >= 1:
		kids.append(Ui.row([Ui.icon("ic_broken" if i.broken else "ic_repair", 28), Meter.new(i.wear / 100.0), _small("зламано" if i.broken else "%d%%" % i.wear)]))
	kids.append(_actions(i))
	return Ui.panel(Ui.column(kids, 9))


## Як зміниться постать із цією річчю.
func _try(i: Item) -> Control:
	var worn: Array[Item] = []
	for x in Game.gear.worn():
		if x.id != i.id and x.slot != i.slot:
			worn.append(x)
	if not i.worn:
		var c := i.copy()
		c.worn = true
		worn.append(c)
	var now := Game.look
	var next := Game.armory.skin if Game.armory.skin else Look.active(worn)
	var stage := HeroStage.new(next, Ui.dp(170))
	return Ui.column([Ui.say(i.title(), 14, Tone.GOLD, true), Ui.row([Ui.face(now.portrait, Ui.dp(36)), _small("→"), Ui.face(next.portrait, Ui.dp(36)),
		Ui.say("Без зміни образу" if now == next else next.title, 14, Tone.LILAC)], 11), stage, _difference(i)], 10)


func _small(words: String) -> Label:
	var l := Ui.label(words, 18, Tone.DIM)
	l.size_flags_horizontal = SIZE_SHRINK_END
	return l


func _facts(i: Item) -> Array:
	var out: Array = [Ui.say(i.stat_text(), 14, Color.WHITE), _difference(i), Ui.text(i.family_label(), 21, Tone.LILAC)]
	var look := Look.of(i)
	var n: int = Look.count(Game.gear.items).get(look, 0)
	out.append(Pips.new(n, 8, Tone.GOLD))
	out.append(Ui.text("Одягнено %d з 8. Образ змінюється від %d справних речей." % [n, Look.NEED], 19, Tone.DIM))
	if i.family != GearCatalog.LEGACY:
		var steps := PackedStringArray()
		for k: int in [3, 5, 7]:
			steps.append("%d шт. +%s" % [k, Say.percent(GearCatalog.universal_bonus(i.variant, k) if i.family == GearCatalog.UNIVERSAL else GearCatalog.set_bonus(k))])
		out.append(Ui.text("До характеристик речей комплекту: " + ", ".join(steps), 19))
	if i.passive_text():
		out.append(Ui.text(i.passive_text(), 19, Tone.GOLD))
	return out


## Що зміниться, якщо одягнути цю річ замість поточної або зняти її.
func _difference(i: Item) -> Control:
	var next: Array[Item] = []
	var now: Item = null
	for x in Game.gear.worn():
		if x.slot == i.slot:
			now = x
		else:
			next.append(x)
	if not i.worn:
		var c := i.copy()
		c.worn = true
		next.append(c)
	var a := Game.bonuses
	var b := Bonuses.of(next, Game.fields.streak)
	var flow := HFlowContainer.new()
	var rows := []
	for k in 4:
		rows.append([GearCatalog.STAT_NAMES[k], b.stats[k] - a.stats[k], false])
	rows.append_array([["Золото", b.gold - a.gold, true], ["Бойовий XP", b.battle_xp - a.battle_xp, true], ["XP босів", b.boss_xp - a.boss_xp, true],
		["Збереження міцності", b.care - a.care, true], ["Подвоєння золота", b.double_day - a.double_day, true], ["Знижка", b.discount - a.discount, true], ["Знахідки", b.luck - a.luck, true]])
	for q: Array in rows:
		if absf(q[1]) < 1e-6:
			continue
		var v := ("%.1f" % (absf(q[1]) * (100 if q[2] else 1))).trim_suffix(".0").replace(".", ",")
		var l := Ui.label("%s %s%s%s   " % [q[0], "+" if q[1] > 0 else "−", v, "%" if q[2] else ""], 20, Tone.MINT if q[1] > 0 else Tone.PEACH, false)
		l.size_flags_horizontal = SIZE_SHRINK_BEGIN
		flow.add_child(l)
	if flow.get_child_count() == 0:
		flow.add_child(Ui.label("Характеристики не зміняться", 20, Tone.DIM))
	var head := "Якщо зняти" if i.worn else "Замість «%s»" % now.title() if now else "Якщо одягнути"
	return Ui.panel(Ui.column([Ui.text(head, 19, Tone.LILAC), flow], 2))


func _wide(words: String, action: Callable, off := false, style := &"") -> Button:
	var b := Ui.button(words, action, "", style)
	b.size_flags_horizontal = SIZE_EXPAND_FILL
	b.disabled = off
	b.custom_minimum_size.y = Ui.dp(42)
	b.add_theme_font_size_override("font_size", 18)
	return b


func _actions(i: Item) -> Control:
	var up := i.upgrade_price()
	var fix := i.repair_price()
	var safe := Game.armory.protected(i.id)
	var need: int = Item.MIN_LEVEL[i.tier]
	var wear_ := _wide("Зняти", Game.unequip.bind(i.id)) if i.worn else _wide("Одягнути" if Game.life.level >= need else "З рівня %d" % need, Game.equip.bind(i.id), Game.life.level < need)
	var better := _wide("Найвище" if up == Vector2i.ZERO else "Покращити\n%d зол. + %d ул." % [up.x, up.y], Game.upgrade.bind(i.id), up == Vector2i.ZERO or Game.gear.gold < up.x or Game.gear.shards < up.y)
	var mend := _wide("Ремонт" if fix == 0 else "Ремонт\n%d зол." % fix, Game.repair.bind(i.id), fix == 0 or Game.gear.gold < fix)
	var sell := _wide("Не продається" if i.tier >= 4 else "Продати +%d" % i.sell_price(), func() -> void:
		GameWindow.ask(get_parent(), "Продати?", "«%s» зникне з сумки, ти отримаєш %d золота." % [i.title(), i.sell_price()], "Продати", Game.sell.bind(i.id)), i.worn or safe or i.tier >= 4, &"Tab")
	var parts := _wide("Розібрати +%d ул." % Item.SHARDS[i.tier], func() -> void:
		GameWindow.ask(get_parent(), "Розібрати?", "«%s» стане уламками: %d." % [i.title(), Item.SHARDS[i.tier]], "Розібрати", Game.dismantle.bind(i.id)), i.worn or safe, &"Tab")
	var held := Game.armory.locks.has(i.id)
	var guard := _wide("Захищено набором" if safe and not held else "Зняти захист" if held else "Захистити", Game.lock.bind(i.id, not held), safe and not held, &"Tab")
	var rows: Array = [Ui.row([wear_, better, mend], 8), Ui.row([sell, parts, guard], 8)]
	var r := Game.world.temper(i)
	if r:
		var have: int = Game.world.w.materials.get(r.material, 0)
		rows.append(_wide("Покращити без уламків: %d зол. + %s %d з %d" % [r.gold, String(War.row("materials", r.material).title).to_lower(), have, r.count],
			func() -> void: Game.world.forge(r), not Game.world.affordable(r)))
	return Ui.column(rows, 8)
