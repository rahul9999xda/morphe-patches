# Telegram 13.5.0 Premium fingerprint restoration

The Premium patch retains three independent local entitlement gates in each target:
- `MessagesController.J2(User)Z`: checks the User.premium flag and the stock account/eligibility predicate.
- `UserConfig.p()Z`: reads the current account's User.premium flag.
- `UserConfig.n()Z`: scans the four account slots and checks each account's premium state.

DEX-confirmed descriptors:
- Android: `J2(Lknc;)Z`, `Llte;->p()Z`, `Llte;->n()Z`.
- Web: `J2(Lioc;)Z`, `Lsue;->p()Z`, `Lsue;->n()Z`.

The Android and Web declarations remain separate where their User descriptors or UserConfig owners differ. The shared `MessagesController` owner and method name do not make the full fingerprint identical because the parameter type differs. The patch keeps the original local entitlement override behavior and does not claim server-side Premium services are unlocked.

Run static verification with:
`python tools/verify_telegram1350_premium.py /path/to/decompiled-apks`

No Gradle build, patcher execution, rebuilt APK or device test is claimed.
