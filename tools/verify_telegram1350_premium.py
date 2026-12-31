#!/usr/bin/env python3
"""Verify Telegram 13.5.0 Premium fingerprint owners and method semantics."""
from pathlib import Path
import re
import sys

root = Path(sys.argv[1])
profiles = {
    "android": {"controller": "ra7.smali", "user": "Lknc;", "config": "lte.smali", "config_owner": "Llte;"},
    "web": {"controller": "ra7.smali", "user": "Lioc;", "config": "sue.smali", "config_owner": "Lsue;"},
}

def method_body(path: Path, signature: str) -> str:
    source = path.read_text()
    match = re.search(
        r"(?ms)^\.method [^\n]* " + re.escape(signature) +
        r"\n(.*?)^\.end method",
        source,
    )
    assert match, f"Missing {signature} in {path}"
    return match.group(1)

for app, profile in profiles.items():
    base = root / app
    controller = method_body(base / "classes" / profile["controller"], f"J2({profile['user']})Z")
    assert "premium:Z" in controller, (app, "controller no longer reads User.premium")
    assert f"O2({profile['user']})Z" in controller, (app, "controller eligibility helper changed")

    config_path = base / "classes" / profile["config"]
    is_premium = method_body(config_path, "p()Z")
    assert "premium:Z" in is_premium and "return p0" in is_premium, (
        app, "UserConfig.p() no longer returns the active user's Premium flag"
    )

    has_premium_accounts = method_body(config_path, "n()Z")
    assert "const/4 v2, 0x4" in has_premium_accounts, (app, "active account loop changed")
    assert f"{profile['config_owner']}->o()Z" in has_premium_accounts, (
        app, "account eligibility gate changed"
    )
    assert "getUserConfig()" in has_premium_accounts and "->p()Z" in has_premium_accounts, (
        app, "per-account UserConfig Premium check changed"
    )
    print(f"PASS {app}: MessagesController.J2(User), UserConfig.p(), UserConfig.n()")

print("PASS Telegram 13.5.0 Premium mappings in both Android and Web APKs")
