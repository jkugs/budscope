"""Group local Android EATT timestamps. A burst is not a packet classification."""
from datetime import datetime
from pathlib import Path
from statistics import median
import sys


def bursts(lines):
    groups = []
    for line in lines:
        stamp = datetime.strptime(line.split()[0], "%H:%M:%S.%f")
        if groups and stamp < groups[-1][-1]:
            raise ValueError("Expected chronological records for one date")
        if not groups or (stamp - groups[-1][-1]).total_seconds() > 0.1:
            groups.append([])
        groups[-1].append(stamp)
    return groups


def summarize(path):
    groups = bursts(path.read_text().splitlines())
    gaps = [(b[0]-a[0]).total_seconds() for a,b in zip(groups, groups[1:])]
    for group, gap in zip(groups, [None] + gaps):
        print(group[0].strftime('%H:%M:%S.%f')[:-3], len(group),
              '-' if gap is None else f'{gap:.3f}s')
    if gaps:
        print(f'{len(groups)} groups, median start gap {median(gaps):.3f}s')


if __name__ == '__main__':
    summarize(Path(sys.argv[1] if len(sys.argv)>1 else 'evidence/ozlo-eatt.txt'))
