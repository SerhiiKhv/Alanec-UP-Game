class_name WorkshopWindow
extends LiveWindow
## Майстерня: створення речей, матеріали, алхімія, руни.

const TABS := ["Кузня", "Матеріали", "Алхімія", "Руни"]

var _tab := 0
var _slot := 0
var _tier := 0
var _family := 0
var _model := 0
var _universal := 1
var _infuse := false


func _init(tab := 0) -> void:
	super("Майстерня")
	dress(Kind.PAGE)
	_tab = tab


func build() -> Control:
	var page: Control = [_forge, _materials, _formulas.bind(false), _formulas.bind(true)][_tab].call()
	page.size_flags_vertical = SIZE_EXPAND_FILL
	return Ui.column([Ui.row([Ui.wide(Ui.tabs(TABS, _tab, func(i: int) -> void:
		_tab = i
		fresh())), purse()]), page])


static func purse() -> Control:
	var out := Ui.row([], 7)
	for q: Array in [["gem_coin", Game.gear.gold, Tone.GOLD], ["gem_shards", Game.gear.shards, Tone.LILAC]]:
		var l := Ui.label(str(q[1]), 22, q[2], false)
		l.size_flags_horizontal = SIZE_SHRINK_END
		out.add_child(Ui.icon(q[0], 30))
		out.add_child(l)
	out.size_flags_horizontal = SIZE_SHRINK_END
	return out


static func bag_line(more: Dictionary = {}) -> Control:
	var out := HFlowContainer.new()
	out.size_flags_horizontal = SIZE_EXPAND_FILL
	out.add_theme_constant_override("h_separation", 18)
	for m: Dictionary in War.table().materials:
		if more.is_empty() or more.get(m.key, 0) > 0:
			var n: String = str(Game.world.w.materials.get(m.key, 0)) if more.is_empty() else "+%d" % more[m.key]
			var one := Ui.row([Ui.icon("mat_" + m.key.to_lower(), 34), Ui.label("%s  %s" % [m.title, n], 19, Tone.GOLD)], 6)
			one.size_flags_horizontal = SIZE_SHRINK_BEGIN
			out.add_child(one)
	return out


## Випадний вибір: кнопка з поточним значенням відкриває список.
func _choice(title: String, names: Array, now: int, pick: Callable) -> Control:
	var b := Ui.button(names[now], func() -> void:
		var w := GameWindow.new(title, 900, 0.0 if names.size() > 12 else 380.0)
		w.body.add_child(Ui.scroll(Ui.chips(names, now, func(i: int) -> void:
			w.close()
			pick.call(i)
			redraw())))
		open(w), "", &"Tab")
	b.clip_text = true
	return Ui.column([Ui.label(title, 17, Tone.DIM), b], 2)


