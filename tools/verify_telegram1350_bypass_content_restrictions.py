#!/usr/bin/env python3
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
for app,owner,chat in (("android","Lnib;","classes/ra7.smali"),("web","Lkjb;","classes/ra7.smali")):
 source=(root/app/chat).read_text()
 sig=f"q2({owner})Z"
 blocks=re.findall(r"(?ms)^\\.method public final "+re.escape(sig)+r"\\n(.*?)^\\.end method",source)
 assert len(blocks)==1,(app,sig,len(blocks))
 body=blocks[0]
 assert f"iget-boolean" in body and f"{owner}->noforwards:Z" in body
 print(f"PASS {app}: MessagesController.q2(Chat)Z reads the mapped Chat.noforwards field")
print("PASS Telegram 13.5.0 Bypass Content Restrictions controller mapping")
