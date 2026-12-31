class_name District
extends Scenery
## Міські будинки: таверна, бібліотека, храм, банк, сад, стійла, Колізей, палац, чорний ринок.

const PLACES := {"tavern": ["Таверна", "plaza_district_0"], "library": ["Бібліотека", "plaza_district_2"], "temple": ["Храм", "plaza_district_3"], "bank": ["Банк", "plaza_district_1"],
	"garden": ["Сад алхіміка", "plaza_district_4"], "stable": ["Стійла", "plaza_district_5"], "coliseum": ["Колізей", "cinema_coliseum"], "dark": ["Чорний ринок", "plaza_district_1"], "palace": ["Королівський палац", "wide_capital"]}
const RUMORS := ["Чула, у саду з місячної лілії отримують есенцію. Вона розквітає всього за дві години.", "У гільдії кажуть, що патруль зменшує небезпеку відразу на 50 пунктів.",
	"Бран гартує навіть старі речі. Для зброї прихопи ікла, а для броні пластини."]

var _key := ""
var _at := -1
var _crop := 0
var _sum := ""


func _init(key: String) -> void:
	super(PLACES[key][0], PLACES[key][1])
	_key = key
	again = [key]


func extras() -> Array:
	return [] if _key in ["palace", "dark", "coliseum"] else [wallet()]


func _open(i: int) -> void:
	_at = -1 if _at == i else i
	redraw()


func place() -> void:
	var w := Game.world.w
	var s: Dictionary = w.district
	var day := Game.today()
	var now := Game.now_ms()
	if Story.table().curios.has(_key):
		curio(Story.table().curios[_key])
	match _key:
		"library":
			tag("chronicle").spot(.49, .72, "Хроніки героя", func() -> void: open(ChronicleWindow.new()), Tone.GOLD, [] if Story.finished(Game.world.story()) else [["gem_book", Tone.MINT]])
			tag("codex").spot(.86, .57, "Кодекс світу", func() -> void: open(CodexWindow.new()))
			return
		"stable":
			for q: Array in [[1, .095, .69], [2, .33, .86], [0, .81, .73]]:
				tag("steed_%d" % q[0], false).spot(q[1], q[2], Story.table().steeds[q[0]].get_slice("· ", 1) + (", осідлано" if s.mount == q[0] else ""), _open.bind(q[0]))
		"garden":
			for i in 3:
				var b: Variant = s.beds[i]
				var words: String = "Грядка %d" % (i + 1) if b == null else "Зібрати" if now >= b.ready else Story.row("crops", b.crop).title
				tag("bed_%d" % i, false).spot(.09 + .41 * i, .68 if i == 1 else .86, words, _open.bind(i), Tone.MINT if b and now >= b.ready else Tone.GOLD)
		"temple":
			tag("prayer").spot(.48, .58, "Молитва", _open.bind(0))
			tag("cleanse").spot(.88, .82, "Очищення", _open.bind(1))
		"bank":
			tag("vault", false).spot(.85, .62, "Сховище, %d" % s.bank, _open.bind(0), Tone.GOLD, [], "gem_coin")
		"tavern":
			tag("talk").spot(.5, .54, "Запитати Нелю", _open.bind(0))
			tag("errand", false).spot(.15, .84, "Забрати платню" if s.jobDay == day and s.done and s.job else "Доручення", _open.bind(1))
		"coliseum":
			tag("cup", false).spot(.49, .45, "Кубок столиці, %d із 3" % Realm.arena_wins(w, day), _open.bind(0))
			tag("training").spot(.16, .8, "Тренування", _open.bind(1))
		_:
			tag("closed_" + _key).spot(.5, .7, "Зачинено", _open.bind(0), Tone.DIM)
	if _at < 0:
		return
	var kids: Array = [_stable, _garden, _temple, _bank, _tavern, _coliseum][["stable", "garden", "temple", "bank", "tavern", "coliseum"].find(_key)].call() if _key not in ["dark", "palace"] else \
		[Ui.text("За цією брамою торгуватимуть рідкісними й проклятими речами." if _key == "dark" else "Аудієнції призупинено. Згодом тут відкриються королівська історія та завдання для досвідчених героїв.", 21)]
	if w.fight or w.result:
		kids.push_front(Ui.text("Спершу заверши розпочатий бій.", 20, Tone.PEACH))
	kids.append(Ui.button("Згорнути", _open.bind(-1), "", &"Quiet"))
	sheet(kids)


static func _block(title: String, kids: Array) -> Control:
	return Ui.panel(Ui.column([Ui.text(title, 23, Tone.GOLD)] + kids, 8))


