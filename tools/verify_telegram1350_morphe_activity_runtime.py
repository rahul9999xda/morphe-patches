#!/usr/bin/env python3
"""Verify Telegram 13.5.0 reflection targets used by MorpheSettingsActivity."""
from pathlib import Path
import sys

root = Path(sys.argv[1])
profiles = {
    "android": {"user_config": "lte", "account": "g5", "user": "knc", "chat": "nib", "dialog": "slb"},
    "web": {"user_config": "sue", "account": "h5", "user": "ioc", "chat": "kjb", "dialog": "pmb"},
}

for app, p in profiles.items():
    base = root / app
    user_config = (base / "classes" / f"{p['user_config']}.smali").read_text()
    assert ".field public static w0:I" in user_config
    assert f".field public static volatile x0:[L{p['user_config']};" in user_config

    controller = (base / "classes" / "ra7.smali").read_text()
    assert ".method public static w1(I)Lra7;" in controller
    assert f".method public final b2(Ljava/lang/Long;)L{p['user']};" in controller
    assert f".method public final O0(Ljava/lang/Long;)L{p['chat']};" in controller
    assert ".field public final w:Landroid/util/SparseArray;" in controller
    assert "Landroid/util/SparseArray;->valueAt(I)Ljava/lang/Object;" in controller
    assert "Ljava/util/ArrayList;" in controller

    account = (base / "classes2" / f"{p['account']}.smali").read_text()
    assert f".method public static a(I)L{p['account']};" in account

    dialog = (base / "classes" / f"{p['dialog']}.smali").read_text()
    assert ".field public id:J" in dialog and ".field public peer:" in dialog
    tl_dialog = (base / "classes" / "org/telegram/tgnet/TLRPC$TL_dialog_layer223.smali").read_text()
    assert f".super L{('cmb' if app == 'android' else 'zmb')};" in tl_dialog
    dialog_parent = (base / "classes" / f"{('cmb' if app == 'android' else 'zmb')}.smali").read_text()
    assert f".super L{p['dialog']};" in dialog_parent

    user = (base / "classes" / f"{p['user']}.smali").read_text()
    for field in ("first_name:Ljava/lang/String;", "last_name:Ljava/lang/String;", "username:Ljava/lang/String;"):
        assert field in user, (app, field)

    chat = (base / "classes" / f"{p['chat']}.smali").read_text()
    for field in ("title:Ljava/lang/String;", "username:Ljava/lang/String;", "broadcast:Z", "megagroup:Z", "gigagroup:Z"):
        assert field in chat, (app, field)

    print(f"PASS {app}: selected account, MessagesController w1/b2/O0, dialogsByFolder and user/chat fields")

print("PASS Telegram 13.5.0 Morphe Settings Activity reflection mappings")
