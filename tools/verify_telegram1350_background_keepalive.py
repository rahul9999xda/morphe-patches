#!/usr/bin/env python3
"""Verify the Telegram 13.5.0 background-connection runtime mappings."""
from pathlib import Path
import re
import sys

root = Path(sys.argv[1])
profiles = {
    "android": {"user": "lte", "account": "g5", "start": "s"},
    "web": {"user": "sue", "account": "h5", "start": "w"},
}

def method(path: Path, signature: str) -> str:
    source = path.read_text()
    match = re.search(r"(?ms)^\\.method [^\\n]* " + re.escape(signature) +
                      r"\\n(.*?)^\\.end method", source)
    assert match, (path, signature)
    return match.group(1)

for app, profile in profiles.items():
    base = root / app
    user = (base / "classes" / f"{profile['user']}.smali").read_text()
    assert re.search(r"(?m)^\\.field public static w0:I$", user), (app, "UserConfig.w0 selected-account field")
    assert re.search(r"(?m)^\\.field public static volatile x0:\\[" + profile["user"] + r";$", user), (
        app, "UserConfig account array"
    )

    account_owner = f"L{profile['account']};"
    account = (base / "classes2" / f"{profile['account']}.smali").read_text()
    assert f".method public static a(I){account_owner}" in account, (app, "AccountInstance factory")

    # The selected-account static field is used as the argument to AccountInstance.a(I).
    selected_account_dispatches = 0
    for dex_dir in base.glob("classes*"):
        if not dex_dir.is_dir():
            continue
        for source in dex_dir.rglob("*.smali"):
            lines = source.read_text(errors="ignore").splitlines()
            for index, line in enumerate(lines):
                if f"sget " not in line or f"L{profile['user']};->w0:I" not in line:
                    continue
                following = "\\n".join(lines[index:index + 18])
                if f"{account_owner}->a(I){account_owner}" in following:
                    selected_account_dispatches += 1
    assert selected_account_dispatches > 0, (app, "selected account does not feed AccountInstance.a(I)")

    connections = (base / "classes" / "org/telegram/tgnet/ConnectionsManager.smali").read_text()
    assert ".method public static getInstance(I)Lorg/telegram/tgnet/ConnectionsManager;" in connections
    assert ".method public final setPushConnectionEnabled(Z)V" in connections

    application = (base / "classes" / "org/telegram/messenger/a.smali").read_text()
    start_sig = f"{profile['start']}()V"
    start = method(base / "classes" / "org/telegram/messenger/a.smali", start_sig)
    assert "Landroid/content/Context;->startService(Landroid/content/Intent;)Landroid/content/ComponentName;" in start

    service = (base / "classes" / "org/telegram/messenger/NotificationsService.smali").read_text()
    assert ".method public final onStartCommand(Landroid/content/Intent;II)I" in service
    print(f"PASS {app}: UserConfig.w0, AccountInstance factory, ConnectionsManager push toggle and service startup")

print("PASS Telegram 13.5.0 background keep-alive mappings for Android and Web")
