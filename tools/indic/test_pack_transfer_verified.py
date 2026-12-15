import hashlib,json,re,subprocess,tempfile,unittest,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_transfer_verified as v
from test_regression_launcher import validate_bytes

class FakeDevice:
    def __init__(self, data, failure=None):
        self.data=data; self.failure=failure; self.calls=[]; self.files={v.INCOMING:b'PK\x03\x04\x1a'}; self.dirs=set(); self.moves=0
    def __call__(self,args,**kw):
        assert kw['stdin']==subprocess.DEVNULL and kw['check'] and kw['timeout']>0
        self.calls.append(args[3:]); cmd=args[-1]
        def result(s=b''):return subprocess.CompletedProcess(args,0,s,b'')
        def ident(path):
            data=self.files[path]
            return f'{len(data)}\r\n{hashlib.sha256(data).hexdigest()}  {path}\r\n'.encode()
        if args[3]=='push':
            self.files[cmd]=Path(args[-2]).read_bytes()
            if self.failure=='push_truncated':self.files[cmd]=self.files[cmd][:-22]
            return result()
        if cmd.startswith('umask 077 && mkdir '):self.dirs.add(cmd.split()[-1]);return result()
        if cmd.startswith('chmod 600 '):return result()
        if cmd.startswith('cat /data/local/tmp/'):
            path=cmd.split()[1]; dest=cmd.split('cat > ')[1][:-1]
            self.files[dest]=self.files[path]
            if self.failure=='private_corrupted':self.files[dest]=b'X'+self.files[dest][1:]
            return result()
        if cmd.startswith('rm -f /data/local/tmp/'):
            if self.failure=='cleanup':raise subprocess.CalledProcessError(1,args,stderr=b'failed cleanup')
            path=cmd.split()[2]; self.files.pop(path,None);self.dirs.remove(cmd.split()[-1]);return result()
        if cmd.startswith('run-as '):
            cmd=cmd.split("sh -c '",1)[1][:-1]
            if cmd.startswith('if [ -f '):return result(ident(v.INCOMING) if v.INCOMING in self.files else b'ABSENT\n')
            if cmd.startswith('mv -f '):
                _,_,src,dest=cmd.split();self.files[dest]=self.files.pop(src);self.moves+=1
                if self.failure=='published_corrupted':self.files[dest]=self.files[dest][:-1]
                return result()
            if cmd.startswith('rm -f '):self.files.pop(cmd.split()[-1],None);return result()
        if cmd.startswith('wc -c < '):return result(ident(cmd.split()[-1]))
        raise AssertionError(cmd)

class TransferTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
        self.pack=Path(self.tmp.name)/'pack.zip'
        # Embedded Ctrl-Z, CRLF, NUL, non-ASCII bytes; ZIP end marker must survive.
        with zipfile.ZipFile(self.pack,'w',zipfile.ZIP_STORED) as z:z.writestr('test.onnx',bytes(range(256))*128+b'\x1a\r\n\x00')
        self.data=self.pack.read_bytes(); self.meta={'bytes':len(self.data),'sha256':hashlib.sha256(self.data).hexdigest(),'graphs':{'test.onnx':'fixture'},'graph_bytes':32772}
        self.stage=Path(self.tmp.name)/'stage.json';self.stage.write_text(json.dumps({'package':v.PACKAGE,'private_pack':self.meta}))
        self.report={}
    def run_transfer(self,device):
        with patch.object(v.previous,'verify_pack',return_value=self.meta):return v.transfer('adb','SERIAL',self.pack,self.stage,self.report,runner=device)
    def test_binary_integrity(self):
        d=FakeDevice(self.data);r=self.run_transfer(d)
        self.assertEqual(r['disposition'],'VERIFIED_PRIVATE_PACK_TRANSFER');self.assertEqual(d.files,{v.INCOMING:self.data});self.assertFalse(d.dirs)
        self.assertEqual(len(r['checks']),4);self.assertEqual(r['previous_incoming']['bytes'],5)
        self.assertEqual(d.moves,1);self.assertEqual(r['cleanup'],{'app_private_temp':True,'device_temp':True})
        self.assertTrue(any(c[0]=='push' for c in d.calls))
    def test_absent_previous(self):
        d=FakeDevice(self.data);d.files.clear();self.assertIsNone(self.run_transfer(d)['previous_incoming'])
    def test_truncated_push_blocks_before_copy(self):
        d=FakeDevice(self.data,'push_truncated')
        with self.assertRaisesRegex(ValueError,'device_staging'):self.run_transfer(d)
        self.assertEqual(d.moves,0);self.assertEqual(d.files,{v.INCOMING:b'PK\x03\x04\x1a'});self.assertFalse(d.dirs);self.assertEqual(self.report['disposition'],'BLOCK_TRANSFER')
        self.assertFalse(any(c[-1].startswith('cat /data/local/tmp/') for c in d.calls))
    def test_same_size_private_corruption_blocks_publish(self):
        d=FakeDevice(self.data,'private_corrupted')
        with self.assertRaisesRegex(ValueError,'app_private_staging'):self.run_transfer(d)
        self.assertEqual(d.moves,0);self.assertEqual(d.files,{v.INCOMING:b'PK\x03\x04\x1a'});self.assertFalse(d.dirs)
    def test_published_corruption_blocks(self):
        d=FakeDevice(self.data,'published_corrupted')
        with self.assertRaisesRegex(ValueError,'app_private_published'):self.run_transfer(d)
        self.assertEqual(self.report['disposition'],'BLOCK_TRANSFER');self.assertFalse(d.dirs)
    def test_cleanup_failure_blocks(self):
        d=FakeDevice(self.data,'cleanup')
        with self.assertRaises(subprocess.CalledProcessError):self.run_transfer(d)
        self.assertFalse(self.report['cleanup']['device_temp']);self.assertEqual(self.report['disposition'],'BLOCK_TRANSFER')
    def test_changed_local_report_blocks_before_device(self):
        self.stage.write_text('{}');d=FakeDevice(self.data)
        with self.assertRaisesRegex(ValueError,'staging report'):self.run_transfer(d)
        self.assertFalse(d.calls)
    def test_parse_rejects_wrong_path_extra_lines_nonascii(self):
        for raw in (b'123\n'+b'a'*64+b'  wrong\n',b'1\n'+b'a'*64+b'  files/x\nextra\n',b'\xff',b'-1\n'+b'a'*64+b'  files/x\n'):
            with self.subTest(raw=raw),self.assertRaises((ValueError,UnicodeDecodeError)):v.parse_identity(raw,'files/x')
    def test_old_transfer_disabled(self):
        with self.assertRaisesRegex(ValueError,'Legacy unverified'):v.previous.transfer('adb','SERIAL',self.pack)
    def test_launcher_contract(self):
        s=validate_bytes((v.previous.g.HERE/'Run-Tamil-32B3A4F1.ps1').read_bytes())
        self.assertIn('pack_transfer_verified.py',s);self.assertIn('QVoice-Integration-Transfer-32B3A4F1-',s)
        self.assertLess(s.index('install --no-streaming'),s.index('& $py $transferScript'))
        self.assertLess(s.index('& $py $transferScript'),s.index('Private pack transfer blocked'))
        self.assertLess(s.index('Private pack transfer blocked'),s.index('am instrument'))
        self.assertIn("-cne 'RUN'",s);self.assertNotIn('$script transfer',s)
