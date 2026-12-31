class_name SkillsWindow
extends LiveWindow
## Навички: гілки, дерево з трьома стежками, опис обраної.

const KINDS := {"ACTIVE": ["Активна", 4], "PASSIVE": ["Пасивна", 2], "ULTIMATE": ["Ультимативна", 1]}
const RARITY := ["Звичайна", "Рідкісна", "Епічна", "Легендарна", "Міфічна"]
const BRANCH_TONES := {"WARRIOR": Color("ed8278"), "MAGE": Color("bc8cff"), "ASSASSIN": Color("78c8ff"), "GUARD": Color("80d7b4"), "HEALER": Color("eed184"), "TACTIC": Color("ec92d9"),
	"SPELLBLADE": Color("79c8ed"), "SHADOW": Color("9d79e8"), "PALADIN": Color("f4e2a1"), "ALCHEMIST": Color("9ee5c3"), "BERSERKER": Color("f07878"), "TIME": Color("a3d8f5"), "ABYSS": Color("dc6bc7"), "SECRET": Color("f6ce8c")}

var _branch := "WARRIOR"
var _chosen := ""


func _init() -> void:
	super("Навички")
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


func build() -> Control:
	var world := Game.world
	var b: Dictionary = world.w.build
	var points := Realm.points(b, Game.fight.level)
	var form := War.row("forms", world.w.path) if world.w.path else {}
	var left := [Ui.entry(Ui.icon("skill_awakening", 46), "Пробудження", (form.final if Realm.form_stage(world.w, form.key) == 2 else form.title) if form else "Обрати шлях",
		func() -> void: open(FormsWindow.new()), Tone.GOLD, &"Raised")]
	for br: Dictionary in War.table().branches:
		var all := _of(br.key)
		if all.is_empty():
			continue
		var n := all.filter(func(s: Dictionary) -> bool: return b.learned.has(s.id)).size()
		var button := Button.new()
		button.theme_type_variation = &"Raised" if br.key == _branch else &"Tab"
		button.mouse_filter = MOUSE_FILTER_PASS
		button.pressed.connect(func() -> void:
			_branch = br.key
			_chosen = ""
			fresh())
		var tone: Color = BRANCH_TONES[br.key]
		left.append(Ui.fit(button, Ui.row([Ui.icon(Realm.skill_icon(all[0].id), 44), Ui.column([Ui.fact("", br.label, "%d / %d" % [n, all.size()], tone), Pips.new(n, all.size(), tone)], 3)])))
	var list := _of(_branch)
	if _chosen == "" and list:
		_chosen = list[0].id
	var side := Ui.scroll(Ui.column(left, 7))
	side.size_flags_stretch_ratio = .52
	var tree := Ui.scroll(SkillTree.new(list, BRANCH_TONES[_branch], _chosen, func(id: String) -> void:
		_chosen = id
		redraw()))
	tree.size_flags_stretch_ratio = .95
	var about := Ui.scroll(_about(War.skill(_chosen)))
	about.size_flags_stretch_ratio = .72
	var top := Ui.row([Ui.label("Вільних очок навичок: %d" % points, 23, Tone.GOLD, false), Ui.label("%d ✓ споряджено" % b.equipped.size(), 19, Tone.MINT),
		Ui.button("Споряджені", _loadout, "gem_swords", &"Tab")])
	if world.w.fight:
		top.add_child(Ui.label("Змінити навички можна після бою", 19, Tone.PEACH))
	var both := Ui.row([side, tree, about], 14)
	both.size_flags_vertical = SIZE_EXPAND_FILL
	return Ui.column([top, both], 8)


func _about(s: Dictionary) -> Control:
	var world := Game.world
	var b: Dictionary = world.w.build
	var lv: int = b.learned.get(s.id, 0)
	var busy: bool = world.w.fight != null
	var tone: Color = Tone.TIERS[s.tier]
	var kids: Array = [Ui.row([Ui.icon(Realm.skill_icon(s.id), 92), Ui.column([Ui.text(s.name, 25, tone), Ui.text("%s, %s" % [KINDS[s.kind][0], RARITY[s.tier].to_lower()], 18, Tone.DIM)], 2)], 12),
		Pips.new(lv, 5, tone), Ui.label("Рівень %d з 5" % lv if lv else "Не вивчено", 19, Tone.LILAC), Ui.text(War.describe(s, maxi(1, lv)).replace(" · ", "\n"), 19)]
	if lv > 0 and lv < 5:
		kids.append(Ui.text("Далі: " + War.describe(s, lv + 1).replace(" · ", ", "), 17, Tone.DIM))
	if lv < 5:
		var why := Realm.lacking(b, s, world.hero())
		if why:
			kids.append(Ui.text(why, 19, Tone.PEACH))
		var price: int = War.cost(s) if lv == 0 else War.upgrade_cost(s, lv)
		kids.append(Ui.off(Ui.button("%s за %d" % ["Вивчити" if lv == 0 else "Покращити", price], world.learn.bind(s.id), "gem_spark"), why != "" or busy))
	if lv > 0:
		var on: bool = b.equipped.has(s.id)
		var used := count(s.kind)
		kids.append(Ui.off(Ui.button("Зняти" if on else "Спорядити", world.equip_skill.bind(s.id), "", &"Tab"), busy or (not on and used >= KINDS[s.kind][1])))
		kids.append(Ui.text("%s: споряджено %d з %d" % [KINDS[s.kind][0], used, KINDS[s.kind][1]], 17, Tone.DIM))
	return Ui.panel(Ui.column(kids, 9))


static func count(kind: String) -> int:
	return Game.world.w.build.equipped.filter(func(id: String) -> bool: return War.skill(id).kind == kind).size()


func _loadout() -> void:
	var b: Dictionary = Game.world.w.build
	var w := GameWindow.new("Споряджені навички", 860)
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
					redraw()))
		if none:
			list.append(Ui.text("Вибери вивчену навичку в дереві.", 19, Tone.DIM))
	w.body.add_child(Ui.scroll(Ui.column(list)))
	open(w)
