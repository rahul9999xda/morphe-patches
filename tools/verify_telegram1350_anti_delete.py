#!/usr/bin/env python3
from pathlib import Path
import re,sys

root=Path(sys.argv[1])
profiles={
 "android":{"delete_fields":{"Ldic;","Laic;"},"delete_map":"Lfg6;","notify":"Luo7;","queue":"Lov9;"},
 "web":{"delete_fields":{"Lbjc;","Lyic;"},"delete_map":"Ljg6;","notify":"Lwo7;","queue":"Ljw9;"},
}
for app,p in profiles.items():
 base=root/app
 controller=(base/"classes/ra7.smali").read_text()
 update=re.search(r"(?ms)^\\.method public final e4\\(Ljava/util/ArrayList;Ljava/util/ArrayList;Ljava/util/ArrayList;ZI\\)Z\\n(.*?)^\\.end method",controller)
 assert update,(app,"MessagesController.e4")
 instructions=[x.strip() for x in update.group(1).splitlines() if x.strip() and not x.strip().startswith((".",":"))]
 selected=[]
 for i,line in enumerate(instructions):
  if "Ljava/util/ArrayList;->addAll(Ljava/util/Collection;)Z" not in line or i==0: continue
  field=re.search(r"(L[^;]+;)->messages:Ljava/util/ArrayList;",instructions[i-1])
  if field and field.group(1) in p["delete_fields"]: selected.append(field.group(1))
 assert len(selected)==2 and set(selected)==p["delete_fields"],(app,"delete-message list appends",selected)

 delete_map=next(base.rglob(p["delete_map"][1:-1]+".smali")).read_text()
 assert ".method public final f(J)Ljava/lang/Object;" in delete_map
 assert ".method public final l(J)V" in delete_map

 push=(base/"classes/org/telegram/messenger/PushListenerController.smali").read_text()
 parser=re.search(r"(?ms)^\\.method private static lambda\\$processRemoteMessage\\$6\\(Ljava/lang/String;Ljava/lang/String;J\\)V\\n(.*?)^\\.end method",push)
 assert parser,(app,"remote MESSAGE_DELETED parser")
 body=parser.group(1)
 assert "MESSAGE_DELETED" in body
 assert f"{p['notify']}->M({p['delete_map']}Z)V" in body
 assert "Lra7;->w1(I)Lra7;" in body
 assert "Lra7;->a0(JJLjava/util/ArrayList;)V" in body

 queue_file=next(base.rglob(p["queue"][1:-1]+".smali"))
 queue=queue_file.read_text()
 method=re.search(r"(?ms)^\\.method public final m\\(\\)V\\n(.*?)^\\.end method",queue)
 assert method,(app,"secret-chat pending-delete queue")
 first=next(x.strip() for x in method.group(1).splitlines() if x.strip() and not x.strip().startswith((".",":")))
 assert f"->{ 'h' }:Ljava/util/ArrayList;" in first,(app,"pending-delete queue field",first)
 assert ".field public h:Ljava/util/ArrayList;" in queue

 print(f"PASS {app}: update-array deletes, delete map, push notification/storage route, secret-chat queue")
print("PASS Telegram 13.5.0 Anti-Delete Android/Web mappings")
