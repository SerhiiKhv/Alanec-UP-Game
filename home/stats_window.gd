class_name StatsWindow
extends LiveWindow
## Вроджені характеристики: ростуть лише від реальних завдань.

const STATS := [["Сила", "cStr", "stat_str"], ["Витривалість", "cEnd", "stat_end"], ["Інтелект", "cInt", "stat_int"], ["Дисципліна", "cDisc", "stat_disc"]]


func _init() -> void:
	super("Вроджені характеристики")
	ProgressWindow.hero_page(self)


func build() -> Control:
	var cards: Array = []
	for q: Array in STATS:
		var n: int = Game.fields[q[1]]
		var value := Ui.glow(str(10 + n / 5), 22, Color.WHITE)
		value.size_flags_horizontal = SIZE_SHRINK_END
		cards.append(Ui.panel(Ui.column([Ui.row([Ui.icon(q[2], Ui.dp(36)), Ui.say(q[0], 15, Tone.LILAC, true), value]),
			Pips.new(n % 5, 5, Tone.VIOLET), Ui.say("%d / 5 до наступного пункту" % (n % 5), 12, Tone.DIM)], 9)))
	var gear: Array = []
	for i in 4:
		gear.append(Ui.panel(Ui.column([Ui.say(GearCatalog.STAT_NAMES[i], 12, Tone.LILAC), Ui.say("+" + Say.tenth(Game.bonuses.stats[i]), 16, Tone.GOLD, true)], 0)))
	return Ui.scroll(Ui.column([Ui.say("Виконуй реальні завдання, щоб підвищувати характеристики.", 13, Tone.LILAC), Ui.grid(2, cards, 13),
		Ui.heading("gem_swords", "Від спорядження"), Ui.row(gear)], 13))
