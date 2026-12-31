class_name BagWindow
extends GameWindow
## Інвентар: одяг і сумка, збройна палата з образами, ефекти.

const TABS := ["Спорядження", "Палата", "Ефекти"]
const STATES := ["Усі", "Доступні", "Ремонт", "Нові", "Захищені"]

var _page := MarginContainer.new()
var _buttons: Array[Button] = []
var _purse := HBoxContainer.new()
var _tab := 0
var _slot := -1
var _tier := -1
var _state := 0
var _build := 0
var _scrolled := 0


func _init() -> void:
	super("")
	ProgressWindow.hero_page(self, 0)
	_page.size_flags_vertical = SIZE_EXPAND_FILL
	body.add_child(_page)
	Game.changed.connect(_refresh)
	show_tab(0)


func head() -> Array:
	var bar := Ui.row([], 8)
	for i in TABS.size():
		var b := Ui.button(TABS[i], show_tab.bind(i), "", &"Tab")
		b.toggle_mode = true
		b.set_pressed_no_signal(i == _tab)
		b.custom_minimum_size = Vector2(Ui.dp(76), Ui.dp(37))
		_buttons.append(b)
		bar.add_child(b)
	bar.add_child(Ui.button("Матеріали", func() -> void: Screens.open(WorkshopWindow.new()), "", &"Tab"))
	bar.get_child(-1).custom_minimum_size = Vector2(Ui.dp(76), Ui.dp(37))
	_purse.size_flags_horizontal = SIZE_SHRINK_END
	return [bar, _purse]


func show_tab(i: int) -> void:
	_tab = i
	_scrolled = 0
	for k in _buttons.size():
		_buttons[k].set_pressed_no_signal(k == i)
	_refresh()


func _refresh() -> void:
	Ui.clear(_purse)
	_purse.add_child(Ui.wallet())
	var old := _page.find_child("BagScroll", true, false) as ScrollContainer
	if old:
		_scrolled = old.scroll_vertical
	Ui.clear(_page)
	_page.add_child([_equipment, _hall, _effects][_tab].call())


# ---------------------------------------------------------------- спорядження

func _equipment() -> Control:
	var worn := Game.gear.worn()
	var look := Game.look
	var by_slot := {}
	for i in worn:
		by_slot[i.slot] = i
	var grid := GridContainer.new()
	grid.columns = 4
	grid.add_theme_constant_override("h_separation", 12)
	for s: int in [0, 1, 2, 3, 7, 4, 5, 6]:
		var i: Item = by_slot.get(s)
		var t := GearTile.new(i, 75, s)
		t.detailed = false
		if i:
			t.pressed.connect(_open.bind(i))
		var n := Ui.say(Item.SLOTS[s], 10, Tone.DIM, false, false)
		n.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		t.size_flags_horizontal = SIZE_SHRINK_CENTER
		grid.add_child(Ui.column([t, n], 3))
	var state := "%s · %d/8" % ["Закріплено" if Game.armory.skin == look else "Споряджено", worn.size()]
	var left := Ui.column([Ui.panel(Ui.row([Ui.face(look.portrait, Ui.dp(44)), Ui.column([Ui.say(look.title, 14, Tone.GOLD, true), Ui.say(state, 12), Pips.new(worn.size(), 8)], 5)], 12)), Ui.panel(grid)], 9)
	var broken := worn.filter(func(i: Item) -> bool: return i.broken).size()
	if broken:
		left.add_child(Ui.say("Потребують ремонту · %d" % broken, 13, Tone.DANGER))
	var side := Ui.scroll(left)
	side.size_flags_stretch_ratio = .715
	return Ui.row([side, _bag()], 12)


