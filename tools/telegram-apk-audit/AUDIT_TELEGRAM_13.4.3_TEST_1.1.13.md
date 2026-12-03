# Telegram 13.4.3 forensic note

The reusable toolkit has been changed to clean-APK and source-only operation. The earlier binary investigation found a Morphe startup injection register mismatch in a patched artifact; that historical comparison is not needed by the current toolkit.

Previously examined clean Android APK SHA-256:
a4af3153cfd5b3d36838e259a4ac5198008c6f8895f06185cfc99325dea4014c

For new updates, discover method descriptors independently from clean Android and Web APKs, inspect source/fingerprint uniqueness, then run the MPP build. Static DEX inspection alone cannot establish runtime correctness.
