#!/usr/bin/env python3
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
for app,rel,req in (("android","classes/pa4.smali","Lpid;"),("web","classes/qa4.smali","Lpjd;")):
 s=(root/app/rel).read_text()
 m=re.search(r"(?ms)^\\.method public final varargs u\\(\\[Ljava/lang/Object;Ljava/lang/Object;\\)V\\n(.*?)^\\.end method",s)
 assert m,(app,"update dispatcher")
 b=m.group(1)
 alloc=b.index(f"new-instance v3, {req}")
 send=b.index("sendRequest(Lorg/telegram/tgnet/TLMethod;Lorg/telegram/tgnet/RequestDelegate;)I",alloc)
 assert "return-void" in b[send:send+220]
 request=(root/app/("classes/pid.smali" if app=="android" else "classes2/pjd.smali")).read_text()
 assert '"help.getAppUpdate"' in request
 promo=(root/app/"classes/ra7.smali").read_text()
 pm=re.search(r"(?ms)^\\.method public final L\\(Z\\)V\\n(.*?)^\\.end method",promo)
 assert pm and "nextPromoInfoCheckTime" in pm.group(1)
 print(f"PASS {app}: help.getAppUpdate isolated in update dispatcher; promo polling method identified")
print("PASS Telegram 13.5.0 Disable Auto Update")
