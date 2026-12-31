class_name FarLands
extends Scenery
## Далекі землі: вежа, крижаний перевал, попеляста кузня.


func _init() -> void:
	super("Далекі землі", "far_lands", true)
	again = []


func lead() -> Array:
	return [Ui.map_title("Далекі землі", "Бойовий рівень %d" % Game.fight.level)]


func place() -> void:
	var w := Game.world.w
	for t: Dictionary in War.table().trails:
		var on := Realm.trail_open(w, t.key)
		var words: String = str(w.estate.cleared.get("TOWER", 0) + 1) if t.key == "TOWER" else "" if on else t.title + " · закрито"
		plate(t.key, func() -> void: open(TrailPlace.new(t.key)), Tone.GOLD if on else Tone.DIM, [], words)
	plate("back", close)
