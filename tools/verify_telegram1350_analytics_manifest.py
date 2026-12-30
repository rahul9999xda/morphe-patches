#!/usr/bin/env python3
from pathlib import Path
import sys

root = Path(sys.argv[1])
required = (
    "firebase_analytics_collection_enabled",
    "firebase_analytics_collection_deactivated",
    "google_analytics_adid_collection_enabled",
    "firebase_crashlytics_collection_enabled",
)
source = Path(sys.argv[2]).read_text()
for key in required:
    assert key in source, ("missing manifest metadata", key)

for app in ("android", "web"):
    smali = root / app
    assert smali.is_dir(), ("missing disassembly", app)
    text = "\n".join(p.read_text(errors="ignore") for p in smali.glob("classes*/*.smali"))
    for sdk in ("Lcom/google/firebase/analytics/", "Lcom/google/firebase/crashlytics/"):
        assert sdk not in text, (app, "unexpected bundled SDK class", sdk)
    print(f"PASS {app}: no bundled Firebase Analytics/Crashlytics classes; metadata patch remains manifest-only")
print("PASS Telegram 13.5.0 Android/Web analytics manifest patch")
