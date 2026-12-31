class_name SkillInfo
extends LiveWindow
## Опис навички: рівень, дія, вивчення й спорядження.

var _id := ""


func _init(id: String) -> void:
	super(War.skill(id).name)
	dress(Kind.ALERT)
	_id = id


func build() -> Control:
	var s := War.skill(_id)
	var world := Game.world
	var b: Dictionary = world.w.build
	var lv: int = b.learned.get(s.id, 0)
	var busy: bool = world.w.fight != null
	var tone: Color = Tone.TIERS[s.tier]
	var kinds := SkillsWindow.KINDS
	_title.add_theme_color_override("font_color", tone)
	var kids: Array = [Ui.row([Ui.icon(Realm.skill_icon(s.id), Ui.dp(60)), Ui.column([Ui.say("%s · %s" % [War.row("branches", s.branch).label, kinds[s.kind][0]], 13, Color.WHITE, true),
		Ui.say("%s · %s" % [SkillsWindow.RARITY[s.tier], "Рівень %d/5" % lv if lv else "Не вивчено"], 12, Tone.LILAC), Pips.new(lv, 5, tone)], 4)], 12),
		Ui.say(War.describe(s, maxi(1, lv)), 13, Color.WHITE)]
	if lv > 0 and lv < 5:
		kids.append(Ui.say("Наступний рівень: " + War.describe(s, lv + 1), 12, Tone.DIM))
	kids.append(Ui.say("Доступно: %d SP" % Realm.points(b, Game.fight.level), 13, Tone.GOLD))
	kids.append(Ui.say(" · ".join(kinds.keys().map(func(k: String) -> String: return "%s %d/%d" % [kinds[k][0], SkillsWindow.count(k), kinds[k][1]])), 12, Tone.LILAC))
	if lv < 5:
		var why := Realm.lacking(b, s, world.hero())
		if why:
			kids.append(Ui.say(why, 12, Tone.GOLD))
		kids.append(Ui.fight("%s · %d SP" % ["Вивчити" if lv == 0 else "Покращити", War.cost(s) if lv == 0 else War.upgrade_cost(s, lv)], world.learn.bind(s.id), Tone.CORE, "", why == "" and not busy))
	if lv > 0:
		var on: bool = b.equipped.has(s.id)
		kids.append(Ui.fight("Зняти" if on else "Спорядити", world.equip_skill.bind(s.id), Tone.SAPPHIRE, "", not busy and (on or SkillsWindow.count(s.kind) < kinds[s.kind][1])))
	return Ui.column([FitScroll.new(Ui.column(kids, 13), 380), Ui.answers([Ui.fight("Закрити", close, Tone.STONE)])], 14)
