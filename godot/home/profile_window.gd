class_name ProfileWindow
extends GameWindow
## Профіль: розвиток, характеристики, активність і досягнення.

const TABS := [["Герой", "gem_hero"], ["Характеристики", "gem_crystal"], ["Активність", "gem_streak"], ["Досягнення", "gem_trophy"]]
const STATS := [["Сила", "cStr", "stat_str"], ["Витривалість", "cEnd", "stat_end"], ["Інтелект", "cInt", "stat_int"], ["Дисципліна", "cDisc", "stat_disc"]]
const FEATS := [["Пробудження", "Виконай перший квест", "ach_awakening"], ["Ідеальний день", "Виконай усі квести за день", "ach_perfect_day"],
	["Залізна воля", "Серія 7 днів поспіль", "ach_iron_will"], ["Місяць дисципліни", "Серія 30 днів поспіль", "ach_month_discipline"],
	["Мовний новачок", "20 англійських квестів", "ach_language_novice"], ["Знавець слів", "100 англійських квестів", "ach_word_master"],
	["Гиревик", "50 фізичних квестів", "ach_kettlebell"], ["Залізний атлет", "200 фізичних квестів", "ach_iron_athlete"],
	["Мисливець на босів", "Здолай першого боса", "ach_boss_hunter"], ["Ранг D", "Досягни 16 рівня", "ach_rank_d"], ["Ранг C", "Досягни 25 рівня", "ach_rank_c"],
	["Ранг B", "Досягни 45 рівня", "ach_rank_b"], ["Ранг A", "Досягни 70 рівня", "ach_rank_a"], ["Ранг S", "Досягни 100 рівня", "ach_rank_s"]]

signal wants_bag

var _page := VBoxContainer.new()
var _buttons: Array[Button] = []


func _init(tab := 0) -> void:
	super("Профіль героя")
	var stage := HeroStage.new(Game.look)
	var left := Ui.column([stage, Ui.button(Game.look.title, func() -> void:
		close()
		wants_bag.emit(), "gem_bag")], 8)
	left.size_flags_stretch_ratio = .52
	var bar := Ui.row([], 7)
	for i in TABS.size():
		var b := Ui.button(TABS[i][0], show_tab.bind(i), "", &"Tab")
		b.toggle_mode = true
		b.size_flags_horizontal = SIZE_EXPAND_FILL
		_buttons.append(b)
		bar.add_child(b)
	_page.add_theme_constant_override("separation", 10)
	body.add_child(Ui.row([left, Ui.column([bar, Ui.scroll(_page)])], 16))
	show_tab(tab)


func show_tab(i: int) -> void:
	for k in _buttons.size():
		_buttons[k].set_pressed_no_signal(k == i)
	Ui.clear(_page)
	[_hero, _stats, _activity, _feats][i].call()


func _hero() -> void:
	var p := Game.life
	var name_ := Ui.label(Game.hero_name, 30, Color.WHITE, false)
	name_.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	_page.add_child(Ui.panel(Ui.row([Ui.face(Game.look.portrait, 84), Ui.column([name_, Ui.label(Game.title, 21, Tone.LILAC)], 0), _rank(p.rank)], 14)))
	var need := "Рівень чекає іспиту на ранг %s" % p.exam_target if p.exam_ready else "Ще %d XP до рівня %d" % [p.need - p.inside, p.level + 1]
	_page.add_child(_gauge("gem_spark", "Рівень %d" % p.level, "%d / %d XP" % [p.inside, p.need], float(p.inside) / p.need, Tone.XP, need))
	var f := Game.fight
	_page.add_child(_gauge("gem_swords", "Бойовий рівень %d" % f.level, "%d / %d XP" % [f.inside, f.need], float(f.inside) / f.need, Tone.BATTLE_XP, "Росте лише від перемог у боях"))
	_page.add_child(_purse())


func _rank(rank: String) -> Control:
	var box := Control.new()
	box.custom_minimum_size = Vector2(84, 84)
	box.size_flags_vertical = SIZE_SHRINK_CENTER
	var pic := Ui.icon("rank_" + rank.to_lower(), 84)
	pic.set_anchors_preset(PRESET_FULL_RECT)
	box.add_child(pic)
	if rank != "S":
		var l := Ui.label(rank, 28, Tone.GOLD, false)
		l.set_anchors_preset(PRESET_FULL_RECT)
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		box.add_child(l)
	return box


