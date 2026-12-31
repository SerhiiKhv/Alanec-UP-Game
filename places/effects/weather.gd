extends PlaceEffect
## Дощ, сніг і туман, які зараз у світі гри.

@onready var _rain: CPUParticles2D = $Rain
@onready var _snow: CPUParticles2D = $Snow
@onready var _mist: Node2D = $Mist


func _ready() -> void:
	super()
	set_process(true)
	_process(0)


func _process(_dt: float) -> void:
	var air: Climate = Game.air
	_show(_rain, air.weight(Climate.Weather.RAIN) + air.weight(Climate.Weather.THUNDER))
	_show(_snow, air.weight(Climate.Weather.SNOW))
	_show(_mist, air.weight(Climate.Weather.FOG))


func _show(n: Node2D, power: float) -> void:
	n.visible = power > .02
	n.modulate.a = minf(1, power)
