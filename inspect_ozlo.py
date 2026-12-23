"""Offline inspection of saved Ozlo characteristic values. No Bluetooth access."""
import argparse
import re

ACCEL = {1: 'left', 9: 'right', 17: 'case'}


def parse_hex(value):
    try:
        return bytes.fromhex(re.sub(r'(?i)0x|[:,\s-]', '', value))
    except ValueError as exc:
        raise argparse.ArgumentTypeError('expected hexadecimal bytes') from exc


def device_info(data):
    if len(data) < 19:
        raise ValueError('device info needs at least 19 bytes')
    sensors = int.from_bytes(data[5:9], 'big')
    gestures = int.from_bytes(data[9:13], 'big')
    print("sensors suspended:", bool(int.from_bytes(data[17:19], "big") & 8))
    print(f'sensor mask {sensors:#010x}, gesture mask {gestures:#010x}')
    for ident, name in ACCEL.items():
        bit = 1 << (ident - 1)
        print(f'{name}: accel={bool(sensors & bit)}, single tap={bool(gestures & bit)}, '
              f'double tap={bool(gestures & (bit << 1))}')


def records(data, size):
    if len(data) % size:
        raise ValueError(f'incomplete {size}-byte record')
    for pos in range(0, len(data), size):
        row = data[pos:pos + size]
        if size == 12:
            label = ACCEL.get(row[0])
            print(f'sensor ID {row[0]} ({label + " accel" if label else "other"}), '
                  f'payload length byte={row[11]}, raw={row.hex()}')
        else:
            print(f'gesture ID {row[0]}, config length byte={row[1]}, third byte={row[2]}')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name, prefix in [('device', '1732b6a8'), ('sensors', '1732b93c'), ('gestures', '1732bc66')]:
        parser.add_argument('--' + name, type=parse_hex, help='saved hex for ' + prefix)
    args = parser.parse_args()
    if not any(vars(args).values()):
        parser.error('supply at least one saved value')
    try:
        if args.device is not None:
            device_info(args.device)
        if args.sensors is not None:
            records(args.sensors, 12)
        if args.gestures is not None:
            records(args.gestures, 3)
    except ValueError as error:
        parser.error(str(error))
