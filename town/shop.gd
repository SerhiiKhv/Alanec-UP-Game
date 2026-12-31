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
	super(STALLS[i][1] if i < 4 else "Караван", ["shop_smith", "shop_magic", "shop_armour", "shop_jewel", "shop_caravan"][i])
	_i = i
	_line = randi() % STALLS[i][3].size()
	again = [i]


## Висота краю прилавка на картині, частка.
const COUNTER := [.791, .786, .773, .779, .779]


func lead() -> Array:
	return []


func _process(dt: float) -> void:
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
	return Game.world.offers().filter(func(o: Dictionary) -> bool: return o.vendor == _i and not String(o.key).begins_with("mw")) + Game.world.offers().filter(func(o: Dictionary) -> bool: return o.vendor == _i and String(o.key).begins_with("mw"))


func place() -> void:
	var glass := PlaceSign.new()
	glass.look = 4
	glass.size_flags_vertical = SIZE_SHRINK_CENTER
	glass.use(func() -> void: open(CurioWindow.new(view, view.sign_of("Story1"))))
	var top := Ui.row([Ui.marker("‹  " + _name, close), glass], 20)
	top.size_flags_horizontal = SIZE_SHRINK_BEGIN
	var left := Ui.column([top], 6)
	left.position = Vector2(Ui.dp(6), Ui.dp(6))
	left.custom_minimum_size.x = Ui.dp(212)
	_said = Ui.say(_speech, 13, Color.WHITE)
	_said.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	if _i == 0:
		left.add_child(talk_button("BRAN"))
	else:
		left.add_child(Ui.panel(_said, &"Purse"))
	_over.add_child(left)
	var into := posmod(Game.now_ms() - Climate.FIRST_WINDOW, Climate.CYCLE)
	var right := Ui.column([Ui.marker("Майстерня", func() -> void: open(WorkshopWindow.new())), Ui.badge(Ui.wallet())], 6)
	if _i == 0:
		right.add_child(Ui.marker("Гартування", func() -> void: open(PolishWindow.new())))
	if _i < 4 and Game.air.omen == Climate.Omen.FAIR:
		right.add_child(Ui.badge(Ui.say("Свято · −15%", 14, Tone.GOLD, false, false)))
	var note := Ui.column([Ui.say("Караван · −20%" if _i == 4 else "Оновлення", 12, Tone.GOLD, true, false),
		Ui.say("Від'їзд через " + Dates.left(48 * Climate.HOUR - into) if _i == 4 else _restock(), 11, Tone.IVORY, false, false)], 0)
	for l: Label in note.get_children():
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	right.add_child(Ui.badge(note, &"Purse"))
	for c: Control in right.get_children():
		c.size_flags_horizontal = SIZE_SHRINK_END
	pin(right, PRESET_TOP_RIGHT, Ui.dp(6))
	view.fit(size)
	var edge: float = view.on_screen(Vector2(0, view.area().y * COUNTER[_i])).y
	var icon := clampf(size.y * .174, Ui.dp(36), Ui.dp(82))
	var counter := Ui.row([], 11)
	counter.alignment = BoxContainer.ALIGNMENT_CENTER
	counter.position = Vector2(Ui.dp(12), edge - icon)
	counter.size = Vector2(size.x - Ui.dp(24), size.y - edge + icon)
	for o: Dictionary in _stock():
		counter.add_child(_lot(o, icon))
	if counter.get_child_count() == 0:
		counter.add_child(Ui.badge(Ui.say("На цій полиці поки порожньо", 14, Tone.IVORY, false, false)))
	_over.add_child(counter)


## Розповіді про речі крамниці відкриває одна лупа біля назви.
func frame_view() -> void:
	super()
	for s in view.signs():
		s.visible = false


## Коли прилавок оновиться.
static func _restock(weekly := false) -> String:
	var day := Game.today()
	var next := day + 1
	while weekly and posmod(next + 3, 7) != 0:
		next += 1
	var d := Time.get_date_dict_from_unix_time(next * 86400)
	return "%02d.%02d.%d · 00:00" % [d.day, d.month, d.year]


