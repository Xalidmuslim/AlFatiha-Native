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

# Tashahhud: guard the same reusable disclosure UI and complete Ibn Masud wording.
tashahhud = next(x for x in json.loads((root / "app/src/main/assets/prayer_secrets.json").read_text(encoding="utf-8")) if x["id"] == "tashahhud")
assert tashahhud["words"] == "Ат-тахиййаату лилляахи вас-салаваату ват-таййибаат. Ас-саляаму ‘аляйка айюхан-набиййу ва рахматуллаахи ва баракаатух. Ас-саляаму ‘аляйнаа ва ‘аля ‘ибаадилляахис-саалихин. Ашхаду ан ля иляха илля-Ллаах, ва ашхаду анна Мухаммадан ‘абдуху ва расуулух."
expected_arabic = "التَّحِيَّاتُ لِلَّهِ وَالصَّلَوَاتُ وَالطَّيِّبَاتُ، السَّلَامُ عَلَيْكَ أَيُّهَا النَّبِيُّ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ، السَّلَامُ عَلَيْنَا وَعَلَى عِبَادِ اللَّهِ الصَّالِحِينَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ."
normalize = lambda s: " ".join(s.replace("،", "").replace(".", "").split())
assert normalize(" ".join(w["arabic"] for w in tashahhud["word_map"])) == normalize(expected_arabic)
assert len(tashahhud["reading_notes"]) == 3
assert expected_arabic in tashahhud["reading_notes"][0]["body"]
assert "Абу Ханифы" in tashahhud["reading_notes"][0]["title"]
assert "№831" in tashahhud["reading_notes"][0]["body"]
assert all(term in tashahhud["reading_notes"][1]["body"] for term in ("Мухаммадан", "Мухаммадаа", "Мухаммадин", "вакф"))
print("TASHAHHUD HANAFI: PASS")

# Preserve the complete separate Abu Musa variant and its source.
alternative = tashahhud["reading_notes"][2]
assert alternative["title"] == "Другие достоверные формы ташаххуда"
assert "التَّحِيَّاتُ لِلَّهِ الطَّيِّبَاتُ الصَّلَوَاتُ لِلَّهِ، السَّلَامُ عَلَيْكَ أَيُّهَا النَّبِيُّ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ، السَّلَامُ عَلَيْنَا وَعَلَى عِبَادِ اللَّهِ الصَّالِحِينَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ." in alternative["body"]
assert "№1173" in alternative["body"] and "Абу Мусы" in alternative["body"]
assert "вахдаху" not in tashahhud["words"]
assert "ляху" in alternative["body"] and "лях" in alternative["body"]
print("TASHAHHUD ABU MUSA VARIANT: PASS")
