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
