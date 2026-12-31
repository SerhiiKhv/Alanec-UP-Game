class_name HeroPose
extends RefCounted
## Готові суглоби героя в одну мить. Усе в пікселях вихідного малюнка, початок = точка героя на підлозі.

class Leg:
	var hip: Vector2
	var knee: Vector2
	var ankle: Vector2
	var thigh: float      ## кут стегна
	var shin: float       ## кут гомілки
	var sole: float       ## кут ступні

class Foot:
	var x: float
	var lift: float
	var angle: float
	var moving: bool

var root: Transform2D
var advance: float
var lift: float
var pelvis: Vector2
var neck: Vector2
var pelvis_angle: float
var chest_angle: float
var shoulder_n: Vector2
var shoulder_f: Vector2
var elbow_n: Vector2
var elbow_f: Vector2
var wrist_n: Vector2
var wrist_f: Vector2
var upper_n: float
var fore_n: float
var upper_f: float
var fore_f: float
var hand_f: float
var two_hands: float
var sword: float
var sword_to_arm: float
var hand: String
var hand_xf: Transform2D
var grip: Vector2
var tip: Vector2
var mid: Vector2
var leg_n: Leg
var leg_f: Leg
var foot_n: Foot
var foot_f: Foot
var head: float
var breath: float
## Видимі пози: [назва, непрозорість, частка переходу]
var skins: Array


func chest(p: Vector2) -> Vector2:
	return neck + Calc.spin(p, chest_angle)


func low(p: Vector2) -> Vector2:
	return pelvis + Calc.spin(p, pelvis_angle)
