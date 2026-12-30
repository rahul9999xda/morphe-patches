#!/usr/bin/env python3
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
for app in ("android","web"):
 source=(root/app/"classes/ra7.smali").read_text()
 sig="X4(IIJJLjava/lang/String;)Z"
 blocks=re.findall(r"(?ms)^\\.method public final "+re.escape(sig)+r"\\n(.*?)^\\.end method",source)
 assert len(blocks)==1,(app,"X4",len(blocks))
 body=blocks[0]
 calls=re.findall(r"->sendRequest\\(Lorg/telegram/tgnet/TLMethod;Lorg/telegram/tgnet/RequestDelegate;I\\)I",body)
 assert len(calls)==2,(app,"sendRequest count",len(calls))
 req=(root/app/("classes2/ird.smali" if app=="android" else "classes2/isd.smali")).read_text()
 assert '"messages.setTyping"' in req,(app,"RPC name")
 print(f"PASS {app}: MessagesController.X4 has two messages.setTyping sendRequest paths")
print("PASS Telegram 13.5.0 Hide Typing")
