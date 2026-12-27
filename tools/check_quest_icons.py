"""Check built-in exercise IDs, artwork, equipment, and weekly task coverage without an SDK."""
from pathlib import Path
import hashlib
from art import drawables
import re

main = Path(__file__).resolve().parents[1] / "app/src/main"
src = main / "java/com/example/sololeveling"
game = (src / "Game.kt").read_text(encoding="utf-8")
icons = (src / "QuestIcons.kt").read_text(encoding="utf-8")
alternatives = (src / "QuestAlternatives.kt").read_text(encoding="utf-8")
keys = set(re.findall(r'Ex\("([SEL]\d+)"', game))
pairs = re.findall(r'"([SEL]\d+)" -> R.drawable\.([a-z0-9_]+)', icons)
by_id = dict(pairs)
assert set(by_id) == keys and len(pairs) == len(keys)
physical = {key for key in keys if not key.startswith("L")}
equipment = dict(re.findall(r'Ex\("([SE]\d+)".*?ExerciseEquipment\.([A-Z]+)\)', game))
expected = {
    "KETTLEBELL": "S0 S2 S4 S7 S10 S13 S17 E1 E8",
    "DUMBBELL": "S23 S24 S25 S26 S27 S28 E27",
    "GRIPPER": "S29 E28"
}
assert equipment == {key: name for name, ids in expected.items() for key in ids.split()}
assert "it.equipment != ExerciseEquipment.NONE" in alternatives
assert len(physical) == 40 and len(keys) == 60
assert "intArrayOf(50, 50, 55, 60, 65), ExerciseEquipment.GRIPPER" in game
assert all(by_id[k] == "quest_pose_" + k.lower() for k in physical)
assert '"x" -> R.drawable.quest_pose_s12' in icons
assert 'q.id.removePrefix("ex_")' in icons
art = drawables()
hashes = set()
for name in by_id.values():
    assert name in art, name
    if name.startswith("quest_pose_"):
        data = art[name].read_bytes()
        assert data[8:12] == b"WEBP", name
        digest = hashlib.sha256(data).digest()
        assert digest not in hashes, name
        hashes.add(digest)
weekly = re.findall(r'listOf\("([SEL]\d+)", "([SEL]\d+)", "([SEL]\d+)"\)', icons)
boss_stats = re.findall(r'Tpl\(".*?", "(STR|END|INT)", ', game)
assert len(weekly) == game.count("    Boss(")
types = {"S":"STR", "E":"END", "L":"INT"}
assert [types[k[0]] for row in weekly for k in row] == boss_stats
assert all(k in keys for row in weekly for k in row)
print(f"PASS: {len(keys)} daily IDs, {len(physical)} distinct exercises, {len(hashes)} distinct quest images, {len(boss_stats)} weekly slots.")
