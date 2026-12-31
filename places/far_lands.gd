class_name FarLands
extends Scenery
## Далекі землі: вежа, крижаний перевал, попеляста кузня.

const SPOTS := {"TOWER": Vector2(.509, .58), "ICE": Vector2(.175, .517), "FIRE": Vector2(.849, .534)}


func _init() -> void:
	super("Далекі землі", "wide_atlas1", true)
	again = []


func place() -> void:
	var w := Game.world.w
	for t: Dictionary in War.table().trails:
		var on := Realm.trail_open(w, t.key)
		var words: String = "Вежа, поверх %d" % (w.estate.cleared.get("TOWER", 0) + 1) if t.key == "TOWER" else t.title if on else t.title + ", закрито"
		tag(t.key, false).spot(SPOTS[t.key].x, SPOTS[t.key].y, words, func() -> void: open(TrailPlace.new(t.key)), Tone.GOLD if on else Tone.DIM)
	tag("back").spot(.5, .95, "До локацій", close, Tone.GOLD, [], "gem_back")
