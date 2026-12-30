#!/usr/bin/env python3
"""Static DEX verifier for Telegram 13.5.0 Premium fingerprints."""
from pathlib import Path
import sys

root = Path(sys.argv[1])
profiles = {
    "android": {
        "controller": "classes/ra7.smali",
        "user": "Lknc;",
        "config": "classes/lte.smali",
        "config_owner": "Llte;",
        "account_factory": "classes2/g5.smali",
        "factory_owner": "Lg5;",
    },
    "web": {
        "controller": "classes/ra7.smali",
        "user": "Lioc;",
        "config": "classes/sue.smali",
        "config_owner": "Lsue;",
        "account_factory": "classes2/h5.smali",
        "factory_owner": "Lh5;",
    },
}

def method_body(path: Path, declaration: str) -> str:
    text = path.read_text()
    start = text.find(declaration)
    assert start >= 0, f"missing {declaration} in {path}"
    end = text.find(".end method", start)
    assert end >= 0, f"unterminated {declaration} in {path}"
    return text[start:end]

for app, p in profiles.items():
    base = root / app
    controller = method_body(base / p["controller"], f".method public static J2({p['user']})Z")
    assert "premium:Z" in controller, (app, "MessagesController J2 must read User.premium")
    assert "O2(" in controller, (app, "MessagesController J2 must retain the stock eligibility check")

    config = base / p["config"]
    premium = method_body(config, ".method public final p()Z")
    assert "premium:Z" in premium, (app, "UserConfig p() must read current user's premium flag")
    assert "return p0" in premium, (app, "UserConfig p() must return the premium flag")

    all_accounts = method_body(config, ".method public static n()Z")
    assert "const/4 v2, 0x4" in all_accounts, (app, "hasPremiumOnAccounts must scan active accounts")
    assert "invoke-virtual {v2}, " + p["config_owner"] + "->o()Z" in all_accounts, (app, "account premium check missing")
    print(f"PASS {app}: MessagesController.J2(User), UserConfig.p(), UserConfig.n()")

print("PASS Telegram 13.5.0 Premium entitlement DEX mappings for Android and Web")
