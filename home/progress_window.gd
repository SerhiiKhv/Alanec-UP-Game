class_name ProgressWindow
extends LiveWindow
## Прогрес: розвиток і активність двома картками. На початку файлу — спільний вигляд сторінок героя.


func _init() -> void:
	super("Прогрес")
	hero_page(self)


## Сторінка героя: «← Герой» угорі, без бічної панелі.
static func hero_page(w: GameWindow, width := Ui.dp(720)) -> void:
	w.dress(Kind.PAGE, width)
	w.back_word = "Герой"
	w.full = true


static func note(picture: String, words: String, value: String) -> HBoxContainer:
	return Ui.row([Ui.icon(picture, Ui.dp(28)), Ui.column([Ui.say(words, 13, Tone.LILAC), Ui.say(value, 15, Color.WHITE, true)], 0)], 14)


func build() -> Control:
	var f := Game.fields
	var life := Game.life
	var war := Game.fight
	var rank := "Іспит на ранг %s" % life.exam_target if life.exam_ready else "Найвищий ранг" if life.next_rank_level == 0 else "До наступного ще %d рів." % (life.next_rank_level - life.level)
	var grow := Ui.panel(Ui.column([Ui.heading("gem_crystal", "Розвиток"),
		note("gem_spark", "Рівень %d" % life.level, "%d / %d XP" % [life.inside, life.need]), Meter.new(float(life.inside) / life.need, Tone.XP, Ui.dp(12)),
		note("rank_" + life.rank.to_lower(), "Ранг " + life.rank, rank),
		note("gem_swords", "Бойовий рівень %d" % war.level, "%d / %d XP" % [war.inside, war.need]), Meter.new(float(war.inside) / war.need, Tone.BATTLE_XP, Ui.dp(12)),
		Ui.say("Усього бойового XP · %d" % f.combatXp, 12, Tone.DIM), Ui.wallet()], 12))
	var act := Ui.panel(Ui.column([Ui.heading("gem_scroll", "Активність"),
		note("gem_streak", "Серія днів", "%d  ·  Рекорд %d" % [f.streak, f.bestStreak]), note("ach_perfect_day", "Ідеальні дні", str(f.perfectDays)),
		note("gem_scroll", "Виконано квестів", str(f.questsDone)), note("ach_boss_hunter", "Реальні випробування", str(f.bossWins)),
		Ui.button("Цілі й майстерність ›", func() -> void: open(GoalsWindow.new()))], 14))
	for p: Control in [grow, act]:
		p.size_flags_vertical = SIZE_SHRINK_BEGIN
	return Ui.scroll(Ui.row([grow, act], 14))
