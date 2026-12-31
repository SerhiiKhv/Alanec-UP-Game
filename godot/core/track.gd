class_name Track
extends RefCounted
## Крива через ключі без зупинки на кожному з них: швидкість у ключі береться з сусідів.
## Контакт ("c"): рух розганяється до ключа й різко обривається.

var times := PackedFloat64Array()
var values := PackedFloat64Array()
var _in := PackedFloat64Array()
var _out := PackedFloat64Array()


func add(time: float, value: float, contact := false) -> void:
	times.append(time)
	values.append(value)
	_in.append(1.0 if contact else 0.0)
	_out.append(0.0)


## Викликати один раз, коли всі ключі додано.
func bake() -> Track:
	var n := times.size()
	var d := PackedFloat64Array()
	for i in n - 1:
		d.append((values[i + 1] - values[i]) / (times[i + 1] - times[i]))
	for i in n:
		var contact := _in[i] > 0.5
		_in[i] = 0.0
		if i == 0 or i == n - 1:
			continue
		var m := 0.0
		if d[i - 1] * d[i] > 0.0:
			var h0 := times[i] - times[i - 1]
			var h1 := times[i + 1] - times[i]
			var w1 := 2.0 * h1 + h0
			var w2 := h1 + 2.0 * h0
			m = (w1 + w2) / (w1 / d[i - 1] + w2 / d[i])
		_in[i] = d[i - 1] * 1.9 if contact else m
		_out[i] = d[i] * 0.4 if contact else m
	return self


func at(t: float) -> float:
	var n := times.size()
	if t <= times[0]:
		return values[0]
	if t >= times[n - 1]:
		return values[n - 1]
	var i := 0
	while t >= times[i + 1]:
		i += 1
	var h := times[i + 1] - times[i]
	var u := (t - times[i]) / h
	var u2 := u * u
	var u3 := u2 * u
	return (2.0 * u3 - 3.0 * u2 + 1.0) * values[i] + (u3 - 2.0 * u2 + u) * h * _out[i] \
			+ (3.0 * u2 - 2.0 * u3) * values[i + 1] + (u3 - u2) * h * _in[i + 1]
