"""Index game images directly from packs and from the Android resource tree."""
import re
from pathlib import Path
from zipfile import Path as ZipPath, ZipFile

ROOT = Path(__file__).resolve().parents[1]
RES = "app/src/main/res/"

def drawables():
    images = {}
    def add(path):
        if path.stem in images:
            raise ValueError(f"Duplicate drawable {path.stem}: {images[path.stem]} and {path}")
        images[path.stem] = path
    for item in (ROOT / RES).glob("drawable*/*"):
        if item.is_file():
            add(item)
    for pack in sorted((ROOT / "art").glob("graphics-*.zip")):
        archive = ZipFile(pack)
        for entry in archive.namelist():
            if not re.fullmatch(r"drawable-nodpi/[a-z0-9_]+\.(webp|png)", entry):
                raise ValueError(f"Unexpected resource {pack.name}/{entry}")
            add(ZipPath(archive, entry))
    return images

def resource_path(name, images):
    prefix = RES + "drawable-nodpi/"
    if name.startswith(prefix):
        path = images.get(Path(name).stem)
        if path is not None and path.name == Path(name).name:
            return path
    return ROOT / name

if __name__ == "__main__":
    import sys
    images = drawables()
    if len(sys.argv) == 1:
        print(f"{len(images)} drawables including XML")
    for name in sys.argv[1:]:
        if name not in images:
            raise SystemExit(f"Unknown drawable: {name}")
        print(images[name])
