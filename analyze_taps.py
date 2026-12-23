"""Offline look at a Budscope recording: jerk (sample-to-sample change, mg) per bud."""
import re,struct,sys
from datetime import datetime
S={1:[],9:[]}
for l in open(sys.argv[1]):
    if 'DATA bb6c' not in l: continue
    t=datetime.strptime(l.split()[1],'%H:%M:%S.%f'); t=t.hour*3600+t.minute*60+t.second+t.microsecond/1e6
    b=bytes.fromhex(l.split()[-1]); by={1:[],9:[]}
    for i in range(0,len(b)-9,10):
        r=struct.unpack('>BHhhhB',b[i:i+10])
        by[r[0]].append(r[2:5])
    for k,v in by.items():
        for i,x in enumerate(v): S[k].append((t-(len(v)-1-i)*0.04,x))
for k in S: S[k].sort(key=lambda z:z[0])
t0=min(s[0][0] for s in S.values() if s)
J={}
for k,s in S.items():
    J[k]=[(b[0]-t0,sum((p-q)**2 for p,q in zip(a[1],b[1]))**.5) for a,b in zip(s,s[1:])]
    print('left' if k==1 else 'right','samples',len(s),'span %.1fs'%(s[-1][0]-s[0][0]))
end=int(max(j[-1][0] for j in J.values()))
print('sec  left_peak right_peak   (mg jerk)')
for sec in range(end+1):
    p=[max([j for t,j in J[k] if sec<=t<sec+1] or [0]) for k in (1,9)]
    print(f'{sec:3d} {p[0]:7.0f} {p[1]:7.0f}  L'+'#'*int(min(p[0],3000)/60)+'  R'+'='*int(min(p[1],3000)/60))
