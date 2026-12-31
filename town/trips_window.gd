class_name TripsWindow
extends LiveWindow
## Експедиції супутників і духа.

var _pet := ""


func _init() -> void:
	super("Експедиції")
	dress(Kind.ROOM)
	room = War.row("homes", Game.world.w.estate.homeTier).art
	_pet = Game.world.w.estate.chosen


func build() -> Control:
	var world := Game.world
	var w := world.w
	var e: Dictionary = w.estate
	var left := []
	if e.traveller:
		var p := War.row("pets", e.traveller)
		var r := War.row("routes", e.route)
		var end := Realm.trip_end(w)
		var pic := Ui.icon(HousePlace.pet_art(p.key), 190)
		pic.size_flags_horizontal = SIZE_SHRINK_CENTER
		var kids: Array = [pic, Ui.text("%s, %s" % [p.title, r.title], 23, Tone.GOLD), Countdown.new(e.start, end, redraw)]
		if Game.now_ms() >= end:
			kids.append(Ui.button("Забрати знахідки", world.collect_trip, "gem_check"))
		left.append(Ui.panel(Ui.column(kids)))
		left.append(Ui.text("Поки супутник у дорозі, його бонус не діє в нових боях.", 18, Tone.DIM))
	else:
		if not Realm.owns_pet(w, _pet):
			_pet = "LUNA"
		var faces := []
		for p: Dictionary in War.table().pets:
			if Realm.owns_pet(w, p.key):
				faces.append(Ui.entry(Ui.icon(HousePlace.pet_art(p.key), 64), p.title, "Супроводжує в бою" if Realm.companion(w) == p.key else p.kind, func() -> void:
					_pet = p.key
					redraw(), Tone.DIM, &"Raised" if p.key == _pet else &"Tab"))
		left = [Ui.heading("gem_hero", "Кого відправити")] + faces
	var right := []
	for r: Dictionary in War.table().routes:
		var found := Realm.pieces(r).filter(func(i: int) -> bool: return e.relics.has(i)).size()
		var shards: int = r.hours / 12 + (5 if found == 2 else 0)
		var kids: Array = [Ui.text(r.title, 23, Tone.GOLD), Ui.text("Колекція «%s», %d із 3" % [r.set, found], 18, Tone.LILAC),
			Ui.text("%s ×%d%s" % [War.row("materials", r.material).title, r.prize + (Realm.pet_rank(w, _pet) if not e.traveller else 1) - 1, ", уламки ×%d" % shards if shards else ""], 19)]
		if found < 3:
			var next: int = Realm.pieces(r).filter(func(i: int) -> bool: return not e.relics.has(i))[0]
			kids.append(Ui.text("Знахідка: " + War.table().keepsakes[next], 18, Tone.MINT))
		if not e.traveller:
			kids.append(Ui.button("Відправити на %d год" % r.hours, func() -> void: world.dispatch(_pet, r.key), "gem_compass"))
		right.append(Ui.panel(Ui.row([Ui.icon(TrophiesWindow.art(r.first + mini(found, 2)), 100), Ui.column(kids, 5)], 14)))
	right.append(Ui.button("Експедиція духа", func() -> void: open(WillWindow.new()), "gem_spark", &"Tab"))
	return panes(left, right, .62)
