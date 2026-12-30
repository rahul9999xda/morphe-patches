# Telegram 13.5.0 Anti-screenshot Notification repair

Android uses `Li5a;->j0(JLg27;Z)Z` and Web uses `Lh6a;->j0(JLh27;Z)Z`. They create the profile-specific TLMethod (`Lyqd;` Android, `Lyrd;` Web), whose RPC name is `messages.sendScreenshotNotification`, then pass it through the single typed helper call (`Li5a;->M` / `Lh6a;->M`). The patch replaces only that helper invoke with equal-width NOPs; other message actions, local service-message updates and secret-chat handling remain unchanged.

Static verifier: `tools/verify_telegram1350_anti_screenshot.py`. No Gradle/patcher/APK/device test is claimed.
