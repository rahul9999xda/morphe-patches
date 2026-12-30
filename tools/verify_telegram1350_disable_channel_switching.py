#!/usr/bin/env python3
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
for app,rel,owner in (("android","classes2/or1.smali","Lori1;"),("web","classes2/pr1.smali","Lpr1;")):
 s=(root/app/rel).read_text()
 m=re.search(r"(?ms)^\\.method public final M4\\(\\)V\\n(.*?)^\\.end method",s)
 assert m,(app,"M4")
 b=m.group(1)
 for key in ('pulled','dialog_filter_id','dialog_folder_id'): assert f'"{key}"' in b,(app,key)
 assert b.count("->putBoolean(Ljava/lang/String;Z)V")==2
 print(f"PASS {app}: {owner}.M4 is the pull-navigation completion handler")
print("PASS Telegram 13.5.0 Disable Channel Switching")
