#!/usr/bin/env python3
from pathlib import Path
import re,sys

root=Path(sys.argv[1])
profiles={
 "android":{"profile":"classes2/org/telegram/ui/ProfileActivity.smali","config":"Llte;","owner":"Lj8a;","builder":"j0","item":"Lpqe;","factory":"Lf8a;","factory_file":"classes2/f8a.smali","row":"Lpqe;","notify":"Lvm7;","delegate":"Lrm7;","message":"Lg27;","account":"Lg5;","helper":"Li5a;","params":"Lg5a;","sendhelper_file":"classes/i5a.smali","center":"classes2/vm7.smali","delegate_file":"classes/rm7.smali","account_file":"classes2/g5.smali","message_file":"classes2/g27.smali","params_file":"classes/g5a.smali"},
 "web":{"profile":"classes2/org/telegram/ui/ProfileActivity.smali","config":"Lsue;","owner":"Lg9a;","builder":"i0","item":"Ltre;","factory":"Lc9a;","factory_file":"classes2/c9a.smali","row":"Ltre;","notify":"Lxm7;","delegate":"Ltm7;","message":"Lh27;","account":"Lh5;","helper":"Lh6a;","params":"Lf6a;","sendhelper_file":"classes/h6a.smali","center":"classes2/xm7.smali","delegate_file":"classes/tm7.smali","account_file":"classes2/h5.smali","message_file":"classes2/h27.smali","params_file":"classes/f6a.smali"},
}
def method(path,sig):
 text=path.read_text()
 match=re.search(r"(?ms)^\\.method [^\\n]* "+re.escape(sig)+r"\\n(.*?)^\\.end method",text)
 assert match,(path,sig)
 return match.group(1)

for app,p in profiles.items():
 base=root/app
 profile=method(base/p["profile"],"createView(Landroid/content/Context;)Landroid/view/View;")
 assert f"getUserConfig(){p['config']}" in profile and f"{p['config']}->n:J" in profile,(app,"ProfileActivity UserConfig client id")
 builder=method(base/("classes2/j8a.smali" if app=="android" else "classes2/g9a.smali"),f"{p['builder']}(Ljava/util/ArrayList;)V")
 builder=re.sub(r"(?m)^\\s*\\.line .*$","",builder)
 assert builder.count(f"{p['factory']}->i(IIIILjava/lang/CharSequence;Ljava/lang/CharSequence;Ljava/lang/CharSequence;)")==24
 assert ".registers 26" in builder and "move-object/from16 v1, p1" in builder
 assert re.search(r"const/4 v13, 0x1\\s+const v14, -0xe35a13\\s+const v15, -0xeb771f\\s+const v16, 0x[0-9a-f]+\\s+invoke-static/range \\{v13 \\.\\. v19\\}",builder)
 click=method(base/("classes2/j8a.smali" if app=="android" else "classes2/g9a.smali"),f"q0({p['item']})V")
 assert ".registers 8" in click and f"{p['item']}->d:I" in click
 assert 'const-string v0, "settings"' in click and "packed-switch" in click
 factory=(base/p["factory_file"]).read_text()
 assert f".method public static i(IIIILjava/lang/CharSequence;Ljava/lang/CharSequence;Ljava/lang/CharSequence;){p['row']}" in factory
 binder=method(base/p["factory_file"],f"b(Landroid/view/View;{p['row']}Z"+("Lase;Lfse;" if app=="android" else "Ldte;Lite;")+")V")
 assert ".registers 14" in binder and "setImageResource(I)V" in binder and "updateColors()V" in binder
 center=(base/p["center"]).read_text()
 assert f".method public static f(I){p['notify']}" in center
 assert f".method public final a({p['delegate']}I)V" in center
 assert ".method public final varargs k(I[Ljava/lang/Object;)V" in center
 assert "didReceivedNotification(II[Ljava/lang/Object;)V" in (base/p["delegate_file"]).read_text()
 msg=(base/p["message_file"]).read_text()
 assert '.field public k:Lorg/telegram/tgnet/TLRPC$Message;' in msg
 assert '.field public v:Ljava/lang/CharSequence;' in msg and ".method public final w()Z" in msg
 account=(base/p["account_file"]).read_text()
 assert f".method public static a(I){p['account']}" in account
 helper=(base/p["sendhelper_file"]).read_text()
 assert f".method public static B(I){p['helper']}" in helper
 assert f"p0(Ljava/util/ArrayList;JZZZII{p['message']}IJJLr47;)I" in helper
 assert f"b0({p['message']}JJJLr47;)V" in helper
 assert f"q0({p['params']})V" in helper
 assert f"Z({p['account']}Ljava/lang/CharSequence;JJZII)V" in helper
 params=(base/p["params_file"]).read_text()
 assert f".method public static c(Ljava/lang/String;J{p['message']}{p['message']}" in params
 startup=method(base/"classes/org/telegram/messenger/a.smali","onCreate()V")
 assert startup.count("return-void")==2
 print(f"PASS {app}: ProfileActivity, native Settings row builder/click/factory/binder, NotificationCenter, MessageObject, AccountInstance and SendMessagesHelper")
print("PASS Telegram 13.5.0 Morphe Settings/forwarding Android-Web DEX mappings")
