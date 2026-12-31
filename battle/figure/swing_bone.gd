class_name SwingBone
extends Bone2D
## Кістка, що відстає від тіла: волосся, сумка, поли, тканина. Постав її дочірньою до кістки, за якою вона тягнеться.

## Наскільки швидко повертається на місце.
@export var stiffness := 90.0
## Наскільки швидко заспокоюється.
@export var damping := 9.0
## Градусів на кожен піксель за секунду.
@export var pull := .02
## Найбільше відхилення, градуси.
@export var most := 15.0
## Легке гойдання у спокої, градуси.
@export var sway := 1.0
@export var sway_speed := 1.8

const STEP := 1.0 / 240.0

var _x := 0.0
var _v := 0.0
var _last := Vector2.INF
var _t := randf() * TAU


func swing(dt: float) -> void:
	if dt <= 0:
		return
	_t += dt
	var now := global_position / global_scale.abs()
	var speed := (now.x - _last.x) / dt if _last != Vector2.INF else 0.0
	_last = now
	var goal := clampf(-speed * pull, -most, most) + sway * sin(_t * sway_speed)
	var left := minf(dt, .05)
	while left > 0:
		var h := minf(left, STEP)
		_v += ((goal - _x) * stiffness - _v * damping) * h
		_x += _v * h
		left -= STEP
	rotation = rest.get_rotation() + deg_to_rad(_x)
