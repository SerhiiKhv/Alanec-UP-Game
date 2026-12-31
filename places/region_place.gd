class_name RegionPlace
extends Scenery
## Одна локація: небезпека, розломи, нашестя, патруль, відкриті таємниці.

const GATES := {"NORMAL": "Ліс забутих душ", "ELITE": "Проклята крипта", "RARE": "Святилище зірок", "BOSS": "Тронний зал безодні", "ANOMALY": "Ворота порожнечі",
	"WORLD": "Цитадель вартового", "DUNGEON": "Загублене святилище"}

const LIGHT := {"WOOD": Color("dc93ff"), "CAVE": Color("77dfff"), "MIRE": Color("59ffb4"), "RUINS": Color("ffc167"), "KEEP": Color("ffc167")}

var _key := ""


func _init(key: String) -> void:
	var r := War.row("regions", key)
	super(r.title, "region_" + key.to_lower(), true)
	_key = key
	again = [key]
	# Під списком подій картина темніє до низу.
	var fall := (_shade.texture as GradientTexture2D).gradient
	fall.offsets = PackedFloat32Array([0, .19, .49, 1])
	fall.colors = PackedColorArray([Color(Tone.NIGHT, .682), Color(Tone.NIGHT, 0), Color(Tone.NIGHT, .667), Tone.NIGHT])
	_shade.visible = true


static func tries(r: Dictionary) -> String:
	return "Рівень %d · %d/3 спроби · %s" % [r.lv, r.tries, Dates.left(r.ends - Game.now_ms())]


static func roles(list: Array) -> String:
	return ", ".join(list.map(func(k: String) -> String: return War.row("roles", k).label))


static func faces(list: Array) -> Control:
	var line := HFlowContainer.new()
	line.size_flags_horizontal = SIZE_EXPAND_FILL
	line.add_theme_constant_override("h_separation", 16)
	for k: String in list:
		var one := Ui.row([Ui.icon("face_" + k.to_lower(), 46), Ui.label(War.row("roles", k).label, 19)], 7)
		one.size_flags_horizontal = SIZE_SHRINK_BEGIN
		line.add_child(one)
	return line


## Чи вистачає спорядження для бою; порожньо, коли вимог немає.
static func ready_note(r: Dictionary) -> Control:
	var p := War.preparation(r, Game.bonuses.stats)
	if p.target <= 0:
		return null
	if p.ratio >= .999:
		return Ui.text("Спорядження готове", 19, Tone.MINT)
	return Ui.text("Підготовка %d%%, твоя шкода %d%%. Потрібні атака або мана й захист від +%s." % [int(p.ratio * 100), int(p.factor * 100), Say.tenth(p.target)], 19, Tone.PEACH)


static func fight(what: String, path := "") -> void:
	if Game.world.start(what, path):
		Screens.go("colosseum")


func lead() -> Array:
	return []


## Смужка небезпеки з відсотком.
static func threat(words: String, level: int, picture := "") -> Control:
	var tone := Tone.PEACH if level >= 75 else Tone.GOLD if level >= 40 else Tone.MINT
	var name_ := Ui.say(words, 13, Color.WHITE, false, false)
	name_.size_flags_horizontal = SIZE_SHRINK_BEGIN
	var n := Ui.say("%d%%" % level, 14, tone, true, false)
	n.size_flags_horizontal = SIZE_SHRINK_END
	var kids: Array = [name_, Meter.new(level / 100.0, [tone, tone, tone], 13), n]
	if picture:
		kids.push_front(Ui.icon(picture, Ui.dp(24)))
	return Ui.row(kids, 12)


