#!/usr/bin/env python3
"""Inspect exact methods and startup/Anti-Delete DEX invariants in Telegram APKs."""
import argparse, hashlib, struct, sys, tempfile, zipfile
from pathlib import Path
W=[1]*256
for x in (2,5,8,0x13,0x15,0x16,0x19,0x1a,0x1c,0x1f,0x20,0x22,0x23,0x29): W[x]=2
for x in (3,6,9,0x14,0x17,0x1b,0x24,0x25,0x26,0x2a,0x2b,0x2c,*range(0x6e,0x73),*range(0x74,0x79),0xfc,0xfd): W[x]=3
W[0x18]=5; W[0xfa]=W[0xfb]=4
for a,b in ((0x2d,0x32),(0x32,0x3e),(0x44,0x6e),(0x90,0xb0),(0xd0,0xe3)):
    for x in range(a,b): W[x]=2
W[0xfe]=W[0xff]=2
class Dex:
    def __init__(self,path):
        self.path=Path(path); self.b=self.path.read_bytes(); b=self.b
        if b[:4]!=b'dex\n': raise ValueError('not DEX: '+str(path))
        self.str=[]
        for i in range(self.u32(0x38)):
            p=self.u32(self.u32(0x3c)+4*i); _,p=self.uleb(p); e=b.index(b'\0',p); self.str.append(b[p:e].decode('utf8','replace'))
        self.typ=[self.str[self.u32(self.u32(0x44)+4*i)] for i in range(self.u32(0x40))]
        self.proto=[]
        for i in range(self.u32(0x48)):
            _,r,po=struct.unpack_from('<III',b,self.u32(0x4c)+12*i); ps=[]
            if po:
                n=self.u32(po); ps=[self.typ[struct.unpack_from('<H',b,po+4+2*j)[0]] for j in range(n)]
            self.proto.append((self.typ[r],ps))
        self.mid=[]
        for i in range(self.u32(0x58)):
            c,p,n=struct.unpack_from('<HHI',b,self.u32(0x5c)+8*i); self.mid.append((self.typ[c],self.str[n],*self.proto[p]))
        self.methods=[]
        for i in range(self.u32(0x60)):
            ci,_,_,_,_,_,cd,_=struct.unpack_from('<IIIIIIII',b,self.u32(0x64)+32*i); owner=self.typ[ci]
            if not cd: continue
            p=cd; sf,p=self.uleb(p); inf,p=self.uleb(p); direct,p=self.uleb(p); virt,p=self.uleb(p)
            for n in (sf,inf):
                ix=0
                for _ in range(n): d,p=self.uleb(p); _,p=self.uleb(p); ix+=d
            for n in (direct,virt):
                ix=0
                for _ in range(n):
                    d,p=self.uleb(p); flags,p=self.uleb(p); co,p=self.uleb(p); ix+=d
                    self.methods.append((self.mid[ix],flags,self.code(co),str(self.path)))
    def u32(self,p): return struct.unpack_from('<I',self.b,p)[0]
    def uleb(self,p):
        v=s=0
        while True:
            x=self.b[p]; p+=1; v|=(x&127)<<s
            if x<128:return v,p
            s+=7
    def code(self,p):
        if not p:return None
        regs,ins,outs,tries=struct.unpack_from('<HHHH',self.b,p); n=self.u32(p+12)
        return (regs,ins,outs,tries,list(struct.unpack_from('<'+'H'*n,self.b,p+16)))
class Apk:
    def __init__(self,path):
        self.path=Path(path); self.tmp=tempfile.TemporaryDirectory(prefix='dex-audit-'); self.dex=[]
        with zipfile.ZipFile(path) as z:
            names=[n for n in z.namelist() if n.startswith('classes') and n.endswith('.dex')]
            names.sort(key=lambda n: 0 if n=='classes.dex' else int(n[7:-4] or 1))
            for n in names:
                p=Path(self.tmp.name)/Path(n).name; p.write_bytes(z.read(n)); self.dex.append(Dex(p))
        if not self.dex: raise ValueError('APK contains no classes*.dex')
    def close(self): self.tmp.cleanup()
    def find(self,o,n,ps,ret=None):
        return [(m,f,c,d) for dx in self.dex for m,f,c,d in dx.methods if m[0]==o and m[1]==n and m[3]==ps and (ret is None or m[2]==ret)]
    def dex_for(self,path): return next(x for x in self.dex if x.path==Path(path))
