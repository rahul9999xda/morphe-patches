# Telegram 13.5.0 Anti-Delete migration

## Update-array path
Both profiles use `Lra7;->e4(ArrayList,ArrayList,ArrayList,Z,I)Z`. Android delete-update message lists are `Ldic;` and `Laic;`; Web uses `Lbjc;` and `Lyic;`. The patch suppresses only the two `messages` list appends and removes the associated chat key from the per-profile delete map (`Lfg6;` Android, `Ljg6;` Web), while preserving pts processing and unrelated updates.

## Push path
Both APKs retain `PushListenerController.lambda$processRemoteMessage$6` with `MESSAGE_DELETED`. Android dispatches through `Luo7;->M(Lfg6;Z)V`; Web through `Lwo7;->M(Ljg6;Z)V`. Only the false-flag remote-delete notification call is suppressed. The true-flag READ_REACTION branch and the separate storage update call `Lra7;->a0(JJ,ArrayList)V` remain intact.

## Secret chats
Android `Lov9;->m()V` and Web `Ljw9;->m()V` process the pending encrypted-message delete queue in field `h:ArrayList`. The queue is cleared before stock processing so sender-side deletion cannot erase received secret-chat history.

Static verifier: `tools/verify_telegram1350_anti_delete.py`. No Gradle build, patcher execution, APK rebuild, or device regression test is claimed.
