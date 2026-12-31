class_name CodexWindow
extends LiveWindow
## Кодекс світу: події, історія, заклинання, бестіарій, мистецтво бою, фрагменти.

const TABS := ["Події", "Історія", "Заклинання", "Бестіарій", "Бій", "Фрагменти"]
const PAST := [["Перший міст", "До появи столиці ріка розділяла два поселення. Щовесни течія забирала дерев'яний міст. Тоді каменярі обох берегів висікли по половині арки. На стику досі видно два герби."],
	["Ніч Зорепаду", "Коли перша зоря торкнулася води, у вікнах бібліотеки спалахнули літери. Вранці за містом знайшли розлом. Відтоді писарі записують час появи кожного проходу."],
	["Кубок варти", "Перші загони варти сперечалися, хто піде в розлом. Щоб обрати загін, на піску накреслили коло й провели три поєдинки. Коло стало Колізеєм, а звичай зберігся."]]
const LORE := {
	"FROST": ["Мара вирізьбила спис із криги підземного озера.", "Першим і кожним третім ходом після нього б'є крижаною голкою та може сповільнити. Вразлива до вогню."],
	"EMBER": ["Таур стерегтиме підземну кузню, доки не згасне жар у його грудях.", "На другому ході з кожних трьох може підпалити палаючою сокирою. Використай воду."],
	"GRUNT": ["За старими переказами, Тінь з'являється там, де згас останній ліхтар.", "Б'є звичайною атакою. Особливо вразлива до світла."],
	"TANK": ["Колись кам'яні велетні тримали на плечах склепіння цитаделі.", "На другому ході з кожних трьох відновлює щит. Вода руйнує камінь."],
	"ASSASSIN": ["Подорожні впізнають Привида за кроками, які лунають позаду в тумані.", "Висока швидкість і 7% ухилення. Застосуй світло чи блискавку."],
	"MAGE": ["Кристали печер досі зберігають уривки його заклинань.", "Дає хід на відповідь перед вогняним вибухом. Влуч вогнем під час підготовки або зірви її мовчанням."],
	"HEALER": ["Він давав обітницю в храмі, від якого лишилися тільки колони.", "На непарному ході лікує пораненого союзника з менш ніж половиною HP."],
	"BERSERK": ["Воїн зберіг лють останнього бою навіть після смерті.", "Коли HP менше половини, його удар стає на 35% сильнішим."],
	"BOSS": ["Вартовий пам'ятає, хто першим відчинив ворота між світами.", "За два ходи зламай щит або влуч у слабке місце. Від першої фази до третьої це блискавка, вода й світло. Нижче 30% HP удар посилюється до ×2,5."]}
const ART := [["Відповідь на підготовку", "Бос дає два ходи на відповідь, Чаклун один. Торкнися попередження, щоб оглянути ціль. Ультимативна навичка не витрачає хід."],
	["Слабке місце", "Влучання під час підготовки додає 30% шкоди й зриває удар. Для боса це блискавка, у другій фазі вода, у третій світло. Для Чаклуна вогонь."],
	["Пробиття щита", "Проти щита всі класи мають «Пробиття» за 15 MP. Зламаний щит перериває підготовку й знижує захист і магічний опір на 40% на два ходи ворога."],
	["Завершальний удар", "Коли ворог без щита має 15% HP або менше, базова атака завдає на 45% більше шкоди."]]

var _tab := 0


func _init(tab := 0) -> void:
	super("Кодекс світу")
	dress(Kind.READING, Ui.dp(770))
	high = 580
	_tab = tab


func build() -> Control:
	var side := Ui.column([], 6)
	side.size_flags_horizontal = SIZE_SHRINK_END
	side.custom_minimum_size.x = Ui.dp(124)
	for i in TABS.size():
		var b := Ui.button(TABS[i], func() -> void:
			_tab = i
			fresh(), "", &"Tab")
		b.toggle_mode = true
		b.set_pressed_no_signal(i == _tab)
		b.custom_minimum_size.y = Ui.dp(44)
		side.add_child(b)
	return Ui.row([[_events, _past, _spells, _beasts, _art, _pieces][_tab].call(), side], 18)


static func _story(title: String, words: String) -> Control:
	return Ui.panel(Ui.column([Ui.text(title, 24, Tone.GOLD), Ui.text(words, 20)], 4))


func _note(icon: String, title: String, words: String, active: String, timer: String) -> Control:
	var kids: Array = [Ui.row([Ui.icon(icon, 48), Ui.text(title, 24, Tone.GOLD)]), Ui.text(words, 19)]
	if active:
		kids.append(Ui.text(active, 19, Tone.MINT))
	kids.append(Ui.label(timer, 19, Tone.FROST))
	return Ui.panel(Ui.column(kids, 6))


