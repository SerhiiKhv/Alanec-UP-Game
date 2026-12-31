class_name Shop
extends Scenery
## Крамниця: крамар, його слова й товар на прилавку.

const STALLS := [["Кузня", "Коваль Бран", "plaza_room_4", ["Приміряй руків'я. Добрий клинок має лягати в руку.", "Чуєш цей дзвін? Оце добра сталь.", "Не квапся. Зваж зброю в долоні.", "Цей клинок я гартував тричі.", "Дід навчив мене слухати метал."],
		"Розібрали все до останнього клинка."],
	["Вежа магії", "Чаклунка Еліра", "plaza_room_5", ["Посох чи амулет? Поглянь, який відгукнеться на твою магію.", "Он той кристал світиться, коли ти поруч.", "Уночі руни читаються легше.", "Якщо почуєш шепіт, то це мої книги.", "Відчуваєш, як тремтить повітря?"],
		"Сьогодні всі чари знайшли господарів."],
	["Бронярня", "Бронярка Міра", "plaza_room_6", ["Від легких рукавиць до важких лат. Що підберемо?", "Підніми руку. Ремінь не тисне?", "Міцний шов часом рятує краще за сталь.", "Тихі кроки теж бувають зброєю.", "Ці лати я полірувала до самого світанку."],
		"Усі обладунки вже в дорозі."],
	["Ювелір", "Ювелір Каїр", "plaza_room_7", ["Спробуй цей перстень. А ось і підвіски з останнього каравану.", "Бірюза любить сонце. Підійди ближче до вікна.", "Піднеси камінь до світла. Бачиш іскру?", "У кожної прикраси є своя історія.", "Справжній блиск видно й при свічках."],
		"Остання прикраса щойно знайшла дім."],
	["Караван", "Мандрівні купці, −20%", "plaza_room_7", ["Далекі шляхи, добрі ціни. Обирай, поки ми тут."], "Усе продано. Вирушаємо далі."]]

var _i := 0
var _line := 0
var _wait := 0.0
var _said: Label


func _init(i: int) -> void:
	super(STALLS[i][1] if i < 4 else "Караван", STALLS[i][2])
	_i = i
	_line = randi() % STALLS[i][3].size()
	again = [i]


func extras() -> Array:
	var out: Array = [Ui.button("Майстерня", func() -> void: open(WorkshopWindow.new()), "gem_gear", &"Tab")]
	if _i == 0:
		out.push_front(Ui.button("Поговорити", func() -> void: open(ResidentWindow.new("BRAN")), "gem_hero", &"Raised" if Story.can_talk(Game.world.people(), "BRAN") else &"Tab"))
		out.append(Ui.button("Гартування", func() -> void: open(PolishWindow.new()), "gem_spark", &"Tab"))
	return out + [wallet()]


func _process(dt: float) -> void:
	super(dt)
	_wait += dt
	if _said and is_instance_valid(_said):
		_said.modulate.a = clampf(minf(_wait * 2.5, (8.5 - _wait) * 2.5), 0, 1)
	if _wait > 10:
		_wait = 0
		_line = (_line + 1) % STALLS[_i][3].size()
		if _said and is_instance_valid(_said):
			_said.text = _speech


var _speech: String:
	get:
		var stock := _stock()
		return STALLS[_i][4] if stock.all(func(o: Dictionary) -> bool: return Game.gear.bought.has(o.key)) else STALLS[_i][3][_line]


func _stock() -> Array:
	return Game.world.offers().filter(func(o: Dictionary) -> bool: return o.vendor == _i)


func place() -> void:
	for q: Dictionary in Story.table().stallCurios[_i]:
		curio(q)
	_said = Ui.text(_speech, 21)
	_said.custom_minimum_size.x = 330
	var bubble := Ui.panel(_said, &"Calm")
	bubble.position = Vector2(14, 78)
	_spots.add_child(bubble)
	var into := posmod(Game.now_ms() - Climate.FIRST_WINDOW, Climate.CYCLE)
	var note := "Від'їзд через " + Dates.left(48 * Climate.HOUR - into) if _i == 4 else "Новий товар опівночі, рідкісний щопонеділка"
	if _i < 4 and Game.air.omen == Climate.Omen.FAIR:
		note = "Свято: знижка 15%. " + note
	var under := Ui.label(note, 18, Tone.GOLD)
	under.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var counter := Ui.row([], 12)
	counter.alignment = BoxContainer.ALIGNMENT_CENTER
	for o: Dictionary in _stock():
		counter.add_child(_lot(o))
	if counter.get_child_count() == 0:
		counter.add_child(Ui.label("На цій полиці поки порожньо", 22, Tone.DIM))
	for m: Array in [["left", 14], ["right", 14], ["top", 0], ["bottom", 10]]:
		_sheet.add_theme_constant_override("margin_" + m[0], m[1])
	var low := Ui.panel(Ui.column([under, counter], 6), &"Board")
	low.size_flags_vertical = SIZE_SHRINK_END
	low.mouse_filter = MOUSE_FILTER_STOP
	_sheet.add_child(low)


func _lot(o: Dictionary) -> Control:
	var g := Game.gear
	var i := Item.make(0, o.slot, o.tier, 100, o.variant)
	var sold := g.bought.has(o.key)
	var price := Market.price(o, Game.world.discount())
	var t := GearTile.new(i, 126)
	t.detailed = false
	t.modulate.a = .4 if sold else 1.0
	t.pressed.connect(_look.bind(o, i))
	var words := Ui.label("Продано" if sold else "%d золота" % price if Game.life.level >= o.level else "З рівня %d" % o.level, 19, Tone.DIM if sold else Tone.GOLD if g.gold >= price else Tone.PEACH)
	words.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var c := Ui.column([t, words], 3)
	c.size_flags_horizontal = SIZE_SHRINK_CENTER
	return c


func _look(o: Dictionary, i: Item) -> void:
	var g := Game.gear
	var price := Market.price(o, Game.world.discount())
	var sold := g.bought.has(o.key)
	var w := GameWindow.new(i.title(), 900, 440)
	var tile := GearTile.new(i, 220)
	tile.mouse_filter = MOUSE_FILTER_IGNORE
	var kids: Array = [Ui.text("%s, %s, якість 100%%" % [Item.TIERS[i.tier], Item.SLOTS[i.slot].to_lower()], 19, Tone.TIERS[i.tier]), Ui.text(i.stat_text(), 24, Color.WHITE), Ui.text(i.family_label(), 19, Tone.LILAC)]
	if i.passive_text():
		kids.append(Ui.text(i.passive_text(), 18, Tone.GOLD))
	var why := "Цей товар уже продано." if sold else "Купівля з рівня %d." % o.level if Game.life.level < o.level else "Бракує %d золота." % (price - g.gold) if g.gold < price else "Після купівлі залишиться %d золота." % (g.gold - price)
	kids.append(Ui.text(why, 19, Tone.DIM))
	w.body.add_child(Ui.column([Ui.row([tile, Ui.column(kids)], 18), Ui.off(Ui.button("Купити за %d золота" % price, func() -> void:
		w.close()
		Game.world.buy(o), "gem_coin"), sold or Game.life.level < o.level or g.gold < price)], 14))
	open(w)
