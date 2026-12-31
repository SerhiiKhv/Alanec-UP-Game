class_name Foe
extends Figure
## Спільне для ворогів: рух за змістом, стани (іній, вогонь, струм), спалах від удару, загибель.
## Кожен ворог — окрема сцена з анімаціями idle, strike, cast, mend, brace, hurt, dodge.

## Мить, коли переможений уже зник зі сцени.
const GONE := 1.7
const SCENES := {"TANK": "golem", "GRUNT": "shade", "ASSASSIN": "assassin", "BERSERK": "berserk", "BOSS": "boss", "EMBER": "ember", "FROST": "frost", "HEALER": "healer", "MAGE": "mage"}

## Колір сяйва й іскор.
@export var tone := Color(1, .93, .8)
@export var tint := Color.WHITE
## Де ворог зупиняється перед героєм під час удару, пікселі сцени.
@export var stop := Vector2(170, 0)
## Розмір на сцені від намальованого.
@export var size := .6
## Зріст на малюнку: над цією точкою висить табличка.
@export var height := 585.0
## Немає власної анімації: котру показати замість неї.
@export var stand_ins: Dictionary[StringName, StringName] = {}
## Сяйво очей і рун. Його веде анімація.
@export var glow := 0.0
## Розсипання на іскри від 0 до 1. Його веде анімація die.
@export var dissolve := 0.0
## Тіні під опорами: x, y, радіус; пікселі малюнка.
@export var prints: PackedVector3Array = [Vector3(0, 2, 220)]

var id := ""
var role := ""
var home: Vector2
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

var _raw := 0.0


static func make(role_: String) -> Foe:
	var m: Foe = load("res://battle/foes/%s.tscn" % SCENES[role_]).instantiate()
	m.role = role_
	return m


func _ready() -> void:
	super()
	player.advance(randf() * 3)
	_raw = body.position.x


## Місце на сцені. times: у скільки разів більший чи менший за звичайного.
func settle_at(where: Vector2, times: float) -> void:
	home = where
	position = where
	scale = Vector2.ONE * size * times


## Рух за змістом: strike, cast, mend, brace, hurt, dodge.
func act(what: StringName) -> void:
	play(stand_ins.get(what, what))


func beat() -> float:
	return maxf(0, mark(&"hit"))


func attacking() -> bool:
	return clip() == &"strike"


func alive() -> bool:
	return dead < 0


func die() -> void:
	dead = 0
	if player.has_animation(&"die"):
		player.clear_queue()
		player.play(&"die", .05)


func gone() -> bool:
	return dead > GONE


## Лід сповільнює власний час ворога.
func step(dt: float, hero: Vector2) -> void:
	frost = maxf(0, frost - dt * (0.0 if hold > 0 else 1.1))
	hold = maxf(0, hold - dt)
	if frozen:
		frost = maxf(frost, .82)
	burn = maxf(0, burn - dt * .75)
	zap = maxf(0, zap - dt)
	flash = maxf(0, flash - dt * 7)
	var h := dt
	if (hold > 0 or frozen) and (not playing() or t > .36):
		h *= .04
	elif stunned and not playing():
		h *= .45
	if not alive():
		h = dt
		dead += dt
	time += h
	body.position.x = _raw
	player.advance(h)
	_raw = body.position.x
	body.position.x = 0
	_place(hero)
	swing(h)
	_live(h)


## Шлях із анімації стає шляхом до справжнього героя. Відхід назад лишається як намальовано.
func _place(hero: Vector2) -> void:
	position = home.lerp(hero + stop, -_raw / STRIDE) if _raw < 0 else home + Vector2(_raw * scale.x, 0)
	if zap > 0:
		position.x += randf_range(-4.5, 4.5)


## Власні подробиці ворога.
func _live(_h: float) -> void:
	pass


func shine() -> float:
	return glow + burn


## Передати стан у шейдер.
func apply_look() -> void:
	look(&"flash", flash)
	look(&"flash_color", spark)
	look(&"frost", minf(.9, frost))
	look(&"glow", shine())
	look(&"tint", tint)
	look(&"dissolve", dissolve)
	look(&"clock", time)


func tall() -> float:
	return height * scale.y
