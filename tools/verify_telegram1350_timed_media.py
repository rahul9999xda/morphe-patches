#!/usr/bin/env python3
from pathlib import Path
import re,sys

root=Path(sys.argv[1])
profiles={"android":("g27","nc7"),"web":("h27","oc7")}
def method(path,sig):
 text=path.read_text()
 match=re.search(r"(?ms)^\.method [^\n]* "+re.escape(sig)+r"\n(.*?)^\.end method",text)
 assert match,(path,sig)
 return match.group(1)

for app,(message_class,storage_class) in profiles.items():
 base=root/app
 message=(base/f"classes2/{message_class}.smali").read_text()
 classifier=method(base/f"classes2/{message_class}.smali","g6(Lorg/telegram/tgnet/TLRPC$Message;)Z")
 dialog_id=method(base/f"classes2/{message_class}.smali","E0(Lorg/telegram/tgnet/TLRPC$Message;)J")
 assert "ttl_seconds" in classifier and "TL_message_secret" in classifier
 assert "dialog_id:J" in dialog_id and "peer_id:" in dialog_id

 viewer_path=base/"classes2/org/telegram/ui/SecretMediaViewer.smali"
 viewer=viewer_path.read_text()
 assert f".field public j0:L{message_class};" in viewer
 close=method(viewer_path,"c(ZZ)Z")
 lines=[x.strip() for x in close.splitlines() if x.strip() and not x.strip().startswith(".line")]
 reads=[i for i,x in enumerate(lines) if x== "iget-object v1, v0, Lorg/telegram/ui/SecretMediaViewer;->q0:Ljava/lang/Runnable;"]
 assert len(reads)==1,(app,"q0 read",len(reads))
 runs=[i for i,x in enumerate(lines) if x=="invoke-interface {v1}, Ljava/lang/Runnable;->run()V" and i>reads[0] and i+1<len(lines) and lines[i+1].startswith("iput-object") and "->q0:Ljava/lang/Runnable;" in lines[i+1]]
 assert len(runs)==1,(app,"q0 expiry run followed by q0 reset",len(runs))

 raw=(base/"classes/org/telegram/tgnet/TLRPC$Message.smali").read_text()
 assert ".field public out:Z" in raw and ".field public id:I" in raw and ".field public media:Lorg/telegram/tgnet/TLRPC$MessageMedia;" in raw
 media=(base/"classes/org/telegram/tgnet/TLRPC$MessageMedia.smali").read_text()
 assert ".field public ttl_seconds:I" in media

 worker_path=base/f"classes/{storage_class}.smali"
 worker=method(worker_path,"run()V")
 assert worker.count("SELECT data, mid, date, uid, custom_params FROM messages_v2 WHERE mid IN (")==1
 assert f"L{storage_class};->d:J" in worker and f"L{storage_class};->c:Ljava/util/ArrayList;" in worker
 assert len(re.findall(r"(?m)^\s*packed-switch v\d+,",worker))==1
 # v22 is the audited scratch register: its first use is the stock const/16
 # after the injected guard, so the receiver in v0 can be restored safely.
 register_count=int(re.search(r"(?m)^\s*\.registers\s+(\d+)",worker).group(1))
 first_v22=next(i for i,line in enumerate(worker.splitlines()) if re.search(r"\bv22\b",line))
 assert register_count==24 and "const/16 v22, 0x1" in worker.splitlines()[first_v22]
 print(f"PASS {app}: g6/E0, viewer j0/q0 expiry callback, raw message fields, media TTL, scoped cleanup and safe v22 scratch")

print("PASS Telegram 13.5.0 timed-media retention Android/Web DEX mappings")
