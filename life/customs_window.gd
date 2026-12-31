class_name CustomsWindow
extends LiveWindow
## Власні справжні квести гравця.

var _words := ""
var _stat := "DISC"
var _diff := 1


func _init() -> void:
	super("Мої квести", 1140)
	dress(Kind.DIALOG)


func build() -> Control:
	var d := Game.days
	var left := [Ui.text("Увімкнені квести з'являються в щоденних. Нагороду дають перші три за день. Для ідеального дня вони не обов'язкові.", 19, Tone.LILAC)]
	if d.customs.is_empty():
		left.append(Ui.text("Поки порожньо. Додай щось своє: читання, вода, прогулянка.", 20, Tone.DIM))
	for c: Array in d.customs:
		left.append(Ui.panel(Ui.row([Ui.column([Ui.text(c[4], 21), Ui.label("%s, +%d XP" % [Tasks.STAT_NAMES[c[1]], [5, 10, 15][c[2]]], 18, Tone.DIM)], 0),
			Switch.new(c[3], func(on: bool) -> void: d.switch_custom(c[0], on)), Ui.button("Видалити", d.remove_custom.bind(c[0]), "", &"Quiet")])))
	var add := Ui.button("Додати", func() -> void:
		var error := d.add_custom(_words, _stat, _diff)
		if error:
			Screens.say(error)
		else:
			_words = ""
			redraw(), "gem_check")
	add.disabled = true
	var real := Ui.row([Ui.text("Це справжня дія в житті, а не в грі", 20), Switch.new(false, func(on: bool) -> void: add.disabled = not on)])
	var keys := Tasks.STAT_NAMES.keys()
	var right := [Ui.heading("gem_scroll", "Новий квест"), Ui.field(_words, "Назва", 40, 0, func(t: String) -> void: _words = t),
		Ui.label("Яку характеристику розвиває", 19, Tone.DIM), Ui.chips(Tasks.STAT_NAMES.values(), keys.find(_stat), func(i: int) -> void:
			_stat = keys[i]
			redraw()),
		Ui.label("Складність", 19, Tone.DIM), Ui.chips(["Легка +5 XP", "Звичайна +10 XP", "Важка +15 XP"], _diff, func(i: int) -> void:
			_diff = i
			redraw()), real, add]
	return panes(left, right, 1)
