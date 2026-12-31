extends SceneTree
## godot --headless --path godot --script res://tests/rules.gd
## Рівні, речі, бонуси, образи, погода й файл прогресу мають збігатися зі старою версією гри.
## rules.json і sample_hero.txt створені її власним кодом; герой вигаданий.

var failed := 0
var checks := 0


func same(now: Variant, want: Variant, where: String) -> void:
	checks += 1
	var fine: bool = absf(now - want) < 1e-6 if want is float and (now is float or now is int) else now == want
	if not fine:
		failed += 1
		if failed <= 20:
			printerr("ПОМИЛКА: %s: є «%s», має бути «%s»" % [where, now, want])


func each(now: Array, want: Array, where: String) -> void:
	same(now.size(), float(want.size()), where + " (кількість)")
	for i in mini(now.size(), want.size()):
		same(now[i], want[i], "%s [%d]" % [where, i])


func _init() -> void:
	var ref: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://tests/rules.json"))
	for q: Array in ref.life:
		var p := Growth.life(q[0], q[1])
		each([p.raw_level, p.level, p.need, p.inside, p.rank, p.next_rank_level if p.next_rank_level else -1, p.exam_ready, p.exam_target], q.slice(2), "Розвиток %d/%d" % [q[0], q[1]])
	for q: Array in ref.fight:
		var p := Growth.fight(q[0])
		each([p.level, p.need, p.inside], q.slice(1), "Бойовий рівень %d" % q[0])
	for q: Array in ref.titles:
		same(Growth.title(q[0], q[1], q[2], q[3], q[4]), q[5], "Звання %s" % [q])
	models(ref.models)
	for q: Dictionary in ref.sets:
		outfit(q)
	operations(ref.ops)
	each(Look.all().map(func(l: Look) -> String: return l.key + l.title), ref.looks.map(func(l: Array) -> String: return l[0] + l[1]), "Образи")
	for q: Array in ref.sun:
		var c := Climate.new()
		c.set_hour(q[0])
		same(Climate.Sun.keys()[c.sun], q[1], "Сонце %.2f" % q[0])
		for v: Array in [[c.light, q[2]], [c.gold, q[3]], [c.violet, q[4]], [c.shadow, q[5]]]:
			checks += 1
			if absf(v[0] - v[1]) > 2e-4:
				same(v[0], v[1], "Світло %.2f" % q[0])
	for q: Array in ref.sky:
		var c := Climate.at(q[0].to_int(), q[1])
		var names := Climate.Weather.keys()
		each([names[c.sky], names[c.previous], c.season, "" if c.wonder == 0 else Climate.Wonder.keys()[c.wonder],
			"" if c.omen == 0 else Climate.Omen.keys()[c.omen], Climate.Omen.keys()[c.next_omen]], [q[2], q[3], q[5], q[6], q[7], q[8]], "Погода " + q[0])
	progress(ref.hero)
	print("Правила: %d порівнянь, помилок %d" % [checks, failed])
	quit(1 if failed else 0)


func models(all: Array) -> void:
	for q: Array in all:
		var i := Item.make(1, q[1], q[2], 87, q[0])
		i.upgrade = 3
		i.wear = 55
		var cost := i.upgrade_price()
		each([i.title(), i.family_label(), i.main_stat, i.second_stat, i.main, i.second, i.stat_text(), i.passive_text(), GearCatalog.art(i.variant, i.slot),
			Look.of(i).key, i.sell_price(), Item.SHARDS[i.tier], i.repair_price(), cost.x, cost.y], q.slice(3), "Річ %d/%d/%d" % [q[0], q[1], q[2]])
		var found := false
		for ext in [".webp", ".png"]:
			found = found or ResourceLoader.exists("res://art/%s/%s%s" % [i.art().get_slice("_", 0), i.art(), ext])
		same(found, true, "Малюнок " + i.art())


func outfit(q: Dictionary) -> void:
	var g := Gear.decode(q.gear)
	same(g.encode(), q.gear, "Сумка")
	var b := Bonuses.of(g.items, q.streak)
	each(b.stats, q.combat, "Бій " + q.gear)
	each([b.battle_xp, b.boss_xp, b.gold, b.luck, b.double_day, b.discount, b.care], q.nums, "Бонуси " + q.gear)
	each(b.seventh, q.flags, "Сім речей")
	each(Array(b.lines), q.lines, "Описи " + q.gear)
	var l := Look.active(g.items)
	same(l.key + l.title, q.look + q.lookTitle, "Образ " + q.gear)
	same(Armory.decode("", g).encode(), q.armory, "Палата")
	for k in 3:
		var d := Gear.decode(q.gear)
		d.apply_day(k, 1 if k == 0 else 0, b.care)
		same(d.encode(), q.day[k], "Знос за день %d" % k)


func operations(q: Dictionary) -> void:
	for row: Array in q.rows:
		var g := Gear.decode(q.gear)
		var note: String = g.equip(row[1], row[2]) if row[0] == "equip" else g.call(row[0], row[1])
		same(note, row[3][1], "%s %d: відповідь" % [row[0], row[1]])
		same(g.encode(), row[3][0], "%s %d: стан" % [row[0], row[1]])


func progress(hero: Dictionary) -> void:
	var text := FileAccess.get_file_as_string("res://tests/sample_hero.txt")
	var f := ProgressFile.decode(text)
	same(f.is_empty(), false, "Файл прогресу прочитано")
	same(ProgressFile.encode(f), text, "Файл прогресу записано без змін")
	same(ProgressFile.decode(text.replace("\ti\txp", "\ti\txq")).is_empty() or text == text.replace("i\txp\t", "i\txp\t9"), false, "Ціла копія")
	same(ProgressFile.decode(text.replace("i\txp\t", "i\txp\t9")).is_empty(), true, "Змінений файл відхилено")
	same(ProgressFile.decode(text.left(text.length() - 20)).is_empty(), true, "Обрізаний файл відхилено")
	same(ProgressFile.decode("").is_empty(), true, "Порожній файл відхилено")
	same(ProgressFile.decode(text.replace("\n", "\r\n")).is_empty(), false, "Файл після Windows")
	same(ProgressFile.decode(FileAccess.get_file_as_string("res://game/new_hero.txt")).is_empty(), false, "Новий герой")
	var g := Gear.decode(f.gear)
	var a := Armory.decode(f.armoryV1, g)
	same(a.encode(), f.armoryV1, "Палата без змін")
	var p := Growth.life(f.xp, f.examIdx)
	var b := Bonuses.of(g.items, f.streak)
	each([f.playerName, Growth.title(f.cStr, f.cEnd, f.cInt, f.cDisc, f.streak), p.level, p.rank, p.inside, p.need, Growth.fight(f.combatXp).level, g.gold, g.shards, g.items.size(), a.display(g.items).key],
		[hero.name, hero.title, hero.level, hero.rank, hero.xpIn, hero.xpNeed, hero.combatLevel, hero.gold, hero.shards, hero["items"], hero.look], "Герой")
	each(b.stats, hero.combat, "Герой: характеристики")
