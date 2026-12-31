# Telegram 13.5.0 Premium fingerprint restoration

Both supplied APKs were inspected from their DEX bytecode.

## Automatic translation
- Android and Web share the same exact owner/method descriptor: `Lra7;->Q2()Z`.
- Android reads `Lis;->b3:Ltp2;`; Web reads `Lks;->b3:Lyp2;`.
- Those preference objects are initialized from the `translations_auto_enabled` / `translationsAutoEnabled` setting.
- The method returns false only when the configured value is `disabled`; the patch now forces this client-side gate to true.

## Device performance class
- Android: `Liba;->o()I`.
- Web: `Lgca;->o()I`.
- Both methods return the override class when set, otherwise the persisted/detected device class. The Premium patch now forces the established value 2.

The patch continues to apply the three existing Premium entitlement gates (MessagesController and UserConfig) and adds the two missing Premium conveniences. Compatibility remains limited to Android 13.5.0 / 74941 and Telegram Web 13.5.0 / 74949.

## CI
Added `.github/workflows/telegram-13.5.0-migration.yml`. It runs on every push to the migration branch and can also be manually dispatched. It builds the complete MPP using `./gradlew :patches:buildTelegramMpp`, then uploads ZIP and MPP artifacts.

The workflow is triggered by the commit that adds it. The workflow result must be checked after GitHub Actions starts; no successful build is claimed until the run completes.
