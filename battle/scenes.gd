class_name BattleScenes
## Яка арена за спиною бійців. Самі арени — сцени в battle/arenas.


## Назва сцени арени.
static func of(f: Dictionary) -> String:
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
	return n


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
