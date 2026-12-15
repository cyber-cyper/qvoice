import hashlib
import struct
import tempfile
import unittest
import zipfile
from pathlib import Path
from native_inventory import elf, inventory, compare


def fixture(wide=True, machine=None):
    # Minimal synthetic ELF, not executable; PT_LOAD and PT_DYNAMIC.
    b = bytearray(512)
    b[:16] = b'\x7fELF' + bytes([2 if wide else 1,1,1])+bytes(9)
    machine = machine or (183 if wide else 40)
    eh, ph = (64,56) if wide else (52,32)
    struct.pack_into('<'+('HHIQQQIHHHHHH' if wide else 'HHIIIIIHHHHHH'), b,16,3,machine,1,0,eh,0,0,eh,ph,2,0,0,0)
    strings=b'\x00libonnxruntime.so\x00libc.so\x00'
    b[384:384+len(strings)] = strings
    tags=[(5,384),(10,len(strings)),(14,1),(1,19),(0,0)]
    n=len(tags)*(16 if wide else 8)
    for i,(kind,off,sz,align) in enumerate([(1,0,len(b),16384),(2,256,n,8)]):
        args=(kind,4,off,off,off,sz,sz,align) if wide else (kind,off,off,off,sz,sz,4,align)
        struct.pack_into('<'+('IIQQQQQQ' if wide else 'IIIIIIII'),b,eh+i*ph,*args)
    for i,t in enumerate(tags):
        struct.pack_into('<'+('qQ' if wide else 'iI'),b,256+i*(16 if wide else 8),*t)
    return bytes(b)


class NativeInventoryTest(unittest.TestCase):
    def test_elf64(self):
        e=elf(fixture()); self.assertEqual(e['machine'],183); self.assertEqual(e['soname'],'libonnxruntime.so'); self.assertEqual(e['needed'],['libc.so']); self.assertTrue(e['elf_load_16k_compatible']); self.assertIsNone(e['selected_exports'])
    def test_elf32(self):
        self.assertEqual(elf(fixture(False))['bits'],32)
    def test_truncated(self):
        with self.assertRaises(ValueError): elf(fixture()[:100])
    def test_wrong_magic(self):
        with self.assertRaises(ValueError): elf(bytes(512))
    def test_invalid_dynamic_string(self):
        b=bytearray(fixture()); struct.pack_into('<Q',b,264,99999)
        with self.assertRaises(ValueError): elf(b)
    def test_alignment(self):
        b=bytearray(fixture()); struct.pack_into('<Q',b,64+48,4096)
        self.assertFalse(elf(b)['elf_load_16k_compatible'])
    def test_inventory(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'x.aar'
            with zipfile.ZipFile(p,'w') as z: z.writestr('jni/arm64-v8a/libonnxruntime.so',fixture())
            h=hashlib.sha256(p.read_bytes()).hexdigest()
            x=inventory(p,h); self.assertEqual(len(x['libraries']),1)
            with self.assertRaises(ValueError): inventory(p,'0'*64)
            self.assertEqual(compare(x,x)['disposition'],'RUNTIME_TEST_REQUIRED')
    def test_duplicate(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'x.zip'
            with zipfile.ZipFile(p,'w') as z:
                for prefix in ('jni','lib'): z.writestr(prefix+'/arm64-v8a/libonnxruntime.so',fixture())
            with self.assertRaises(ValueError): inventory(p)
    def test_abi(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'x.zip'
            with zipfile.ZipFile(p,'w') as z: z.writestr('jni/x86_64/libx.so',fixture())
            with self.assertRaises(ValueError): inventory(p)
    def test_collision(self):
        a={'libraries':{'arm64-v8a/libonnxruntime.so':{'sha256':'a'},'x86_64/libonnxruntime.so':{'sha256':'x'}}}
        b={'libraries':{'arm64-v8a/libonnxruntime.so':{'sha256':'b'}}}
        c=compare(a,b); self.assertEqual(c['disposition'],'BLOCK_DIRECT_MERGE'); self.assertEqual(c['production_abis_missing_from_right'],['armeabi-v7a','x86_64'])
