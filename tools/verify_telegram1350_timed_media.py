#!/usr/bin/env python3
from pathlib import Path
import re, sys

root = Path(sys.argv[1])
profiles = {
    "android": {"message": "g27", "storage": "nc7", "read_normal": "dpd", "read_channel": "zed"},
    "web": {"message": "h27", "storage": "oc7", "read_normal": "dqd", "read_channel": "zfd"},
}

def method(path, signature):
    text = path.read_text()
    match = re.search(r"(?ms)^\.method [^\n]* " + re.escape(signature) + r"\n(.*?)^\.end method", text)
    assert match, (path, signature)
    return match.group(1)

for app, profile in profiles.items():
    alias = "a" if app == "android" else "w"
    candidates = [root / app, root / f"{alias}_smali", root / alias]
    base = next((candidate for candidate in candidates if candidate.is_dir()), None)
    assert base is not None, f"Missing {app} disassembly under {root}; tried {candidates}"
    message_path = base / f"classes2/{profile['message']}.smali"
    classifier = method(message_path, "g6(Lorg/telegram/tgnet/TLRPC$Message;)Z")
    dialog_id = method(message_path, "E0(Lorg/telegram/tgnet/TLRPC$Message;)J")
    assert "ttl_seconds" in classifier and "TL_message_secret" in classifier
    assert "TL_messageMediaPaidMedia" in classifier
    assert "dialog_id:J" in dialog_id and "peer_id:" in dialog_id

    controller_path = base / "classes/ra7.smali"
    read_contents = method(controller_path, f"E3(L{profile['message']};)V")
    assert f"new-instance" in read_contents
    assert f"L{profile['read_normal']};" in read_contents
    assert f"L{profile['read_channel']};" in read_contents
    assert "sendRequest" in read_contents

    viewer_path = base / "classes2/org/telegram/ui/SecretMediaViewer.smali"
    viewer = viewer_path.read_text()
    assert f".field public j0:L{profile['message']};" in viewer
    close = method(viewer_path, "c(ZZ)Z")
    lines = [x.strip() for x in close.splitlines() if x.strip() and not x.strip().startswith(".line")]
    reads = [i for i, x in enumerate(lines)
             if x == "iget-object v1, v0, Lorg/telegram/ui/SecretMediaViewer;->q0:Ljava/lang/Runnable;"]
    assert len(reads) == 1, (app, "q0 read", len(reads))
    runs = [i for i, x in enumerate(lines)
            if x == "invoke-interface {v1}, Ljava/lang/Runnable;->run()V"
            and i > reads[0] and i + 1 < len(lines)
            and lines[i + 1].startswith("iput-object")
            and "->q0:Ljava/lang/Runnable;" in lines[i + 1]]
    assert len(runs) == 1, (app, "q0 stock UI teardown callback", len(runs))

    raw = (base / "classes/org/telegram/tgnet/TLRPC$Message.smali").read_text()
    assert ".field public out:Z" in raw and ".field public id:I" in raw
    assert ".field public media:Lorg/telegram/tgnet/TLRPC$MessageMedia;" in raw
    media = (base / "classes/org/telegram/tgnet/TLRPC$MessageMedia.smali").read_text()
    assert ".field public ttl_seconds:I" in media

    worker_path = base / f"classes/{profile['storage']}.smali"
    worker = method(worker_path, "run()V")
    assert worker.count("SELECT data, mid, date, uid, custom_params FROM messages_v2 WHERE mid IN (") == 1
    assert f"L{profile['storage']};->d:J" in worker
    assert f"L{profile['storage']};->c:Ljava/util/ArrayList;" in worker
    assert len(re.findall(r"(?m)^\s*packed-switch v\d+,", worker)) == 1
    register_count = int(re.search(r"(?m)^\s*\.registers\s+(\d+)", worker).group(1))
    first_v22 = next(i for i, line in enumerate(worker.splitlines()) if re.search(r"\bv22\b", line))
    assert register_count == 24
    assert "const/16 v22, 0x1" in worker.splitlines()[first_v22]
    print(f"PASS {app}: E3 read-content path, timed/view-once classifier, viewer UI teardown, scoped storage cleanup")

print("PASS Telegram 13.5.0 timed-media retention Android/Web DEX mappings")
