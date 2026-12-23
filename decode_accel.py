"""Decode candidate Gen2 accelerometer records offline. No radio access."""
from argparse import ArgumentParser
from struct import iter_unpack
from inspect_ozlo import parse_hex

def decode(payload):
    if not payload or len(payload)%10:
        raise ValueError("expected one or more complete 10-byte records")
    result = []
    for ident,header,a,b,c,tail in iter_unpack(">BHhhhB",payload):
        if ident not in (1,9):
            raise ValueError(f"unexpected record ID {ident}, refusing to guess alignment")
        result.append(dict(side="left" if ident==1 else "right",header=header,
                           candidate_axes=(a,b,c),tail=tail))
    return result

if __name__ == "__main__":
    parser=ArgumentParser(description=__doc__)
    parser.add_argument("hex", type=parse_hex)
    try:
        for row in decode(parser.parse_args().hex):
            print(row)
    except ValueError as error:
        parser.error(str(error))
