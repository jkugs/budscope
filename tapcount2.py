"""Tap counter with steady per-bud clocks and whole-group side comparison."""
import re,struct,itertools,sys
from collections import deque
def load(f):
    S={1:[],9:[]};off={1:deque(maxlen=12),9:deque(maxlen=12)};n={1:0,9:0};last={}
    for l in open(f):
        if 'DATA bb6c' not in l: continue
        h,m,s=l.split()[1].split(':');t=int(h)*3600+int(m)*60+float(s)
        b=bytes.fromhex(l.split()[-1])
        for k in (1,9):
            v=[struct.unpack('>hhh',b[i+3:i+9]) for i in range(0,len(b)-9,10) if b[i]==k]
            if not v: continue
            n[k]+=len(v); off[k].append(t-n[k]*.04); o=min(off[k])
            for i,x in enumerate(v):
                T=o+(n[k]-len(v)+i+1)*.04
                if k in last: S[k].append((T,sum((p-q)**2 for p,q in zip(x,last[k]))**.5))
                last[k]=x
    t0=min(S[1][0][0],S[9][0][0]); return {k:[(t-t0,j) for t,j in s] for k,s in S.items()}
def bumps(s,o,th,drop,merge,near):
    out=[];i=0;n=len(s)
    while i<n:
        if s[i][1]<th: i+=1; continue
        pk=j=a=i
        while j+1<n and s[j+1][1]>=drop*s[pk][1]:
            j+=1
            if s[j][1]>s[pk][1]: pk=j
        while a>0 and s[a-1][1]>=drop*s[pk][1]: a-=1
        t,h=s[pk]
        if out and t-out[-1][0]<merge:
            q=out[-1]; out[-1]=(q[0],max(h,q[1]),q[2]+j-a+1,q[3])
        else: out.append((t,h,j-a+1,0))
        i=j+1
    import bisect
    T=[u for u,_ in o]
    return [(t,h,w,max([o[x][1] for x in range(bisect.bisect_left(T,t-near),bisect.bisect_right(T,t+near))] or [1e9])) for t,h,w,_ in out]
def events(J,th=60,drop=.5,merge=.16,near=.06,each=1.2,group=2.0,maxw=7,gap=.48):
    ev=[]
    for k in (1,9):
        g=[]
        def close():
            if len(g)>1:
                r=sum(b[1] for b in g)/sum(b[3] for b in g)
                if r>=group: ev.append((g[0][0],'LR'[k==9],len(g),round(r,1)))
        for b in bumps(J[k],J[10-k],th,drop,merge,near):
            if b[2]>maxw or b[1]<each*b[3]: continue
            if g and b[0]-g[-1][0]>gap: close(); g.clear()
            g.append(b)
        close()
    return sorted(ev)
R=[load('evidence/'+f) for f in ('tap-recording-1.txt','tap-recording-2.txt','taps-live-1.txt')]
if __name__=='__main__':
    def lab(J,p): return [f'{s}{n}' for t,s,n,r in events(J,**p)]
    res=[]
    for v in itertools.product((60,70),(.4,.5,.6),(.12,.16,.2),(.06,.1),(1.0,1.3),(1.6,2.0),(6,8),(.42,.5)):
        p=dict(zip(('th','drop','merge','near','each','group','maxw','gap'),v))
        b=events(R[1],**p); f=lambda lo,hi,w: sum(1 for t,s,n,r in b if lo<=t<hi and f'{s}{n}'==w)
        good=f(26,41,'L2')+f(50,69,'L3')+f(78,95,'R2')+f(108,126,'R3')
        a=lab(R[0],p)==['L2']*3+['R2']*3; c=lab(R[2],p)==['L2','L2','R2']*2
        res.append((good-(len(b)-good)+2*a+2*c,good,len(b)-good,a,c,v))
    res.sort(key=lambda x:-x[0])
    for r in res[:6]: print(r)
    print('settings scoring within 1 of best:',sum(r[0]>=res[0][0]-1 for r in res),'of',len(res))
    p=dict(zip(('th','drop','merge','near','each','group','maxw','gap'),res[0][5]))
    for J in R: print(' '.join(f'{s}{t:.0f}x{n}({r})' for t,s,n,r in events(J,**p)))
