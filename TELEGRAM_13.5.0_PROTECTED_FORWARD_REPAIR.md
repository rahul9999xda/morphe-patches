# Telegram 13.5.0 protected-forward compatibility repair

## 13.5.0 mappings
- SendMessagesHelper: Android `Li5a;`, Web `Lh6a;`; protected-forward dispatch remains `p0(ArrayList,J,ZZZ,II,MessageObject,I,JJ,SendOptions)I`.
- MessagesController: `ra7`; account singleton `w1(I)`, Chat lookup `y1(J)`, no-forwards predicate `q2(Chat)`, Updates processing `f4(Updates,Z)`.
- FileLoader: Android `p94`, Web `q94`; cache paths `O(Message)` / `N(TLObject,Z)`, names `u(TLObject)`, loading state `V(String)`, document load `a0(Document,Object,II)`, photo load `Y(ImageLocation,Object,String,II)`, photo-size selection `y(ArrayList,1280,false,null,true)`.
- ImageLocation: Android `cm5`, Web `fm5`; `i(PhotoSize,Photo)`.
- Text composition: the 13.5.0 `SendMessageParams.c(...)` factory is used with the existing entity/webpage path; plain rich text continues through native `Z(AccountInstance,CharSequence,...)`.
- Startup install remains in Application.onCreate.

The Java runtime no longer selects 13.4.6 obfuscated owners or FileLoader/MessageController method names. The protected-forward interception bridge and its stock-query guard remain unchanged.

Static verifier: `tools/verify_telegram1350_protected_forward.py`. No Gradle build, patcher execution, APK rebuild or device regression test is claimed.
