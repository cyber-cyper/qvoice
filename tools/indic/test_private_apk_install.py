import hashlib
import subprocess
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace
from private_apk_install import install, PACKAGE
from test_adb_reconnect import Clock
from test_regression_launcher import validate_bytes

class Device:
    path='/data/app/~~abc==/com.riniso.qvoice.debug.integration-xyz==/base.apk'
    def __init__(self,expected,before=None,behavior=()):
        self.expected=expected;self.current=before;self.behavior=list(behavior);self.calls=[];self.states=[];self.bad_list=False;self.bad_path=False;self.bad_hash=False
    def __call__(self,cmd,**kw):
        assert cmd[:3]==['adb','-s','SERIAL'];self.calls.append(cmd[3:]);args=cmd[3:]
        result=lambda out=b'',code=0,err=b'':SimpleNamespace(stdout=out,stderr=err,returncode=code)
        if args==['get-state']:return result(self.states.pop(0) if self.states else b'device')
        if args[0]=='install':
            action=self.behavior.pop(0)
            if action=='success':self.current=self.expected;return result(b'Success\r\n')
            if action=='committed':self.current=self.expected;return result(code=1,err=b'protocol fault: failed to read stat response')
            if action=='transport':return result(code=1,err=b'protocol fault: failed to read stat response')
            if action=='timeout':raise subprocess.TimeoutExpired(cmd,kw['timeout'])
            if action=='rejected':return result(code=1,err=b'Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE]')
            if action=='wrong':return result(b'Success\n')
        command=args[-1]
        if command.startswith('pm list packages '):return result(b'' if self.bad_list else ((('package:'+PACKAGE+'\n') if self.current else '')+'\nQVOICE_LIST_DONE\n').encode())
        if command=='pm path '+PACKAGE:return result(('package:'+('/data/app/../base.apk' if self.bad_path else self.path)+'\n').encode())
        if command=='sha256sum '+self.path:return result(b'garbage' if self.bad_hash else (self.current+'  '+self.path+'\n').encode())
        raise AssertionError(args)
    def modes(self):return [x[1] for x in self.calls if x[0]=='install']

class InstallTests(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory();self.addCleanup(self.temp.cleanup)
        self.apk=Path(self.temp.name)/'app.apk';self.apk.write_bytes(b'apk fixture')
        self.sha=hashlib.sha256(b'apk fixture').hexdigest();self.audit={'package_expected':PACKAGE,'disposition':'PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED','apk':{'sha256':self.sha}}
        self.report={};self.clock=Clock()
    def run_device(self,d):return install('adb','SERIAL',self.apk,self.audit,self.report,runner=d,sleep=self.clock.sleep,clock=self.clock.now)
    def test_existing_exact_skips_install(self):
        d=Device(self.sha,self.sha);self.run_device(d);self.assertEqual(d.modes(),[]);self.assertEqual(self.report['mode'],'existing_exact')
    def test_streaming_success(self):
        d=Device(self.sha,behavior=['success']);self.run_device(d);self.assertEqual(d.modes(),['--streaming']);self.assertEqual(self.report['installed_sha256'],self.sha)
    def test_transport_reconciles_before_fallback(self):
        d=Device(self.sha,'a'*64,['transport','success']);self.run_device(d);self.assertEqual(d.modes(),['--streaming','--no-streaming']);self.assertEqual(self.report['attempts'][0]['installed_sha256'],'a'*64)
    def test_commit_despite_link_loss_no_replay(self):
        d=Device(self.sha,behavior=['committed']);self.run_device(d);self.assertEqual(d.modes(),['--streaming'])
    def test_timeout_then_fallback(self):
        d=Device(self.sha,behavior=['timeout','success']);self.run_device(d);self.assertEqual(len(d.modes()),2)
    def test_package_rejection_no_retry(self):
        d=Device(self.sha,behavior=['rejected']);self.assertRaises(ValueError,self.run_device,d);self.assertEqual(d.modes(),['--streaming']);self.assertEqual(self.report['disposition'],'BLOCK_PRIVATE_INSTALL')
    def test_success_with_wrong_hash_blocks(self):
        d=Device(self.sha,'a'*64,['wrong']);self.assertRaises(ValueError,self.run_device,d);self.assertEqual(d.modes(),['--streaming'])
    def test_bad_hash_and_wrong_package_before_adb(self):
        d=Device(self.sha);self.audit['package_expected']='com.riniso.qvoice';self.assertRaises(ValueError,self.run_device,d);self.assertFalse(d.calls)
        self.audit['package_expected']=PACKAGE;self.apk.write_bytes(b'other');self.assertRaises(ValueError,self.run_device,d);self.assertFalse(d.calls)
    def test_missing_sentinel_fails_closed(self):
        d=Device(self.sha);d.bad_list=True;self.assertRaises(ValueError,self.run_device,d);self.assertFalse(d.modes())
    def test_unsafe_path_and_unreadable_hash_block(self):
        d=Device(self.sha,'a'*64);d.bad_path=True;self.assertRaises(ValueError,self.run_device,d);self.assertFalse(d.modes());d.bad_path=False;d.bad_hash=True;self.assertRaises(ValueError,self.run_device,d);self.assertFalse(d.modes())
    def test_reconnect_same_serial(self):
        d=Device(self.sha,behavior=['success']);d.states=[b'offline',b'unauthorized',b'device'];self.run_device(d);self.assertEqual(self.clock.t,4)
    def test_retry_exhausted(self):
        d=Device(self.sha,behavior=['transport','transport']);self.assertRaises(ValueError,self.run_device,d);self.assertEqual(len(d.modes()),2)
    def test_launcher(self):
        s=validate_bytes((Path(__file__).parent/'Run-Tamil-32B3A4L2.ps1').read_bytes())
        for x in ('source-32B3A4L-$stamp','QVoice-slice32B3A4L2-src.zip','pack_session_reconnect.py','private_apk_install.py',"-cne 'RUN'",'APK changed after verification','android\\.permission\\.INTERNET','Upload all ten'):
            self.assertIn(x,s)
        self.assertNotIn('install --no-streaming',s)
        self.assertLess(s.index('APK changed after verification'),s.index('private_apk_install.py'))
