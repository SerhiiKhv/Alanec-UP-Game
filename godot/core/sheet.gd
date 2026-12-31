class_name Sheet
extends RefCounted
## Атлас шарів: де лежить кожен шар, де його суглоб і який у нього кут на малюнку.

class Part:
	var region: Rect2     ## місце в атласі, пікселі
	var org: Vector2      ## лівий верхній кут на вихідному малюнку
	var size: Vector2     ## розмір на вихідному малюнку
	var joint: Vector2
	var rest: float
	var length: float
	var blade: float
	var grip: Vector2

var parts: Dictionary[String, Part] = {}
var size: Vector2


static func read(path: String) -> Sheet:
	var json: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(path))
	var s := Sheet.new()
	s.size = Calc.vec(json.size)
	var k: float = json.get("scale", 1.0)
	for n: String in json.parts:
		var p := Part.new()
		var e: Variant = json.parts[n]
		if e is Array:
			p.region = Rect2(e[0], e[1], e[2], e[3])
			p.org = Vector2(e[4], e[5])
		else:
			p.region = Rect2(e.at[0], e.at[1], e.at[2], e.at[3])
			p.org = Calc.vec(e.org)
			p.joint = Calc.vec(e.get("joint", [0, 0]))
			p.rest = e.get("rest", 0.0)
			p.length = e.get("len", 1.0)
			p.blade = e.get("blade", 0.0)
			p.grip = Calc.vec(e.get("grip", [0, 0]))
		p.size = p.region.size / k
		s.parts[n] = p
	return s
