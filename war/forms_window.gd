class_name FormsWindow
extends LiveWindow
## Пробудження: шість шляхів, умови й активна форма.

var _at := 0


func _init() -> void:
	super("Пробудження")
	dress(Kind.PAGE)
	var all: Array = War.table().forms
	for i in all.size():
		if all[i].key == Game.world.w.path:
			_at = i


func build() -> Control:
	var world := Game.world
	var w := world.w
	var all: Array = War.table().forms
	var f: Dictionary = all[_at]
	var tone := Color(f.color)
	var stage := Realm.form_stage(w, f.key)
	var look := Look.named(f.look)
	var faces := Ui.row([], 8)
	for i in all.size():
		var b := Button.new()
		b.theme_type_variation = &"Raised" if i == _at else &"Tab"
		b.custom_minimum_size = Vector2(76, 76)
		b.pressed.connect(func() -> void:
			_at = i
			redraw())
		var face := Ui.face(Look.named(all[i].look).portrait, 62)
		face.position = Vector2(7, 7)
		face.size = Vector2(62, 62)
		b.add_child(face)
		faces.add_child(b)
	var ranks := 0
	for id: String in w.build.learned:
		ranks += w.build.learned[id] if War.skill(id).get("branch") == f.branch else 0
	var need := func(words: String, n: int, target: int) -> Control:
		return Ui.column([Ui.fact("", words, "%d / %d" % [mini(n, target), target], Tone.GOLD if n >= target else Tone.LILAC), Pips.new(mini(n, target), target, Tone.GOLD if n >= target else tone)], 3)
	var right := [faces, Ui.text(f.title + " → " + f.final, 25, tone), Ui.text(f.bonus, 20)]
	for i in 2:
		var kids: Array = [Ui.heading("gem_check" if stage > i else "gem_spark", ["I ступінь", "II ступінь"][i], [f.title, f.final][i]), need.call("Рівні навичок гілки «%s»" % War.row("branches", f.branch).label, ranks, [2, 5][i]), need.call("Перемоги", w.records.wins, [3, 10][i])]
		if i == 1:
			kids.append(need.call("Перемоги над босами", w.records.bosses, 1))
		right.append(Ui.panel(Ui.column(kids)))
	var on: bool = w.path == f.key
	right.append(Ui.off(Ui.button("Заверши бій" if w.fight else "Повернути базову форму" if on else "Активувати форму" if stage else "Умови не виконано", world.choose_form.bind(null if on else f.key), "skill_awakening"),
		w.fight != null or (stage == 0 and not on)))
	right.append(Ui.text("Форму можна змінити поза боєм.", 18, Tone.DIM))
	var stage_ := HeroStage.new(look)
	stage_.size_flags_stretch_ratio = .6
	return Ui.row([stage_, Ui.scroll(Ui.column(right))], 16)
