class_name Flock
extends PlaceEffect
## Зграя пролітає раз на пів хвилини.

@export var pause := 27.0
@export var birds := 6

var _t := randf() * 27


func _process(dt: float) -> void:
	if when:
		super(dt)
	_t += dt
	queue_redraw()


func _ready() -> void:
	super()
	set_process(true)


func _draw() -> void:
	var pass_ := fmod(_t, pause)
	for i in birds:
		var way := (pass_ - i * .42) / 14
		if way < 0 or way > 1:
			continue
		var at := Vector2(-212 + 424 * way, -31 * sin(way * PI) + (1 if i % 2 == 0 else -1) * i * 4.4 + sin(_t * 1.6 + i) * 4.4)
		bird(self, at, deg_to_rad(-13 + 26 * way), (11.2 - i * .75) * (1 - way * .32), _t + i * .2, Color(1, 1, 1, .78 * minf(1, minf(way, 1 - way) * 7)))
	draw_set_transform(Vector2.ZERO)


static func bird(on: Node2D, at: Vector2, turn: float, span: float, t: float, ink: Color) -> void:
	var flap := clampf(.55 + .6 * sin(t * 1.84), 0, 1)
	var a := sin(t * 12) * flap
	var tip := sin(t * 12 - .83) * flap
	on.draw_set_transform(at, turn, Vector2.ONE * span)
	on.draw_circle(Vector2(.05, 0), .16, ink)
	for side: int in [-1, 1]:
		var end := Vector2(side, -.2 - tip * .67)
		var points := PackedVector2Array()
		var index := PackedInt32Array()
		for k in 7:
			var u := k / 6.0
			points.append(Vector2(.13, 0).bezier_interpolate(Vector2(.4 * side, -.29 - a * .29), Vector2(.69 * side, -.35 - a * .29), end, u))
			points.append(Vector2(-.15, .05).bezier_interpolate(Vector2(.32 * side, -.16 - a * .25), Vector2(.7 * side, -.24 - a * .25), end, u))
			if k > 0:
				index.append_array([k * 2 - 2, k * 2 - 1, k * 2, k * 2 - 1, k * 2 + 1, k * 2])
		RenderingServer.canvas_item_add_triangle_array(on.get_canvas_item(), index, points, PackedColorArray([ink]))
