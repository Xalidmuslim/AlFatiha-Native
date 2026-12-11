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
notes = lesson["reading_notes"]
assert len(notes) == 2
assert "Абу Ханифы" in notes[0]["title"]
assert "№3370" in notes[0]["body"]
assert "Мухаммадин" in notes[1]["body"] and "вакф" in notes[1]["body"]
assert "№456865" in notes[1]["body"]
activity = (root / "app/src/main/java/app/alfatiha/tafsir/MainActivity.java").read_text(encoding="utf-8")
assert "addPrayerReadingNotes(o);" in activity
method = activity.split("private void addPrayerReadingNotes(JSONObject o){", 1)[1].split("private void addPrayerWordMap", 1)[0]
assert 'optJSONArray("reading_notes")' in method
assert "holder.setVisibility(View.GONE);" in method and "toggleInline(holder,toggle" in method
print("SALAWAT IBRAHIM: PASS")
