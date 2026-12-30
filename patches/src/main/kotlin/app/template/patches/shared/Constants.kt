package app.template.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

/**
 * Version-locked Telegram Android/Web targets. Legacy 13.4.6 constants remain
 * available while each patch opts into the independently verified 13.5.0 pair
 * only after its own Android and Web fingerprints have been migrated.
 */
object Constants {
    val TELEGRAM_COMPATIBILITY = Compatibility(
        name = "Telegram",
        packageName = "org.telegram.messenger",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x2CA5E0,
        targets = listOf(AppTarget(version = "13.4.6", versionCode = 74211)),
    )

    val TELEGRAM_WEB_COMPATIBILITY = Compatibility(
        name = "Telegram Web",
        packageName = "org.telegram.messenger.web",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x2CA5E0,
        targets = listOf(AppTarget(version = "13.4.6", versionCode = 74219)),
    )

    // Independently verified Telegram 13.5.0 targets. These are intentionally
    // separate from the 13.4.6 constants so only migrated patches opt in.
    val TELEGRAM_1350_COMPATIBILITY = Compatibility(
        name = "Telegram",
        packageName = "org.telegram.messenger",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x2CA5E0,
        targets = listOf(AppTarget(version = "13.5.0", versionCode = 74941)),
    )

    val TELEGRAM_WEB_1350_COMPATIBILITY = Compatibility(
        name = "Telegram Web",
        packageName = "org.telegram.messenger.web",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x2CA5E0,
        targets = listOf(AppTarget(version = "13.5.0", versionCode = 74949)),
    )

}
