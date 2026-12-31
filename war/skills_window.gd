class_name SkillsWindow
extends LiveWindow
## Навички: гілки, дерево з трьома стежками, опис обраної.

const KINDS := {"ACTIVE": ["Активна", 4], "PASSIVE": ["Пасивна", 2], "ULTIMATE": ["Ультимативна", 1]}
const RARITY := ["Звичайна", "Рідкісна", "Епічна", "Легендарна", "Міфічна"]
const BRANCH_TONES := {"WARRIOR": Color("ed8278"), "MAGE": Color("bc8cff"), "ASSASSIN": Color("78c8ff"), "GUARD": Color("80d7b4"), "HEALER": Color("eed184"), "TACTIC": Color("ec92d9"),
	"SPELLBLADE": Color("79c8ed"), "SHADOW": Color("9d79e8"), "PALADIN": Color("f4e2a1"), "ALCHEMIST": Color("9ee5c3"), "BERSERKER": Color("f07878"), "TIME": Color("a3d8f5"), "ABYSS": Color("dc6bc7"), "SECRET": Color("f6ce8c")}

var _branch := "WARRIOR"
var _chosen := ""
var _top := HBoxContainer.new()


func _init() -> void:
	super("Навички")
	ProgressWindow.hero_page(self, 0)
	var learned: Dictionary = Game.world.w.build.learned
	var best := 0
	for b: Dictionary in War.table().branches:
		var sum := 0
		for id: String in learned:
			sum += learned[id] if War.skill(id).get("branch") == b.key else 0
		if sum > best:
			best = sum
			_branch = b.key


static func _of(branch: String) -> Array:
	var b: Dictionary = Game.world.w.build
	return War.table().skills.filter(func(s: Dictionary) -> bool: return s.branch == branch and Realm.visible(b, s))


func head() -> Array:
	_top.add_theme_constant_override("separation", 14)
	return [_top]


func build() -> Control:
	var world := Game.world
	var b: Dictionary = world.w.build
	Ui.clear(_top)
	_top.add_child(Ui.button("Споряджено · %d/7" % b.equipped.size(), _loadout, "gem_swords", &"Quiet"))
	_top.get_child(0).add_theme_color_override("font_color", Tone.IVORY)
	_top.add_child(Ui.badge(Ui.say("%d SP" % Realm.points(b, Game.fight.level), 15, Tone.GOLD, true, false)))
	var form := War.row("forms", world.w.path) if world.w.path else {}
	var left := [_tab(Ui.icon("skill_awakening", Ui.dp(31)), Ui.column([Ui.say("Пробудження", 13, Tone.GOLD, true),
		Ui.say((form.final if Realm.form_stage(world.w, form.key) == 2 else form.title) if form else "Обрати шлях ›", 11, Tone.LILAC)], 0), &"Tab", func() -> void: open(FormsWindow.new()))]
	for br: Dictionary in War.table().branches:
		var all := _of(br.key)
		if all.is_empty():
			continue
		var n := all.filter(func(s: Dictionary) -> bool: return b.learned.has(s.id)).size()
		var tone: Color = BRANCH_TONES[br.key]
		left.append(_tab(Ui.icon(Realm.skill_icon(all[0].id), Ui.dp(31)), Ui.column([Ui.say(br.label, 14, tone, true), Ui.say("%d / %d" % [n, all.size()], 11, Tone.LILAC), Pips.new(n, all.size(), tone)], 1),
			&"Raised" if br.key == _branch else &"Tab", func() -> void:
				_branch = br.key
				fresh()))
	var list := _of(_branch)
	var side := Ui.scroll(Ui.column(left, 9))
	side.size_flags_stretch_ratio = .41
	var tone: Color = BRANCH_TONES[_branch]
	var ready := list.filter(func(s: Dictionary) -> bool: return not b.learned.has(s.id) and Realm.lacking(b, s, world.hero()) == "").size()
	var name_ := Ui.say(War.row("branches", _branch).label, 14, tone, true)
	var open_ := Ui.say("Доступно · %d" % ready, 12, Tone.IVORY, false, false)
	open_.size_flags_horizontal = SIZE_SHRINK_END
	var sky := PanelContainer.new()
	var box := JewelBox.new()
	box.fill = PackedColorArray([Tone.NIGHT.lerp(tone, .06), Tone.NIGHT.lerp(tone, .15), Tone.NIGHT.lerp(tone, .06)])
	box.edge = PackedColorArray([Color(tone, .54)])
	box.edge_width = 1.5
	box.radius = Ui.dp(14)
	for m: String in ["left", "right", "top", "bottom"]:
		box.set("content_margin_" + m, 12.0)
	sky.add_theme_stylebox_override("panel", box)
	sky.size_flags_horizontal = SIZE_EXPAND_FILL
	sky.add_child(Ui.column([Ui.row([name_, open_]), Ui.scroll(SkillTree.new(list, tone, _chosen, func(id: String) -> void:
		_chosen = id
		redraw()
		open(SkillInfo.new(id))))], 6))
	var both := Ui.row([side, sky], 18)
	both.size_flags_vertical = SIZE_EXPAND_FILL
	return Ui.column([both, Ui.say("Змінити навички можна після бою." if world.w.fight else "✓ Споряджена   ·   + Доступна   ·   ◇ Закрита", 12, Tone.GOLD if world.w.fight else Tone.DIM)], 4)


static func _tab(picture: Control, words: Control, style: StringName, action: Callable) -> Button:
	var b := Button.new()
	b.theme_type_variation = style
	b.mouse_filter = MOUSE_FILTER_PASS
	b.pressed.connect(action)
	return Ui.fit(b, Ui.row([picture, words], 9), Vector2(9, 8))


static func count(kind: String) -> int:
	return Game.world.w.build.equipped.filter(func(id: String) -> bool: return War.skill(id).kind == kind).size()


func _loadout() -> void:
	var b: Dictionary = Game.world.w.build
	var w := GameWindow.new("Споряджені навички", Ui.dp(568))
	var list := []
	for k: String in KINDS:
		list.append(Ui.heading("gem_swords", {"ACTIVE": "Активні", "PASSIVE": "Пасивні", "ULTIMATE": "Ультимативна"}[k], "%d / %d" % [count(k), KINDS[k][1]]))
		var none := true
		for id: String in b.equipped:
			var s := War.skill(id)
			if s.kind == k:
				none = false
				list.append(Ui.entry(Ui.icon(Realm.skill_icon(id), 52), s.name, "Рівень %d. %s" % [b.learned[id], War.describe(s, b.learned[id]).replace(" · ", ", ")], func() -> void:
					w.close()
					_branch = s.branch
					_chosen = id
					redraw()
					open(SkillInfo.new(id))))
		if none:
			list.append(Ui.text("Вибери вивчену навичку в дереві.", 19, Tone.DIM))
	w.body.add_child(Ui.scroll(Ui.column(list)))
	open(w)
