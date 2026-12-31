class_name Figure
extends Node2D
## Боєць: скелет, шари малюнка й рухи в AnimationPlayer. Рухи правляться у вкладці «Анімація» внизу редактора.
## Маркери на шкалі анімації: hit = мить удару, swing_start і swing_end = слід зброї.

## На такий шлях до ворога намальовано рухи у сценах. У грі шлях розтягується до справжнього.
const STRIDE := 400.0

@onready var body: Node2D = $Body
@onready var player: AnimationPlayer = $AnimationPlayer

## Висота підлоги під ногами.
var ground: float:
	get:
		return position.y

var _swings: Array[Node] = []


func _ready() -> void:
	# Час веде бій: під час влучань він завмирає, а в кризі сповільнюється.
	player.callback_mode_process = AnimationMixer.ANIMATION_CALLBACK_MODE_PROCESS_MANUAL
	_swings = find_children("*", "SwingBone")
	player.play(&"idle")
	player.advance(0)


## Рух за змістом. Після нього постать сама повертається до спокою.
func play(name: StringName) -> void:
	player.stop(true)
	player.play(name, .1)
	player.queue(&"idle")


func playing() -> bool:
	return player.current_animation != &"idle" and player.is_playing()


func clip() -> StringName:
	return player.current_animation if playing() else &""


## Скільки секунд триває рух.
var t: float:
	get:
		return player.current_animation_position if playing() else 0.0


## Час маркера на шкалі нинішнього руху, або -1.
func mark(name: StringName) -> float:
	if not playing():
		return -1.0
	var a := player.get_animation(player.current_animation)
	return a.get_marker_time(name) if a.has_marker(name) else -1.0


func swinging() -> bool:
	return playing() and mark(&"swing_start") >= 0 and t >= mark(&"swing_start") and t <= mark(&"swing_end")


## Точка вузла в координатах сцени бою.
func at_stage(n: Node2D) -> Vector2:
	return transform * _local(n)


func _local(n: Node2D) -> Vector2:
	return global_transform.affine_inverse() * n.global_position


func center() -> Vector2:
	return at_stage(%Center)


func swing(dt: float) -> void:
	for b: SwingBone in _swings:
		b.swing(dt)


func look(name: StringName, value: Variant) -> void:
	(material as ShaderMaterial).set_shader_parameter(name, value)