func _shown() -> Array[Item]:
	var out: Array[Item] = []
	for i in Game.gear.items:
		if i.worn or (_slot >= 0 and i.slot != _slot) or (_tier >= 0 and i.tier != _tier):
			continue
		match _state:
			1:
				if Game.life.level < Item.MIN_LEVEL[i.tier] or i.broken:
					continue
			2:
				if not i.broken and (i.tier == 0 or i.wear >= 100):
					continue
			3:
				if not Game.armory.fresh.has(i.id):
					continue
			4:
				if not Game.armory.protected(i.id):
					continue
		out.append(i)
	return Game.armory.sorted(out)


func _bag() -> Control:
	var list := _shown()
	var busy := _slot >= 0 or _tier >= 0 or _state > 0
	var tools := Ui.row([], 8)
	for q: Array in [["Набори", _kits, false], [("• " if busy else "") + "Фільтри %d" % list.size(), _filters, false], ["Розібрати", _bulk, list.is_empty()]]:
		var b := Ui.button(q[0], q[1])
		b.size_flags_horizontal = SIZE_EXPAND_FILL
		b.disabled = q[2]
		b.add_theme_font_size_override("font_size", Ui.sp(11))
		b.custom_minimum_size.y = Ui.dp(40)
		tools.add_child(b)
	if list.is_empty():
		var pic := Ui.icon("gem_bag", Ui.dp(34))
		var words := Ui.label("Немає предметів за цими фільтрами" if busy else "Інвентар порожній", 20, Tone.DIM)
		words.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		var empty := Ui.column([pic, words])
		empty.alignment = BoxContainer.ALIGNMENT_CENTER
		empty.size_flags_vertical = SIZE_EXPAND_FILL
		return Ui.column([tools, empty])
	var grid := HFlowContainer.new()
	grid.add_theme_constant_override("h_separation", 11)
	grid.add_theme_constant_override("v_separation", 11)
	var s := Ui.scroll(grid)
	s.name = "BagScroll"
	_pour(grid, list, s)
	return Ui.column([tools, s])


## Перші ряди одразу, решта по кадрах: велика сумка не зупиняє гру.
func _pour(grid: Control, list: Array[Item], s: ScrollContainer) -> void:
	_build += 1
	var mine := _build
	for k in list.size():
		if k > 0 and k % 24 == 0:
			await Engine.get_main_loop().process_frame
			if mine != _build or not is_instance_valid(grid):
				return
		var i := list[k]
		var t := GearTile.new(i, 111)
		t.level = Game.life.level
		t.is_new = Game.armory.fresh.has(i.id)
		t.locked = Game.armory.protected(i.id)
		t.pressed.connect(_open.bind(i))
		grid.add_child(t)
	await Engine.get_main_loop().process_frame
	if mine == _build and is_instance_valid(s):
		s.scroll_vertical = _scrolled


func _open(i: Item) -> void:
	Game.seen(i.id)
	get_parent().add_child(ItemWindow.new(i))


func _choice(title: String, names: Array, now: int, pick: Callable) -> Control:
	var flow := HFlowContainer.new()
	for k in names.size():
		var b := Ui.button(names[k], func() -> void: pick.call(k), "", &"Tab")
		b.toggle_mode = true
		b.button_group = flow.get_meta("group") if flow.has_meta("group") else null
		if b.button_group == null:
			b.button_group = ButtonGroup.new()
			flow.set_meta("group", b.button_group)
		b.custom_minimum_size.y = 46
		b.set_pressed_no_signal(k == now)
		flow.add_child(b)
	return Ui.column([Ui.label(title, 21, Tone.GOLD, false), flow], 5)


func _filters() -> void:
	var w := GameWindow.new("Фільтри")
	w.dress(Kind.ALERT, Ui.dp(560))
	w.body.add_child(Ui.column([FitScroll.new(Ui.column([
		_choice("Сортування", Armory.ORDER_NAMES, Game.armory.order, func(k: int) -> void: Game.sort_by(k as Armory.Order)),
		_choice("Тип", ["Усі"] + Item.SLOTS, _slot + 1, func(k: int) -> void:
			_slot = k - 1
			_refresh()),
		_choice("Рідкість", ["Усі"] + Item.TIERS, _tier + 1, func(k: int) -> void:
			_tier = k - 1
			_refresh()),
		_choice("Стан", STATES, _state, func(k: int) -> void:
			_state = k
			_refresh())], 14), 380), Ui.answers([Ui.fight("Показати", w.close)])], 14))
	get_parent().add_child(w)