func _events() -> Control:
	var w := Game.world.w
	var now := Game.now_ms()
	var air := Game.air
	var into := posmod(now - Climate.FIRST_WINDOW, Climate.CYCLE)
	var o: Dictionary = War.row("omens", Climate.Omen.keys()[air.omen if air.omen else air.next_omen])
	var sky := "%s, %s, %s" % [["Зима", "Весна", "Літо", "Осінь"][air.season], Climate.SUN_NAMES[air.sun].to_lower(), Climate.SKY_NAMES[air.sky].to_lower()]
	var list := [_note("gem_eye", o.title if air.omen else "Календар подій", sky + (". " + o.story if air.omen else ""), o.effect if air.omen else "",
		"До завершення " + Dates.left(48 * Climate.HOUR - into) if air.omen else "%s почнеться через %s" % [o.title, Dates.left(Climate.CYCLE - into)])]
	var deep := {}
	for r: Dictionary in w.rifts:
		if War.is_depths(r) and r.born <= now and r.ends > now:
			deep = r
	list.append(_note("exam_gate_b", "Глибини підземель", "Руїни світанку, один із трьох шляхів на вибір. Між боями розгадай загадку й відвідай одну кімнату. Відступ або поразка коштує однієї спроби.",
		"Залишилося спроб: %d із 3" % deep.tries if deep else "", "До закриття " + Dates.left(deep.ends - now) if deep else "Новий прохід щопонеділка"))
	var p: Variant = w.guild.patrol
	list.append(_note("guild_crest", "Патрулі гільдії", "Щодня загін вирушає в одну з п'яти локацій. Небезпека зростає на 5 пунктів за 12 годин. Контракти й нагороди чекають у столиці.",
		"%s: %s" % [War.region(p).title, War.incident(p).title] if p else "", "Зміна варти через " + Dates.left((w.guild.day + 1) * Realm.DAY - now)))
	list.append(_note("exam_gate_c", "Розломи", "Між спалахами фіолетового світла минає 18 годин. Кожен прохід лишається відкритим 48 годин.", "", "Новий розлом через " + Dates.left(w.next - now)))
	var hunt: Variant = w.invasion
	list.append(_note("face_berserk", "Нашестя монстрів", "Раз на три доби сліди зграї з'являються в іншому краї. Монстри залишаються там до 48 годин.",
		"%s, ще %s" % [War.region(hunt).title, Dates.left(hunt.ends - now)] if hunt and hunt.ends > now else "", "Наступне нашестя через " + Dates.left(w.nextInvasion - now)))
	return Ui.scroll(Ui.grid(1, list))


func _past() -> Control:
	return Ui.scroll(Ui.column(PAST.map(func(q: Array) -> Control: return _story(q[0], q[1]))))


func _spells() -> Control:
	var s: Dictionary = Game.world.w.district
	var t := Story.table()
	var list := [Ui.text("Одне підготовлене заклинання діє само в боях поза Колізеєм. Зміна вивчених заклинань безкоштовна.", 20, Tone.LILAC)]
	for i in t.chants.size():
		var known: bool = s.known & (1 << i) != 0
		var line := Ui.row([Ui.icon(["skill_m9", "skill_g1", "skill_w4"][i], 64), Ui.column([Ui.text(t.chants[i], 24, Tone.GOLD), Ui.text(t.chantEffects[i], 20)], 0)], 14)
		if s.prepared == i + 1:
			line.add_child(_right("Підготовлено", Tone.MINT))
		else:
			line.add_child(Ui.off(Ui.button("Підготувати" if known else "Вивчити за 150 золота", Game.world.city.bind("SPELL", i), "gem_book"), not known and Game.gear.gold < 150))
		list.append(Ui.panel(line, &"Raised" if s.prepared == i + 1 else &""))
	return Ui.scroll(Ui.column(list))


static func _right(words: String, tone: Color) -> Label:
	var l := Ui.label(words, 20, tone, false)
	l.size_flags_horizontal = SIZE_SHRINK_END
	return l


func _beasts() -> Control:
	var book: Dictionary = Game.world.w.bestiary
	var cards := []
	for k: String in LORE:
		if not book.has(k):
			cards.append(Ui.panel(Ui.row([Ui.icon("ic_atlas", 72), Ui.text("Невідома істота", 22, Tone.DIM)], 14)))
			continue
		var n: int = book[k]
		var words := [Ui.fact("", War.row("roles", k).label, "%d перемог" % n, Tone.GOLD if n >= 25 else Tone.IVORY)]
		if n >= 1:
			words.append(Ui.text(LORE[k][0], 18))
			var resist: Dictionary = War.row("roles", k).resist
			var parts := []
			for t: String in resist:
				if resist[t] != 0:
					parts.append("%s %+d%%" % [War.table().types[t].to_lower(), resist[t]])
			words.append(Ui.text("Опір: " + (", ".join(parts) if parts else "немає"), 18, Tone.FROST))
		if n >= 5:
			words.append(Ui.text(LORE[k][1], 18, Tone.LILAC))
		if n >= 10:
			words.append(Ui.text("Здобич: " + ("усі три матеріали" if k == "BOSS" else War.row("materials", Loot.from_role(k)).title.to_lower()), 18, Tone.GOLD))
		words.append(Ui.text("+3% шкоди цьому виду" if n >= 25 else "Наступне відкриття: " + ("1, історія й опори" if n < 1 else "5, тактика" if n < 5 else "10, здобич" if n < 10 else "25, +3% шкоди цьому виду"), 17, Tone.MINT if n >= 25 else Tone.DIM))
		cards.append(Ui.panel(Ui.row([Ui.icon("face_" + k.to_lower(), 104), Ui.column(words, 4)], 14)))
	return Ui.scroll(Ui.column([Ui.heading("gem_eye", "Досліджено", "%d / %d" % [LORE.keys().filter(func(k: String) -> bool: return book.has(k)).size(), LORE.size()]), Ui.grid(1, cards)]))


func _art() -> Control:
	var list := ART.map(func(q: Array) -> Control: return _story(q[0], q[1]))
	list.append(WorkshopWindow.reactions())
	return Ui.scroll(Ui.grid(1, list))


func _pieces() -> Control:
	var found: Array = Game.world.w.records.hints
	var list := [Ui.text("Фрагменти трапляються в розломах і підказують невідомі шляхи розвитку.", 20, Tone.LILAC)]
	for i in War.table().hints.size():
		list.append(Ui.panel(Ui.text(War.table().hints[i] if found.has(i) else "Ще не знайдено", 21, Tone.IVORY if found.has(i) else Tone.DIM)))
	return Ui.scroll(Ui.column(list))
