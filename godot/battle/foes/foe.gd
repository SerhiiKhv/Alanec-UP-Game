class_name Foe
extends Figure
## Спільне для ворогів: кліпи, стани (іній, вогонь, струм), спалах від удару, загибель.

## Мить, коли переможений уже зник зі сцени.
const GONE := 1.7
const CLIPS := {"strike": "strike", "cast": "cast", "mend": "mend", "brace": "brace", "hurt": "hurt", "dodge": "dodge"}

var id := ""
var role := ""
var tone := Color(1, .93, .8)
## Відстань, на якій випад дістає героя.
var reach := 120.0
var home: Vector2
var size: float
var clip := ""
var t := 0.0
var attacking := false
var time := randf() * 6.0
var dead := -1.0
var frost := 0.0
var hold := 0.0
var burn := 0.0
## Стани, що тривають, доки їх не знімуть правила.
var frozen := false
var stunned := false
var charging := false
var zap := 0.0
var flash := 0.0
var spark := Color(1, .93, .8)
var at := Vector2.ZERO
var glow := 0.0
var tint := Color.WHITE

var _tick := 0.0


## Рух за змістом: strike, cast, mend, brace, hurt, dodge.
func act(what: String) -> void:
	play(clips()[what], what == "strike")


func clips() -> Dictionary:
	return CLIPS


func beat() -> float:
	return FoeClips.DATA[clip].hit if playing() else 0.0


func play(name: String, attack := false) -> void:
	clip = name
	t = 0.0
	attacking = attack


func playing() -> bool:
	return not clip.is_empty()


func alive() -> bool:
	return dead < 0.0


## Значення каналу кліпу. Немає каналу: значення спокою.
func ch(name: String, rest := 0.0) -> float:
	if clip.is_empty() or not FoeClips.DATA[clip].has(name):
		return rest
	var k: Array = FoeClips.DATA[clip][name]
	if t <= k[0][0]:
		return k[0][1]
	for i in range(1, k.size()):
		if t < k[i][0]:
			var a: Array = k[i - 1]
			var b: Array = k[i]
			var u: float = (t - a[0]) / (b[0] - a[0])
			match b[2] if b.size() > 2 else "":
				"s": u = u * u * (3.0 - 2.0 * u)
				"i": u = Calc.ease_in(u)
				"o": u = Calc.ease_out(u)
			return lerpf(a[1], b[1], u)
	return k[-1][1]


## Лід сповільнює власний час ворога.
func tick(dt: float) -> float:
	frost = maxf(0, frost - dt * (0.0 if hold > 0 else 1.1))
	hold = maxf(0, hold - dt)
	if frozen:
		frost = maxf(frost, .82)
	burn = maxf(0, burn - dt * 0.75)
	zap = maxf(0, zap - dt)
	flash = maxf(0, flash - dt * 7)
	var h := dt * (0.04 if (hold > 0 or frozen) and (clip.is_empty() or t > 0.36) else .45 if stunned and clip.is_empty() else 1.0)
	time += h
	if playing():
		t += h
		if t >= FoeClips.DATA[clip].len:
			clip = ""
			attacking = false
	return h


func place(reach: float, hero: Vector2) -> Vector2:
	var v := ch("adv")
	var shake := randf_range(-4.5, 4.5) if zap > 0 else 0.0
	return Vector2(lerpf(home.x, hero.x + reach if v > 0 else home.x + 250, absf(v)) + shake, lerpf(home.y, hero.y if v > 0 else home.y, maxf(0, v)))


func step(_dt: float, _hero: Vector2) -> void:
	pass


func die() -> void:
	dead = 0.0


func gone() -> bool:
	return dead > GONE


## Місце на сцені та розмір від одиниці.
func settle_at(where: Vector2, scale_: float) -> void:
	home = where
	at = where
	size *= scale_


func center() -> Vector2:
	return at


## Передати стан у шейдер.
func apply_look() -> void:
	look(&"flash", flash)
	look(&"flash_color", spark)
	look(&"frost", minf(0.9, frost))
	look(&"glow", glow_now())
	look(&"tint", tint)


func glow_now() -> float:
	return glow


## Зріст на сцені: над цією точкою висить табличка.
func tall() -> float:
	return 585 * size
