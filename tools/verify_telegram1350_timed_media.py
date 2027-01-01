#!/usr/bin/env python3
from pathlib import Path
import re, sys

root = Path(sys.argv[1])
profiles = {
    "android": {"message": "g27", "storage": "nc7", "read_normal": "dpd", "read_channel": "zed",
                "viewer_open": "h(Lg27;Llp1;Lhj1;Lfc2;)V", "expiry_label": "cond_119", "active_register": "v2"},
    "web": {"message": "h27", "storage": "oc7", "read_normal": "dqd", "read_channel": "zfd",
            "viewer_open": "h(Lh27;Lmp1;Ljj1;Lgc2;)V", "expiry_label": "cond_116", "active_register": "v3"},
}

def method(path, signature):
    text = path.read_text()
    match = re.search(r"(?ms)^\.method [^\n]* " + re.escape(signature) + r"\n(.*?)^\.end method", text)
    assert match, (path, signature)
    return match.group(1)

for app, profile in profiles.items():
    alias = "a" if app == "android" else "w"
    candidates = [
        (root / app / "classes", root / app / "classes2"),
        (root / f"{alias}_classes1", root / f"{alias}_classes2"),
    ]
    dex_dirs = next(((one, two) for one, two in candidates if one.is_dir() and two.is_dir()), None)
    assert dex_dirs is not None, f"Missing {app} classes.dex/classes2.dex disassembly under {root}"
    classes, classes2 = dex_dirs
    message_path = classes2 / f"{profile['message']}.smali"
    classifier = method(message_path, "g6(Lorg/telegram/tgnet/TLRPC$Message;)Z")
    dialog_id = method(message_path, "E0(Lorg/telegram/tgnet/TLRPC$Message;)J")
    assert "ttl_seconds" in classifier and "TL_message_secret" in classifier
    assert "TL_messageMediaPaidMedia" in classifier
    assert "dialog_id:J" in dialog_id and "peer_id:" in dialog_id

    controller_path = classes / "ra7.smali"
    read_contents = method(controller_path, f"E3(L{profile['message']};)V")
    assert f"new-instance" in read_contents
    assert f"L{profile['read_normal']};" in read_contents
    assert f"L{profile['read_channel']};" in read_contents
    assert "sendRequest" in read_contents

    viewer_path = classes2 / "org/telegram/ui/SecretMediaViewer.smali"
    viewer = viewer_path.read_text()
    assert f".field public j0:L{profile['message']};" in viewer
    viewer_open = method(viewer_path, profile["viewer_open"])
    assert "->B5()Z" in viewer_open
    assert "->r1:Ljava/lang/Runnable;" in viewer_open

    chat_path = classes2 / ("or1.smali" if app == "android" else "pr1.smali")
    timer_open_signature = "Qb(Lg27;Z)Lhj1;" if app == "android" else "Pb(Lh27;Z)Ljj1;"
    view_once_signature = "Pb(Lg27;)Lfc2;" if app == "android" else "Ob(Lh27;)Lgc2;"
    timer_open = method(chat_path, timer_open_signature)
    assert "->destroyTime:I" in timer_open and "->ttl:I" in timer_open
    assert "Lra7;->D3(" in timer_open
    view_once = method(chat_path, view_once_signature)
    assert f"L{profile['message']};->I0:Z" in view_once
    assert "Lra7;->T(IJ)J" in view_once
    assert f"L{profile['message']};->x4()Z" in view_once

    expiry_path = classes / "m97.smali"
    expiry = method(expiry_path, "run()V")
    assert f"SecretMediaViewer;->j0:L{profile['message']};" in expiry
    assert f"->I0:Z" in expiry and f"Lra7;->T(IJ)J" in expiry
    assert "SecretMediaViewer;->r1:Ljava/lang/Runnable;" in expiry
    assert "ArrayList;->remove(Ljava/lang/Object;)Z" in expiry
    assert "packed-switch" in expiry
    assert f"invoke-virtual {{{profile['active_register']}}}, L{profile['message']};->j1()I" in expiry

    expiry_lines = expiry.splitlines()
    expiry_label = f":{profile['expiry_label']}"
    label_index = next(i for i, line in enumerate(expiry_lines) if line.strip() == expiry_label)
    callback_index = next(i for i, line in enumerate(expiry_lines) if "SecretMediaViewer;->r1:Ljava/lang/Runnable;" in line)
    assert label_index > callback_index
    assert not any(re.search(r"\bv20\b", line) for line in expiry_lines[label_index + 1:])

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

    raw = (classes / "org/telegram/tgnet/TLRPC$Message.smali").read_text()
    assert ".field public out:Z" in raw and ".field public id:I" in raw
    assert ".field public media:Lorg/telegram/tgnet/TLRPC$MessageMedia;" in raw
    media = (classes / "org/telegram/tgnet/TLRPC$MessageMedia.smali").read_text()
    assert ".field public ttl_seconds:I" in media

    worker_path = classes / f"{profile['storage']}.smali"
    worker = method(worker_path, "run()V")
    assert worker.count("SELECT data, mid, date, uid, custom_params FROM messages_v2 WHERE mid IN (") == 1
    assert f"L{profile['storage']};->d:J" in worker
    assert f"L{profile['storage']};->c:Ljava/util/ArrayList;" in worker
    assert len(re.findall(r"(?m)^\s*packed-switch v\d+,", worker)) == 1
    register_count = int(re.search(r"(?m)^\s*\.registers\s+(\d+)", worker).group(1))
    first_v22 = next(i for i, line in enumerate(worker.splitlines()) if re.search(r"\bv22\b", line))
    assert register_count == 24
    assert "const/16 v22, 0x1" in worker.splitlines()[first_v22]
    print(f"PASS {app}: timer-start suppression, view-once expiry suppression, viewer-open tracking, active-viewer expiry, E3 read path, UI teardown, scoped storage cleanup")

print("PASS Telegram 13.5.0 timed-media retention Android/Web DEX mappings")
