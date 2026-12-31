#!/usr/bin/env python3
from pathlib import Path
import re,sys

root=Path(sys.argv[1])
profiles={
 "android":{"login":"classes2/xf6.smali","build":"classes/vy0.smali","build_owner":"Lvy0;","safety":"classes2/yf6.smali","safety_sig":"K1(Ljava/lang/String;Lmtc;Landroid/os/Bundle;ZLnq9;)V"},
 "web":{"login":"classes2/bg6.smali","build":"classes/uy0.smali","build_owner":"Luy0;","safety":"classes2/cg6.smali","safety_sig":"H1(Ljava/lang/String;Lkuc;Landroid/os/Bundle;ZLir9;)V"},
}
def body(path,sig):
 s=path.read_text(); m=re.search(r"(?ms)^\.method [^\n]* "+re.escape(sig)+r"\n(.*?)^\.end method",s); assert m,(path,sig); return m.group(1)
for app,p in profiles.items():
 base=root/app
 login=body(base/p["login"],"h(Ljava/lang/String;)V")
 assert login.count("allow_firebase:Z")==2 and "logout_tokens" in login
 build=(base/p["build"]).read_text()
 assert ".field public static final d:B" in build and ".field public static final e:Ljava/lang/String;" in build
 init=body(base/p["build"],"<clinit>()V")
 assert "13.5.0" in init and "sput-byte" in init and "sput-object" in init
 reads=0
 for d in base.glob("classes*"):
  if not d.is_dir():
   continue
  for f in d.rglob("*.smali"):
   reads += len(re.findall(rf"sget-byte [vp]\d+, {re.escape(p['build_owner'])}->d:B",f.read_text(errors="ignore")))
 assert reads==6,(app,"APP_ID byte reads",reads)
 safety=body(base/p["safety"],p["safety_sig"])
 assert "basicIntegrity" in safety and "ctsProfileMatch" in safety and safety.count("optBoolean")>=2
 connection=(base/"classes/org/telegram/tgnet/ConnectionsManager.smali").read_text()
 ctor=body(base/"classes/org/telegram/tgnet/ConnectionsManager.smali","<init>(I)V")
 assert ctor.count("Lorg/telegram/messenger/Utilities;->f([B)Ljava/lang/String;")==1
 print(f"PASS {app}: CodeSettings, BuildVars API ID/hash, SafetyNet and certificate source")
print("PASS Telegram 13.5.0 auth/integrity Android-Web mappings")
