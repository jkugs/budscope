"""Try a two-level rule: light bumps (th) count only in a group that has a firm tap (firm)."""
import itertools, tapcount2 as T
F=['tap-recording-1','tap-recording-2','taps-live-1','taps-live-2']
R=[T.load(f'evidence/{f}.txt') for f in F]
def events(J,th,firm,drop,merge,maxw,group,gap):
    ev=[]
    for k in (1,9):
        g=[]
        def close():
            if len(g)>1 and max(b[1] for b in g)>=firm:
                r=sum(b[1] for b in g)/sum(b[3] for b in g)
                if r>=group: ev.append((round(g[0][0],1),'LR'[k==9]+str(len(g)),round(r,1)))
        for b in T.bumps(J[k],J[10-k],th,drop,merge,.06):
            if b[2]>maxw or b[1]<1.0*b[3]: continue
            if g and b[0]-g[-1][0]>gap: close(); g.clear()
            g.append(b)
        close()
    return sorted(ev)
r2=[(26,30,'L2'),(30,33,'L2'),(33,35.5,'L2'),(35.5,38,'L2'),(38,41,'L2'),(50,54,'L3'),(55,58,'L3'),(59,62,'L3'),(63,66,'L3'),(66,69,'L3'),(78,81,'R2'),(81,84,'R2'),(85,88,'R2'),(88,91,'R2'),(91,95,'R2'),(108,111,'R3'),(112,115,'R3'),(116,119,'R3'),(120,123,'R3'),(123,126,'R3')]
r1=[(16,20,'L2'),(21,25,'L2'),(25,30,'L2'),(33,37,'R2'),(38,42,'R2'),(43,47,'R2')]
r3=[(32,35,'L2'),(40,43,'L2'),(49,52,'R2'),(132,135,'L2'),(140,143,'L2'),(159,162,'R2')]
def sc(ev,lab):
    ok=sum(any(a<=t<b and n==w for t,n,_ in ev) for a,b,w in lab); return ok,len(ev)-ok
rows=[]
for v in itertools.product((50,55,60,70),(80,100),(.4,.5),(.16,.2),(6,8,12),(2.0,2.5,3.0),(.46,.5)):
    e=[events(J,*v) for J in R]; s=[sc(e[0],r1),sc(e[1],r2),sc(e[2],r3)]
    rows.append((sum(a for a,b in s)-sum(b for a,b in s),s,v,e[3]))
rows.sort(key=lambda x:-x[0])
cur=events(R[0],70,0,.4,.16,6,2.0,.46)
print('current',[sc(events(J,70,0,.4,.16,6,2.0,.46),l) for J,l in zip(R,(r1,r2,r3))])
for r in rows[:5]: print(r[0],r[1],r[2])
print('live2 with best:',rows[0][3])
import collections
print('near-best settings',sum(r[0]>=rows[0][0]-1 for r in rows),'of',len(rows))
