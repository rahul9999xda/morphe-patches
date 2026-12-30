# Telegram 13.5.0 Bypass Content Restrictions repair

Both APKs use `Lra7;->q2(Chat)Z` for the Chat no-forwards predicate: Android Chat descriptor `Lnib;`, Web Chat descriptor `Lkjb;`. The patch keeps the explicit `MorpheProtectedForward.isStockQuery()` gate, forces only the noforwards predicate false outside stock queries, and patches application-level Message/Chat noforwards field reads. Generated serializers, protocol objects and MessageObject's independent secret/view-once/service forwardability checks remain untouched.

Static verifier: `tools/verify_telegram1350_bypass_content_restrictions.py`. No Gradle/patcher/APK/device test is claimed.
