class_name JavaRandom
extends RefCounted
## Той самий генератор, що й у старій версії: погода, квести та крамниця збігаються.

const MASK := (1 << 48) - 1

var _seed := 0


func _init(seed_: int) -> void:
	_seed = (seed_ ^ 0x5DEECE66D) & MASK


func _next(bits: int) -> int:
	_seed = (_seed * 0x5DEECE66D + 0xB) & MASK
	var v := _seed >> (48 - bits)
	return v - (1 << bits) if v >= 1 << (bits - 1) and bits == 32 else v


func next_int(bound: int) -> int:
	var r := _next(31)
	var m := bound - 1
	if bound & m == 0:
		return (bound * r) >> 31
	var u := r
	r = u % bound
	while u - r + m > 0x7fffffff:
		u = _next(31)
		r = u % bound
	return r


func next_bool() -> bool:
	return _next(1) != 0


func next_float() -> float:
	return ((_next(26) << 27) + _next(27)) * pow(2.0, -53)


func next_long() -> int:
	var high := _next(32)
	return (high << 32) + _next(32)


func shuffle(list: Array) -> Array:
	for i in range(list.size(), 1, -1):
		var j := next_int(i)
		var t: Variant = list[i - 1]
		list[i - 1] = list[j]
		list[j] = t
	return list


func pick(list: Array) -> Variant:
	return list[next_int(list.size())]
