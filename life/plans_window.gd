class_name PlansWindow
extends LiveWindow
## Програми тренувань на тиждень.


func _init() -> void:
	super("Мої програми", 1100)
	dress(Kind.PAGE)


static func schedule(days: Array) -> String:
	var all := days.duplicate()
	all.sort()
	return ", ".join(all.map(func(i: int) -> String: return TrainingWindow.DAYS[i - 1])) if all else "Без розкладу"


func build() -> Control:
	var d := Game.days
	var plans: Array = d.life.training.plans
	var list := [Ui.off(Ui.button("Створити програму", func() -> void: open(PlanWindow.new([])), "gem_scroll"), plans.size() >= Training.MAX_PLANS)]
	var cards := []
	for p: Array in plans:
		var kids: Array = [Ui.text(p[1], 24, Tone.GOLD), Ui.label(schedule(p[2]), 19, Tone.MINT)]
		for m: Array in p[3]:
			kids.append(Ui.text("%s: %s" % [Tasks.ex(m[0]).name, PlanWindow.move_text(m)], 19))
		kids.append(Ui.row([Ui.wide(Ui.button("Змінити", func() -> void: open(PlanWindow.new(p)), "", &"Tab")), Ui.wide(Ui.button("Видалити", func() -> void:
			GameWindow.ask(get_parent(), "Видалити «%s»?" % p[1], "Записи підходів і звіти збережуться.", "Видалити", func() -> void:
				plans.erase(p)
				Game.keep()), "", &"Tab"))]))
		kids.append(Ui.off(Ui.button("Почати", func() -> void:
			if d.start_training(p):
				close(), "gem_body"), d.life.training.has("run") or not TrainingWindow.can_start()))
		var card := Ui.panel(Ui.column(kids, 7))
		cards.append(card)
	list.append(Ui.grid(2, cards))
	return Ui.scroll(Ui.column(list))
