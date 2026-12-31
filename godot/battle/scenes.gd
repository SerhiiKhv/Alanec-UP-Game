class_name BattleScenes
## Яка картина за спиною бійців і яке світло вона дає.

const LIGHT := {"wood": Color("e1a8ff"), "cave": Color("89dcff"), "mire": Color("8fffc4"), "ruins": Color("ffd592"), "keep": Color("ffb0a0"), "tower": Color("c9a8ff"), "ice": Color("abecff"),
	"ash": Color("ff9a68"), "forge": Color("ffab51"), "tide": Color("78eafe"), "veil": Color("cd90ff"), "vault": Color("ffc346"), "bridge": Color("ffa679"), "coliseum": Color("ffd0a0")}


## [назва картини, колір світла]
static func of(f: Dictionary) -> Array:
	var r: Dictionary = f.rift
	var n: String = War.region(r).key.to_lower()
	if War.on_bridge(r):
		n = "bridge"
	elif r.type == "TRAINING":
		n = "coliseum"
	elif War.is_vault(r):
		n = "vault"
	elif r.trail:
		n = {"TOWER": "tower", "ICE": "ice", "FIRE": "ash"}[r.trail]
	elif f.depthsV1:
		n = f.depthsV1.path.to_lower()
	return [n, LIGHT[n]]


static func title(f: Dictionary) -> String:
	var r: Dictionary = f.rift
	if f.depthsV1:
		var d := War.row("descents", f.depthsV1.path)
		return d.title if f.wave == 1 else d.gate
	if War.on_bridge(r):
		return "Перший міст"
	if War.is_vault(r):
		return "Сховище відлунь"
	if War.cup(r):
		return "Колізей, раунд %d із 3" % War.cup(r)
	if r.trail:
		return War.trial_title(r.trail, r.step).replace(" · ", ", ")
	return War.incident(r).title if r.danger >= 0 else War.row("rifts", r.type).label
