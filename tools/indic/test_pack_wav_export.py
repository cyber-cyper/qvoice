import hashlib,io,subprocess,unittest,wave
from pathlib import Path
from types import SimpleNamespace
import pack_wav_export as e


def fixture(n):
    b=io.BytesIO()
    with wave.open(b,'wb') as w:
        w.setnchannels(1);w.setsampwidth(2);w.setframerate(24000);w.writeframes(b'\x1a\x00\r\n'*n)
    return b.getvalue()

class Device:
    def __init__(self,data,mode='ok'):
        self.data=data;self.mode=mode;self.calls=[];self.attempt=0;self.owned=False;self.cleanups=0
    def __call__(self,cmd,**kw):
        self.calls.append(cmd);assert cmd[:3]==['adb','-s','SERIAL'];assert kw['stdin']==subprocess.DEVNULL
        out=b''
        if cmd[3]=='exec-out':
            assert cmd[4:]==['run-as',e.PACKAGE,'cat','files/fresh-female.wav','files/fresh-male.wav']
            if self.mode=='direct':out=self.data
            elif self.mode=='direct-corrupt':out=self.data[:-1]+bytes([self.data[-1]^1])
            else:out=b''
        elif cmd[3]=='pull':
            data=self.data
            if self.mode=='corrupt' or (self.mode=='retry' and self.attempt==1):data=data[:-1]+bytes([data[-1]^1])
            Path(cmd[-1]).write_bytes(data)
        else:
            c=cmd[-1]
            if 'mkdir ' in c:self.owned=True;self.attempt+=1
            elif 'run-as ' in c:
                assert f'run-as {e.PACKAGE} cat files/fresh-female.wav files/fresh-male.wav > ' in c
                if self.mode in ('missing','missing-cleanup'):raise subprocess.CalledProcessError(1,cmd,stderr=b'No such file')
            elif c.startswith('wc '):out=str(len(self.data)-(1 if self.mode=='short' else 0)).encode()+b'\n'
            elif c.startswith('if [ -d '):
                self.cleanups+=1
                if self.mode in ('cleanup','missing-cleanup'):raise subprocess.CalledProcessError(1,cmd,stderr=b'cleanup denied')
                if self.mode=='cleanup-retry' and self.cleanups==1:raise subprocess.CalledProcessError(1,cmd,stderr=b'transient')
                self.owned=False
                if self.mode=='cleanup-lost-status':raise subprocess.CalledProcessError(1,cmd,stderr=b'lost status')
            elif c.startswith('if [ ! -e '):
                if self.owned:raise subprocess.CalledProcessError(1,cmd,stderr=b'present')
                out=b'QVOICE_STAGE_ABSENT' if self.mode!='no-sentinel' else b''
            else:raise AssertionError(c)
        return SimpleNamespace(stdout=out)

class ExportTests(unittest.TestCase):
    def setUp(self):
        self.audio=[fixture(10),fixture(15)];self.rows=[dict(file=n,bytes=len(b),samples=(len(b)-44)//2,sha256=hashlib.sha256(b).hexdigest()) for n,b in zip(e.NAMES,self.audio)]
    def collect(self,d):return e.collect_pair('adb','SERIAL',self.rows,runner=d,sleep=lambda _:None)
    def test_exact_pair(self):
        d=Device(b''.join(self.audio));self.assertEqual(list(self.collect(d).values()),self.audio);self.assertFalse(d.owned);self.assertEqual(d.attempt,1)
    def test_retry(self):
        d=Device(b''.join(self.audio),'retry');self.assertEqual(list(self.collect(d).values()),self.audio);self.assertEqual(d.attempt,2);self.assertFalse(d.owned)
    def test_corruption_blocked(self):
        d=Device(b''.join(self.audio),'corrupt')
        with self.assertRaisesRegex(ValueError,'hash mismatch'):self.collect(d)
        self.assertEqual(d.attempt,3);self.assertFalse(d.owned)
    def test_truncation_blocked_before_pull(self):
        d=Device(b''.join(self.audio),'short')
        with self.assertRaisesRegex(ValueError,'Device pair size'):self.collect(d)
        self.assertFalse(any(c[3]=='pull' for c in d.calls));self.assertFalse(d.owned)
    def test_missing_retains_diagnostics(self):
        d=Device(b''.join(self.audio),'missing')
        with self.assertRaisesRegex(ValueError,'No such file'):self.collect(d)
        self.assertEqual(d.attempt,3);self.assertFalse(d.owned)
    def test_cleanup_failure_blocks(self):
        d=Device(b''.join(self.audio),'cleanup')
        with self.assertRaisesRegex(RuntimeError,'cleanup failed'):self.collect(d)
        self.assertEqual(d.attempt,1)
    def test_invalid_names_no_device(self):
        d=Device(b''.join(self.audio));self.rows[0]['file']='../secret'
        with self.assertRaises(ValueError):self.collect(d)
        self.assertFalse(d.calls)
    def test_reversed_pair_rejected(self):
        d=Device(b''.join(reversed(self.audio)))
        with self.assertRaisesRegex(ValueError,'hash mismatch'):self.collect(d)
    def test_invalid_serial_no_device(self):
        d=Device(b''.join(self.audio))
        with self.assertRaises(ValueError):e.collect_pair('adb','bad;serial',self.rows,runner=d)
        self.assertFalse(d.calls)

    def test_direct_pair_no_staging(self):
        d=Device(b''.join(self.audio),'direct');self.assertEqual(list(self.collect(d).values()),self.audio);self.assertEqual(len(d.calls),1)
    def test_direct_corruption_falls_back(self):
        d=Device(b''.join(self.audio),'direct-corrupt');self.assertEqual(list(self.collect(d).values()),self.audio);self.assertEqual(d.attempt,1)
    def test_cleanup_retry(self):
        d=Device(b''.join(self.audio),'cleanup-retry');self.assertEqual(list(self.collect(d).values()),self.audio);self.assertEqual(d.cleanups,2)
    def test_cleanup_lost_status_absence_verified(self):
        d=Device(b''.join(self.audio),'cleanup-lost-status');self.assertEqual(list(self.collect(d).values()),self.audio);self.assertEqual(d.cleanups,1)
    def test_empty_absence_response_not_success(self):
        d=Device(b''.join(self.audio),'no-sentinel')
        with self.assertRaisesRegex(RuntimeError,'Missing absence sentinel'):self.collect(d)
        self.assertEqual(d.cleanups,3)
    def test_cleanup_error_preserves_transfer_error(self):
        d=Device(b''.join(self.audio),'missing-cleanup')
        with self.assertRaisesRegex(RuntimeError,'cleanup denied.*No such file'):self.collect(d)
        self.assertEqual(d.cleanups,3)
