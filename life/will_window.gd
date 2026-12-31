class_name WillWindow
extends LiveWindow
## Есенція волі: на що витратити й звідки береться.

var _tab := 0
var _route := 0


func _init(tab := 0) -> void:
	super("Сила волі")
	dress(Kind.PAGE)
	_tab = tab


func build() -> Control:
	var v: Dictionary = Game.world.w.will
	var left := [Ui.panel(Ui.column([_flame(), Ui.label(str(Realm.will_balance(Game.world.w)), 60, Tone.FROST, false), Ui.label("Есенція волі", 22, Tone.LILAC)], 0), &"Raised")]
	if v.net < 0:
		left.append(Ui.text("Після скасування завдань наступні %d одиниць покриють уже витрачену есенцію." % -v.net, 18, Tone.GOLD))
	left.append(Ui.text("Есенцію дають лише справжні справи. Звичайні бої й мандрівки її не витрачають.", 18, Tone.DIM))
	return Ui.column([Ui.tabs(["Світ", "Таємниці", "Джерела"], _tab, func(i: int) -> void:
		_tab = i
		fresh()), panes(left, [_world, _secrets, _sources][_tab].call(), .45)])


static func _flame() -> Control:
	var t := Ui.icon("will_flame", 170)
	t.size_flags_horizontal = SIZE_SHRINK_CENTER
	return t


## Кнопка витрати есенції із запитанням.
static func spend(host: Node, words: String, price: int, detail: String, action: Callable) -> Button:
	var have := Realm.will_balance(Game.world.w)
	return Ui.off(Ui.button("%s · %d" % [words, price] + (" (бракує %d)" % (price - have) if have < price else ""), func() -> void:
		GameWindow.ask(host, words, "%s\nЕсенція волі: %d → %d" % [detail, have, have - price], "Витратити %d" % price, action), "gem_spark"), have < price)


func _world() -> Array:
	var world := Game.world
	var v: Dictionary = world.w.will
	var now := Game.now_ms()
	var gate := {}
	for r: Dictionary in world.w.rifts:
		if War.is_vault(r) and r.ends > now:
			gate = r
	var vault: Array = [Ui.heading("gem_castle", "Сховище відлунь"), Ui.text("Руїни, 2 хвилі, 3 спроби за 24 години. Додаткова здобич: 3 уламки та по 2 матеріали кожного виду.", 19)]
	if gate:
		vault.append(Ui.text("Відкрито ще %s, спроб %d із 3. Вхід через Локації, Руїни." % [Dates.left(gate.ends - now), gate.tries], 19, Tone.FROST))
	elif v.gate >= Game.days.epoch:
		vault.append(Ui.text("Наступне відкриття завтра.", 19, Tone.DIM))
	elif world.w.fight or world.w.result:
		vault.append(Ui.text("Спершу заверши поточний бій.", 19, Tone.DIM))
	else:
		vault.append(spend(get_parent(), "Відкрити сховище", Realm.GATE, "Портал з'явиться в Руїнах на 24 години. Повторні спроби безкоштовні.", world.will.bind("vault")))
	var altar: Array = [Ui.heading("gem_spark", "Стародавні вівтарі"), Ui.text("На один наступний бій поза тренуванням і Колізеєм.", 19)]
	if v.shrine:
		var s := War.row("shrines", v.shrine)
		altar.append(Ui.text("%s: %s" % [s.title, s.effect.to_lower()], 20, Tone.MINT))
	else:
		for s: Dictionary in War.table().shrines:
			altar.append(Ui.text(s.effect, 19, Tone.FROST))
			altar.append(spend(get_parent(), s.title, Realm.ALTAR, s.effect + " на початку наступного бою.", world.will.bind("altar", s.key)))
	return [Ui.panel(Ui.column(vault)), Ui.panel(Ui.column(altar)), _echo()]


