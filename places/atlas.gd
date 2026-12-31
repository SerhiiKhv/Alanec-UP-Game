class_name Atlas
extends Scenery
## Карта світу: п'ять локацій із подіями та шлях у Далекі землі.


func _init() -> void:
	super("Локації", "atlas", true)
	tab = 2
	again = []


## Події, у які можна ввійти зараз.
static func events() -> Array:
	var now := Game.now_ms()
	return Realm.events(Game.world.w).filter(func(r: Dictionary) -> bool: return r.born <= now and r.ends > now and r.tries > 0)


func lead() -> Array:
	return [Ui.map_title("Локації", "Бойовий рівень %d" % Game.fight.level)]


func extras() -> Array:
	return [Ui.will()]


func place() -> void:
	var all := events()
	var lands: Dictionary = Game.world.w.will.lands
	for r: Dictionary in War.table().regions:
		var here := all.filter(func(e: Dictionary) -> bool: return War.region(e).key == r.key)
		var marks := []
		if War.table().lands.any(func(l: Dictionary) -> bool: return l.region == r.key and lands.has(l.key) and lands[l.key] < Game.days.epoch):
			marks.append(["will_flame", Tone.MINT])
		if here.any(func(e: Dictionary) -> bool: return e.type != "INVASION" and e.danger < 0):
			marks.append(["exam_gate_c", Tone.DIM])
		if here.any(func(e: Dictionary) -> bool: return e.type == "INVASION"):
			marks.append(["face_berserk", Tone.PEACH])
		if here.any(func(e: Dictionary) -> bool: return e.danger >= 0):
			marks.append(["guild_crest", Tone.GOLD])
		plate(r.key, func() -> void: open(RegionPlace.new(r.key)), marks[-1][1] if marks else Color.TRANSPARENT, marks)
		view.sign_of(r.key).count = here.size()
	if Game.air.omen != Climate.Omen.NONE:
		var o: Dictionary = War.row("omens", Climate.Omen.keys()[Game.air.omen])
		plate("omen", func() -> void: GameWindow.tell(get_parent(), o.title, o.effect), Color.TRANSPARENT, [], o.title)
	plate("far", func() -> void: open(FarLands.new()))