func _gauge(icon: String, words: String, note: String, part: float, tones: Array, under: String) -> Control:
	return Ui.panel(Ui.column([Ui.heading(icon, words, note), Meter.new(part, tones, 20), Ui.label(under, 19, Tone.DIM)], 8))


func _purse() -> Control:
	var gold := Ui.label("%d золота" % Game.gear.gold, 23, Tone.GOLD, false)
	var shards := Ui.label("%d уламків" % Game.gear.shards, 23, Tone.LILAC, false)
	return Ui.panel(Ui.row([Ui.icon("gem_coin", 38), gold, Ui.icon("gem_shards", 38), shards]))


func _stats() -> void:
	_page.add_child(Ui.text("Ростуть лише від реальних завдань: п'ять виконаних дають один пункт.", 20, Tone.LILAC))
	var grid := GridContainer.new()
	grid.columns = 2
	for q: Array in STATS:
		var n: int = Game.fields[q[1]]
		var value := Ui.label(str(10 + n / 5), 30, Color.WHITE, false)
		value.size_flags_horizontal = SIZE_SHRINK_END
		grid.add_child(Ui.panel(Ui.column([Ui.row([Ui.icon(q[2], 44), Ui.label(q[0], 22, Tone.LILAC, false), value]), Pips.new(n % 5, 5, Tone.VIOLET),
			Ui.label("%d / 5 до наступного пункту" % (n % 5), 18, Tone.DIM)], 7)))
	_page.add_child(grid)
	var b := Game.bonuses
	_page.add_child(Ui.heading("gem_swords", "Від спорядження"))
	var line := Ui.row([])
	for i in 4:
		line.add_child(Ui.panel(Ui.column([Ui.label(GearCatalog.STAT_NAMES[i], 19, Tone.LILAC), Ui.label("+" + Say.tenth(b.stats[i]), 25, Tone.GOLD, false)], 0)))
	_page.add_child(line)


func _activity() -> void:
	var f := Game.fields
	var grid := GridContainer.new()
	grid.columns = 2
	for q: Array in [["gem_streak", "Серія днів", "%d  ·  рекорд %d" % [f.streak, f.bestStreak]], ["ach_perfect_day", "Ідеальні дні", str(f.perfectDays)],
			["gem_scroll", "Виконано квестів", str(f.questsDone)], ["ach_boss_hunter", "Реальні випробування", str(f.bossWins)],
			["rank_" + Game.life.rank.to_lower(), "Ранг " + Game.life.rank, "Найвищий ранг" if Game.life.next_rank_level == 0 else "До наступного %d рів." % (Game.life.next_rank_level - Game.life.level)],
			["gem_swords", "Бойовий XP", str(f.combatXp)]]:
		grid.add_child(Ui.panel(Ui.row([Ui.icon(q[0], 52), Ui.column([Ui.label(q[1], 19, Tone.LILAC), Ui.label(q[2], 24, Color.WHITE, false)], 0)], 12)))
	_page.add_child(grid)
	_page.add_child(Ui.text("Стан на %s. Квести виконуй у старій версії, потім завантаж сюди свіжий файл прогресу." % _date(f.day), 19, Tone.DIM))


static func _date(day: String) -> String:
	var p := day.split("-")
	return "%s.%s.%s" % [p[2], p[1], p[0]] if p.size() == 3 else day


func _feats() -> void:
	var f := Game.fields
	var level := Game.life.level
	var got := [f.questsDone >= 1, f.perfectDays >= 1, f.bestStreak >= 7, f.bestStreak >= 30, f.get("engDone", 0) >= 20, f.get("engDone", 0) >= 100,
		f.get("physDone", 0) >= 50, f.get("physDone", 0) >= 200, f.bossWins >= 1, level >= 16, level >= 25, level >= 45, level >= 70, level >= 100]
	_page.add_child(Pips.new(got.count(true), got.size()))
	var grid := GridContainer.new()
	grid.columns = 2
	for i in FEATS.size():
		var pic := Ui.icon(FEATS[i][2] if got[i] else "ach_locked", 58)
		var goal := Ui.text(FEATS[i][1], 18, Tone.IVORY if got[i] else Tone.DIM)
		grid.add_child(Ui.panel(Ui.row([pic, Ui.column([Ui.label(FEATS[i][0], 21, Tone.GOLD if got[i] else Tone.DIM, false), goal], 0)], 12), &"Raised" if got[i] else &""))
	_page.add_child(grid)
