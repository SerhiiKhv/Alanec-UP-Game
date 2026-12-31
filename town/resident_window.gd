class_name ResidentWindow
extends LiveWindow
## Лія та Бран: довіра, особиста історія, новини.

var _who := ""
## -1 привітання, -2 записи, 0..4 розмова.
var _page := -1
var _old := false


func _init(who: String) -> void:
	super(Story.row("residents", who).title, 1160)
	dress(Kind.DIALOG, Ui.dp(704))
	high = Ui.dp(382)
	_who = who


func _go(page: int, old := false) -> void:
	_page = page
	_old = old
	fresh()


func build() -> Control:
	var world := Game.world
	var q := world.people()
	var r := Story.row("residents", _who)
	var answers: String = q[_who][0]
	var level := Story.trust(q, _who)
	var ready_ := Story.can_talk(q, _who)
	var done := answers.length()
	var words := []
	var mood := 0
	if _page == -2:
		words.append(Ui.heading("gem_book", "Особиста історія", "%d / 5" % done))
		for i in done:
			words.append(Ui.entry(null, "%d. %s" % [i + 1, Story.chapter(_who, i, answers).title], "", _go.bind(i, true)))
		words.append(Ui.button("Назад", _go.bind(-1), "gem_back", &"Tab"))
	elif _page >= 0 and _page <= done:
		var scene := Story.chapter(_who, _page, answers)
		var choice := answers[_page].to_int() if _page < done else -1
		mood = scene.open.mood if choice < 0 else scene.a[choice].react.mood
		words = TalkPanel.talk(scene, choice, func(i: int) -> void:
			Sound.play("paper")
			world.answer(_who, i))
		if choice >= 0:
			if _old:
				words.append(Ui.button("До записів", _go.bind(-2), "gem_back", &"Tab"))
			else:
				if _page < 4:
					words.append(Ui.text("Довіра зросла: " + Story.table().trust[level], 20, Tone.GOLD))
				if ready_:
					words.append(Ui.button("Наступна розмова", _go.bind(done), "gem_hero"))
				else:
					words.append(Ui.text("Особисту історію завершено. Усі розмови збережені." if done == 5 else "Продовження завтра або після перемоги чи зустрічі на площі.", 19, Tone.DIM))
				words.append(Ui.button("Назад", _go.bind(-1), "gem_back", &"Tab"))
	else:
		var news := Story.news(world.w, q, _who)
		if news:
			mood = news[0].mood
		words.append(Ui.text(Story.greeting(_who, level, Game.air.sun), 24))
		if ready_:
			words.append(Ui.entry(null, "Поговорити: " + Story.chapter(_who, done, answers).title, "", _go.bind(done), Tone.GOLD, &"Raised"))
		elif done < 5:
			words.append(Ui.text("Нова розмова завтра або після перемоги чи зустрічі на площі.", 19, Tone.DIM))
		if done > 0:
			words.append(Ui.entry(null, "Мої розмови", "%d із 5" % done, _go.bind(-2)))
		for n: Dictionary in news:
			words.append(Ui.row([FaceTile.portrait(TalkPanel.PORTRAITS[_who] + int(n.mood), 62, true), Ui.text(n.text, 20)], 12))
		words.append(Ui.text("Довіра зростає після відповідей. Вибір зберігається.", 17, Tone.DIM))
	return TalkPanel.frame(TalkPanel.PORTRAITS[_who] + mood, r.title, r.role, [Pips.new(level + 1, 5), TalkPanel._mid(Story.table().trust[level], 19, Tone.GOLD)], words)
