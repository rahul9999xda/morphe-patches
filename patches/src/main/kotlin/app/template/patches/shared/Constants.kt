package app.template.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

/**
 * Telegram-only compatibility definitions for this personal/testing repository.
 */
object Constants {
    val TELEGRAM_COMPATIBILITY = Compatibility(
        name = "Telegram",
        packageName = "org.telegram.messenger",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x2CA5E0,
        targets = listOf(
            AppTarget(version = "13.4.0", versionCode = 73711),
            AppTarget(version = "13.4.1", versionCode = 73821),
            AppTarget(version = "13.4.2", versionCode = 73941),
            AppTarget(version = "13.4.3", versionCode = 74031),
            AppTarget(version = "13.4.4", versionCode = 74071),
        )
    )

    val TELEGRAM_PLUS_COMPATIBILITY = Compatibility(
        name = "Telegram Plus",
        packageName = "org.telegram.plus",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x2CA5E0,
        targets = listOf(
            AppTarget(version = "13.1.1.1", versionCode = 22648),
            AppTarget(version = "13.4.0.0", versionCode = 22768),
            AppTarget(version = "13.4.3.0", versionCode = 22798),
        )
    )

    val TELEGRAM_WEB_COMPATIBILITY = Compatibility(
        name = "Telegram Web",
        packageName = "org.telegram.messenger.web",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x2CA5E0,
        targets = listOf(
            AppTarget(version = "13.4.0", versionCode = 73719),
            AppTarget(version = "13.4.1", versionCode = 73829),
            AppTarget(version = "13.4.2", versionCode = 73949),
            AppTarget(version = "13.4.3", versionCode = 74039),
            AppTarget(version = "13.4.4", versionCode = 74079),
        )
    )
}