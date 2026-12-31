class_name Climate
extends RefCounted
## Час доби, погода й світові події за годинником телефону.

enum Sun { DAWN, MORNING, DAY, DUSK, EVENING, NIGHT }
enum Weather { CLEAR, RAIN, SNOW, FOG, THUNDER, CLOUDS }
enum Wonder { NONE, METEORS, RAINBOW, DRAGON }
enum Omen { NONE, STARS, BLOOD, CARAVAN, STORM, MIST, FAIR }

const SUN_NAMES := ["Світанок", "Ранок", "День", "Захід сонця", "Вечір", "Ніч"]
const SUN_HOURS := [6.25, 7.75, 13.0, 18.25, 19.75, 23.0]
const SKY_NAMES := ["Ясно", "Дощ", "Сніг", "Туман", "Гроза", "Хмарно"]
const HOUR := 3600000
const CYCLE := 96 * HOUR
const FIRST_WINDOW := 1798243200000

var sun := Sun.DAY
## Яскравість дня 0..1, золото сходу й заходу, бузок сутінків, зсув тіні.
var light := 1.0
var gold := 0.0
var violet := 0.0
var shadow := 0.0
var sky := Weather.CLEAR
var previous := Weather.CLEAR
var blend := 1.0
## 0 зима, 1 весна, 2 літо, 3 осінь.
var season := 0
var wonder := Wonder.NONE
var omen := Omen.NONE
var next_omen := Omen.NONE


static func now() -> Climate:
	return at(int(Time.get_unix_time_from_system() * 1000), int(Time.get_time_zone_from_system().bias) * 60)


## ms: мить UTC у мілісекундах; zone: зсув місцевого часу в секундах.
static func at(ms: int, zone: int) -> Climate:
	var c := Climate.new()
	var local := floori(ms / 1000.0) + zone
	c.set_hour(posmod(local, 86400) / 3600.0)
	c._events(ms)
	c.season = Time.get_datetime_dict_from_unix_time(local).month % 12 / 3
	c.sky = _forecast(local, c.season, c.omen)
	c.previous = c.sky
	var passed := mini(posmod(local, 3600), posmod(ms, HOUR) / 1000)
	if passed < 180:
		var before := Climate.new()
		before._events(ms - (passed + 1) * 1000)
		var t := floori((ms - (passed + 1) * 1000) / 1000.0) + zone
		c.previous = _forecast(t, Time.get_datetime_dict_from_unix_time(t).month % 12 / 3, before.omen)
		if c.previous != c.sky:
			c.blend = smoothstep(0, 1, passed / 180.0)
	c.wonder = c._visitor(ms)
	return c


func set_hour(hour: float) -> void:
	sun = Sun.NIGHT if hour < 5 or hour >= 21 else Sun.DAWN if hour < 7 else Sun.MORNING if hour < 9 \
		else Sun.DAY if hour < 17 else Sun.DUSK if hour < 19 else Sun.EVENING
	light = smoothstep(5, 8.5, hour) - smoothstep(17, 20.75, hour)
	gold = .8 * (smoothstep(5, 6.5, hour) - smoothstep(6.5, 9.5, hour)) + smoothstep(16, 18.25, hour) - smoothstep(18.25, 19.75, hour)
	violet = smoothstep(17.5, 19.5, hour) - smoothstep(19.5, 21, hour)
	shadow = -.09 + light * (.24 - .3 * smoothstep(7, 18, hour))


func weight(type: Weather) -> float:
	return (blend if sky == type else 0.0) + (1 - blend if previous == type else 0.0)


## Порив вітру для трави, плаща, диму й дощу.
func breeze(t: float) -> float:
	var gust := .54 + .23 * sin(.77 * t) + .16 * sin(1.83 * t + .6) + .07 * sin(3.71 * t)
	return gust * (1 + .5 * weight(Weather.THUNDER) + .17 * weight(Weather.RAIN) - .45 * weight(Weather.FOG))


func _events(ms: int) -> void:
	var slot := floori(float(ms - FIRST_WINDOW) / CYCLE)
	if ms < FIRST_WINDOW + slot * CYCLE + 48 * HOUR:
		omen = 1 + posmod(slot, 6) as Omen
	next_omen = 1 + posmod(slot + 1, 6) as Omen


static func _forecast(local: int, season_: int, omen_: Omen) -> Weather:
	var roll := JavaRandom.new((floori(local / 86400.0) * 8 + posmod(local, 86400) / 10800) * 104729).next_int(100)
	if omen_ == Omen.MIST:
		return Weather.FOG
	if omen_ == Omen.STORM:
		return Weather.THUNDER
	if roll < 12:
		return Weather.FOG
	if season_ == 0 and roll < 55:
		return Weather.SNOW
	if season_ == 2 and roll < 22:
		return Weather.THUNDER
	if roll < (52 if season_ == 3 else 36):
		return Weather.RAIN
	return Weather.CLOUDS if roll < 73 else Weather.CLEAR


func _visitor(ms: int) -> Wonder:
	var span := 20 * 60000
	var passed := posmod(ms, span) - JavaRandom.new(floori(float(ms) / span) * 982451653).next_int(1130000)
	if passed < 0 or passed >= 60000:
		return Wonder.NONE
	if sky == Weather.RAIN and light > .55:
		return Wonder.RAINBOW
	if sky == Weather.CLEAR and light < .25:
		return Wonder.METEORS
	return Wonder.DRAGON if sky == Weather.CLEAR or sky == Weather.CLOUDS else Wonder.NONE
