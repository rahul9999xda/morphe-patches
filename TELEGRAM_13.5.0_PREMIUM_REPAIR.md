# Telegram 13.5.0 Premium gates

Verified targets:
- Android MessagesController: `Lra7;->J2(Lknc;)Z`
- Web MessagesController: `Lra7;->J2(Lioc;)Z`
- Android UserConfig: `Llte;->p()Z` and `n()Z`
- Web UserConfig: `Lsue;->p()Z` and `n()Z`

Each method reads the profile's User.premium flag or aggregates account premium state. The patch now forces only these three client-side entitlement gates true. The old 13.4.6 translations and device-performance accessors are not carried forward because their 13.5.0 equivalents have not been verified; the migration does not falsely patch the unrelated new MessagesController.N2() sponsored-enabled method. This is a scoped entitlement repair, not a claim that every server-gated Premium service is unlocked.

Static DEX mapping only; no Gradle/patcher/APK/device test is claimed.
