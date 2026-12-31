class_name Capital
extends Scenery
## Столиця: усі місця міста на панорамі.


func _init() -> void:
	super("Столиця", "wide_capital", true)
	again = []


## Вікно міського місця за його ключем.
static func door(key: String) -> GameWindow:
	match key:
		"market":
			return MarketPlace.new()
		"guild":
			return GuildPlace.new()
		"home":
			return HousePlace.new()
	return District.new(key)


## Що чекає на гравця в місці; порожньо, коли нічого.
static func waiting(key: String) -> String:
	var world := Game.world
	var w := world.w
	var s: Dictionary = w.district
	var now := Game.now_ms()
	match key:
		"guild":
			return "gem_trophy" if w.guild.mail.values().any(func(n: int) -> bool: return n > 0) else "gem_scroll" if Story.can_talk(world.people(), "LIA") else ""
		"garden":
			return "gem_check" if Realm.ripe(w, now) > 0 else ""
		"home":
			return "gem_compass" if (w.estate.traveller and now >= Realm.trip_end(w)) or (w.will.has("trip") and now >= w.will.trip.start + 4 * Realm.HOUR) else ""
		"tavern":
			return "gem_coin" if s.done and s.job and s.jobDay == Game.today() else ""
		"library":
			return "" if Story.finished(world.story()) else "gem_book"
	return ""


func extras() -> Array:
	return [Ui.button("Зустрічі на площі", func() -> void: open(GuestsWindow.new()), "gem_hero", &"Tab"), wallet()]


func place() -> void:
	for s: Dictionary in Story.table().sites:
		var closed: bool = s.key in ["dark", "palace"]
		var sign_ := waiting(s.key)
		tag(s.key).spot(s.x, s.y, s.title, func() -> void: open(door(s.key)), Tone.DIM if closed else Tone.GOLD, [[sign_, Tone.MINT]] if sign_ else [])