func _bulk() -> void:
	var w := GameWindow.new("Розібрати речі")
	var chosen := {}
	var total := Ui.label("Обери речі. Захищених тут немає.", 21, Tone.GOLD)
	var grid := HFlowContainer.new()
	var tiles: Array[GearTile] = []
	var go := Ui.button("Розібрати", func() -> void:
		var ids := chosen.keys()
		GameWindow.ask(get_parent(), "Розібрати %d речей?" % ids.size(), "Повернути їх не вийде.", "Розібрати", func() -> void:
			w.close()
			Game.dismantle_many(ids)))
	var count := func() -> void:
		chosen.clear()
		var shards := 0
		for t in tiles:
			if t.chosen:
				chosen[t.item.id] = true
				shards += Item.SHARDS[t.item.tier]
		total.text = "Обрано %d, буде +%d уламків" % [chosen.size(), shards]
		go.disabled = chosen.is_empty()
	for i in _shown():
		if Game.armory.protected(i.id):
			continue
		var t := GearTile.new(i, 96)
		t.pressed.connect(func() -> void:
			t.chosen = not t.chosen
			t._top.queue_redraw()
			count.call())
		tiles.append(t)
		grid.add_child(t)
	var plain := Ui.button("Звичайні без +", func() -> void:
		for t in tiles:
			t.chosen = t.item.tier == 0 and t.item.upgrade == 0
			t._top.queue_redraw()
		count.call(), "", &"Tab")
	go.disabled = true
	w.body.add_child(Ui.column([Ui.scroll(grid), Ui.row([total, plain, go])]))
	get_parent().add_child(w)


func _kits() -> void:
	var w := GameWindow.new("Набори спорядження")
	var list := Ui.column([])
	var fill := func(me: Callable) -> void:
		Ui.clear(list)
		list.add_child(Ui.text("Речі збережених наборів захищені від продажу й розбирання.", 19, Tone.LILAC))
		for k in 5:
			var kit: Array = Game.armory.kits.get(k, [])
			var parts := Ui.row([], 6)
			if kit:
				for i in Game.gear.items:
					if kit[1].has(i.id):
						var t := GearTile.new(i, 58)
						t.detailed = false
						parts.add_child(t)
			var save_ := Ui.button("Записати поточне", func() -> void:
				Game.save_kit(k)
				me.call(me), "", &"Tab")
			save_.disabled = Game.gear.worn().is_empty()
			var line := Ui.row([Ui.label(kit[0] if kit else "Набір %d" % (k + 1), 22, Tone.GOLD if kit else Tone.DIM, false), parts, save_])
			if kit:
				line.add_child(Ui.button("Одягнути", func() -> void:
					if Game.wear_kit(k):
						w.close()))
			list.add_child(Ui.panel(line))
	fill.call(fill)
	w.body.add_child(Ui.scroll(list))
	get_parent().add_child(w)


# ---------------------------------------------------------------- палата образів

