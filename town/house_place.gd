class_name HousePlace
extends Scenery
## Маєток героя: супутник, трофей над каміном, експедиції, покращення будинку.


func _init() -> void:
	super("Маєток", "home_" + String(_home().key).to_lower())
	again = []


static func _home() -> Dictionary:
	return War.row("homes", Game.world.w.estate.homeTier)


func lead() -> Array:
	return [Ui.marker("‹  %s · %d" % [_home().title, War.order("homes", Game.world.w.estate.homeTier) + 1], close)]


func extras() -> Array:
	var i := War.order("homes", Game.world.w.estate.homeTier)
	return [Ui.marker("Покращити", _renovate.bind(War.table().homes[i + 1]), "ic_upgrade")] if i + 1 < War.table().homes.size() else []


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
	plate("pets", func() -> void: open(PetsWindow.new()), Color.TRANSPARENT, [], "Фамільяри · " + War.row("pets", pet).title if pet else "")
	var trip: Variant = w.estate.traveller
	var back := Realm.trip_end(w) if trip else 0
	var home: bool = trip and Game.now_ms() >= back
	plate("trips", func() -> void: open(TripsWindow.new()), Tone.MINT if home else Tone.GOLD, [], "" if not trip else "Забрати · " + War.row("pets", trip).title if home else Dates.left(back - Game.now_ms()))


static func pet_art(key: String) -> String:
	return "pet_" + {"LUNA": "0", "FOX": "1", "DRAKE": "2", "OWL": "3"}[key]


func _renovate(next: Dictionary) -> void:
	var left: int = Game.gear.gold - next.price
	var w := GameWindow.new("Рівень %d · %s" % [War.order("homes", next.key) + 1, next.title])
	w.dress(Kind.ALERT, Ui.dp(520))
	w.body.add_child(Ui.column([Ui.picture(next.art, 260), Ui.text("Після оплати залишиться %d золота." % left if left >= 0 else "Бракує %d золота." % -left, 21, Tone.LILAC if left >= 0 else Tone.PEACH),
		Ui.answers([Ui.button("Назад", w.close, "", &"Quiet"), Ui.fight("Покращити за %d" % next.price, func() -> void:
			w.close()
			Game.world.renovate(), Tone.CORE, "gem_coin", left >= 0)])], 14))
	open(w)
