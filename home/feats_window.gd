class_name FeatsWindow
extends LiveWindow
## Розділ «Ачівки».

const FEATS := [["Пробудження", "Виконай перший квест", "ach_awakening"], ["Ідеальний день", "Виконай усі квести за день", "ach_perfect_day"],
	["Залізна воля", "Серія 7 днів поспіль", "ach_iron_will"], ["Місяць дисципліни", "Серія 30 днів поспіль", "ach_month_discipline"],
	["Мовний новачок", "20 англійських квестів", "ach_language_novice"], ["Знавець слів", "100 англійських квестів", "ach_word_master"],
	["Гиревик", "50 фізичних квестів", "ach_kettlebell"], ["Залізний атлет", "200 фізичних квестів", "ach_iron_athlete"],
	["Мисливець на босів", "Здолай першого боса", "ach_boss_hunter"], ["Ранг D", "Досягни 16 рівня", "ach_rank_d"], ["Ранг C", "Досягни 25 рівня", "ach_rank_c"],
	["Ранг B", "Досягни 45 рівня", "ach_rank_b"], ["Ранг A", "Досягни 70 рівня", "ach_rank_a"], ["Ранг S", "Досягни 100 рівня", "ach_rank_s"]]


var _filter := 0


func _init() -> void:
	super("Досягнення")
	dress(Kind.PAGE)
	bare = true
	tab = 4
	again = []


func build() -> Control:
	var f := Game.fields
	var level := Game.life.level
	var got := [f.questsDone >= 1, f.perfectDays >= 1, f.bestStreak >= 7, f.bestStreak >= 30, f.get("engDone", 0) >= 20, f.get("engDone", 0) >= 100,
		f.get("physDone", 0) >= 50, f.get("physDone", 0) >= 200, f.bossWins >= 1, level >= 16, level >= 25, level >= 45, level >= 70, level >= 100]
	var cards: Array = []
	for i in FEATS.size():
		if (_filter == 1 and got[i]) or (_filter == 2 and not got[i]):
			continue
		var frame := Ui.panel(Ui.icon(FEATS[i][2] if got[i] else "ach_locked", Ui.dp(44)), &"Jewel")
		frame.size_flags_horizontal = SIZE_SHRINK_BEGIN
		var name_ := Ui.glow(FEATS[i][0], 16, Tone.GOLD if got[i] else Tone.LILAC)
		var words := Ui.column([name_, Ui.say(FEATS[i][1], 13, Tone.DIM)], 0)
		words.size_flags_vertical = SIZE_SHRINK_CENTER
		cards.append(Ui.panel(Ui.row([frame, words], 14), &"Raised" if got[i] else &""))
	var top := Ui.row([CountRing.new(got.count(true), got.size(), Ui.dp(60)), Ui.column([Ui.heading("gem_trophy", "Досягнення"),
		Ui.tabs(["Усі", "Закриті", "Здобуті"], _filter, func(i: int) -> void:
			_filter = i
			fresh())], 8)], 15)
	var m := MarginContainer.new()
	for side: String in ["left", "right", "top", "bottom"]:
		m.add_theme_constant_override("margin_" + side, int(Ui.dp(10)))
	m.add_child(Ui.column([top, Ui.scroll(Ui.grid(2, cards, 13)) if cards else Ui.say("Перші відзнаки ще попереду." if _filter == 2 else "Усі відзнаки здобуто!", 14, Tone.GOLD)], 11))
	return m
