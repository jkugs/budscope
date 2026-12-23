"""List tap bursts in a recording with their jolt envelopes, to tell doubles from triples."""
import sys,io,contextlib,runpy
rec=sys.argv[1]
sys.argv=['analyze_taps.py',rec]
with contextlib.redirect_stdout(io.StringIO()) as o: g=runpy.run_path('analyze_taps.py')
J=g['J']; print([l for l in o.getvalue().splitlines() if 'samples' in l])
def near(k,t,w=0.10): return max([j for u,j in J[k] if abs(u-t)<=w] or [0])
for k in (1,9):
    hits=[(t,j) for t,j in J[k] if j>=60 and j>=2.5*near(10-k,t)]
    ev=[]
    for h in hits:
        if ev and h[0]-ev[-1][-1][0]<0.7: ev[-1].append(h)
        else: ev.append([h])
    for e in ev:
        if len(e)<2: print('LR'[k==9],f'{e[0][0]:.1f} single {e[0][1]:.0f}'); continue
        a=e[0][0]-0.09; b=e[-1][0]+0.3
        print('LR'[k==9],f'{e[0][0]:6.1f} len {e[-1][0]-e[0][0]:.2f}',' '.join(f'{j:.0f}' for t,j in J[k] if a<=t<=b))