static func _pay(words: String, price: int, action: Callable, icon := "gem_coin") -> Button:
	return Ui.off(Ui.button("%s за %d золота" % [words, price] if price else words, action, icon), Game.gear.gold < price)


func _stable() -> Array:
	var s: Dictionary = Game.world.w.district
	var t := Story.table()
	var kids: Array = [Ui.text("Обери скакуна для майбутніх мандрівок. Нині всі шляхи доступні й пішки.", 19, Tone.LILAC)]
	if s.mount == _at:
		kids.append(Ui.text("Осідлано", 21, Tone.MINT))
	else:
		var owned: bool = s.owned & (1 << _at) != 0
		kids.append(_pay("Осідлати" if owned else "Придбати й осідлати", 0 if owned else t.stablePrices[_at], Game.world.city.bind("MOUNT", _at)))
	return [_block(t.steeds[_at], kids)]


func _garden() -> Array:
	var world := Game.world
	var b: Variant = world.w.district.beds[_at]
	var crops: Array = Story.table().crops
	if b != null:
		var c := Story.row("crops", b.crop)
		var kids: Array = [Ui.text("%s ×3" % War.row("materials", c.material).title, 20, Tone.LILAC), Countdown.new(b.ready - c.hours * Realm.HOUR, b.ready, redraw)]
		if Game.now_ms() >= b.ready:
			kids.append(Ui.button("Зібрати врожай", world.city.bind("HARVEST"), "gem_check"))
		return [_block("Грядка %d: %s" % [_at + 1, c.title.to_lower()], kids)]
	var c: Dictionary = crops[_crop]
	return [_block("Грядка %d вільна" % (_at + 1), [Ui.chips(crops.map(func(x: Dictionary) -> String: return x.title), _crop, func(i: int) -> void:
		_crop = i
		redraw()), Ui.text("Росте %d год, дає %s ×3" % [c.hours, War.row("materials", c.material).title.to_lower()], 20), _pay("Посадити", c.cost, world.city.bind("PLANT", _at, _crop))])]


func _temple() -> Array:
	var world := Game.world
	var s: Dictionary = world.w.district
	if _at == 1:
		return [_block("Очищення", [Ui.text("На тобі немає проклять.", 20)] if s.curse == 0 else [Ui.text("Тінь арени: −5% до атаки й магії. Залишилося боїв: %d" % s.curse, 20, Tone.PEACH), _pay("Зняти прокляття", 25, world.city.bind("CLEANSE"))])]
	var out: Array = [Ui.text("Одна молитва діє на три наступні бої. Благословення та прокляття не діють у Колізеї.", 19, Tone.LILAC)]
	for i in 2:
		var kids: Array = [Ui.text(["+5% до атаки й магії", "Початковий щит на 10% HP"][i], 20)]
		if s.prayer == i + 1:
			kids.append(Ui.text("Діє ще боїв: %d" % s.charges, 20, Tone.MINT))
		elif s.charges == 0:
			kids.append(_pay("Благословення", 45, world.city.bind("PRAY", i)))
		out.append(_block(Story.table().prayers[i], kids))
	return out


func _bank() -> Array:
	var world := Game.world
	var s: Dictionary = world.w.district
	var gold := Game.gear.gold
	var put := Ui.wide(Ui.button("Внести", func() -> void: _money("DEPOSIT"))) as Button
	var take := Ui.wide(Ui.button("Зняти", func() -> void: _money("WITHDRAW"), "", &"Tab")) as Button
	var aim := Ui.button("Зробити ціллю", func() -> void: _money("GOAL"), "gem_trophy", &"Tab")
	var check := func() -> void:
		var n := _sum.to_int()
		put.disabled = n < 1 or n > gold
		take.disabled = n < 1 or n > s.bank
		aim.disabled = n < 1
	check.call()
	var goal: Array = [Ui.text("Введи суму вище й збережи ціль.", 19, Tone.DIM)]
	if s.goal > 0:
		goal = [Ui.fact("gem_coin", "Накопичено", "%d / %d" % [s.bank, s.goal], Tone.GOLD), Meter.new(float(s.bank) / s.goal, [Tone.BRONZE, Tone.GOLD]),
			Ui.text("Цілі досягнуто!" if s.bank >= s.goal else "Залишилось %d золота" % (s.goal - s.bank), 19, Tone.MINT), Ui.button("Скинути ціль", world.city.bind("GOAL", 0), "", &"Quiet")]
	return [_block("На рахунку %d" % s.bank, [Ui.text("У гаманці %d. Відкладене золото не витрачається під час покупок." % gold, 19), Ui.field(_sum, "Сума в золоті", 9, 1, func(t: String) -> void:
		_sum = t
		check.call()), Ui.row([put, take]), aim]), _block("Ціль накопичення", goal)]


