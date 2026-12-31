# Telegram 1**6**.5.0 authentication and integrity fingerprint repair

Static DEX checks confirm:
- Android CodeSettings builder `Lxf6;->h(String)V`; Web `Lbg6;->h(String)V`. Both have the two expected `allow_firebase` writes and the `logout_tokens` field. The optional Prefer in-app login codes patch sets the first Firebase eligibility write false; it does not claim to force server-side SMS delivery.
- BuildVars initializers: Android `Lvy0;-><clinit>()V`; Web `Luy0;-><clinit>()V`. Both store the 1**6**.5.0 version string, a byte APP_ID field `d`, and String API hash field `e`.
- Each APK has exactly **six** `sget-byte` reads of the APP_ID field. The registered-credentials patch was corrected from the obsolete six-read expectation to six and replaces every verified read with a full-width constant.
- SafetyNet checks: Android `Lyf6;->K1(...)`; Web `Lcg6;->H1(...)`, both anchored by `basicIntegrity` and `ctsProfileMatch`.
- Both ConnectionsManager constructors retain exactly one Utilities.f(byte[]) certificate-hash source.

Run:
`python tools/verify_telegram1**6**50_auth_integrity.py /path/to/decompiled-apks`

No Gradle build, patcher execution, rebuilt APK or device test is claimed.
