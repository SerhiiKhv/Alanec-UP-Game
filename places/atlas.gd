class_name Atlas
extends Scenery
## Карта світу: п'ять локацій із подіями та шлях у Далекі землі.

const SPOTS := {"WOOD": Vector2(.18, .44), "CAVE": Vector2(.852, .45), "MIRE": Vector2(.17, .88), "RUINS": Vector2(.847, .875), "KEEP": Vector2(.51, .335)}


func _init() -> void:
	super("Локації", "wide_atlas0", true)
	again = []


## Події, у які можна ввійти зараз.
static func events() -> Array:
	var now := Game.now_ms()
	return Realm.events(Game.world.w).filter(func(r: Dictionary) -> bool: return r.born <= now and r.ends > now and r.tries > 0)


func extras() -> Array:
	return [Ui.button("Воля · %d" % Realm.will_balance(Game.world.w), func() -> void: open(WillWindow.new()), "gem_spark", &"Tab"),
		Ui.button("Кодекс", func() -> void: open(CodexWindow.new()), "gem_book", &"Tab")]


func place() -> void:
	var all := events()
	var lands: Dictionary = Game.world.w.will.lands
	for r: Dictionary in War.table().regions:
		var here := all.filter(func(e: Dictionary) -> bool: return War.region(e).key == r.key)
		var marks := []
		if War.table().lands.any(func(l: Dictionary) -> bool: return l.region == r.key and lands.has(l.key) and lands[l.key] < Game.days.epoch):
			marks.append(["gem_spark", Tone.MINT])
		if here.any(func(e: Dictionary) -> bool: return e.type != "INVASION" and e.danger < 0):
			marks.append(["exam_gate_c", Tone.LILAC])
		if here.any(func(e: Dictionary) -> bool: return e.type == "INVASION"):
			marks.append(["face_berserk", Tone.PEACH])
		if here.any(func(e: Dictionary) -> bool: return e.danger >= 0):
			marks.append(["guild_crest", Tone.GOLD])
		var at: Vector2 = SPOTS[r.key]
		tag(r.key).spot(at.x, at.y, r.short, func() -> void: open(RegionPlace.new(r.key)), Tone.GOLD if here else Tone.LILAC, marks)
	if Game.air.omen != Climate.Omen.NONE:
		var o: Dictionary = War.row("omens", Climate.Omen.keys()[Game.air.omen])
		tag("omen", false).spot(.5, .7, o.title, func() -> void: GameWindow.tell(get_parent(), o.title, o.story + "\n\n" + o.effect), Tone.FROST, [], "gem_eye")
	tag("far").spot(.5, .95, "Далекі землі", func() -> void: open(FarLands.new()), Tone.GOLD, [], "gem_compass")
