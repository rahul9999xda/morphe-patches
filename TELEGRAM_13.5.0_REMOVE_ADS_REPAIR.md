# Telegram 13.5.0 Remove Ads repair

Both APKs use MessagesController `Lra7;->R1(J)Loa7;` as the sponsored-message cache loader. Android allocates `Lbod;`; Web allocates `Lbpd;`; both request classes identify the RPC as `messages.getSponsoredMessages`. The method preserves and returns a cache wrapper, so the repair NOPs only the network sendRequest invoke and keeps the wrapper/cache path intact. Both APKs retain `VideoAds.load()V`; the patch disables this video-ad loading entry point.

Static DEX checks are included in `tools/verify_telegram1350_remove_ads.py`. This is not a Gradle/patcher/APK/device test.
