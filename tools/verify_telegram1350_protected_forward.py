#!/usr/bin/env python3
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
profiles={
 "android":{"helper":"classes/i5a.smali","msg":"Lg27;","account":"Lg5;","params":"Lg5a;","loader":"Lp94;","image":"Lcm5;","file":"classes/p94.smali","location":"classes/cm5.smali","params_file":"classes/g5a.smali","account_file":"classes2/g5.smali"},
 "web":{"helper":"classes/h6a.smali","msg":"Lh27;","account":"Lh5;","params":"Lf6a;","loader":"Lq94;","image":"Lfm5;","file":"classes/q94.smali","location":"classes/fm5.smali","params_file":"classes/f6a.smali","account_file":"classes2/h5.smali"},
}
for app,p in profiles.items():
 base=root/app
 helper=(base/p["helper"]).read_text()
 assert f"p0(Ljava/util/ArrayList;JZZZII{p['msg']}IJJLr47;)I" in helper,(app,"protected forward p0")
 assert f"q0({p['params']})V" in helper,(app,"SendMessageParams enqueue")
 assert f"Z({p['account']}Ljava/lang/CharSequence;JJZII)V" in helper,(app,"rich text composer")
 assert "Y(" in helper and "a0(" in helper and " S(" in helper,(app,"media send methods")
 controller=(base/"classes/ra7.smali").read_text()
 assert ".method public static w1(I)Lra7;" in controller
 assert ".method public final y1(J)" in controller
 assert re.search(r"(?m)^\\.method public final q2\\("+re.escape("Lnib;" if app=="android" else "Lkjb;")+r"\\)Z$",controller)
 assert ".method public final f4(" in controller and "Ljava/util/ArrayList;" in controller
 loader=(base/p["file"]).read_text()
 for sig in ("I(I)"+p["loader"],"O(Lorg/telegram/tgnet/TLRPC$Message;)Ljava/io/File;","N(Lorg/telegram/tgnet/TLObject;Z)Ljava/io/File;","u(Lorg/telegram/tgnet/TLObject;)Ljava/lang/String;","V(Ljava/lang/String;)Z","a0(Lorg/telegram/tgnet/TLRPC$Document;Ljava/lang/Object;II)V","Y("+p["image"]+"Ljava/lang/Object;Ljava/lang/String;II)V","y(Ljava/util/ArrayList;IZLorg/telegram/tgnet/TLRPC$PhotoSize;Z)Lorg/telegram/tgnet/TLRPC$PhotoSize;"):
  assert sig in loader,(app,"FileLoader API",sig)
 location=(base/p["location"]).read_text()
 assert ".method public static i(" in location and p["image"] in location
 params=(base/p["params_file"]).read_text()
 assert f".method public static c(Ljava/lang/String;J{p['msg']}{p['msg']}" in params
 assert f".method public static b(" in params
 account=(base/p["account_file"]).read_text()
 assert f".method public static a(I){p['account']}" in account
 application=(base/"classes/org/telegram/messenger/a.smali").read_text()
 assert ".method public final onCreate()V" in application
 print(f"PASS {app}: protected-forward sender, rich-text params, account, controller, FileLoader, ImageLocation")
print("PASS Telegram 13.5.0 protected-forward Android/Web static mappings")