func _echo() -> Control:
	var world := Game.world
	var v: Dictionary = world.w.will
	var kids: Array = [Ui.heading("gem_compass", "Експедиція духа")]
	if v.has("trip"):
		var r := War.row("routes", v.trip.route)
		var end: int = v.trip.start + 4 * Realm.HOUR
		kids.append(Ui.text("%s, %s ×3" % [r.title, War.row("materials", r.material).title], 20, Tone.FROST))
		kids.append(Countdown.new(v.trip.start, end, redraw))
		if Game.now_ms() >= end:
			kids.append(Ui.button("Забрати матеріали", world.will.bind("collect"), "gem_check"))
	else:
		var routes: Array = War.table().routes
		var r: Dictionary = routes[_route]
		kids.append(Ui.text("4 години. Дух мандрує окремо від фамільяра.", 19))
		kids.append(Ui.tabs(routes.map(func(x: Dictionary) -> String: return x.title), _route, func(i: int) -> void:
			_route = i
			redraw()))
		var prize := "%s ×3" % War.row("materials", r.material).title
		kids.append(Ui.text(prize, 20, Tone.FROST))
		kids.append(spend(get_parent(), "Відправити духа", Realm.TRIP, "%s, 4 години, %s" % [r.title, prize], world.will.bind("send", r.key)))
	return Ui.panel(Ui.column(kids))


func _secrets() -> Array:
	var world := Game.world
	var out := []
	for l: Dictionary in War.table().lands:
		var place := War.row("regions", l.region)
		var prize: String = War.row("materials", l.material).title
		var kids: Array = [Ui.text(l.title, 25, Tone.GOLD), Ui.label(place.title, 19, Tone.FROST)]
		if not world.w.will.lands.has(l.key):
			kids.append(Ui.text("Щодня %s ×1" % prize, 19, Tone.MINT))
			kids.append(spend(get_parent(), "Дослідити", l.cost, "%s назавжди відкриється в локації «%s»." % [l.title, place.short], world.will.bind("scout", l.key)))
		else:
			kids.append(Ui.text(l.story, 19))
			if world.w.will.lands[l.key] < Game.days.epoch:
				kids.append(Ui.button("Зібрати %s ×1" % prize, world.will.bind("harvest", l.key), "gem_check"))
			else:
				kids.append(Ui.text("Зібрано. Нові матеріали завтра.", 19, Tone.DIM))
		out.append(Ui.panel(Ui.row([_view("arena_grove" if l.key == "LAKE" else "arena_vault"), Ui.column(kids)], 14)))
	out.append(Ui.panel(Ui.column([Ui.heading("gem_swords", "Легендарне кування"), Ui.text("Майстерня, Кузня, з рівня 45. Під час створення легендарної речі додай 100 есенції волі для якості 120%. Стандартний рецепт теж доступний.", 19)])))
	return out


static func _view(name_: String) -> Control:
	var t := Ui.picture(name_, 170)
	t.size_flags_stretch_ratio = .5
	return t


func _sources() -> Array:
	var v: Dictionary = Game.world.w.will
	var line := func(words: String, n: int) -> Control: return Ui.fact("", words, "+%d" % n, Tone.FROST)
	return [Ui.panel(Ui.column([Ui.heading("gem_scroll", "Сьогодні"), line.call("Щоденні квести, %d із 5" % v.tasks, v.tasks * 5), line.call("Ідеальний день", 10 if v.perfect else 0),
		Ui.text("По 5 за вправи й англійську, ще 10 за повний день.", 18, Tone.DIM)])),
		Ui.panel(Ui.column([Ui.heading("gem_trophy", "Цього тижня"), line.call("Бос тижня", 15 if v.week else 0), line.call("Особисті цілі", v.paid),
		Ui.text("За ціль +20, +30 або +50, разом до 50 за тиждень. Один крок: 3 повторення, 10 секунд, 1 кг, 10 слів або 3 дні. Для +30 треба 2 кроки, для +50 п'ять.", 18, Tone.DIM)])),
		Ui.text("Квести зараховуються самі. За ціль нагороду забери в «Цілях й майстерності».", 18, Tone.DIM)]
