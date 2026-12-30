#!/usr/bin/env python3
from pathlib import Path
import re, sys
root=Path(sys.argv[1])
cases={
 "android":("classes/ra7.smali","Lra7;","X4(IIJJLjava/lang/String;)Z","Lird;"),
 "web":("classes/ra7.smali","Lra7;","X4(IIJJLjava/lang/String;)Z","Lisd;"),
}
for app,(rel,owner,sig,request) in cases.items():
 text=(root/app/rel).read_text()
 assert text.count(f".class public final {owner}")==1
 blocks=re.findall(r"(?ms)^\.method public final "+re.escape(sig)+r"\n(.*?)^\.end method",text)
 assert len(blocks)==1,(app,"sendTyping method",len(blocks))
 body=blocks[0]
 assert body.count("->sendRequest(Lorg/telegram/tgnet/TLMethod;Lorg/telegram/tgnet/RequestDelegate;I)I") == 2,(app,"request allocation")
 assert f"{request}->action:" in body,(app,"typing action field")
 assert body.count("->sendRequest(Lorg/telegram/tgnet/TLMethod;Lorg/telegram/tgnet/RequestDelegate;I)I")==1,(app,"sendRequest count")
 request_source=(root/app/("classes2/ird.smali" if app=="android" else "classes2/isd.smali")).read_text()
 assert '"messages.setTyping"' in request_source,(app,"RPC name")
 print(f"PASS {app}: {owner}->{sig} builds {request} messages.setTyping request; controller dispatch uniquely identified")
print("PASS Telegram 13.5.0 Android/Web Hide Typing mapping")
