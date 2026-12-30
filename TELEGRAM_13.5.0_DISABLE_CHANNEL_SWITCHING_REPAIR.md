# Telegram 13.5.0 Disable Channel Switching repair

Android target: `Lori1;->M4()V`; Web target: `Lpr1;->M4()V`. Both methods construct the navigation Bundle with the exact `pulled`, `dialog_filter_id`, and `dialog_folder_id` keys and set the pulled boolean. Their call sites are the pull gesture completion paths. The patch disables only this completion handler; general RecyclerView scrolling and ordinary touch handling are untouched.

Static verifier: `tools/verify_telegram1350_disable_channel_switching.py`. No Gradle/patcher/APK/device test is claimed.
