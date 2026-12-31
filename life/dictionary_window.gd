class_name DictionaryWindow
extends LiveWindow
## Словник: пошук, фільтр, додавання й зміна слів.

const PAGE := 60

var _search := ""
var _filter := 0
var _shown := PAGE
var _list := VBoxContainer.new()
var _count := Ui.label("", 19, Tone.DIM)


func _init() -> void:
	super("Мій словник")
	dress(Kind.PAGE)


func build() -> Control:
	var life := Game.days.life
	var deck := Training.deck(life)
	var known := deck.filter(func(w: Array) -> bool: return w[2] >= 4).size()
	var full: bool = life.words.size() >= Training.MAX_CARDS
	_count = Ui.label("", 19, Tone.DIM)
	_list = VBoxContainer.new()
	_list.add_theme_constant_override("separation", 7)
	var left := [EnglishWindow.topic_bar(self), Ui.heading("gem_book", "Засвоєно", "%d / %d" % [known, deck.size()]), Meter.new(float(known) / maxi(1, deck.size())),
		Ui.field(_search, "Пошук", 60, 0, func(t: String) -> void:
			_search = t
			_shown = PAGE
			_fill()), _count,
		Ui.row([Ui.wide(Ui.off(Ui.button("Додати слово", func() -> void: TopicForm.word(get_parent(), [])), full)), Ui.wide(Ui.off(Ui.button("Список слів", func() -> void: TopicForm.many(get_parent())), full))]),
		Ui.chips(["Усі", "Нові", "Повторити", "Засвоєні"], _filter, func(i: int) -> void:
			_filter = i
			_shown = PAGE
			fresh())]
	_fill()
	return panes(left, [_list], .85)


func _fill() -> void:
	Ui.clear(_list)
	var life := Game.days.life
	var today := Game.days.epoch
	var find := _search.strip_edges().to_lower()
	var rows := Training.deck(life).filter(func(w: Array) -> bool:
		return (find == "" or w[0].to_lower().contains(find) or w[1].to_lower().contains(find) or w[7].to_lower().contains(find)) \
			and [true, w[4] == 0, w[4] > 0 and w[3] <= today, w[2] >= 4][_filter])
	_count.text = "Знайдено слів · %d" % rows.size()
	for w: Array in rows.slice(0, _shown):
		var state := "Нове" if w[4] == 0 else "Повторити сьогодні" if w[3] <= today else "%s, далі %s" % ["Засвоєно" if w[2] >= 4 else "Етап %d із 4" % w[2], Dates.shown(w[3])]
		var words := Ui.column([Ui.text(w[0], 23, Color.WHITE), Ui.text(w[1], 19, Tone.LILAC)], 0)
		var side := Ui.column([Pips.new(mini(w[2], 4), 4, Tone.GOLD if w[2] >= 4 else Tone.VIOLET), Ui.text(state, 17, Tone.GOLD if w[2] >= 4 else Tone.MINT)], 4)
		if life.selection == "":
			side.add_child(Ui.text(w[7], 17, Tone.DIM))
		side.size_flags_stretch_ratio = .7
		var b := Button.new()
		b.theme_type_variation = &"Tab"
		b.mouse_filter = MOUSE_FILTER_PASS
		b.pressed.connect(func() -> void: TopicForm.word(get_parent(), w))
		_list.add_child(Ui.fit(b, Ui.row([words, side], 14)))
	if rows.size() > _shown:
		_list.add_child(Ui.button("Показати ще", func() -> void:
			_shown += PAGE
			_fill(), "", &"Tab"))
	elif rows.is_empty():
		_list.add_child(Ui.text("За цим фільтром слів немає.", 20, Tone.DIM))
