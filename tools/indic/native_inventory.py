#!/usr/bin/env python3
"""Read-only native-library inventory; no loading, extraction or execution of ELF files.
A collision report is evidence, not a compatibility certification.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import struct
import zipfile

SHERPA_SHA = '633c24321e06b1fe79feafa03ea16cbc0f8a286641e2da3559bac91bdb13bd96'
ABIS = {'arm64-v8a': (64, 183), 'armeabi-v7a': (32, 40), 'x86_64': (64, 62), 'x86': (32, 3)}
MEMBER = re.compile(r'(?:jni|lib)/([a-zA-Z0-9_-]+)/([a-zA-Z0-9_.+-]+\.so)\Z')
MAX_LIB = 128 * 1024 * 1024
MAX_TOTAL = 512 * 1024 * 1024


def digest(data):
    return hashlib.sha256(data).hexdigest()


def file_digest(path):
    h = hashlib.sha256()
    with open(path, 'rb') as f:
        for block in iter(lambda: f.read(1024 * 1024), b''):
            h.update(block)
    return h.hexdigest()


def elf(data):
    if data[:4] != b'\x7fELF' or len(data) < 52 or data[4] not in (1, 2) or data[5:7] != b'\x01\x01':
        raise ValueError('Expected little-endian ELF32/ELF64')
    wide = data[4] == 2
    def unpack(fmt, off):
        if off < 0 or off + struct.calcsize('<' + fmt) > len(data):
            raise ValueError('ELF structure out of bounds')
        return struct.unpack_from('<' + fmt, data, off)
    def region(off, size):
        if off < 0 or size < 0 or off + size > len(data):
            raise ValueError('ELF region out of bounds')
        return data[off:off+size]
    typ, machine, version, entry, phoff, shoff, flags, ehsize, phsize, phnum, shsize, shnum, shstr = unpack('HHIQQQIHHHHHH' if wide else 'HHIIIIIHHHHHH', 16)
    if typ != 3 or version != 1 or not 0 < phnum <= 1024 or phsize != (56 if wide else 32):
        raise ValueError('Unsupported ELF shared object header')
    loads, dynamics = [], []
    for i in range(phnum):
        p = unpack('IIQQQQQQ' if wide else 'IIIIIIII', phoff+i*phsize)
        if wide:
            kind, pflags, off, addr, _, size, mem, align = p
        else:
            kind, off, addr, _, size, mem, pflags, align = p
        if kind in (1, 2):
            if off + size > len(data) or size > mem:
                raise ValueError('Invalid ELF segment extent')
            if kind == 1:
                loads.append((off, addr, size, align))
            else:
                dynamics.append((off, size))
    if not loads or len(dynamics) != 1:
        raise ValueError('Missing or ambiguous load/dynamic segments')
    off, size = dynamics[0]
    stride = 16 if wide else 8
    if size % stride or size // stride > 65536:
        raise ValueError('Invalid dynamic table size')
    tags = {}
    terminated = False
    for pos in range(off, off+size, stride):
        tag, val = unpack('qQ' if wide else 'iI', pos)
        if tag == 0:
            terminated = True
            break
        tags.setdefault(tag, []).append(val)
    if not terminated or len(tags.get(5, [])) != 1 or len(tags.get(10, [])) != 1:
        raise ValueError('Invalid dynamic string table metadata')
    addr, size = tags[5][0], tags[10][0]
    mapped = [off + addr-base for off, base, n, _ in loads if base <= addr and addr+size <= base+n]
    if len(set(mapped)) != 1 or size > 64*1024*1024:
        raise ValueError('Dynamic strings not uniquely mapped')
    strings = region(mapped[0], size)
    def string_at(table, index):
        if not 0 <= index < len(table):
            raise ValueError('Invalid ELF string index')
        end = table.find(b'\0', index)
        if end < 0:
            raise ValueError('Unterminated ELF string')
        return table[index:end].decode('utf-8', errors='replace')
    exports = None
    if shnum:
        if shnum > 8192 or shsize != (64 if wide else 40):
            raise ValueError('Unsupported ELF section headers')
        sections = [unpack('IIQQQQIIQQ' if wide else 'IIIIIIIIII', shoff+i*shsize) for i in range(shnum)]
        for section in sections:
            if section[1] != 11:  # SHT_DYNSYM
                continue
            if exports is None:
                exports = set()
            _, _, _, _, so, sz, link, _, _, entsize = section
            if link >= len(sections) or sections[link][1] != 3 or entsize != (24 if wide else 16) or sz % entsize or sz//entsize > 1000000:
                raise ValueError('Invalid dynamic symbol table')
            st = sections[link]
            table = region(st[4], st[5])
            region(so, sz)
            for i in range(so, so+sz, entsize):
                sym = unpack('IBBHQQ' if wide else 'IIIBBH', i)
                name, info, other, ndx = (sym[0], sym[1], sym[2], sym[3]) if wide else (sym[0], sym[3], sym[4], sym[5])
                if ndx and info >> 4 in (1, 2) and other & 3 in (0, 3):
                    n = string_at(table, name)
                    if n in ('OrtGetApiBase', 'JNI_OnLoad') or n.startswith('Java_ai_onnxruntime_'):
                        exports.add(n)
    return {'bits': 64 if wide else 32, 'machine': machine,
            'needed': [string_at(strings, v) for v in tags.get(1, [])],
            'soname': string_at(strings, tags[14][0]) if 14 in tags else None,
            'load_alignments': [a for _, _, _, a in loads],
            'elf_load_16k_compatible': all(a >= 16384 and a & (a-1) == 0 and (off-addr)%16384 == 0 for off, addr, _, a in loads),
            'selected_exports': sorted(exports) if exports is not None else None}


def inventory(path, pinned=None):
    path = Path(path)
    sha = file_digest(path)
    if pinned is not None and sha != pinned:
        raise ValueError('Pinned sherpa AAR SHA-256 mismatch; do not use this binary')
    libs = {}
    total = 0
    with zipfile.ZipFile(path) as z:
        for info in z.infolist():
            match = MEMBER.fullmatch(info.filename)
            if not match:
                continue
            abi, name = match.groups()
            key = abi+'/'+name
            if abi not in ABIS or key in libs or not 0 < info.file_size <= MAX_LIB:
                raise ValueError('Invalid or duplicate native member: '+key)
            total += info.file_size
            if total > MAX_TOTAL:
                raise ValueError('Native inventory size limit exceeded')
            data = z.read(info)  # CRC checked by zipfile
            meta = elf(data)
            if (meta['bits'], meta['machine']) != ABIS[abi]:
                raise ValueError('ELF ABI mismatch: '+key)
            libs[key] = dict(meta, bytes=len(data), sha256=digest(data), member=info.filename)
    if not libs:
        raise ValueError('No native libraries found')
    return {'filename': path.name, 'sha256': sha, 'libraries': libs}


def compare(sherpa, ort):
    a, b = sherpa['libraries'], ort['libraries']
    shared = sorted(a.keys() & b.keys())
    different = [k for k in shared if a[k]['sha256'] != b[k]['sha256']]
    identical = [k for k in shared if a[k]['sha256'] == b[k]['sha256']]
    def abis(libs):
        return sorted({k.split('/')[0] for k in libs})
    return {'shared_paths': shared, 'different_binary_collisions': different,
            'identical_binary_collisions': identical,
            'sherpa_abis': abis(a), 'ort_abis': abis(b),
            'production_abis_missing_from_right': sorted({'arm64-v8a','armeabi-v7a','x86_64'} - set(abis(b))),
            'left_only_paths': sorted(a.keys() - b.keys()),
            'right_only_paths': sorted(b.keys() - a.keys()),
            'disposition': 'BLOCK_DIRECT_MERGE' if different else 'RUNTIME_TEST_REQUIRED',
            'note': 'Even identical hashes do not establish JNI/API compatibility; ELF alignment is not APK ZIP alignment.'}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--sherpa', required=True, type=Path)
    p.add_argument('--ort', required=True, type=Path)
    p.add_argument('--production-apk', type=Path)
    p.add_argument('--probe-apk', type=Path)
    p.add_argument('--output', required=True, type=Path)
    a = p.parse_args()
    s, o = inventory(a.sherpa, SHERPA_SHA), inventory(a.ort)
    report = {'schema': 1, 'sherpa': s, 'ort': o, 'comparison': compare(s, o),
              'provenance': 'Sherpa AAR pinned SHA-256; ORT AAR selected by exact Gradle cache coordinate, recorded hash not an independent authenticity check.'}
    for label, path, aar in [('production_apk', a.production_apk,s), ('probe_apk',a.probe_apk,o)]:
        if path:
            apk = inventory(path)
            apk['aar_comparison'] = compare(aar,apk)
            report[label] = apk
        else:
            report[label] = None
    with a.output.open('x', encoding='utf-8') as f:
        json.dump(report, f, indent=2, sort_keys=True)
        f.write('\n')
    print(json.dumps(report['comparison'], indent=2))
    print('Inventory complete; not an integration approval:', a.output)


if __name__ == '__main__':
    main()
