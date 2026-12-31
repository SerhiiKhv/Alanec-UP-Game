class_name ProfileWindow
extends LiveWindow
## Профіль героя: постать ліворуч, стан і переходи праворуч.


func _init() -> void:
	super("Профіль героя")
	dress(Kind.DIALOG)


func build() -> Control:
	var life := Game.life
	var war := Game.fight
	var stage := HeroStage.new(Game.look)
	stage.custom_minimum_size.y = Ui.dp(193)
	var words := Ui.column([Ui.say(Game.hero_name, 16, Color.WHITE, true), Ui.say(Game.title, 13, Tone.LILAC)], 0)
	words.size_flags_vertical = SIZE_SHRINK_CENTER
	var level := Ui.say("Рівень %d" % life.level, 17, Color.WHITE, true)
	var left := Ui.say("Іспит на ранг %s" % life.exam_target if life.exam_ready else "Ще %d XP до рівня %d" % [life.need - life.inside, life.level + 1], 12, Color.WHITE)
	for l: Label in [level, left]:
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var todo := Ui.button(str(Game.days.left()), Screens.visit.bind(1), "gem_scroll", &"Tab")
	var card := Ui.panel(Ui.column([Ui.row([Ui.face(Game.look.portrait, Ui.dp(56)), words], 15),
		Ui.row([rank(life.rank), Ui.column([level, left], 0), todo]), Meter.new(float(life.inside) / life.need, Tone.XP, Ui.dp(9))], 10))
	return panes([stage, _go(Game.look.title, "gem_bag", func() -> void: open(BagWindow.new()))],
		[card, Ui.heading("gem_swords", "Бойовий рівень %d" % war.level), Ui.say("%d / %d бойового XP" % [war.inside, war.need], 13),
		Meter.new(float(war.inside) / war.need, Tone.BATTLE_XP, Ui.dp(12)),
		Ui.row([_go("Показники", "gem_crystal", func() -> void: open(StatsWindow.new())), _go("Навички", "gem_swords", func() -> void: open(SkillsWindow.new()))]),
		Ui.row([_go("Прогрес", "gem_hero", func() -> void: open(ProgressWindow.new())), _go("Досягнення", "gem_trophy", Screens.visit.bind(4))]),
		Ui.row([_go("Журнал тіла", "gem_body", func() -> void:
			var w := JournalWindow.new()
			ProgressWindow.hero_page(w)
			open(w)), _go("Звіт", "gem_report", func() -> void: open(WeekWindow.new() if Game.fields.lastReport else ReportsWindow.new()))])], .64)


func _go(words: String, picture: String, action: Callable) -> Button:
	return Ui.wide(Ui.button(words, action, picture))


static func rank(letter: String, side := Ui.dp(40)) -> Control:
	var box := Control.new()
	box.custom_minimum_size = Vector2(side, side)
	box.size_flags_vertical = SIZE_SHRINK_CENTER
	var pic := Ui.icon("rank_" + letter.to_lower(), side)
	pic.set_anchors_preset(PRESET_FULL_RECT)
	box.add_child(pic)
	if letter != "S":
		var l := Ui.glow(letter, 12)
		l.set_anchors_preset(PRESET_FULL_RECT)
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		box.add_child(l)
	return box
