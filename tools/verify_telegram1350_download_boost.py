#!/usr/bin/env python3
from pathlib import Path
import re, sys

ROOT = Path(sys.argv[1])
CASES = {
    "android": ("classes/a94.smali", "La94;"),
    "web": ("classes/b94.smali", "Lb94;"),
}

def check(app, rel, owner):
    source = (ROOT / app / rel).read_text()
    assert source.count(f".class public final {owner}") == 1, (app, "class owner")
    for field, typ in (("o", "I"), ("p", "B"), ("q", "B"), ("i0", "I"), ("j0", "I")):
        assert f".field public {field}:{typ}" in source, (app, field, typ)
    blocks = re.findall(r"(?ms)^\.method public final r\(\)V\n(.*?)^\.end method", source)
    assert len(blocks) == 1, (app, "r()V count", len(blocks))
    body = blocks[0]
    assert body.count(f"invoke-virtual {{v1}}, {owner}->u()V") == 1, (app, "u()V call")
    for text in (f"iget v0, v1, {owner}->o:I",
                 f"iget-byte v0, v1, {owner}->p:B",
                 f"iget-byte v0, v1, {owner}->q:B",
                 f"iput v0, v1, {owner}->i0:I",
                 f"iput v0, v1, {owner}->j0:I"):
        assert text in body, (app, "missing selector flow", text)
    assert "const v0, 0x8000" in body or "const/16 v9, 0x8000" in body or "const v9, 0x8000" in body
    print(f"PASS {app}: {owner}->r()V unique; u()V policy init; o/p/q -> i0/j0 selector; fallback code retained")

for app, (rel, owner) in CASES.items():
    check(app, rel, owner)
print("PASS Telegram 13.5.0 Android/Web Download Boost mapping")
