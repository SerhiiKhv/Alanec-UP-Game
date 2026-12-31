class_name Calc
## Спільна математика сцен. Кути в градусах, вісь y вниз.

static func ease_in(x: float) -> float:
	return x * x * x


static func ease_out(x: float) -> float:
	return 1.0 - pow(1.0 - x, 3.0)


static func clamp01(x: float) -> float:
	return clampf(x, 0.0, 1.0)


static func wrap_deg(a: float) -> float:
	return fposmod(a + 180.0, 360.0) - 180.0


## Точка `pivot` малюнка стає в `target`, малюнок повернуто на `deg`.
static func hook(target: Vector2, deg: float, pivot: Vector2) -> Transform2D:
	var m := Transform2D(deg_to_rad(deg), Vector2.ZERO)
	m.origin = target - m * pivot
	return m


## Поворот навколо `pivot` зі зсувом.
static func turn(pivot: Vector2, deg: float, shift := Vector2.ZERO) -> Transform2D:
	return hook(pivot + shift, deg, pivot)


static func spin(v: Vector2, deg: float) -> Vector2:
	return v.rotated(deg_to_rad(deg))


static func ray(from: Vector2, deg: float, length: float) -> Vector2:
	return from + Vector2.from_angle(deg_to_rad(deg)) * length


static func heading(from: Vector2, to: Vector2) -> float:
	return rad_to_deg((to - from).angle())


static func vec(a: Array) -> Vector2:
	return Vector2(a[0], a[1])
