class_name ResultWindow
extends GameWindow
## Підсумок бою: нагорода, здобич, як пройшов бій.


func _init(done: Callable) -> void:
	var r: Dictionary = Game.world.w.result
	super("Перемога" if r.won else "Битву завершено", 1120)
	closed.connect(func() -> void:
		Game.world.dismiss()
		done.call())
	Screens.hush = false
	var gain := {"fight": r.xp, "gold": r.gold, "shards": r.shards}
	var left: Array = [Ui.row([RewardWindow.Seal.new("gem_trophy" if r.won else "gem_swords", Tone.GOLD if r.won else Tone.DIM, null, 150), Ui.column([RewardWindow.gains(gain)] + _lines(r.eventName))], 14)]
	if r.artifact:
		var i := Item.decode(r.artifact)
		var t := GearTile.new(i, 120)
		t.mouse_filter = MOUSE_FILTER_IGNORE
		left.append(Ui.panel(Ui.row([t, Ui.column([Ui.text(i.title(), 23, Tone.TIERS[i.tier]), Ui.text("%s, %d%%" % [Item.TIERS[i.tier], i.quality], 18, Tone.DIM), Ui.text(i.stat_text(), 19)], 2)], 12), &"Raised"))
	if r.materials:
		left.append(Ui.heading("gem_bag", "Матеріали"))
		left.append(WorkshopWindow.bag_line(r.materials))
	if r.hint >= 0:
		left.append(Ui.text("Знайдено новий фрагмент Кодексу!", 21, Tone.GOLD))
	if r.training and not r.eventName.begins_with("Колізей"):
		left.append(Ui.text("Тренування без нагород.", 19, Tone.DIM))
	elif not r.won:
		left.append(Ui.text("Залишилось спроб: %d. Реальний прогрес збережено." % r.tries, 20, Tone.LILAC))
	var right := [Ui.panel(Ui.column([Ui.fact("gem_clock", "Ходів героя", str(r.turns)), Ui.fact("gem_swords", "Завдано шкоди", str(r.dealt)), Ui.fact("gem_warning", "Отримано шкоди", str(r.taken))])), District.combat_card()]
	body.add_child(Ui.column([_tall(LiveWindow.panes(left, right, 1.1)), Ui.button("Повернутися", close, "gem_check")]))


static func _tall(c: Control) -> Control:
	c.size_flags_vertical = SIZE_EXPAND_FILL
	return c


static func _lines(words: String) -> Array:
	return Array(words.split("\n", false)).map(func(s: String) -> Control: return Ui.text(s.replace(" · ", ", "), 21, Tone.GOLD))
