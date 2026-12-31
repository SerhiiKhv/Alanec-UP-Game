class_name TrophiesWindow
extends LiveWindow
## Зала трофеїв і колекції.


func _init() -> void:
	super("Зала трофеїв")
	dress(Kind.ROOM)
	room = War.row("homes", Game.world.w.estate.homeTier).art


static func art(i: int) -> String:
	return "guild_crest" if i == Realm.CREST else "keepsake_%d" % i


func build() -> Control:
	var w := Game.world.w
	var list: Array = [Ui.heading("gem_trophy", "Трофеї", "%d / 7" % range(7).filter(func(i: int) -> bool: return Realm.has_trophy(w, i)).size()), _shelf(range(7)), Ui.heading("guild_crest", "Гільдія"), _shelf([Realm.CREST])]
	for r: Dictionary in War.table().routes:
		var all := Realm.pieces(r)
		list.append(Ui.heading("gem_compass", r.set, "%d / 3" % all.filter(func(i: int) -> bool: return w.estate.relics.has(i)).size()))
		list.append(_shelf(all))
	list.append(Ui.button("Особисті трофеї", func() -> void: open(GoalsWindow.new(2)), "gem_trophy", &"Tab"))
	return Ui.scroll(Ui.column(list))


func _shelf(ids: Array) -> Control:
	var w := Game.world.w
	var flow := HFlowContainer.new()
	for i: int in ids:
		var own := Realm.has_trophy(w, i)
		var b := Button.new()
		b.theme_type_variation = &"Raised" if w.estate.display == i else &"Tab"
		b.custom_minimum_size = Vector2(168, 176)
		b.mouse_filter = MOUSE_FILTER_PASS
		var pic := Ui.icon(art(i), 104)
		pic.modulate = Color.WHITE if own else Color(.3, .26, .4)
		pic.position = Vector2(32, 8)
		pic.size = Vector2(104, 104)
		b.add_child(pic)
		var words := Ui.text(War.table().keepsakes[i], 17, Tone.GOLD if own else Tone.DIM)
		words.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		words.position = Vector2(8, 116)
		words.size = Vector2(152, 52)
		words.mouse_filter = MOUSE_FILTER_IGNORE
		b.add_child(words)
		b.pressed.connect(_detail.bind(i, own))
		flow.add_child(b)
	return flow


func _detail(i: int, own: bool) -> void:
	var w := Game.world.w
	var name_: String = War.table().keepsakes[i]
	if not own:
		var how: String = "Виконай контракт гільдії рангу S" if i == Realm.CREST else War.table().trophies[i] if i < 7 else ""
		for r: Dictionary in War.table().routes:
			if Realm.pieces(r).has(i):
				how = "Експедиція «%s»" % r.title
		GameWindow.tell(get_parent(), name_, how)
		return
	var on: bool = w.estate.display == i
	GameWindow.ask(get_parent(), name_, "Стоїть над каміном і на терасі." if on else "Виставити над каміном у маєтку й на терасі?", "Прибрати" if on else "Виставити", func() -> void: Game.world.exhibit(-1 if on else i))
