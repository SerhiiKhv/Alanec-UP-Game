class_name HousePlace
extends Scenery
## Маєток героя: супутник, трофей над каміном, експедиції, покращення будинку.


func _init() -> void:
	super("Маєток", _home().art)
	again = []


static func _home() -> Dictionary:
	return War.row("homes", Game.world.w.estate.homeTier)


func extras() -> Array:
	var i := War.order("homes", Game.world.w.estate.homeTier)
	var out: Array = [Ui.label("%s, рівень %d" % [_home().title, i + 1], 21, Tone.IVORY)]
	if i + 1 < War.table().homes.size():
		out.append(Ui.button("Покращити", _renovate.bind(War.table().homes[i + 1]), "gem_castle"))
	return out


func place() -> void:
	var w := Game.world.w
	place_key = _home().art
	picture.texture = Ui.tex(Places.art(place_key))
	curio(Story.table().curios.home)
	if w.estate.display != null:
		var side := size.y * .19
		var t := Ui.icon(TrophiesWindow.art(w.estate.display), side)
		t.position = on_art(.5, [.308, .267, .295, .33][War.order("homes", w.estate.homeTier)]) - Vector2.ONE * side / 2
		t.size = Vector2.ONE * side
		_spots.add_child(t)
	var pet: Variant = Realm.companion(w)
	if pet:
		var p := Pet.new(pet_art(pet))
		p.size = Vector2.ONE * size.y * .3
		p.position = Vector2(size.x / 2 - p.size.x / 2, size.y * .64)
		_spots.add_child(p)
	tag("armory").spot(.08, .52, "Збройна палата", func() -> void:
		var bag := BagWindow.new()
		open(bag)
		bag.show_tab(1), Tone.GOLD, [], "pin_armor")
	tag("trophies").spot(.92, .52, "Трофеї", func() -> void: open(TrophiesWindow.new()), Tone.GOLD, [], "gem_trophy")
	tag("pets", false).spot(.12, .94, "Супутники" + (": " + War.row("pets", pet).title if pet else ""), func() -> void: open(PetsWindow.new()))
	var trip: Variant = w.estate.traveller
	var back := Realm.trip_end(w) if trip else 0
	tag("trips", false).spot(.9, .94, "Експедиції" if not trip else "Забрати знахідки" if Game.now_ms() >= back else "Експедиція, ще " + Dates.left(back - Game.now_ms()), func() -> void: open(TripsWindow.new()),
		Tone.MINT if trip and Game.now_ms() >= back else Tone.GOLD, [], "gem_compass")


static func pet_art(key: String) -> String:
	return "pet_" + {"LUNA": "0", "FOX": "1", "DRAKE": "2", "OWL": "3"}[key]


func _renovate(next: Dictionary) -> void:
	var left: int = Game.gear.gold - next.price
	var w := GameWindow.new(next.title, 860, 480)
	w.body.add_child(Ui.column([Ui.picture(next.art, 260), Ui.text("Після оплати залишиться %d золота." % left if left >= 0 else "Бракує %d золота." % -left, 21, Tone.LILAC if left >= 0 else Tone.PEACH),
		Ui.off(Ui.button("Покращити за %d золота" % next.price, func() -> void:
			w.close()
			Game.world.renovate(), "gem_coin"), left < 0)]))
	open(w)


## Супутник дихає й погойдується.
class Pet:
	extends TextureRect
	var _t := randf() * 6


	func _init(art: String) -> void:
		texture = Ui.tex(art)
		expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		mouse_filter = MOUSE_FILTER_IGNORE


	func _process(dt: float) -> void:
		_t += dt
		pivot_offset = Vector2(size.x / 2, size.y)
		scale = Vector2(1 - .008 * sin(_t * 1.9), 1 + .016 * sin(_t * 1.9))
