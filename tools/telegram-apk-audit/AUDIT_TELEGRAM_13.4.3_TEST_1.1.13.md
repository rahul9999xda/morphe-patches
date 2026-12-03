# Telegram 13.4.3 Android — test.1.1.13 audit

Clean APK SHA-256: a4af3153cfd5b3d36838e259a4ac5198008c6f8895f06185cfc99325dea4014c
Patched APK SHA-256: ab31161c60b847e834357aa7687738e787e4f7aea7b91ea3dd7b640c81bc97c5

## Confirmed startup defect
Stock Application.onCreate has 397 code units; patched has 400. The patched method calls Lxi7;->a(Lti7;I)V at code-unit 359 with v0 as the NotificationCenter receiver, then calls MorpheForwardingRuntime.install(I)V at 362 with v0. There is no constant load between them. install(I) expects an integer, so the reference register can trigger DEX verification failure during application startup.

The test source used const/4 for profile 8/9. const/4 is signed four-bit and cannot encode positive 8 or 9. Repair: const/16 for those profiles plus a post-insertion assertion checking the constant value and exact invoke register.

## Anti-Delete structural audit
- Ld87;->X3(ArrayList, ArrayList, ArrayList, boolean, int)Z: stock and patched both 7,913 code units; zero try blocks. Two Lbd6;->l(J)V calls at offsets 1071 and 3198 reuse their preceding map getter register triplets; wide-key pairs are contiguous.
- PushListenerController.lambda$processRemoteMessage$6(String, String, long)V: stock and patched both 10,314 code units and 73 try blocks. Delete callback at 1504 becomes three NOPs; reaction callback at 1637 remains.
- ProfileActivity.createView(Context) has one attachToProfileView hook at 3767; size 3,772 -> 3,780 units.

Main retains older legacy paths and lacks 13.4.3 mappings; test adds version-specific 13.4.3 paths while preserving legacy branches. No Gradle MPP build, rebuilt APK, install or device test is claimed. If Anti-Delete still crashes after the startup fix, capture the complete logcat FATAL EXCEPTION stack trace.