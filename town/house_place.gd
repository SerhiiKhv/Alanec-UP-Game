class_name HousePlace
extends Scenery
## Маєток героя: супутник, трофей над каміном, експедиції, покращення будинку.


func _init() -> void:
	super("Маєток", "home_" + String(_home().key).to_lower())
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
	show_scene("home_" + String(_home().key).to_lower())
	var trophy: TextureRect = view.get_node(^"Trophy")
	trophy.visible = w.estate.display != null
	if trophy.visible:
		trophy.texture = Ui.tex(TrophiesWindow.art(w.estate.display))
	var pet: Variant = Realm.companion(w)
	view.get_node(^"Pet").visible = pet != null
	if pet:
		(view.get_node(^"Pet/Body/Picture") as TextureRect).texture = Ui.tex(pet_art(pet))
	plate("armory", func() -> void:
		var bag := BagWindow.new()
		open(bag)
		bag.show_tab(1))
	plate("trophies", func() -> void: open(TrophiesWindow.new()))
	plate("pets", func() -> void: open(PetsWindow.new()), Color.TRANSPARENT, [], "Супутники: " + War.row("pets", pet).title if pet else "")
	var trip: Variant = w.estate.traveller
	var back := Realm.trip_end(w) if trip else 0
	var home: bool = trip and Game.now_ms() >= back
	plate("trips", func() -> void: open(TripsWindow.new()), Tone.MINT if home else Tone.GOLD, [], "" if not trip else "Забрати знахідки" if home else "Експедиція, ще " + Dates.left(back - Game.now_ms()))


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
