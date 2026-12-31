class_name ResultWindow
extends GameWindow
## Підсумок бою: нагорода, здобич, як пройшов бій.


func _init(done: Callable) -> void:
	var r: Dictionary = Game.world.w.result
	super("Підсумок")
	dress(Kind.PAGE)
	bare = true
	tab = 3 if r.training else 2
	closed.connect(func() -> void:
		Game.world.dismiss()
		done.call())
	Screens.hush = false
	var gain := {"fight": r.xp, "gold": r.gold, "shards": r.shards}
	var head: Array = [Ui.glow("Перемога" if r.won else "Битву завершено", 21, Tone.GOLD if r.won else Tone.IVORY)]
	if r.xp or r.gold or r.shards:
		head.append(RewardWindow.gains(gain))
	var words := Ui.column(head, 6)
	words.size_flags_vertical = SIZE_SHRINK_CENTER
	var left: Array = [Ui.row([RewardWindow.Seal.new("gem_trophy", Tone.GOLD, null, Ui.dp(68)) if r.won else Ui.icon("gem_swords", Ui.dp(36)), words], 12)] + _lines(r.eventName)
	if r.artifact:
		var i := Item.decode(r.artifact)
		var t := GearTile.new(i, Ui.dp(59))
		t.detailed = false
		t.mouse_filter = MOUSE_FILTER_IGNORE
		left.append(Ui.row([t, Ui.column([Ui.say(i.title(), 15, Tone.TIERS[i.tier], true), Ui.say("%s · %d%% · %s" % [Item.TIERS[i.tier], i.quality, i.stat_text()], 12, Color.WHITE)], 2)], 12))
	left.append(Ui.say("Ходів героя: %d\nЗавдано %d · Отримано %d шкоди" % [r.turns, r.dealt, r.taken], 15, Tone.DIM))
	if r.training and not r.eventName.begins_with("Колізей"):
		left.append(Ui.say("Тренування без нагород", 15, Tone.DIM))
	if r.won and r.materials:
		for k: String in r.materials:
			left.append(Ui.fact("mat_" + k.to_lower(), War.row("materials", k).title, "+%d" % r.materials[k], Tone.GOLD))
	if r.hint >= 0:
		left.append(Ui.say("Знайдено новий фрагмент Кодексу!", 14, Tone.GOLD))
	if r.won and not r.training:
		left.append(Ui.say("Основний XP не змінено.", 12, Tone.DIM))
	elif not r.won and not r.training:
		left.append(Ui.say("Залишилось спроб: %d. Реальний прогрес збережено." % r.tries, 14, Tone.DIM))
	left.append(Ui.fight("Повернутися", close))
	var right: Array = [District.combat_card()]
	var f := Game.fight
	var before := Growth.fight(Game.fields.combatXp - r.xp).level if r.xp else f.level
	if before < f.level:
		right.push_front(Ui.panel(Ui.column([Ui.heading("gem_swords", "Новий бойовий рівень"), Ui.glow("%d  →  %d" % [before, f.level], 23)], 8), &"Gilt"))
	var m := MarginContainer.new()
	m.add_theme_constant_override("margin_top", int(Ui.dp(10)))
	m.add_theme_constant_override("margin_bottom", int(Ui.dp(6)))
	m.add_child(LiveWindow.panes([Ui.panel(Ui.column(left, 10), &"Gilt")], right, 1.13))
	body.add_child(m)


static func _lines(words: String) -> Array:
	return Array(words.split("\n", false)).map(func(s: String) -> Control: return Ui.say(s, 15, Tone.GOLD))
