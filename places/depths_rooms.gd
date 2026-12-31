class_name DepthsRooms
extends Scenery
## Між боями підземелля: загадка й вибір кімнати.

const ROOMS := {"SPRING": ["plaza_district_4", Tone.MINT], "FIRE": ["arena_vault", Tone.PEACH], "MINE": ["atlas_cave", Tone.LILAC]}

var _hint := false


func _init() -> void:
	var d: Dictionary = Game.world.w.fight.depthsV1
	super(War.row("descents", d.path).title, "depths_" + String(d.path).to_lower())
	full = true


## «Назад» тут означає відступ, а не вихід.
func close() -> void:
	GameWindow.ask(get_parent(), "Відступити?", "Ти втратиш одну спробу й здобич цього походу.", "Відступити", func() -> void:
		_done()
		(get_tree().get_first_node_in_group("battle_hud") as BattleHud).retreat())


func _done() -> void:
	super.close()


func _do(step: Dictionary) -> void:
	Game.world.explore(step)
	Sound.play("magic")
	if not Game.world.w.fight or not Duel.in_chamber(Game.world.w.fight):
		_done()


func place() -> void:
	var f: Dictionary = Game.world.w.fight
	if not f or not f.depthsV1:
		return
	var d: Dictionary = f.depthsV1
	var h := Duel.hero(f)
	var tone: Color = DepthsGate.TONES[d.path]
	var place_ := War.row("descents", d.path)
	var shield: int = h.maxHp / 5
	if d.seal == "LOCKED":
		var p := Duel.puzzle(f)
		var full: bool = d.input.size() == p.answer.size()
		var kids: Array = [DepthsGate.steps(2), Ui.text(place_.hall, 27, tone), Ui.text(p.task, 22)]
		for c: String in p.clues:
			kids.append(Ui.text("◆  " + c, 20, Tone.LILAC))
		var picked: Array = d.input.map(func(i: int) -> String: return p.options[i])
		kids.append(Ui.text((("  +  " if p.unordered else "  →  ").join(picked)) if picked else "Розв'яжи загадку й отримай щит +%d" % shield, 21, Tone.GOLD))
		var cells := []
		for i in p.options.size():
			cells.append(Ui.off(Ui.button(p.options[i], _do.bind({"pick": i})), full or d.input.has(i)))
		kids.append(Ui.grid(2, cells))
		if full:
			kids.append(Ui.text("Печатка не піддалася. Спробуй ще раз без втрати спроби.", 19, Tone.PEACH))
		if _hint:
			kids.append(Ui.text(p.hint, 20, tone))
		kids.append(Ui.row([Ui.wide(Ui.off(Ui.button("Скинути", _do.bind({"reset": true}), "gem_undo", &"Tab"), picked.is_empty())), Ui.wide(Ui.off(Ui.button("Підказка", func() -> void:
			_hint = true
			redraw(), "gem_eye", &"Tab"), _hint)), Ui.wide(Ui.button("Обійти без щита", func() -> void:
			GameWindow.ask(get_parent(), "Обійти печатку?", "Повернутися до загадки й отримати щит уже не вдасться.", "Обійти", _do.bind({"pass": true})), "", &"Tab"))]))
		_board(kids)
		return
	var kids: Array = [DepthsGate.steps(3), Ui.text("Роздоріжжя", 27, tone), Ui.text("Печатку знято, щит +%d" % shield if d.seal == "SOLVED" else "Обхідний хід, без додаткового щита", 20, Tone.GOLD),
		Ui.text("Здоров'я %d / %d, мана %d / %d, енергія %d / 100" % [h.hp, h.maxHp, h.mp, h.maxMp, f.energy], 19), Ui.text("Відвідай одну кімнату перед фіналом. Далі чекають: %s." % RegionPlace.roles(place_.keepers).to_lower(), 19, Tone.LILAC)]
	var gift := {"SPRING": "+%d здоров'я, +%d мани" % [mini(h.maxHp / 4, h.maxHp - h.hp), mini(h.maxMp / 4, h.maxMp - h.mp)], "FIRE": "+%d енергії" % mini(40, 100 - f.energy), "MINE": "+3 уламки, лише за перемогу"}
	for k: String in War.table().chambers:
		var pic := Ui.picture(ROOMS[k][0], 92)
		pic.size_flags_stretch_ratio = .45
		var b := Button.new()
		b.theme_type_variation = &"Tab"
		b.mouse_filter = MOUSE_FILTER_PASS
		b.pressed.connect(_do.bind({"enter": k}))
		kids.append(Ui.fit(b, Ui.row([pic, Ui.column([Ui.text(War.table().chambers[k], 23, ROOMS[k][1]), Ui.text(gift[k], 19)], 0)], 14)))
	_board(kids)


func _board(kids: Array) -> void:
	for m: Array in [["left", Ui.dp(14)], ["right", Ui.dp(14)], ["top", Ui.dp(51)], ["bottom", Ui.dp(8)]]:
		_sheet.add_theme_constant_override("margin_" + m[0], int(m[1]))
	var p := Ui.panel(FitScroll.new(Ui.column(kids, 14), size.y - Ui.dp(82)))
	p.size_flags_vertical = SIZE_SHRINK_CENTER
	_sheet.add_child(p)


func lead() -> Array:
	return [Ui.map_title(_name)]


func extras() -> Array:
	return [Ui.button("Відступ", close, "", &"Quiet")]
