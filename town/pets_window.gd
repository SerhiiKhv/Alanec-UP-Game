class_name PetsWindow
extends LiveWindow
## Супутники героя.


func _init() -> void:
	super("Фамільяри")
	dress(Kind.ROOM)
	room = War.row("homes", Game.world.w.estate.homeTier).art


func build() -> Control:
	var world := Game.world
	var w := world.w
	var cards := []
	for p: Dictionary in War.table().pets:
		var owned := Realm.owns_pet(w, p.key)
		var rank := Realm.pet_rank(w, p.key)
		var pic := Ui.icon(HousePlace.pet_art(p.key), 150)
		pic.modulate = Color.WHITE if owned else Color(.35, .3, .45)
		var kids: Array = [Ui.text(p.title, 25, Tone.GOLD), Ui.text(p.kind, 18, Tone.DIM), Ui.text(p.benefit[rank - 1], 19)]
		if not owned:
			kids.append(Ui.text(p.condition, 19, Tone.PEACH))
		else:
			var n: int = w.estate.journeys.get(p.key, 0)
			kids.append(Ui.text("Зв'язок %d із 3%s" % [rank, ", експедиції %d із %d" % [n, 2 if rank == 1 else 5] if rank < 3 else ", найвищий рівень"], 18, Tone.LILAC))
			if w.estate.traveller == p.key:
				kids.append(Ui.text("В експедиції", 20, Tone.FROST))
			elif Realm.companion(w) == p.key:
				kids.append(Ui.text("Супроводжує в бою", 20, Tone.MINT))
			else:
				kids.append(Ui.button("Взяти із собою", world.choose_pet.bind(p.key)))
		cards.append(Ui.panel(Ui.row([pic, Ui.column(kids, 5)], 14), &"Raised" if owned and Realm.companion(w) == p.key else &""))
	return Ui.scroll(Ui.grid(2, cards))
