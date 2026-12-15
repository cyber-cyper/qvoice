import subprocess
import unittest
from types import SimpleNamespace
from pathlib import Path
from adb_reconnect import DeviceReadyRunner
import test_pack_wav_export as fixtures
import pack_wav_export as wav
from test_regression_launcher import validate_bytes

DIRECT=['adb','-s','SERIAL','exec-out','run-as',wav.PACKAGE,'cat','files/fresh-female.wav','files/fresh-male.wav']
class Clock:
    t=0
    def now(self):return self.t
    def sleep(self,n):self.t+=n

class ReconnectTests(unittest.TestCase):
    def runner(self, fn, **kw):
        c=Clock();return DeviceReadyRunner('adb','SERIAL',runner=fn,sleep=c.sleep,clock=c.now,**kw),c
    def test_reconnect_before_read(self):
        states=iter([b'offline',b'unauthorized',b'device']); calls=[]
        def run(cmd,**kw):
            calls.append(cmd);return SimpleNamespace(stdout=next(states) if cmd[-1]=='get-state' else b'audio')
        r,c=self.runner(run);self.assertEqual(r(DIRECT,timeout=60).stdout,b'audio');self.assertEqual(c.t,4);self.assertEqual(calls.count(DIRECT),1)
    def test_empty_direct_then_reconnect(self):
        calls=[];states=iter([b'device',b'offline',b'device'])
        def run(cmd,**kw):
            calls.append(cmd);return SimpleNamespace(stdout=next(states) if cmd[-1]=='get-state' else (b'' if calls.count(DIRECT)==1 else b'audio'))
        r,c=self.runner(run);self.assertEqual(r(DIRECT,timeout=60).stdout,b'audio');self.assertEqual(calls.count(DIRECT),2)
    def test_disconnect_timeout_no_command(self):
        calls=[]
        def run(cmd,**kw):calls.append(cmd);raise subprocess.CalledProcessError(1,cmd)
        r,c=self.runner(run,wait=6,budget=10)
        with self.assertRaises(TimeoutError):r(DIRECT,timeout=60)
        self.assertEqual(c.t,6);self.assertTrue(all(x[-1]=='get-state' for x in calls))
    def test_mutating_command_not_replayed(self):
        calls=[];command=['adb','-s','SERIAL','shell','-T','mkdir test']
        def run(cmd,**kw):
            calls.append(cmd)
            if cmd[-1]=='get-state':return SimpleNamespace(stdout=b'device')
            raise subprocess.CalledProcessError(1,cmd)
        r,c=self.runner(run)
        with self.assertRaises(subprocess.CalledProcessError):r(command,timeout=60)
        self.assertEqual(calls.count(command),1)
    def test_budget_caps_command(self):
        seen=[]
        def run(cmd,**kw):seen.append(kw['timeout']);return SimpleNamespace(stdout=b'device')
        r,c=self.runner(run,budget=3);r(DIRECT,timeout=60);self.assertEqual(seen,[3,3]);c.t=3
        with self.assertRaises(TimeoutError):r(DIRECT,timeout=60)
    def test_other_serial_rejected(self):
        r,c=self.runner(lambda *a,**k:self.fail('unexpected invocation'))
        with self.assertRaises(ValueError):r(['adb','-s','OTHER','get-state'])
    def test_pair_with_reconnect_preserves_hashes(self):
        f=fixtures.ExportTests();f.setUp();d=fixtures.Device(b''.join(f.audio),'direct');states=iter([b'offline',b'device'])
        def run(cmd,**kw):
            if cmd[-1]=='get-state':return SimpleNamespace(stdout=next(states))
            return d(cmd,**kw)
        r,c=self.runner(run);self.assertEqual(list(wav.collect_pair('adb','SERIAL',f.rows,runner=r,sleep=c.sleep).values()),f.audio)
    def test_launcher_keeps_l_stage_and_guards(self):
        s=validate_bytes((Path(__file__).parent/'Run-Tamil-32B3A4L1.ps1').read_bytes())
        for x in ('source-32B3A4L-$stamp','QVoice-slice32B3A4L1-src.zip','pack_session_reconnect.py',"-cne 'RUN'",'Source ZIP hash mismatch','APK changed after verification','android\\.permission\\.INTERNET'):
            self.assertIn(x,s)
