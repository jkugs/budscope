"""Prototype per-side tap detector run on a saved recording."""
import sys,io,contextlib,runpy
sys.argv=['analyze_taps.py',sys.argv[1]]
with contextlib.redirect_stdout(io.StringIO()): g=runpy.run_path('analyze_taps.py')
J=g['J']
def near(k,t,w=0.10): return max([j for u,j in J[k] if abs(u-t)<=w] or [0])
def run(th,ratio,verbose=False):
    hits=[]
    for k in (1,9):
        last=-9
        for t,j in J[k]:
            if j>=th and j>=ratio*near(10-k,t) and t-last>0.12:
                hits.append((t,k,j,near(10-k,t))); last=t
    hits.sort(); ev=[]
    for h in hits:
        if ev and ev[-1][0][1]==h[1] and h[0]-ev[-1][-1][0]<0.7: ev[-1].append(h)
        else: ev.append([h])
    return ev
for th in (60,80,100,130):
    for r in (2,2.5,3): print(th,r,[('L' if e[0][1]==1 else 'R')+f'{e[0][0]:.1f}x{len(e)}' for e in run(th,r)])
for a,b in ((18,19.2),(22.4,23.6),(27,28),(35,36),(39.4,40.6),(45,46),(67.8,69)):
    print(a,'L',[round(j) for t,j in J[1] if a<=t<b]); print('    R',[round(j) for t,j in J[9] if a<=t<b])