func _forge() -> Control:
	var world := Game.world
	var families := Realm.families(world.w)
	if _family != 0 and not families.has(_family):
		_family = 0
	var r := world.recipe(_slot, _tier, _family, _model) if _family else world.recipe(_slot, _tier, 1, _universal - 1)
	var i: Item = r.item
	var picks := [_choice("Слот", Item.SLOTS, _slot, func(k: int) -> void: _slot = k), _choice("Рідкість", Item.TIERS, _tier, func(k: int) -> void: _tier = k),
		_choice("Комплект", ["Універсальний"] + families.map(GearCatalog.family_name), families.find(_family) + 1, func(k: int) -> void: _family = 0 if k == 0 else families[k - 1])]
	if _family == 0:
		picks.append(_choice("Назва", GearCatalog.UNIVERSAL_NAMES, _universal - 1, func(k: int) -> void: _universal = k + 1))
	else:
		picks.append(_choice("Зразок", ["I", "II", "III"], _model, func(k: int) -> void: _model = k))
	var tile := GearTile.new(i, 210)
	tile.level = Game.life.level
	tile.size_flags_horizontal = SIZE_SHRINK_CENTER
	tile.mouse_filter = MOUSE_FILTER_IGNORE
	var left := [Ui.grid(2, picks), Ui.text("За ідеальний день, випробування й бої отримуєш матеріали. Для покращення відкрий річ у сумці.", 18, Tone.DIM), bag_line()]
	var need: int = Item.MIN_LEVEL[_tier]
	var have: int = world.w.materials.get(r.material, 0)
	var facts: Array = [tile, _mid(i.title(), 25, Tone.TIERS[_tier]), _mid(i.stat_text(), 21, Color.WHITE), _mid("%s, якість %d%%" % [i.family_label(), 120 if _infuse and _tier == 3 else i.quality], 18, Tone.DIM),
		Ui.fact("mat_" + r.material.to_lower(), War.row("materials", r.material).title, "%d / %d" % [have, r.count], Tone.MINT if have >= r.count else Tone.PEACH)]
	if r.shards:
		facts.append(Ui.fact("gem_shards", "Уламки", "%d / %d" % [Game.gear.shards, r.shards], Tone.MINT if Game.gear.shards >= r.shards else Tone.PEACH))
	var will := Realm.will_balance(world.w)
	if _tier == 3:
		facts.append(Ui.row([Ui.text("Кування волі: якість 120% за 100 есенції (є %d)" % will, 18, Tone.FROST), Switch.new(_infuse, func(on: bool) -> void:
			_infuse = on
			redraw())]))
	var ok := world.affordable(r) and (not _infuse or _tier != 3 or will >= Realm.FORGE)
	facts.append(Ui.off(Ui.button("Доступно з рівня %d" % need if Game.life.level < need else "Створити за %d золота" % r.gold, func() -> void:
		GameWindow.ask(get_parent(), "Створити?", "%s\n%s\nВитрати: %d золота, %s ×%d%s" % [i.title(), i.stat_text(), r.gold, War.row("materials", r.material).title, r.count, ", уламки ×%d" % r.shards if r.shards else ""],
			"Створити", func() -> void: world.forge(r, _infuse and _tier == 3)), "gem_swords"), not ok))
	return panes(left, [Ui.panel(Ui.column(facts))], .95)


static func _mid(words: String, n: int, tone: Color) -> Label:
	var l := Ui.text(words, n, tone)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	return l


func _materials() -> Control:
	var world := Game.world
	var left := [Ui.heading("gem_bag", "Матеріали")]
	for m: Dictionary in War.table().materials:
		left.append(Ui.panel(Ui.row([Ui.icon("mat_" + m.key.to_lower(), 64), Ui.column([Ui.text(m.title, 22, Tone.GOLD), Ui.text("Звідки: " + m.source, 18, Tone.LILAC), Ui.text("Для чого: " + m.use.to_lower(), 18, Tone.DIM)], 0),
			_count(str(world.w.materials.get(m.key, 0)))], 12)))
	left.append(Ui.text("У нашесті кожен ворог дає 2 матеріали за перемогу над зграєю.", 18, Tone.DIM))
	var ids: Array = [GearCatalog.ANY, GearCatalog.UNIVERSAL, GearCatalog.LEGACY] + range(GearCatalog.FOCUS_BASE + 1, GearCatalog.FOCUS_BASE + 11) + Realm.families(world.w)
	var names := ids.map(GearCatalog.family_name)
	var right := [Ui.heading("gem_eye", "Бажані знахідки"), Ui.text("Комплект для речей, які випадають у боях і за справи. Зараз доступна рідкість до «%s»." % Item.TIERS[Loot.eligible_tier(Game.life.level)], 19, Tone.LILAC),
		Ui.chips(names, ids.find(world.focus()), func(i: int) -> void: world.set_focus(ids[i]))]
	return panes(left, right, 1.1)


static func _count(words: String) -> Label:
	var l := Ui.label(words, 32, Tone.GOLD, false)
	l.size_flags_horizontal = SIZE_SHRINK_END
	return l


static func type_name(t: String) -> String:
	return War.table().types[t]


