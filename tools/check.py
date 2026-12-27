"""Fast checks with Python 3.11+ and JDK 17. No Android SDK or Gradle required."""
from pathlib import Path
from subprocess import run
import sys
import tempfile

tools = Path(__file__).resolve().parent
game = tools.parent / "app/src/main/java/com/example/sololeveling"
for script in ("check_progression.py", "check_quest_icons.py"):
    run([sys.executable, str(tools / script)], check=True)

with tempfile.TemporaryDirectory(prefix="alanec-") as output:
    smoke = sorted(tools.glob("*Smoke.java"))
    sources = [*sorted((tools / "stubs").glob("*.java")), *smoke]
    sources += sorted(p for p in game.glob("*.java") if p.name not in {"MarketSceneView.java", "EncounterHealth.java"})
    run(["javac", "--release", "17", "-encoding", "UTF-8", "-d", output, *map(str, sources)], check=True)
    for case in ["PressTest", *(src.stem for src in smoke)]:
        run(["java", "-cp", output, "com.example.sololeveling." + case], check=True)
    print(f"PASS: {len(smoke)+1} Java smoke tests")