## Річ лежить на прилавку, під нею табличка з ціною.
func _lot(o: Dictionary, icon: float) -> Control:
	var g := Game.gear
	var i := Item.make(0, o.slot, o.tier, 100, o.variant)
	var sold := g.bought.has(o.key)
	var t := GearTile.new(i, icon)
	t.bare = true
	t.detailed = false
	t.modulate.a = .4 if sold else 1.0
	t.size_flags_horizontal = SIZE_SHRINK_CENTER
	t.pressed.connect(_look.bind(o, i))
	var name_ := Ui.say(i.title().get_slice(" ·", 0), 11, Tone.IVORY, false, false)
	name_.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	name_.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	var price := Ui.say("Продано" if sold else "%d%s" % [Market.price(o, Game.world.discount()), " · Рів. %d" % o.level if Game.life.level < o.level else ""], 11, Tone.DIM if sold else Tone.GOLD, false, false)
	price.size_flags_horizontal = SIZE_SHRINK_BEGIN
	var line := Ui.row([price] if sold else [Ui.icon("gem_coin", Ui.dp(14)), price], 5)
	line.alignment = BoxContainer.ALIGNMENT_CENTER
	var tag := Button.new()
	tag.pressed.connect(_look.bind(o, i))
	for k: StringName in [&"normal", &"hover", &"pressed", &"hover_pressed"]:
		var box := JewelBox.new()
		box.fill = PackedColorArray([Color(Tone.TWILIGHT, .91)])
		box.edge = PackedColorArray([Tone.TIERS[o.tier]])
		box.edge_width = 1.5
		box.radius = Ui.dp(8)
		tag.add_theme_stylebox_override(k, box)
	Ui.fit(tag, Ui.column([name_, line], -3), Vector2(6, 2))
	var c := Ui.column([t, tag], 15)
	c.custom_minimum_size.x = 60
	return c


func _look(o: Dictionary, i: Item) -> void:
	var g := Game.gear
	var price := Market.price(o, Game.world.discount())
	var sold := g.bought.has(o.key)
	var w := GameWindow.new(i.title())
	w.dress(Kind.ALERT, Ui.dp(520))
	var tile := GearTile.new(i, Ui.dp(76))
	tile.detailed = false
	tile.mouse_filter = MOUSE_FILTER_IGNORE
	var cost := Ui.row([Ui.icon("gem_coin", Ui.dp(18)), Ui.say(str(price), 14, Tone.GOLD, true)], 6)
	var kids: Array = [Ui.panel(Ui.row([tile, Ui.column([Ui.say(Item.TIERS[i.tier], 14, Tone.TIERS[i.tier], true), Ui.say("%s · Якість 100%%" % Item.SLOTS[i.slot], 13), cost], 2)], 15))]
	if _i < 4:
		kids.append(Ui.say("Оновлення товару · " + _restock(String(o.key).begins_with("mw")), 13, Tone.GOLD))
	kids.append_array([Ui.say(i.stat_text(), 14, Color.WHITE, true), Ui.say(i.family_label(), 13, Tone.LILAC)])
	if i.passive_text():
		kids.append(Ui.say(i.passive_text(), 13, Tone.LILAC))
	kids.append(Ui.say("У гаманці · %d золота" % g.gold, 13, Tone.GOLD))
	kids.append(Ui.say("Цей товар уже продано." if sold else "Купівля з рівня %d." % o.level if Game.life.level < o.level else "Бракує %d золота." % (price - g.gold) if g.gold < price else "Після купівлі залишиться %d золота." % (g.gold - price), 13))
	w.body.add_child(Ui.column([FitScroll.new(Ui.column(kids, 11), 380), Ui.answers([Ui.button("Назад", w.close, "", &"Quiet"), Ui.fight("Продано" if sold else "Купити за %d" % price, func() -> void:
		w.close()
		Game.world.buy(o), Tone.CORE, "", not (sold or Game.life.level < o.level or g.gold < price))])], 14))
	open(w)
