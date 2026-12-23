"""Check saved OSP frames for a preserved case-internal sensor envelope.

This offline check assumes a complete, unfragmented frame. It cannot rule out
translation, splitting, or filtering by the phone-facing processor.
"""
from pathlib import Path
from decode_accel import decode

def match(frame):
    if len(frame)<4 or frame[:3]!=bytes.fromhex('12 0d 03'):
        return False
    if len(frame)!=4+frame[3]:
        raise ValueError("incomplete or combined internal packet")
    return True

def accel_records(frame):
    if not match(frame):
        raise ValueError("not the internal sensor envelope")
    return decode(frame[4:])

def scan(path):
    checked=0
    hits=[]
    for line in path.read_text().splitlines():
        fields=line.split(maxsplit=3)
        if len(fields)!=4 or fields[2].lower()!='1732c22e':
            continue
        wire=bytes.fromhex(fields[3])
        if wire[:1]!=b'\x00':
            raise ValueError("expected isolated OSP frame")
        checked+=1
        if match(wire[1:]):
            hits.append(fields[1])
    return checked,hits

if __name__=='__main__':
    n,hits=scan(Path(__file__).parent/'evidence/captures.txt')
    print('Complete OSP messages checked:',n)
    print('Matching envelopes:',len(hits),*hits)
