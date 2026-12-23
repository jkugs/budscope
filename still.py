"""Shows each group the app would act on, with how much both buds move just before and after it."""
import sys, tapcount2 as T
def base(f):
    h,m,s=[x.split()[1] for x in open(f) if 'DATA bb6c' in x][0].split(':'); return int(h)*3600+int(m)*60+float(s)-1
def groups(J,k):
    g=[]; out=[]
    def end():
        if len(g)>=2 and max(b[1] for b in g)>=90 and sum(b[1] for b in g)>=2*sum(b[3] for b in g): out.append(list(g))
    for b in T.bumps(J[k],J[10-k],55,.4,.16,.06):
        if b[2]>14 or b[1]<b[3]*(2 if b[1]<90 else 1): continue
        if g and b[0]-g[-1][0]>.46: end(); g=[]
        g.append(b)
    end(); return out
def rms(x): return (sum(v*v for v in x)/len(x))**.5 if x else 0
def feats(J,k,g,pre=1.0,post=.5):
    a,b=g[0][0],g[-1][0]; w=lambda q,x,y:[j for t,j in J[q] if x<=t<=y]
    return dict(n=len(g),pre=rms(w(k,a-pre-.12,a-.12)),post=rms(w(k,b+.3,b+.3+post)),opre=rms(w(10-k,a-pre-.12,a-.12)),oin=rms(w(10-k,a,b+.2)),opost=rms(w(10-k,b+.3,b+.3+post)))
if __name__=='__main__':
    f=sys.argv[1]; J=T.load(f); B=base(f); lo=sys.argv[2] if len(sys.argv)>2 else '00:00'
    rows=sorted((g[0][0],k,g) for k in (1,9) for g in groups(J,k))
    for t,k,g in rows:
        c='%02d:%04.1f'%((B+t)//60%60,(B+t)%60)
        if c<lo: continue
        x=feats(J,k,g); print(c,'LR'[k==9]+str(x['n']),' '.join(f'{n}={v:.0f}' for n,v in x.items() if n!='n'))
