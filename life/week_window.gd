class_name WeekWindow
extends GameWindow
## Тижневий звіт: минулий тиждень поруч із цим.


func _init() -> void:
	super("Тижневий звіт", 1040)
	dress(Kind.DIALOG, Ui.dp(610))
	var f := Game.fields
	var d := Game.days
	var now := [f.wkXp, f.wkGold, f.wkQuests, Game.gear.week_perfect, d.boss_done.size(), int(d.boss_done.size() >= 3), f.streak, Game.life.level]
	var parts := Array(f.lastReport.split("~")).slice(1)
	var last := parts.map(func(s: String) -> int: return s.to_int()) if parts.size() == 8 else []
	var boss := func(r: Array) -> String: return "Перемога" if r[5] else "%d / 3" % r[4]
	var rows := [["gem_crystal", "XP розвитку", 0], ["gem_coin", "Золото", 1], ["gem_scroll", "Квести", 2], ["ach_perfect_day", "Ідеальні дні", 3], ["gem_swords", "Бос тижня", 4],
		["gem_streak", "Серія днів", 6], ["ic_upgrade", "Рівень", 7]]
	var list := [_line("", "Показник", "Минулий тиждень" if last else "", "Цей тиждень", Tone.GOLD)]
	for q: Array in rows:
		var value := func(r: Array) -> String: return boss.call(r) if q[2] == 4 else "%d / 7" % r[q[2]] if q[2] == 3 else str(r[q[2]])
		var kids := [_line(q[0], q[1], value.call(last) if last else "", value.call(now), Tone.IVORY)]
		if last and q[2] < 4:
			var peak := float(maxi(1, maxi(last[q[2]], now[q[2]])))
			var gap := Control.new()
			gap.size_flags_horizontal = SIZE_EXPAND_FILL
			gap.size_flags_stretch_ratio = 1.4
			kids.append(Ui.row([gap, Meter.new(last[q[2]] / peak, Tone.XP, 9), Meter.new(now[q[2]] / peak, [Tone.BRONZE, Tone.GOLD], 9)]))
		list.append(Ui.panel(Ui.column(kids, 3)))
	if last.is_empty():
		list.append(Ui.text("Порівняння з'явиться після першого повного тижня.", 19, Tone.DIM))
	body.add_child(Ui.scroll(Ui.column(list, 6)))


static func _line(picture: String, name_: String, a: String, b: String, tone: Color) -> Control:
	var title := Ui.row([Ui.icon(picture, 32), Ui.label(name_, 21, Tone.LILAC)])
	title.size_flags_stretch_ratio = 1.4
	var kids: Array = [title]
	for q: Array in [[a, Tone.LILAC], [b, Tone.GOLD]]:
		var l := Ui.label(q[0], 21, tone if tone == Tone.GOLD else q[1], false)
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		kids.append(l)
	return Ui.row(kids)
