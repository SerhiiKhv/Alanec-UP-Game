class_name Shade
extends Foe
## Тінь: тканина хвилюється в шейдері cloth, голова й рука з лезом — на скелеті.

@onready var _skin: Node2D = $Body/Skin


## Прозорість веде анімація, але лід і струм роблять тінь видимою.
func _live(_h: float) -> void:
	_skin.modulate.a = maxf(_skin.modulate.a, maxf(minf(.92, frost * 1.1), .9 if zap > 0 else 0.0))
