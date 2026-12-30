#!/usr/bin/env python3
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
profiles={
 "android":{"chat":"Ldic;","channel":"Laic;","map":"Lfg6;","notif":"Luo7;","queue":"Lov9;"},
 "web":{"chat":"Lbjc;","channel":"Lyic;","map":"Ljg6;","notif":"Lwo7;","queue":"Ljw9;"},
}
for app,p in profiles.items():
 base=root/app
 mc=p["map"]
 update=(base/"classes/ra7.smali").read_text()
 um=re.search(r"(?ms)^\\.method public final e4\\(Ljava/util/ArrayList;Ljava/util/ArrayList;Ljava/util/ArrayList;ZI\\)Z\\n(.*?)^\\.end method",update)
 assert um,(app,"e4 update processor")
 ub=um.group(1)
 assert f"{p['chat']}->messages:Ljava/util/ArrayList;" in ub
 assert f"{p['channel']}->messages:Ljava/util/ArrayList;" in ub
 assert ub.count("Ljava/util/ArrayList;->addAll(Ljava/util/Collection;)Z")>=2
 for method,sig in (("f","(J)Ljava/lang/Object;"),("l","(J)V")):
  assert f".method public final {method}{sig}" in (base/f"classes/{mc[1:-1]}.smali").read_text(),(app,"delete map "+method)
 push=(base/"classes/org/telegram/messenger/PushListenerController.smali").read_text()
 pm=re.search(r"(?ms)^\\.method private static lambda\\$processRemoteMessage\\$6\\(Ljava/lang/String;Ljava/lang/String;J\\)V\\n(.*?)^\\.end method",push)
 assert pm,(app,"push parser")
 pb=pm.group(1)
 assert "MESSAGE_DELETED" in pb
 assert pb.count(f"{p['notif']}->M({mc}Z)V")==2
 assert pb.count("Lra7;->a0(JJLjava/util/ArrayList;)V")==1
 queue=(base/f"classes/{p['queue'][1:-1]}.smali").read_text()
 qm=re.search(r"(?ms)^\\.method public final m\\(\\)V\\n(.*?)^\\.end method",queue)
 assert qm,(app,"SecretChatHelper m()V")
 qb=qm.group(1)
 assert f"{p['queue']}->h:Ljava/util/ArrayList;" in qb
 assert qb.count("Ljava/util/ArrayList;->clear()V")==1
 print(f"PASS {app}: e4 cloud deletes, push MESSAGE_DELETED route, map get/remove, SecretChatHelper queue")
print("PASS Telegram 13.5.0 Android/Web Anti-Delete mappings")
