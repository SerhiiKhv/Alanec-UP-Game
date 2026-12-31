class_name ReportsWindow
extends LiveWindow
## Завершені тренування.

var _one := []


func _init(report: Array = []) -> void:
	super("Підсумок тренування" if report else "Звіти", 1000)
	dress(Kind.PAGE)
	_one = report


func build() -> Control:
	if _one:
		return _report(_one)
	var list := []
	var all: Array = Game.days.life.training.reports.duplicate()
	all.reverse()
	for r: Array in all:
		list.append(Ui.entry(null, r[2], "%s, %s, підходів %d, +%d XP" % [Dates.shown(r[1]), Dates.clock(r[3]), r[4], r[10].size() * Training.BONUS],
			func() -> void: open(ReportsWindow.new(r)), Tone.LILAC))
	return Ui.scroll(Ui.column(list))


func _report(r: Array) -> Control:
	var tons := "%s кг" % Training.kilos(r[6])
	var left := [Ui.text(r[2], 28, Tone.GOLD), Ui.label(Dates.shown(r[1]), 20, Tone.DIM), Ui.label(Dates.clock(r[3]), 54, Tone.MINT, false), Ui.label("Час разом із паузами", 19, Tone.DIM)]
	if r[9]:
		left.append(Meter.new(float(r[8]) / r[9]))
		left.append(Ui.label("Підходи за планом %d / %d" % [r[8], r[9]], 20, Tone.MINT))
	var right := [Ui.panel(Ui.column([Ui.fact("gem_body", "Підходів", str(r[4])), Ui.fact("gem_report", "Повторень", str(r[5])), Ui.fact("stat_str", "Піднята вага", tons), Ui.fact("gem_clock", "Вправи на час", Dates.clock(r[7]))])),
		Ui.label("Бонус +%d XP" % (r[10].size() * Training.BONUS), 24, Tone.GOLD, false)]
	for k: String in r[10]:
		right.append(Ui.label(Tasks.ex(k).name, 20, Tone.LILAC))
	if r[11]:
		right.append(Ui.text("Завершено автоматично опівночі, без бонусу.", 19, Tone.GOLD))
	right.append(Ui.text("Враховано обидві сторони. Піднята вага: повторення, помножені на вагу, в сумі за всі підходи.", 18, Tone.DIM))
	return panes(left, right, .8)
