class_name Spring
extends RefCounted
## Пружина зі сталим кроком: волосся, сумка, тканина відстають від тіла однаково за будь-якої частоти кадрів.

const STEP := 1.0 / 240.0

var x := 0.0
var v := 0.0
var stiffness: float
var damping: float


func _init(k := 90.0, d := 9.0) -> void:
	stiffness = k
	damping = d


func step(goal: float, dt: float) -> void:
	var left := minf(dt, 0.05)
	while left > 0.000001:
		var h := minf(left, STEP)
		v += ((goal - x) * stiffness - v * damping) * h
		x += v * h
		left -= STEP
