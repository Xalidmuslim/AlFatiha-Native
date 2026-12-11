"""Verify the exact Arabic word order and chosen teaching transcription."""
import json
from pathlib import Path
root = Path(__file__).resolve().parents[1]
lesson = next(x for x in json.loads((root / "app/src/main/assets/prayer_secrets.json").read_text(encoding="utf-8")) if x["id"] == "salawat_dua")
expected = "Аллаахумма салли ‘аля Мухаммадин ва ‘аля аали Мухаммадин, кама салляйта ‘аля Ибрахима ва ‘аля аали Ибрахима, иннака Хамидун Маджид. Аллаахумма барик ‘аля Мухаммадин ва ‘аля аали Мухаммадин, кама баракта ‘аля Ибрахима ва ‘аля аали Ибрахима, иннака Хамидун Маджид"
assert expected in lesson["words"]
words = [w for w in lesson["word_map"] if w["group"].startswith("Салават")]
assert len(words) == 34
for group in ("Салават Ибрахимия", "Салават Ибрахимия — барака"):
    arabic = [w["arabic"] for w in words if w["group"] == group]
    assert arabic[9:14] == ["عَلَى", "إِبْرَاهِيمَ", "وَعَلَى", "آلِ", "إِبْرَاهِيمَ"]
assert "№3370" in lesson["evidence"][0]
print("SALAWAT IBRAHIM: PASS")