func place() -> void:
	var w := Game.world.w
	var r := War.row("regions", _key)
	var danger := Realm.danger(w, _key)
	var back := Ui.button("‹  До карти", close, "", &"Tab")
	back.size_flags_horizontal = SIZE_SHRINK_BEGIN
	back.custom_minimum_size = Vector2(Ui.dp(112), Ui.dp(46))
	back.add_theme_color_override("font_color", Tone.GOLD)
	var space := Control.new()
	space.custom_minimum_size.y = Ui.dp(24)
	var left := [back, space, Ui.panel(Ui.column([Ui.say(r.title, 22, LIGHT[_key], true), Ui.say(r.text, 13, Tone.LILAC), threat("Небезпека", danger)], 9), &"Purse")]
	if Game.air.omen not in [Climate.Omen.NONE, Climate.Omen.FAIR, Climate.Omen.CARAVAN]:
		var o: Dictionary = War.row("omens", Climate.Omen.keys()[Game.air.omen])
		left.append(Ui.say("%s · %s" % [o.title, o.effect], 13, Tone.GOLD))
	var right := []
	for l: Dictionary in War.table().lands:
		if l.region == _key and w.will.lands.has(l.key):
			var free: bool = w.will.lands[l.key] < Game.days.epoch
			right.append(Ui.panel(Ui.column([Ui.text(l.title, 22, Tone.GOLD), Ui.text(l.story, 18),
				Ui.off(Ui.button("Зібрати %s" % War.row("materials", l.material).title.to_lower() if free else "Зібрано, нові матеріали завтра", Game.world.will.bind("harvest", l.key), "gem_check"), not free)])))
	var here := Atlas.events().filter(func(e: Dictionary) -> bool: return War.region(e).key == _key)
	var rank := func(e: Dictionary) -> int: return 0 if e.danger >= 0 else 1 if e.type == "INVASION" else 2
	here.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return [rank.call(a), a.ends] < [rank.call(b), b.ends])
	for e: Dictionary in here:
		right.append(_event(e))
	if right.is_empty():
		right = [Ui.panel(Ui.column([Ui.say("Тут поки тихо", 15, Tone.GOLD, true), Ui.say("Коли з'явиться подія, над локацією засяє маяк.", 13, Tone.LILAC)], 4))]
	panes(left, right)


func _event(e: Dictionary) -> Control:
	var kids := []
	var go: Button
	if e.danger >= 0:
		var i := War.incident(e)
		kids = [_head("guild_crest", i.title, Tone.GOLD, e), Ui.text(i.story, 19), faces(i.enemies), Ui.text("Здоров'я ворогів +%d%%" % (e.danger * 4 / 10), 18, Tone.PEACH),
			Ui.text("Нагорода: %d золота, %s ×%d, уламки ×%d" % [Realm.patrol_gold(e), War.row("materials", i.material).title.to_lower(), 2 + e.danger / 25, Realm.patrol_shards(e)], 19, Tone.GOLD)]
		go = Ui.fight("Вийти в патруль", fight.bind(e.id), Tone.RAISED)
	elif e.type == "INVASION":
		var pack: Array = War.region(e).pack
		var loot := {}
		for k: String in pack:
			Loot.merge(loot, {Loot.from_role(k): 2})
		kids = [_head("face_berserk", "Нашестя монстрів", Tone.PEACH, e), faces(pack), Ui.label("Здобич за перемогу", 18, Tone.DIM), WorkshopWindow.bag_line(loot)]
		go = Ui.fight("Відбити нашестя", fight.bind(e.id), Tone.WINE)
	elif War.is_depths(e):
		kids = [_head("rift_crypt", "Глибини підземель", Tone.LILAC, e), Ui.text("Три маршрути, два бої, загадка й одна кімната.", 19), ready_note(e)]
		go = Ui.fight("Обрати маршрут", func() -> void: open(DepthsGate.new(e.id)))
	else:
		var d := War.row("rifts", e.type)
		var title: String = "Сховище відлунь" if War.is_vault(e) else "Розлом · " + d.label
		var waves := 2 if e.type == "DUNGEON" else 1
		kids = [_head("rift_crypt" if War.boss(e) or e.type == "ELITE" else "rift_forest", title, Tone.GOLD if d.boss else Tone.LILAC, e),
			Ui.text("За порталом · %s%s" % [GATES[e.type], " · %d хвилі" % waves if waves > 1 else ""], 19), ready_note(e)]
		if War.is_vault(e):
			kids.append(Ui.text("Додатково 3 уламки й по 2 матеріали кожного виду.", 19, Tone.MINT))
		go = Ui.fight("Увійти в розлом", fight.bind(e.id), Tone.WINE if d.boss else Tone.CORE)
	kids.append(go)
	return Ui.panel(Ui.column(kids.filter(func(k: Variant) -> bool: return k != null), 8))


static func _head(art: String, title: String, tone: Color, e: Dictionary) -> Control:
	var pic := Ui.icon(art, 66)
	if art.begins_with("rift"):
		pic.custom_minimum_size.x = 96
		pic.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
		pic.clip_contents = true
	return Ui.row([pic, Ui.column([Ui.say(title, 17, tone, true), Ui.say(tries(e), 12, Tone.LILAC)], 0)], 12)
