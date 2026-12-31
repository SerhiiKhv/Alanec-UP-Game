class_name Hero
extends Figure
## Герой: сцена hero.tscn. Рухи правляться там, у AnimationPlayer, а тут лише те, що рахує гра.

## Де стоїть герой, коли меч торкається ворога: стільки пікселів малюнка від ніг до цілі.
@export var reach := 448.0

@onready var feet: Array[Foot] = [%FootNear, %FootFar]
@onready var _paths: Array[Node2D] = [$Body, $StepNear, $StepFar]

var home: Vector2
var _way := STRIDE
var _raw := [0.0, 0.0, 0.0]
var _rest: Array[float] = []


func _ready() -> void:
	home = position
	super()
	_rest = [feet[0].position.y, feet[1].position.y]
	step(0)


## Замах з розбігом: ноги стають перед ціллю.
func charge(name: StringName, to: float) -> void:
	_way = (to - home.x) / scale.x - reach
	play(name)


func step(dt: float) -> void:
	for i in 3:
		_paths[i].position.x = _raw[i]
	player.advance(dt)
	for i in 3:
		_raw[i] = _paths[i].position.x
		_paths[i].position.x = _raw[i] * _way / STRIDE
	for f in feet:
		f.solve()
	swing(dt)


## Наскільки ступня піднята над підлогою.
func lift(i: int) -> float:
	return maxf(0, _rest[i] - feet[i].position.y)


func foot_on_floor(i: int) -> Vector2:
	return Vector2(at_stage(feet[i]).x, position.y)


func palm() -> Vector2:
	return at_stage(%Palm)


func tip() -> Vector2:
	return at_stage(%Tip)


func mid() -> Vector2:
	return at_stage(%Mid)
