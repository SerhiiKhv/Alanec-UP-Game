class_name FoeWindow
extends GameWindow
## Подробиці про ворога: опори, стани, характеристики.


func _init(f: Dictionary, id: String) -> void:
	var u := Duel.unit(f, id)
	super("%s · рівень %d" % [Duel.title(u), f.rift.lv])
	dress(Kind.DIALOG)
	var types: Dictionary = War.table().types
	var pic := Ui.icon("face_" + u.role.to_lower(), 120)
	var left: Array = [Ui.row([pic, Ui.column([Ui.fact("", "Здоров'я", "%d / %d" % [u.hp, u.maxHp]), Meter.new(float(u.hp) / u.maxHp, [Color("a51f3c"), Color("ff7a78")]), Ui.fact("", "Щит", str(u.shield), Tone.FROST), Ui.text("Наступна дія: " + Duel.intent(f, u).to_lower(), 19, Tone.GOLD)], 4)], 14)]
	if u.effects:
		left.append(Ui.text(", ".join(u.effects.map(func(e: Dictionary) -> String: return "%s, ходів %d" % [War.table().effects[e.type], e.turns])), 19, Tone.FROST))
	if Duel.charging(u):
		left.append(Ui.panel(Ui.column([Ui.text("%s, ходів на відповідь %d" % [Duel.cast_title(u), u.charge], 21, Tone.PEACH), Ui.text("Шкода %s, під захистом %s." % [BattleHud._range(Duel.cast_range(f, u)), BattleHud._range(Duel.cast_range(f, u, true))], 19),
			Ui.text("Влуч у слабке місце (%s) або зламай щит через «Навички, Пробиття щита». Оглушення, замороження чи мовчання теж зривають підготовку. В останній хід захищайся." % types[Duel.weak_point(u)].to_lower(), 18, Tone.LILAC)], 5)))
	if Duel.phase(u) > 0:
		left.append(Ui.text("%s. Слабке місце під час підготовки: %s. За 65%% здоров'я отримує щит, за 30%% переходить у лють." % [Duel.phase_name(u), types[Duel.weak_point(u)].to_lower()], 18, Tone.GOLD))
	if Duel.finishable(u):
		left.append(Ui.text("Завершальний удар: базова атака завдасть на 45% більше шкоди.", 19, Tone.GOLD))
	if u.mark:
		left.append(Ui.text("Мітка: %s, ходів %d" % [types[u.mark].to_lower(), u.markTurns], 19, Tone.GOLD))
		for t: String in types:
			var r := Duel.reaction(u, t)
			if r:
				left.append(Ui.text("%s: %s, +%d%% шкоди" % [types[t], r.title.to_lower(), r.bonus], 18, Tone.ELEMENTS[t]))
	if f.masters.has(u.role):
		left.append(Ui.text("Бестіарій: +3% шкоди цьому виду", 19, Tone.GOLD))
	var cells := []
	for t: String in types:
		var r := Duel.resist(u, t)
		cells.append(Ui.fact("", types[t], "%+d%%" % r if r else "0", Tone.FROST if r > 0 else Tone.PEACH if r < 0 else Tone.DIM))
	var pc := func(v: float) -> String: return "%d%%" % roundi(v * 100)
	var stats := [["Броня", str(roundi(u.def))], ["Магічний захист", str(roundi(u.res))], ["Опір ефектам", pc.call(u.resist)], ["Атака", str(roundi(u.atk))], ["Магічна сила", str(roundi(u.magic))], ["Швидкість", str(roundi(Duel.pace(u)))],
		["Ухилення", pc.call(u.dodge)], ["Точність", pc.call(u.acc)], ["Шанс криту", pc.call(u.crit)], ["Критична шкода", pc.call(u.cdmg)]]
	var right := [Ui.heading("gem_crystal", "Опір шкоді"), Ui.text("Плюс зменшує шкоду, мінус підсилює її.", 17, Tone.DIM), Ui.grid(2, cells, 20), Ui.heading("gem_swords", "Характеристики"),
		Ui.grid(2, stats.map(func(q: Array) -> Control: return Ui.fact("", q[0], q[1])), 20)]
	body.add_child(LiveWindow.panes(left, right, .85))
