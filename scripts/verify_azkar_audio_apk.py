import json
import pathlib
import sys
import zipfile

root = pathlib.Path(__file__).resolve().parents[1]
index = json.loads((root / "azkar/src/main/audio/opendua-index.json").read_text(encoding="utf-8"))
apk = pathlib.Path(sys.argv[1])
with zipfile.ZipFile(apk) as z:
    names = set(z.namelist())
    for track in index["files"] + index.get("directFiles", []):
        path = "assets/azkar_audio/" + track["file"]
        assert path in names, "Missing offline recording: " + path
        raw = z.read(path)
        assert len(raw) >= track.get("minBytes", 1000)
        if "maxBytes" in track:
            assert len(raw) <= track["maxBytes"]
        assert raw[:3] == b"ID3" or (raw[0] == 255 and raw[1] & 224 == 224)
    assert "assets/azkar_audio/ATTRIBUTION.txt" in names
print("AZKAR OFFLINE AUDIO APK: PASS", len(index["files"]) + len(index.get("directFiles", [])), "recordings")
