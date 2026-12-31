class_name RegionPlace
extends Scenery
## Одна локація: небезпека, розломи, нашестя, патруль, відкриті таємниці.

const GATES := {"NORMAL": "Ліс забутих душ", "ELITE": "Проклята крипта", "RARE": "Святилище зірок", "BOSS": "Тронний зал безодні", "ANOMALY": "Ворота порожнечі",
	"WORLD": "Цитадель вартового", "DUNGEON": "Загублене святилище"}

var _key := ""


func _init(key: String) -> void:
	var r := War.row("regions", key)
	super(r.title, "region_" + key.to_lower(), true)
	_key = key
	again = [key]


static func tries(r: Dictionary) -> String:
	return "Рівень %d, спроб %d із 3, ще %s" % [r.lv, r.tries, Dates.left(r.ends - Game.now_ms())]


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


func place() -> void:
	var w := Game.world.w
	var r := War.row("regions", _key)
	var danger := Realm.danger(w, _key)
	var left := [Ui.text(r.text, 20), Ui.fact("gem_warning", "Небезпека", "%d%%" % danger, Tone.PEACH), Meter.new(danger / 100.0, Tone.BATTLE_XP, 14),
		Ui.text("Зростає на 5 пунктів за 12 годин. Патруль знижує її на 50, перемога в розломі чи нашесті на 20.", 17, Tone.DIM)]
	if Game.air.omen not in [Climate.Omen.NONE, Climate.Omen.FAIR, Climate.Omen.CARAVAN]:
		var o: Dictionary = War.row("omens", Climate.Omen.keys()[Game.air.omen])
		left.append(Ui.text("%s: %s" % [o.title, o.effect], 18, Tone.GOLD))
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
		right = [Ui.text("Тут поки тихо", 24, Tone.GOLD), Ui.text("Коли з'явиться подія, над локацією засяє маяк.", 20, Tone.LILAC)]
	sheets(left, right, .62)


func _event(e: Dictionary) -> Control:
	var kids := []
	var go: Button
	if e.danger >= 0:
		var i := War.incident(e)
		kids = [_head("guild_crest", i.title, Tone.GOLD, e), Ui.text(i.story, 19), faces(i.enemies), Ui.text("Здоров'я ворогів +%d%%" % (e.danger * 4 / 10), 18, Tone.PEACH),
			Ui.text("Нагорода: %d золота, %s ×%d, уламки ×%d" % [Realm.patrol_gold(e), War.row("materials", i.material).title.to_lower(), 2 + e.danger / 25, Realm.patrol_shards(e)], 19, Tone.GOLD)]
		go = Ui.button("Вийти в патруль", fight.bind(e.id), "gem_swords")
	elif e.type == "INVASION":
		var pack: Array = War.region(e).pack
		var loot := {}
		for k: String in pack:
			Loot.merge(loot, {Loot.from_role(k): 2})
		kids = [_head("face_berserk", "Нашестя монстрів", Tone.PEACH, e), faces(pack), Ui.label("Здобич за перемогу", 18, Tone.DIM), WorkshopWindow.bag_line(loot)]
		go = Ui.button("Відбити нашестя", fight.bind(e.id), "gem_swords")
	elif War.is_depths(e):
		kids = [_head("rift_crypt", "Глибини підземель", Tone.LILAC, e), Ui.text("Три маршрути, два бої, загадка й одна кімната.", 19), ready_note(e)]
		go = Ui.button("Обрати маршрут", func() -> void: open(DepthsGate.new(e.id)), "gem_compass")
	else:
		var d := War.row("rifts", e.type)
		var title: String = "Сховище відлунь" if War.is_vault(e) else "Розлом: " + d.label.to_lower()
		var waves := 2 if e.type == "DUNGEON" else 1
		kids = [_head("rift_crypt" if War.boss(e) or e.type == "ELITE" else "rift_forest", title, Tone.GOLD if d.boss else Tone.LILAC, e),
			Ui.text("За порталом: %s%s" % [GATES[e.type], ", %d хвилі" % waves if waves > 1 else ""], 19), ready_note(e)]
		if War.is_vault(e):
			kids.append(Ui.text("Додатково 3 уламки й по 2 матеріали кожного виду.", 19, Tone.MINT))
		go = Ui.button("Увійти в розлом", fight.bind(e.id), "gem_swords")
	kids.append(go)
	return Ui.panel(Ui.column(kids.filter(func(k: Variant) -> bool: return k != null), 8))


static func _head(art: String, title: String, tone: Color, e: Dictionary) -> Control:
	var pic := Ui.icon(art, 66)
	if art.begins_with("rift"):
		pic.custom_minimum_size.x = 96
		pic.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
		pic.clip_contents = true
	return Ui.row([pic, Ui.column([Ui.text(title, 23, tone), Ui.label(tries(e), 18, Tone.DIM)], 0)], 12)