def insns(code):
    u=code[4]; i=0
    while i<len(u):
        x=u[i]; op=x&255; w=W[op]
        if op==0 and x in (0x100,0x200,0x300): w=4+2*u[i+1] if x==0x100 else (2+4*u[i+1] if x==0x200 else 4+(u[i+1]+1)//2)
        if w<1 or i+w>len(u): raise ValueError('bad instruction width at '+str(i))
        yield i,op,w; i+=w
def invoke_regs(code,i):
    u=code[4]; x=u[i]; op=x&255
    if 0x6e<=op<=0x72 or op in (0xfa,0xfb):
        n=(x>>12)&15; g=(x>>8)&15; r=u[i+2]; return [r&15,(r>>4)&15,(r>>8)&15,(r>>12)&15,g][:n]
    if 0x74<=op<=0x78 or op in (0xfc,0xfd): return list(range(u[i+2],u[i+2]+(x>>8)))
    return []
def ref(apk,dpath,code,i):
    d=apk.dex_for(dpath); return d.mid[code[4][i+1]]
def one(apk,o,n,ps,ret):
    xs=apk.find(o,n,ps,ret)
    if len(xs)!=1: raise ValueError(f'{o}->{n}({ps}) expected 1 match, found {len(xs)}')
    return xs[0]
def audit(stock,patched):
    errors=[]
    print('clean SHA256',hashlib.sha256(stock.path.read_bytes()).hexdigest())
    print('patched SHA256',hashlib.sha256(patched.path.read_bytes()).hexdigest())
    try:
        sm=one(stock,'Lorg/telegram/messenger/a;','onCreate',[],'V'); pm=one(patched,'Lorg/telegram/messenger/a;','onCreate',[],'V')
        calls=[]
        for i,op,w in insns(pm[2]):
            if op in (0x71,0x77):
                r=ref(patched,pm[3],pm[2],i)
                if r[:3]==('Lapp/template/extension/telegram/MorpheForwardingRuntime;','install','V') and r[3]==['I']: calls.append((i,invoke_regs(pm[2],i)))
        if len(calls)!=1: raise ValueError('install(I) calls '+str(calls))
        i,regs=calls[0]; prev=[x for x in insns(pm[2]) if x[0]<i][-1][0]; w=pm[2][4][prev]; op=w&255
        if op==0x12: dest=(w>>8)&15; lit=(w>>12)&15; lit=lit-16 if lit&8 else lit
        elif op==0x13: dest=(w>>8)&255; lit=pm[2][4][prev+1]; lit=lit-65536 if lit&32768 else lit
        else: raise ValueError(f'install(I) preceded by opcode 0x{op:02x}, not const/4 or const/16')
        if regs!=[dest] or lit!=8: raise ValueError(f'profile register mismatch: const v{dest}={lit}, invoke regs={regs}; expected profile 8')
        print('PASS startup: profile 8 loaded into install(I) argument register')
    except Exception as e: errors.append('STARTUP '+str(e)); print('FAIL startup:',e)
    try:
        ps=['Ljava/util/ArrayList;']*3+['Z','I']; sm=one(stock,'Ld87;','X3',ps,'Z'); pm=one(patched,'Ld87;','X3',ps,'Z')
        if len(sm[2][4])!=len(pm[2][4]) or sm[2][3]!=pm[2][3]: raise ValueError('dispatcher code-unit/try count changed')
        gets=[]; removes=[]
        for i,op,w in insns(pm[2]):
            if 0x6e<=op<=0x72 or 0x74<=op<=0x78:
                r=ref(patched,pm[3],pm[2],i)
                if r[0]=='Lbd6;' and r[1]=='f' and r[2]=='Ljava/lang/Object;' and r[3]==['J']: gets.append((i,invoke_regs(pm[2],i)))
                if r[0]=='Lbd6;' and r[1]=='l' and r[2]=='V' and r[3]==['J']: removes.append((i,invoke_regs(pm[2],i)))
        if len(removes)!=2: raise ValueError('expected 2 map remove calls, got '+str(removes))
        for i,regs in removes:
            prev=[x for x in gets if x[0]<i]
            if not prev or prev[-1][1]!=regs or len(regs)!=3 or regs[2]!=regs[1]+1: raise ValueError('map remove register mismatch at '+str(i))
        print(f'PASS Anti-Delete dispatcher: {len(pm[2][4])} code units; map removals {[x[0] for x in removes]} reuse map-get registers')
    except Exception as e: errors.append('ANTI-DELETE '+str(e)); print('FAIL Anti-Delete:',e)
    try:
        ps=['Ljava/lang/String;','Ljava/lang/String;','J']; sm=one(stock,'Lorg/telegram/messenger/PushListenerController;','lambda$processRemoteMessage$6',ps,'V'); pm=one(patched,'Lorg/telegram/messenger/PushListenerController;','lambda$processRemoteMessage$6',ps,'V')
        def calls(apk,m):
            return [i for i,op,w in insns(m[2]) if (0x6e<=op<=0x72 or 0x74<=op<=0x78) and ref(apk,m[3],m[2],i)[:3]==('Lxk7;','M','V') and ref(apk,m[3],m[2],i)[3]==['Lbd6;','Z']]
        a,b=calls(stock,sm),calls(patched,pm)
        if len(a)!=2 or len(b)!=1 or len(sm[2][4])!=len(pm[2][4]) or sm[2][3]!=pm[2][3]: raise ValueError(f'callback/layout mismatch stock={a}, patched={b}')
        ops={i:op for i,op,w in insns(pm[2])}
        if [ops.get(a[0]+j) for j in range(3)]!=[0,0,0]: raise ValueError('delete callback was not replaced with 3 NOPs')
        print(f'PASS Anti-Delete push: delete callback NOPed at {a[0]}; reaction retained at {b[0]}; {len(pm[2][4])} units / {pm[2][3]} try blocks')
    except Exception as e: errors.append('PUSH '+str(e)); print('FAIL push path:',e)
    try:
        ps=['Landroid/content/Context;']; sm=one(stock,'Lorg/telegram/ui/ProfileActivity;','createView',ps,'Landroid/view/View;'); pm=one(patched,'Lorg/telegram/ui/ProfileActivity;','createView',ps,'Landroid/view/View;')
        hits=[i for i,op,w in insns(pm[2]) if op in (0x71,0x77) and ref(patched,pm[3],pm[2],i)[0]=='Lapp/template/extension/telegram/MorpheSettingsEntry;' and ref(patched,pm[3],pm[2],i)[1]=='attachToProfileView']
        if len(hits)!=1: raise ValueError('expected one attachToProfileView call, got '+str(hits))
        print(f'PASS profile hook: attachToProfileView at {hits[0]}')
    except Exception as e: errors.append('PROFILE '+str(e)); print('FAIL profile hook:',e)
    print('RESULT', 'FAIL' if errors else 'PASS')
    return 1 if errors else 0
def parse_spec(s):
    o,t=s.split('->',1); n,r=t.split('(',1); p,ret=r.split(')',1); ps=[]; i=0
    while i<len(p):
        st=i
        while i<len(p) and p[i]=='[': i+=1
        if p[i]=='L': i=p.index(';',i)+1
        else: i+=1
        ps.append(p[st:i])
    return o,n,ps,ret
def main():
    ap=argparse.ArgumentParser(description=__doc__); ap.add_argument('--stock',required=True); ap.add_argument('--patched',required=True); ap.add_argument('--method'); ap.add_argument('--emit-fingerprint',action='store_true')
    a=ap.parse_args(); s=Apk(a.stock); p=Apk(a.patched)
    try:
        if a.method:
            o,n,ps,ret=parse_spec(a.method)
            for label,apk in (('stock',s),('patched',p)):
                ms=apk.find(o,n,ps,ret)
                if len(ms)!=1: print(label,'matches',len(ms)); continue
                m=ms[0]; c=m[2]; print(label,m[0], 'registers/ins/outs/tries',c[:4] if c else None,'code_units',len(c[4]) if c else 0)
                for i,op,w in insns(c):
                    if 0x6e<=op<=0x72 or 0x74<=op<=0x78: print(f' {i:5} op={op:02x} regs={invoke_regs(c,i)} -> {ref(apk,m[3],c,i)}')
            if a.emit_fingerprint:
                q=lambda x:'"'+x.replace('\\','\\\\').replace('"','\\"').replace('$','\\$')+'"'
                print('val GeneratedFingerprint = Fingerprint(\n    definingClass = '+q(o)+', name = '+q(n)+', returnType = '+q(ret)+',\n    parameters = listOf('+', '.join(q(x) for x in ps)+'),\n)')
            return 0
        return audit(s,p)
    finally: s.close(); p.close()
if __name__=='__main__': sys.exit(main())
