class_name FigureShadow
extends Sprite2D
## Тінь бійця на підлозі: маленьке вікно ще раз показує лише його, сплющеним і нахиленим.

const LEAN := .34
const FLAT := .155
const SHARP := .33
## Клапоть підлоги довкола бійця, пікселі сцени.
const AREA := Rect2(-250, -14, 660, 118)

@onready var _view: SubViewport = $View

var figure: Figure


## bit: свій шар видимості бійця, щоб у вікно не потрапив ніхто інший.
func follow(f: Figure, bit: int) -> void:
	figure = f
	_view.world_2d = get_world_2d()
	_view.canvas_cull_mask = 1 << bit
	_view.size = Vector2i(AREA.size * SHARP)
	scale = Vector2.ONE / SHARP
	for n: Node in [f] + f.find_children("*", "CanvasItem", true, false):
		if n.name != &"Echoes":
			(n as CanvasItem).visibility_layer = 1 | 1 << bit
	texture = _view.get_texture()


func _process(_dt: float) -> void:
	var shown := is_instance_valid(figure) and figure.is_visible_in_tree()
	visible = shown
	_view.render_target_update_mode = SubViewport.UPDATE_ALWAYS if shown else SubViewport.UPDATE_DISABLED
	if not shown:
		return
	var g := figure.ground
	var stage := get_parent() as Node2D
	var x := figure.at_stage(figure.body).x
	position = Vector2(x, g) + AREA.position
	var lay := Transform2D(Vector2(1, 0), Vector2(-LEAN, -FLAT), Vector2(g * LEAN, g + g * FLAT))
	_view.canvas_transform = Transform2D(0, Vector2.ONE * SHARP, 0, -position * SHARP) * lay * stage.get_global_transform().affine_inverse()
