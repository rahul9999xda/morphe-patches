#!/usr/bin/env python3
from pathlib import Path
import sys

root=Path(sys.argv[1])
profiles={
 "android":{"helper":"i5a","message":"Lg27;","account":"Lg5;","params":"Lg5a;","loader":"p94","image":"Lcm5;","chat":"Lnib;","updates":"Lymc;","helper_file":"classes/i5a.smali","account_file":"classes2/g5.smali","params_file":"classes/g5a.smali","loader_file":"classes/p94.smali","image_file":"classes/cm5.smali","message_file":"classes2/g27.smali","chat_file":"classes/nib.smali"},
 "web":{"helper":"h6a","message":"Lh27;","account":"Lh5;","params":"Lf6a;","loader":"q94","image":"Lfm5;","chat":"Lkjb;","updates":"Lwnc;","helper_file":"classes/h6a.smali","account_file":"classes2/h5.smali","params_file":"classes/f6a.smali","loader_file":"classes/q94.smali","image_file":"classes/fm5.smali","message_file":"classes2/h27.smali","chat_file":"classes/kjb.smali"},
}
for app,p in profiles.items():
 base=root/app
 helper=(base/p["helper_file"]).read_text()
 assert f".method public static B(I)L{p['helper']};" in helper
 assert f"p0(Ljava/util/ArrayList;JZZZII{p['message']}IJJLr47;)I" in helper
 assert f"q0({p['params']})V" in helper
 assert f"Z({p['account']}Ljava/lang/CharSequence;JJZII)V" in helper
 assert f"Y({p['account']}Ljava/lang/String;Ljava/lang/String;Landroid/net/Uri;J{p['message']}{p['message']}" in helper
 assert f"a0(IIJJJJ{p['account']}" in helper
 assert f"S({p['account']}Ljava/lang/String;Ljava/lang/String;Landroid/net/Uri;Ljava/lang/String;Ljava/lang/String;J{p['message']}{p['message']}" in helper

 controller=(base/"classes/ra7.smali").read_text()
 assert ".method public static w1(I)Lra7;" in controller
 assert f".method public final y1(J){p['chat']}" in controller
 assert f".method public final q2({p['chat']})Z" in controller
 assert f".method public final f4({p['updates']}Z)V" in controller

 account=(base/p["account_file"]).read_text()
 assert f".method public static a(I){p['account']}" in account
 params=(base/p["params_file"]).read_text()
 assert f".method public static c(Ljava/lang/String;J{p['message']}{p['message']}" in params

 loader=(base/p["loader_file"]).read_text()
 for sig in (
  f"I(I)L{p['loader']};",
  "O(Lorg/telegram/tgnet/TLRPC$Message;)Ljava/io/File;",
  "N(Lorg/telegram/tgnet/TLObject;Z)Ljava/io/File;",
  "u(Lorg/telegram/tgnet/TLObject;)Ljava/lang/String;",
  "V(Ljava/lang/String;)Z",
  "a0(Lorg/telegram/tgnet/TLRPC$Document;Ljava/lang/Object;II)V",
  f"Y({p['image']}Ljava/lang/Object;Ljava/lang/String;II)V",
  "y(Ljava/util/ArrayList;IZLorg/telegram/tgnet/TLRPC$PhotoSize;Z)Lorg/telegram/tgnet/TLRPC$PhotoSize;",
 ):
  assert sig in loader,(app,"FileLoader",sig)
 image=(base/p["image_file"]).read_text()
 assert f".method public static i(Lorg/telegram/tgnet/TLRPC$PhotoSize;Lorg/telegram/tgnet/TLRPC$Photo;){p['image']}" in image
 message=(base/p["message_file"]).read_text()
 assert ".field public k:Lorg/telegram/tgnet/TLRPC$Message;" in message
 assert ".field public v:Ljava/lang/CharSequence;" in message
 chat=(base/p["chat_file"]).read_text()
 assert ".field public noforwards:Z" in chat
 application=(base/"classes/org/telegram/messenger/a.smali").read_text()
 assert ".method public final onCreate()V" in application
 print(f"PASS {app}: protected-forward, text/params, photo/document/story, controller, FileLoader and Chat/MessageObject mappings")
print("PASS Telegram 13.5.0 protected-forward Android/Web runtime mappings")
