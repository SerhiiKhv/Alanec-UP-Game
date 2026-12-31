class_name District
extends Scenery
## Міські будинки: таверна, бібліотека, храм, банк, сад, стійла, Колізей, палац, чорний ринок.

const PLACES := {"tavern": "Таверна", "library": "Бібліотека", "temple": "Храм", "bank": "Банк", "garden": "Сад алхіміка", "stable": "Стійла", "coliseum": "Колізей",
	"dark": "Чорний ринок", "palace": "Королівський палац"}
const RUMORS := ["Чула, у саду з місячної лілії отримують есенцію. Вона розквітає всього за дві години.", "У гільдії кажуть, що патруль зменшує небезпеку відразу на 50 пунктів.",
	"Бран гартує навіть старі речі. Для зброї прихопи ікла, а для броні пластини."]

var _key := ""
var _at := -1
var _crop := 0
var _sum := ""


func _init(key: String) -> void:
	super(PLACES[key], key)
	_key = key
	again = [key]


func extras() -> Array:
	return [] if _key in ["palace", "dark", "coliseum"] else [Ui.badge(Ui.row([Ui.icon("gem_coin", 26), Ui.say(str(Game.gear.gold), 13, Tone.GOLD, false, false)], 6))]


func _open(i: int) -> void:
	_at = -1 if _at == i else i
	redraw()


func place() -> void:
	var w := Game.world.w
	var s: Dictionary = w.district
	var day := Game.today()
	var now := Game.now_ms()
	match _key:
		"library":
			plate("chronicle", func() -> void: open(ChronicleWindow.new()), Color.TRANSPARENT, [] if Story.finished(Game.world.story()) else [["gem_book", Tone.MINT]])
			plate("codex", func() -> void: open(CodexWindow.new()))
			return
		"stable":
			for i in 3:
				plate("steed_%d" % i, _open.bind(i), Color.TRANSPARENT, [], Story.table().steeds[i].get_slice("· ", 1) + ("  ✓" if s.mount == i else ""))
		"garden":
			for i in 3:
				var b: Variant = s.beds[i]
				var words: String = "" if b == null else "Зібрати · %d" % (i + 1) if now >= b.ready else Story.row("crops", b.crop).title
				plate("bed_%d" % i, _open.bind(i), Tone.MINT if b and now >= b.ready else Tone.GOLD, [], words)
		"temple":
			plate("prayer", _open.bind(0))
			plate("cleanse", _open.bind(1))
		"bank":
			plate("vault", _open.bind(0), Color.TRANSPARENT, [], str(s.bank))
		"tavern":
			plate("talk", _open.bind(0))
			plate("errand", _open.bind(1), Color.TRANSPARENT, [], "Забрати платню" if s.jobDay == day and s.done and s.job else "")
		"coliseum":
			plate("cup", _open.bind(0), Color.TRANSPARENT, [], str(Realm.arena_wins(w, day)))
			plate("training", _open.bind(1))
		_:
			plate("closed", _open.bind(0))
	if _at < 0:
		return
	var kids: Array = [_stable, _garden, _temple, _bank, _tavern, _coliseum][["stable", "garden", "temple", "bank", "tavern", "coliseum"].find(_key)].call() if _key not in ["dark", "palace"] else \
		[_block("Зачинено", [Ui.say("За цією брамою торгуватимуть рідкісними й проклятими речами.", 14)]) if _key == "dark" else \
		_block("Аудієнції призупинено", [Ui.say("Згодом тут відкриються королівська історія та завдання для досвідчених героїв.", 14)])]
	if w.fight or w.result:
		kids.push_front(Ui.say("Спершу заверши розпочатий бій.", 14, Tone.GOLD))
	if _key == "tavern":
		sheet("Господиня Неля" if _at == 0 else "Доручення таверни", kids, _open.bind(-1), Kind.READING, Ui.dp(530), _at == 0)
	else:
		sheet(_name, kids, _open.bind(-1))


static func _block(title: String, kids: Array) -> Control:
	return Ui.panel(Ui.column([Ui.glow(title, 16)] + kids, 12))


static func _pay(words: String, price: int, action: Callable) -> Button:
	return Ui.off(Ui.button("%s · %d зол." % [words, price] if price else words, action), Game.gear.gold < price)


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
	return [_block("На рахунку · %d" % s.bank, [Ui.text("У гаманці · %d. Відкладене золото не витрачається під час покупок." % gold, 19), Ui.field(_sum, "Сума в золоті", 9, 1, func(t: String) -> void:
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
		return [Ui.say("«%s»" % said, 17)]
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
		return [_block("Тренувальна арена", [Ui.text("Необмежені бої без нагород і витрат благословень.", 20), Ui.button("Тренуватися", RegionPlace.fight.bind("training"))]), stats]
	var kids: Array = [Meter.new(wins / 3.0, Tone.XP, Ui.dp(12))]
	var rules: Array = Story.table().rounds
	for i in 3:
		kids.append(Ui.text(("✓ " if i < wins else "%d. " % (i + 1)) + rules[i], 20, Tone.GOLD if i == wins else Tone.LILAC))
	kids.append(Ui.text("До опівночі виграй три бої поспіль. Нагорода раз на день: 140 золота й 2 уламки.\nПоразка або відступ скидають серію. У фіналі вони також накладають Тінь арени на три бої поза Колізеєм.", 20, Tone.DIM))
	kids.append(Ui.text("Кубок здобуто. Нова серія завтра.", 21, Tone.MINT) if wins == 3 else Ui.button("Раунд %d" % (wins + 1), RegionPlace.fight.bind("coliseum")))
	return [_block("Кубок столиці · %d/3" % wins, kids), stats]


## Бойовий рівень і показники героя.
static func combat_card() -> Control:
	var q := Game.world.hero()
	var f := Game.fight
	var w := Game.world.w
	var more := Ui.column([Ui.say("Сила %d · Витривалість %d · Інтелект %d" % [q.str, q.end, q.int], 12, Color.WHITE),
		Ui.say("Спритність %d · Сприйняття %d · Удача %d" % [(q.str + q.end + q.disc) / 3, (q.int + q.disc) / 2, int(Game.bonuses.stats[3])], 12, Color.WHITE),
		Ui.say("Спритність і сприйняття залежать від вроджених характеристик, удача — від спорядження.", 12, Tone.DIM),
		Ui.say("Бойовий XP не змінює рівень розвитку, ранги чи вроджені характеристики.", 12, Tone.DIM)], 4)
	more.visible = false
	var b := Ui.button("Бойові показники  +", func() -> void: pass, "", &"Quiet")
	b.alignment = HORIZONTAL_ALIGNMENT_LEFT
	b.add_theme_color_override("font_color", Tone.LILAC)
	b.pressed.connect(func() -> void:
		more.visible = not more.visible
		b.text = "Згорнути показники  −" if more.visible else "Бойові показники  +")
	return Ui.panel(Ui.column([Ui.row([Ui.icon("nav_boss", Ui.dp(42)), Ui.column([Ui.glow("БОЙОВИЙ РІВЕНЬ %d" % f.level, 17), Ui.say("%d / %d бойового XP" % [f.inside, f.need], 12, Tone.DIM),
		Meter.new(float(f.inside) / f.need, [Color("4c8fd9"), Color("7fc4ff"), Tone.FROST], Ui.dp(8))], 4)], 15),
		Ui.say("SP: %d  •  Перемог: %d  •  Босів: %d" % [Realm.points(w.build, f.level), w.records.wins, w.records.bosses], 12, Tone.LILAC), b, more], 9), &"Gilt")
