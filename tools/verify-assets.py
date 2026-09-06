#!/usr/bin/env python3
"""Check the shared catalog against packaged assets without third-party modules."""
import hashlib
import re
import struct
from pathlib import Path

root = Path(__file__).resolve().parents[1]
catalog = (root / 'src/com/kemi/dualwallpaper/ThemeCatalog.java').read_text()
arrays = {}
for key in ('TITLES', 'STORIES'):
    block = re.search(r'\b' + key + r'\s*=\s*\{(.*?)\};', catalog, re.S).group(1)
    arrays[key] = re.findall(r'"([^"\\]*(?:\\.[^"\\]*)*)"', block)
count = len(arrays['TITLES'])
assert count == len(arrays['STORIES']) and count > 0
assert len(set(arrays['TITLES'])) == count
hashes = set()

def jpeg_size(data):
    assert data[:2] == b'\xff\xd8'
    pos = 2
    while pos < len(data):
        assert data[pos] == 255
        while data[pos] == 255:
            pos += 1
        marker = data[pos]
        pos += 1
        if marker in (0xD8, 0xD9) or 0xD0 <= marker <= 0xD7:
            continue
        length = int.from_bytes(data[pos:pos+2], 'big')
        if marker in (0xC0, 0xC1, 0xC2):
            h, w = struct.unpack('>HH', data[pos+3:pos+7])
            return w, h
        pos += length
    raise AssertionError('JPEG dimensions missing')

for theme in range(1, count + 1):
    for display in ('d2', 'd0'):
        path = root / 'assets' / f'set{theme}_{display}.png'
        data = path.read_bytes()
        assert data[:8] == b'\x89PNG\r\n\x1a\n', path
        assert struct.unpack('>II', data[16:24]) == (1920, 1280), path
        digest = hashlib.sha256(data).hexdigest()
        assert digest not in hashes, f'Duplicate wallpaper: {path}'
        hashes.add(digest)
    preview = root / 'assets' / f'preview_set{theme}.jpg'
    assert jpeg_size(preview.read_bytes()) == (360, 480), preview
assert len(list((root / 'assets').glob('set*_d*.png'))) == count * 2
assert len(list((root / 'assets').glob('preview_set*.jpg'))) == count
print(f'PASS: {count} themes, {count * 2} unique 1920x1280 PNGs, {count} 360x480 previews')
