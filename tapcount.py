"""Prototype tap counter. A tap is a short bump in jolt, mostly on one bud."""
import sys,io,contextlib,runpy
def load(rec):
    sys.argv=['analyze_taps.py',rec]
    with contextlib.redirect_stdout(io.StringIO()): return runpy.run_path('analyze_taps.py')['J']
def bumps(s,th,drop):
    """split into peaks separated by a dip below drop*smaller peak; returns (time,height,width)"""
    out=[];i=0;n=len(s)
    while i<n:
        if s[i][1]<th: i+=1; continue
        pk=i;j=i
        while j+1<n and s[j+1][1]>=drop*s[pk][1]:
            j+=1
            if s[j][1]>s[pk][1]: pk=j
        a=pk
        while a>0 and s[a-1][1]>=drop*s[pk][1]: a-=1
        out.append((s[pk][0],s[pk][1],j-a+1)); i=j+1
    # merge ringing: peaks closer than 0.16 s belong to one tap
    m=[]
    for b in out:
        if m and b[0]-m[-1][0]<0.16: m[-1]=(m[-1][0],max(b[1],m[-1][1]),m[-1][2]+b[2])
        else: m.append(b)
    return m
def events(J,th=70,drop=0.45,ratio=2.0,maxw=7,gap=0.46):
    ev=[]
    for k in (1,9):
        o=J[9 if k==1 else 1]; g=[]
        for t,h,w in bumps(J[k],th,drop):
            other=max([x for u,x in o if abs(u-t)<=0.1] or [1e9])
            if w>maxw or h<ratio*other: continue
            if g and t-g[-1]<=gap: g.append(t)
            else:
                if len(g)>1: ev.append((g[0],'LR'[k==9],len(g)))
                g=[t]
        if len(g)>1: ev.append((g[0],'LR'[k==9],len(g)))
    return sorted(ev)
if __name__=='__main__':
    R=[load('evidence/'+f) for f in ('tap-recording-1.txt','tap-recording-2.txt','taps-live-1.txt')]
    for J in R: print(' '.join(f'{s}{t:.0f}x{n}' for t,s,n in events(J)))
    want1=['L2']*3+['R2']*3
    def score(p):
        a=[f'{s}{n}' for t,s,n in events(R[0],**p)]; c=[f'{s}{n}' for t,s,n in events(R[2],**p)]
        b=events(R[1],**p); f=lambda lo,hi,w: sum(1 for t,s,n in b if lo<=t<hi and f'{s}{n}'==w)
        good=f(27,41,'L2')+f(51,69,'L3')+f(78,95,'R2')+f(108,126,'R3')
        return good,len(b)-good,a==want1,c==['L2','L2','R2']*2
    import itertools
    for th,dr,ra,mw,gp in itertools.product((60,70,80),(.35,.45,.55),(1.6,2.0,2.5),(6,8),(.42,.5)):
        s=score(dict(th=th,drop=dr,ratio=ra,maxw=mw,gap=gp))
        if s[0]>=17: print(s,th,dr,ra,mw,gp)