func _hall() -> Control:
	var stage := HeroStage.new(Game.look)
	var title := Ui.label("", 25, Tone.GOLD, false)
	var note := Ui.text("", 19)
	var pin := Ui.button("", func() -> void: pass)
	var pips := Ui.row([])
	var pick := func(l: Look) -> void:
		var n := Game.armory.collected(l) if l.order else 8
		stage.show_look(l)
		title.text = l.title
		Ui.clear(pips)
		pips.add_child(Pips.new(n, 8, Tone.GOLD if n == 8 else Tone.VIOLET))
		note.text = "Повний комплект можна закріпити як постійний образ." if n == 8 else "Знайдено %d з 8 частин комплекту." % n
		pin.text = "Відкріпити" if Game.armory.skin == l else "Закріпити образ"
		pin.disabled = n < 8 or l.order == 0
		for c in pin.pressed.get_connections():
			pin.pressed.disconnect(c.callable)
		pin.pressed.connect(func() -> void: Game.pin_look(null if Game.armory.skin == l else l))
	var grid := HFlowContainer.new()
	for l in Look.all():
		if l.order == 0:
			continue
		var n := Game.armory.collected(l)
		var b := Button.new()
		b.theme_type_variation = &"Tab"
		b.custom_minimum_size = Vector2(112, 138)
		b.mouse_filter = MOUSE_FILTER_PASS
		b.pressed.connect(func() -> void: pick.call(l))
		var face := Ui.face(l.portrait, 88)
		face.position = Vector2(12, 10)
		face.size = Vector2(88, 88)
		face.modulate = Color.WHITE if n else Color(.45, .4, .55)
		b.add_child(face)
		var bar := Pips.new(n, 8, Tone.GOLD if n == 8 else Tone.VIOLET)
		bar.position = Vector2(10, 116)
		bar.size = Vector2(92, 8)
		b.add_child(bar)
		grid.add_child(b)
	pick.call(Game.look)
	var left := Ui.column([stage, title, pips, note, pin], 6)
	left.size_flags_stretch_ratio = .5
	return Ui.row([left, Ui.scroll(grid)], 14)


# ---------------------------------------------------------------- ефекти

func _effects() -> Control:
	var b := Game.bonuses
	var stats := Ui.row([])
	for i in 4:
		stats.add_child(Ui.panel(Ui.column([Ui.label(GearCatalog.STAT_NAMES[i], 20, Tone.LILAC), Ui.label("+" + Say.tenth(b.stats[i]), 30, Tone.GOLD, false)], 0)))
	var words := Ui.column([
		Ui.text("Бойовий XP +%s, проти ігрових босів +%s (до 30%%)" % [Say.percent(b.battle_xp_bonus(false)), Say.percent(b.battle_xp_bonus(true))], 21),
		Ui.text("Золото +%s (до 40%%), удача +%s (до 20%%), знижка %s" % [Say.percent(b.gold), Say.percent(b.luck), Say.percent(b.discount)], 21)], 4)
	for l in b.lines:
		words.add_child(Ui.text(l, 20, Tone.LILAC))
	if b.lines.is_empty():
		words.add_child(Ui.text("Комплект діє від 3 справних речей, пасивні ефекти з епічної рідкості.", 20, Tone.DIM))
	var counts := Realm.set_counts(Game.gear.items)
	for f: int in counts:
		var t: Dictionary = War.table().talents[f - 2]
		var class_: String = War.row("branches", GearCatalog.BRANCH_KEYS[f - 2]).label
		if counts[f] < 3:
			words.add_child(Ui.text("%s, %d з 8: талант «%s» почне діяти від 3 речей" % [class_, counts[f], t.title], 20, Tone.DIM))
		elif Realm.trained(Game.world.w.build, f):
			words.add_child(Ui.text("%s: %s" % [t.title, Realm.talent_text(t, counts[f])], 20, Tone.GOLD))
		else:
			words.add_child(Ui.text("%s: %s. Вивчи будь-яку навичку класу «%s»" % [t.title, Realm.talent_text(t, counts[f]), class_], 20, Tone.PEACH))
	words.add_child(Ui.text("Основний XP розвитку від речей не залежить.", 19, Tone.DIM))
	return Ui.scroll(Ui.column([Ui.heading("gem_swords", "Ігрові характеристики"), stats, Ui.heading("gem_spark", "Ефекти"), Ui.panel(words)]))
