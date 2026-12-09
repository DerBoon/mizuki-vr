#!/usr/bin/env python3
"""Check all release formats and the native runtime carried by each portable ZIP."""
import argparse
from pathlib import Path
import zipfile
import struct

parser = argparse.ArgumentParser()
parser.add_argument('--platform', choices=('linux', 'windows', 'macos'), required=True)
parser.add_argument('--arch', choices=('x86_64', 'arm64'), required=True)
args = parser.parse_args()
base = Path(__file__).resolve().parents[1] / 'composeApp' / 'build'
formats = {'linux': ('deb', 'rpm', 'appimage'), 'windows': ('msi', 'exe'), 'macos': ('dmg',)}[args.platform]
for format_name in formats:
    files = list((base / 'compose' / 'binaries' / 'main' / format_name).glob('*.' + ('AppImage' if format_name == 'appimage' else format_name)))
    assert files and all(p.stat().st_size > 1024 for p in files), f'Missing/empty {format_name} package'
    print(f'Verified {format_name}: {len(files)} artifact(s)')

zips = list((base / 'distributions').glob(f'*{args.platform}*{args.arch}*portable*.zip'))
assert zips, f'Missing {args.platform}/{args.arch} portable ZIP'
for archive in zips:
    with zipfile.ZipFile(archive) as bundle:
        assert bundle.testzip() is None, f'Corrupt ZIP: {archive}'
        names = bundle.namelist()
        java = 'bin/java.exe' if args.platform == 'windows' else 'bin/java'
        java_path = next((n for n in names if n.endswith(java)), None)
        assert java_path, f'Missing bundled JVM: {archive}'
        with bundle.open(java_path) as executable:
            header = executable.read(4096)
        if args.platform == 'linux':
            assert header[:4] == b'\x7fELF', 'Bundled java is not ELF'
            assert int.from_bytes(header[18:20], 'little') == (183 if args.arch == 'arm64' else 62), 'Wrong JVM architecture'
        elif args.platform == 'windows':
            assert header[:2] == b'MZ', 'Bundled java is not PE'
            pe = int.from_bytes(header[60:64], 'little')
            assert header[pe:pe + 4] == b'PE\0\0', 'Invalid PE header'
            assert int.from_bytes(header[pe + 4:pe + 6], 'little') == 0x8664, 'Wrong Windows JVM architecture'
        else:
            expected = 0x0100000c if args.arch == 'arm64' else 0x01000007
            if header[:4] == b'\xca\xfe\xba\xbe':
                count = int.from_bytes(header[4:8], 'big')
                machines = [struct.unpack_from('>I', header, 8 + i * 20)[0] for i in range(count)]
                assert expected in machines, 'Wrong universal macOS JVM architecture'
            else:
                assert header[:4] == b'\xcf\xfa\xed\xfe', 'Bundled java is not 64-bit Mach-O'
                assert int.from_bytes(header[4:8], 'little') == expected, 'Wrong macOS JVM architecture'
        skiko_arch = 'arm64' if args.arch == 'arm64' else 'x64'
        assert any(f'skiko-awt-runtime-{args.platform}-{skiko_arch}' in n for n in names), f'Wrong/missing Skiko platform runtime: {archive}'
        if args.platform == 'linux':
            assert any('/libmpv.so' in n for n in names), f'Missing bundled libmpv: {archive}'
        elif args.platform == 'windows':
            assert any(n.lower().endswith('/mpv-2.dll') for n in names), f'Missing mpv-2.dll: {archive}'
            assert not any(n.lower().endswith('/libmpv-2.dll') for n in names), f'Duplicate fat player DLL: {archive}'
        # Current macOS builds use the existing Homebrew libmpv lookup at runtime.
        # Do not misreport system-library playback as a bundled-library guarantee.
        print(f'Verified portable ZIP integrity and runtime: {archive.name}')