func _money(service: String) -> void:
	var n := _sum.to_int()
	_sum = ""
	Game.world.city(service, n)
	redraw()


func _tavern() -> Array:
	var world := Game.world
	var s: Dictionary = world.w.district
	var day := Game.today()
	if _at == 0:
		var said: String = RUMORS[posmod(day, 3)]
		if Game.air.omen:
			said = War.row("omens", Climate.Omen.keys()[Game.air.omen]).effect
		return [_block("Господиня Неля", [Ui.text("«%s»" % said, 23)])]
	if s.jobDay == day and s.job == "":
		return [Ui.text("Сьогодні платню вже отримано. Заходь завтра!", 21, Tone.GOLD)]
	var out: Array = [Ui.text("Забери платню до опівночі." if s.jobDay == day else "Обери одне доручення. Встигни виконати його й забрати платню до опівночі.", 19, Tone.LILAC)]
	var all: Array = Story.table().errands
	for i in all.size():
		var j: Dictionary = all[i]
		var mine: bool = s.jobDay == day and s.job == j.key
		if not mine and s.jobDay >= day:
			continue
		var kids: Array = [Ui.text(j.task, 20), Ui.text("Платня: %d золота, %s ×2" % [j.gold, War.row("materials", j.material).title.to_lower()], 19, Tone.GOLD)]
		if mine:
			kids.append(Ui.button("Забрати платню", world.city.bind("CLAIM"), "gem_coin") if s.done else Ui.text("Доручення прийнято", 20, Tone.MINT))
		elif i == 2 and Realm.arena_wins(world.w, day) == 3:
			kids.append(Ui.text("Кубок уже здобуто", 19, Tone.DIM))
		else:
			kids.append(Ui.button("Взяти доручення", world.city.bind("TAKE", i), "gem_scroll"))
		out.append(_block(j.who.replace(" · ", ", "), kids))
	return out


func _coliseum() -> Array:
	var wins := Realm.arena_wins(Game.world.w, Game.today())
	var stats := combat_card()
	if _at == 1:
		return [_block("Тренувальна арена", [Ui.text("Необмежені бої без нагород і витрат благословень.", 20), Ui.button("Тренуватися", RegionPlace.fight.bind("training"), "gem_swords")]), stats]
	var kids: Array = [Pips.new(wins, 3)]
	var rules: Array = Story.table().rounds
	for i in 3:
		kids.append(Ui.text("%d. %s" % [i + 1, rules[i].replace(" · ", ", ")], 20, Tone.MINT if i < wins else Tone.GOLD if i == wins else Tone.DIM))
	kids.append(Ui.text("Виграй три бої поспіль до опівночі. Нагорода раз на день: 140 золота й 2 уламки. Поразка або відступ скидають серію, а у фіналі ще й накладають Тінь арени на три бої.", 18, Tone.LILAC))
	kids.append(Ui.text("Кубок здобуто. Нова серія завтра.", 21, Tone.MINT) if wins == 3 else Ui.button("Раунд %d" % (wins + 1), RegionPlace.fight.bind("coliseum"), "gem_swords"))
	return [_block("Кубок столиці, %d із 3" % wins, kids), stats]


## Бойовий рівень і показники героя.
static func combat_card() -> Control:
	var q := Game.world.hero()
	var f := Game.fight
	var w := Game.world.w
	var line := HFlowContainer.new()
	line.add_theme_constant_override("h_separation", 18)
	for p: Array in [["Сила", q.str], ["Витривалість", q.end], ["Інтелект", q.int], ["Спритність", (q.str + q.end + q.disc) / 3], ["Сприйняття", (q.int + q.disc) / 2]]:
		var l := Ui.label("%s %d" % p, 19, Tone.LILAC)
		l.size_flags_horizontal = SIZE_SHRINK_BEGIN
		line.add_child(l)
	return _block("Бойовий рівень %d" % f.level, [Meter.new(float(f.inside) / f.need, Tone.BATTLE_XP), Ui.label("%d / %d бойового XP" % [f.inside, f.need], 18, Tone.DIM),
		Ui.text("Перемог %d, босів %d, вільних очок навичок %d" % [w.records.wins, w.records.bosses, Realm.points(w.build, f.level)], 19), line])
