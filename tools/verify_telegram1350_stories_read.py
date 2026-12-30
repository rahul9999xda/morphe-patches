#!/usr/bin/env python3
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
cases={
 "android":("classes2/b2b.smali","X(Li6c;Lorg/telegram/tgnet/tl/TL_stories$StoryItem;Z)Z","Lnyd;"),
 "web":("classes2/u2b.smali","X(Lf7c;Lorg/telegram/tgnet/tl/TL_stories$StoryItem;Z)Z","Lrzd;"),
}
for app,(rel,sig,request) in cases.items():
 source=(root/app/rel).read_text()
 blocks=re.findall(r"(?ms)^\\.method public final "+re.escape(sig)+r"\\n(.*?)^\\.end method",source)
 assert len(blocks)==1,(app,"Stories sender",len(blocks))
 body=blocks[0]
 assert f"new-instance p0, {request}" in body,(app,"request allocation")
 assert body.count("->sendRequest(Lorg/telegram/tgnet/TLMethod;Lorg/telegram/tgnet/RequestDelegate;)I")==1
 assert "max_read_id" in body
 req=(root/app/("classes2/nyd.smali" if app=="android" else "classes2/rzd.smali")).read_text()
 assert '"stories.readStories"' in req
 print(f"PASS {app}: exact sender, local max_read_id update, one stories.readStories send")
print("PASS Telegram 13.5.0 Hide Stories Read")
