#!/usr/bin/env python3
from pathlib import Path
import re, sys

root = Path(sys.argv[1])
cases = {
    "android": ("classes2/b2b.smali", "Lb2b;", "X(Li6c;Lorg/telegram/tgnet/tl/TL_stories$StoryItem;Z)Z", "Lnyd;"),
    "web": ("classes2/u2b.smali", "Lu2b;", "X(Lf7c;Lorg/telegram/tgnet/tl/TL_stories$StoryItem;Z)Z", "Lrzd;"),
}
for app, (path, owner, signature, request) in cases.items():
    text = (root / app / path).read_text()
    assert text.count(f".class public final {owner}") == 1
    blocks = re.findall(r"(?ms)^\.method public final " + re.escape(signature) + r"\n(.*?)^\.end method", text)
    assert len(blocks) == 1, (app, "receipt sender", len(blocks))
    body = blocks[0]
    assert body.count(f"new-instance p0, {request}") == 1, (app, "request class")
    assert body.count("invoke-virtual") >= 1
    assert body.count("->sendRequest(Lorg/telegram/tgnet/TLMethod;Lorg/telegram/tgnet/RequestDelegate;)I") == 1
    assert f"iput p1, p0, {request}->max_id:I" in body
    assert "max_read_id" in body
    request_source = (root / app / ("classes2/nyd.smali" if app == "android" else "classes2/rzd.smali")).read_text()
    assert '"stories.readStories"' in request_source, (app, "RPC name")
    print(f"PASS {app}: {owner}->{signature}; {request} is stories.readStories; one TLMethod sendRequest; local read marker retained")
print("PASS Telegram 13.5.0 Android/Web Hide Stories Read mapping")
