#!/usr/bin/env python3
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
for app,owner,req in (("android","La94;","Lbod;"),("web","Lb94;","Lbpd;")):
 p=root/app/"classes/ra7.smali"; s=p.read_text()
 m=re.search(r"(?ms)^\\.method public final R1\\(J\\)Loa7;\\n(.*?)^\\.end method",s)
 assert m,(app,"R1(J) cache loader")
 body=m.group(1)
 assert f"new-instance v0, {req}" in body,(app,"sponsored request allocation")
 assert body.count("->sendRequest(Lorg/telegram/tgnet/TLMethod;Lorg/telegram/tgnet/RequestDelegate;)I")==1
 assert '"messages.getSponsoredMessages"' in (root/app/("classes/bod.smali" if app=="android" else "classes/bpd.smali")).read_text()
 video=(root/app/"classes/org/telegram/messenger/video/VideoAds.smali").read_text()
 assert ".method private load()V" in video
 print(f"PASS {app}: R1 preserves cache wrapper; one sponsored request; VideoAds.load exists")
print("PASS Telegram 13.5.0 Remove Ads")
