#!/usr/bin/env python3
from pathlib import Path
import re,sys

root=Path(sys.argv[1])
profiles={
 "android":{"helper":"i5a","message":"Lg27;","send":"Lv4a;","channel":"or1","chat":"Lnib;","message_file":"classes2/g27.smali","helper_file":"classes/i5a.smali","channel_file":"classes2/or1.smali"},
 "web":{"helper":"h6a","message":"Lh27;","send":"Ls5a;","channel":"pr1","chat":"Lkjb;","message_file":"classes2/h27.smali","helper_file":"classes/h6a.smali","channel_file":"classes2/pr1.smali"},
}
for app,p in profiles.items():
 base=root/app
 helper=(base/p["helper_file"]).read_text()
 sender=f"j0(J{p['message']}Z)Z"
 m=re.search(r"(?ms)^\\.method public final "+re.escape(sender)+r"\\n(.*?)^\\.end method",helper)
 assert m,(app,"screenshot sender",sender)
 body=m.group(1)
 dispatch=f"{p['helper']};->M(Lorg/telegram/tgnet/TLMethod;{p['message']}Ljava/lang/String;{p['send']}Ljava/lang/Object;Ljava/util/HashMap;Z)V"
 assert body.count(dispatch)==1,(app,"screenshot dispatch call",body.count(dispatch))

 channel=(base/p["channel_file"]).read_text()
 m=re.search(r"(?ms)^\\.method public final M4\\(Ljava/lang/String;Z\\)V\\n(.*?)^\\.end method",channel)
 assert m,(app,"channel-switch handler")
 body=m.group(1)
 for key in ("pulled","dialog_filter_id","dialog_folder_id","putBoolean"):
  assert key in body,(app,"channel-switch key",key)

 message=(base/p["message_file"]).read_text()
 voice=re.search(r"(?ms)^\\.method public static W3\\(Lorg/telegram/tgnet/TLRPC\\$Document;\\)Z\\n(.*?)^\\.end method",message)
 assert voice,(app,"Document.isMusic")
 assert ".registers 6" in voice.group(1) and "voice:Z" in voice.group(1)
 assert "TL_documentAttributeAudio" in voice.group(1)

 controller=(base/"classes/ra7.smali").read_text()
 assert f".method public final q2({p['chat']})Z" in controller
 chat_file=base/("classes2/nib.smali" if app=="android" else "classes2/kjb.smali")
 assert ".field public noforwards:Z" in chat_file.read_text()
 raw=(base/"classes/org/telegram/tgnet/TLRPC$Message.smali").read_text()
 assert ".field public noforwards:Z" in raw
 print(f"PASS {app}: screenshot dispatch, channel-switch completion, voice attribute and no-forwards gates")
print("PASS Telegram 13.5.0 content/privacy Android-Web DEX mappings")
