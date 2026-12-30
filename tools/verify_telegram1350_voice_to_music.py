#!/usr/bin/env python3
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
for app,rel in (("android","classes2/g27.smali"),("web","classes2/h27.smali")):
 s=(root/app/rel).read_text()
 m=re.search(r"(?ms)^\\.method public static W3\\(Lorg/telegram/tgnet/TLRPC\\$Document;\\)Z\\n(.*?)^\\.end method",s)
 assert m,(app,"W3(Document)Z")
 b=m.group(1)
 assert "TL_documentAttributeAudio" in b and "DocumentAttribute;->voice:Z" in b
 assert "mime_type" in b and "audio/flac" in b
 assert ".registers 6" in b
 print(f"PASS {app}: W3(Document)Z tests audio voice flag and preserves stock MIME classifier")
print("PASS Telegram 13.5.0 Voice to Music")
