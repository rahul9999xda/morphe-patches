#!/usr/bin/env python3
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
for app,rel,sig,request,helper,params in (
 ("android","classes/i5a.smali",r"j0\\(JLg27;Z\\)Z","Lyqd;","Li5a;->M","Lg27;"),
 ("web","classes/h6a.smali",r"j0\\(JLh27;Z\\)Z","Lyrd;","Lh6a;->M","Lh27;"),
):
 s=(root/app/rel).read_text()
 m=re.search(r"(?ms)^\\.method public final "+sig+r"\\n(.*?)^\\.end method",s)
 assert m,(app,"j0 screenshot action method")
 body=m.group(1)
 assert f"new-instance v4, {request}" in body,(app,"request allocation")
 assert "messages.sendScreenshotNotification" in (root/app/("classes/yqd.smali" if app=="android" else "classes/yrd.smali")).read_text()
 calls=[x for x in body.splitlines() if helper in x]
 assert len(calls)==1,(app,"send helper call count",len(calls))
 assert params in calls[0]
 print(f"PASS {app}: screenshot RPC created and passed through one isolated send helper")
print("PASS Telegram 13.5.0 Anti Screenshot Notification")