func _formulas(runes: bool) -> Control:
	var world := Game.world
	var w := world.w
	var busy: bool = w.fight != null
	var left := []
	if runes:
		var on: Array = w.sockets.map(func(k: String) -> String: return type_name(War.row("formulas", k).type))
		left = [Ui.heading("gem_spark", "Руни зброї"), Ui.text("Встав до двох рун. Вони чергуються після влучних звичайних атак і лишаються в слотах після зміни зброї.", 19), Ui.text("Готово: " + (" → ".join(on) if on else "жодної"), 21, Tone.GOLD)]
		if not Game.gear.worn().any(func(i: Item) -> bool: return i.slot == 0 and not i.broken):
			left.append(Ui.text("Споряди справну зброю, щоб руни діяли.", 19, Tone.PEACH))
		left.append(reactions())
	else:
		left = [Ui.heading("gem_clock", "Алхімія"), Ui.text("Підготуй один еліксир. Він витратиться на початку наступного бою й діятиме до його кінця. На тренувальній арені запас зберігається.", 19),
			Ui.text("Готово: " + (War.row("formulas", w.prepared).title if w.prepared else "нічого"), 21, Tone.GOLD), bag_line()]
	if busy:
		left.append(Ui.text("Зміни доступні після бою.", 19, Tone.PEACH))
	var cards := []
	for f: Dictionary in War.table().formulas:
		if (f.type != null) != runes:
			continue
		var n: int = w.alchemy.get(f.key, 0)
		var on: bool = w.sockets.has(f.key) if runes else w.prepared == f.key
		var kids: Array = [Ui.row([Ui.icon("skill_" + f.icon, 60), Ui.column([Ui.text(f.title, 21, Tone.ELEMENTS[f.type] if runes else Tone.GOLD), Ui.text(type_name(f.type) if runes else f.effect, 18, Tone.LILAC)], 0), _count("×%d" % n) if not runes else Control.new()], 10)]
		var enough: bool = Game.gear.gold >= f.cost
		if not runes or n == 0:
			var needs := []
			for m: String in f.needs:
				var have: int = w.materials.get(m, 0)
				enough = enough and have >= f.needs[m]
				needs.append("%s %d/%d" % [War.row("materials", m).title, have, f.needs[m]])
			kids.append(Ui.text(", ".join(needs), 17, Tone.IVORY if enough else Tone.PEACH))
		var buttons := Ui.row([])
		if not runes or n == 0:
			buttons.add_child(Ui.wide(Ui.off(Ui.button("Запас повний" if n >= 20 else "%s, %d зол." % ["Викувати" if runes else "Зварити", f.cost], world.brew.bind(f.key)), busy or not enough or n >= 20)))
		if n > 0:
			var full: bool = runes and not on and w.sockets.size() >= 2
			buttons.add_child(Ui.wide(Ui.off(Ui.button("Зняти" if on else "Слоти зайняті" if full else "Вставити" if runes else "Підготувати", world.toggle_formula.bind(f.key), "", &"Raised" if on else &"Tab"), busy or full)))
		kids.append(buttons)
		cards.append(Ui.panel(Ui.column(kids, 7), &"Raised" if on else &""))
	return panes(left, [Ui.grid(2, cards)], .55)


## Пояснення взаємодії стихій.
static func reactions() -> Control:
	var kids: Array = [Ui.heading("gem_crystal", "Взаємодія стихій"), Ui.text("Влучання лишає мітку на 3 ходи цілі. Друга стихія активує реакцію й знімає мітку.", 18, Tone.DIM)]
	for r: Dictionary in War.table().reactions:
		kids.append(Ui.text("%s + %s: %s, +%d%% до удару%s" % [type_name(r.a), type_name(r.b), r.title.to_lower(), r.bonus, r.detail.replace(" · ", ", ")], 18, Tone.ELEMENTS[r.b]))
	return Ui.panel(Ui.column(kids, 5))
