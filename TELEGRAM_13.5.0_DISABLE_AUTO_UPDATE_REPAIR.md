# Telegram 13.5.0 Disable Auto-update repair

Android dispatcher: `Lpa4;->u(Object[],Object)V`, request `Lpid;`. Web dispatcher: `Lqa4;->u(Object[],Object)V`, request `Lpjd;`. Both request classes identify the RPC as `help.getAppUpdate`. The patch identifies the request allocation register, then suppresses only the matching `ConnectionsManager.sendRequest(TLMethod, RequestDelegate)` followed by the method's immediate return, preserving all other requests in the shared dispatcher.

Both profiles also use `Lra7;->L(Z)V` for promo-info polling, verified by the `nextPromoInfoCheckTime` preference key. The patch disables that poll without changing other controller operations.

Static verifier: `tools/verify_telegram1350_disable_auto_update.py`. No Gradle/patcher/APK/device test is claimed.
