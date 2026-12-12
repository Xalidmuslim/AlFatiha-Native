#!/usr/bin/env python3
"""Source-level regression for Compass without Medicine, optional Azkar audio."""
from pathlib import Path
from zipfile import ZipFile
import sys
root = Path(__file__).resolve().parents[1]
host = (root / "app/src/main/java/app/alfatiha/tafsir/MainActivity.java").read_text()
gradle = (root / "app/build.gradle").read_text()
settings = (root / "settings.gradle").read_text()
azkar = root / "azkar/src/main/java/app/xalidmuslim/azkar"
reader = (azkar / "ui/reading/AzkarReaderScreen.kt").read_text()
sheets = (azkar / "ui/reading/AzkarReaderSheets.kt").read_text()
service = (azkar / "audio/AzkarAudioService.kt").read_text()
for marker in ("meditsinaproroka", "openMedicine", "medicineEntry", "medicineChapter", "Медицина Пророка"):
    assert marker not in host, marker
assert "implementation project(':medicine')" not in gradle
assert "include ':medicine'" not in settings
assert 'getBoolean("azkar_audio_enabled",false)' in host
assert 'putBoolean("azkar_audio_enabled",enabled)' in host
assert 'getBoolean("azkar_audio_enabled", false)' in reader
assert "audioControls = if (audioEnabled)" in reader
assert "onAudioEnabledChange(!audioEnabled)" in sheets
assert 'putBoolean("azkar_audio_enabled", enabled)' in reader
assert 'getBoolean("azkar_audio_enabled", false)' in service
assert "active.player.stop()" in service
assert "active.player.clearMediaItems()" in service
if len(sys.argv) > 1:
    with ZipFile(sys.argv[1]) as apk:
        assert "assets/book.json" not in apk.namelist(), "Medicine book still packaged"
        for name in apk.namelist():
            if name.endswith(".dex"):
                assert b"Lcom/xalid/meditsinaproroka/nativeapp/" not in apk.read(name), "Medicine bytecode still packaged"
print("Compass optional Azkar audio and Medicine removal: OK")
