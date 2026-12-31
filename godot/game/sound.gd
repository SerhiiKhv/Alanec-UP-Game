extends Node
## Музика, оточення й короткі звуки. Гучність зберігається окремо від прогресу.

const FILE := "user://sound.cfg"
const BUSES := {"Music": ["Музика", 32], "Ambience": ["Оточення", 42], "Battle": ["Бій", 55], "UI": ["Інтерфейс", 50]}
## Скільки секунд тиші після мелодії.
const REST := {"home": 16.0, "city": 11.0, "trail": 14.0, "fight": 2.5, "story": 9.0}

var _level := {}
var _score := ""
var _pause := 0.0
var _music := AudioStreamPlayer.new()
var _fading: AudioStreamPlayer
var _air := {}
var _want := {}
var _effects := AudioStreamPlayer.new()


func _ready() -> void:
	process_mode = PROCESS_MODE_ALWAYS
	var cfg := ConfigFile.new()
	cfg.load(FILE)
	for b: String in BUSES:
		_level[b] = clampi(cfg.get_value("level", b, BUSES[b][1]), 0, 100)
		_tune(b)
	_music.bus = &"Music"
	add_child(_music)
	_music.finished.connect(func() -> void: _pause = REST.get(_score, 10.0))
	_effects.bus = &"UI"
	_effects.stream = AudioStreamPolyphonic.new()
	add_child(_effects)
	_effects.play()


func level(bus: String) -> int:
	return _level[bus]


func set_level(bus: String, value: int, keep: bool) -> void:
	_level[bus] = clampi(value, 0, 100)
	_tune(bus)
	if keep:
		var cfg := ConfigFile.new()
		for b: String in _level:
			cfg.set_value("level", b, _level[b])
		cfg.save(FILE)


func _tune(bus: String) -> void:
	var i := AudioServer.get_bus_index(bus)
	AudioServer.set_bus_mute(i, _level[bus] == 0)
	AudioServer.set_bus_volume_db(i, linear_to_db(_level[bus] / 100.0))


func play(name: String) -> void:
	if name:
		(_effects.get_stream_playback() as AudioStreamPlaybackPolyphonic).play_stream(load("res://audio/fx_%s.ogg" % name))


func score(name: String) -> void:
	if name == _score:
		return
	_score = name
	if _music.playing:
		if _fading:
			_fading.queue_free()
		_fading = AudioStreamPlayer.new()
		_fading.bus = &"Music"
		_fading.stream = _music.stream
		add_child(_fading)
		_fading.play(_music.get_playback_position())
		_music.stop()
	_pause = .6


## Шари оточення: назва без «air_» та гучність 0..1.
func around(layers: Dictionary) -> void:
	_want = layers
	for name: String in layers:
		if not _air.has(name):
			var p := AudioStreamPlayer.new()
			p.bus = &"Ambience"
			p.stream = load("res://audio/air_%s.ogg" % name)
			(p.stream as AudioStreamOggVorbis).loop = true
			p.volume_linear = 0
			add_child(p)
			p.play()
			_air[name] = p


## Тераса: вітер, птахи чи нічні цвіркуни, а дощ і гроза гучнішають разом із погодою.
func terrace(c: Climate) -> void:
	var place := "night" if c.sun == Climate.Sun.NIGHT or c.sun == Climate.Sun.EVENING \
		else "morning" if c.sun == Climate.Sun.DAWN or c.sun == Climate.Sun.MORNING else "wind"
	var storm := c.weight(Climate.Weather.THUNDER)
	var wet := c.weight(Climate.Weather.RAIN) + storm
	var wind := .68 * c.weight(Climate.Weather.SNOW) + .39 * c.weight(Climate.Weather.CLOUDS) + .22 * c.weight(Climate.Weather.FOG)
	var all := {place: 1 - .74 * wet - wind}
	if wind > 0:
		all["wind"] = all.get("wind", 0.0) + wind
	if wet > 0:
		all["rain"] = .86 * wet - .5 * storm
	if storm > 0:
		all["thunder"] = .72 * storm
	for k: String in all:
		all[k] *= .25
	around(all)


func _process(dt: float) -> void:
	if _pause > 0:
		_pause -= dt
		if _pause <= 0 and _score:
			_music.stream = load("res://audio/score_%s.ogg" % _score)
			_music.volume_linear = .81
			_music.play()
	if _fading:
		_fading.volume_linear = move_toward(_fading.volume_linear, 0, dt * .7)
		if _fading.volume_linear == 0:
			_fading.queue_free()
			_fading = null
	for name: String in _air.keys():
		var p: AudioStreamPlayer = _air[name]
		p.volume_linear = move_toward(p.volume_linear, _want.get(name, 0.0), dt * .5)
		if p.volume_linear == 0 and _want.get(name, 0.0) == 0:
			p.queue_free()
			_air.erase(name)


func _notification(what: int) -> void:
	if what == NOTIFICATION_APPLICATION_PAUSED:
		AudioServer.set_bus_mute(0, true)
	elif what == NOTIFICATION_APPLICATION_RESUMED:
		AudioServer.set_bus_mute(0, false)
