import json, os, pathlib, sys, tempfile, unittest
import runtime_s as h
ROOT=pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'/'indic'))
import test_pack_finance_integration as fixture
class RecoveryTests(unittest.TestCase):
    def setUp(self):
        self.d=tempfile.TemporaryDirectory();self.addCleanup(self.d.cleanup);self.p=pathlib.Path(self.d.name)
        self.log=self.p/'runtime.txt';self.err=self.p/'err.txt';self.exit=self.p/'exit.json'
        self.row=fixture.FinanceTests().report();self.text='\nQVOICE_INTEGRATION_COMPLETED\n'+json.dumps(self.row,ensure_ascii=False)+'\n'
    def test_raw_utf8(self):
        h.run([sys.executable,'-c',f'import sys;sys.stdout.buffer.write({self.text.encode()!r})'],self.log,self.err,self.exit,'english-first')
        self.assertEqual(self.log.read_bytes(),self.text.encode());self.assertEqual(json.loads(self.exit.read_text())['exit_code'],0);self.assertEqual(h.validate(ROOT,self.log,'english-first'),self.row)
    def test_nonzero(self):
        with self.assertRaisesRegex(RuntimeError,'ADB exit 7'):h.run([sys.executable,'-c','import sys;sys.stderr.write("diagnostic");sys.exit(7)'],self.log,self.err,self.exit,'english-first')
        self.assertEqual(json.loads(self.exit.read_text())['exit_code'],7);self.assertEqual(self.err.read_bytes(),b'diagnostic')
    def test_timeout(self):
        with self.assertRaisesRegex(RuntimeError,'Host timeout'):h.run([sys.executable,'-c','import time;time.sleep(5)'],self.log,self.err,self.exit,'english-first',timeout=.1,heartbeat=.05)
        self.assertTrue(json.loads(self.exit.read_text())['timed_out'])
    def test_invalid_unicode(self):
        for text in [self.text.encode()+b'\xff',self.text.replace('தமிழ்','\ufffd',1).encode()+b'\xef\xbf\xbd']:
            self.log.write_bytes(text)
            with self.assertRaises(ValueError):h.validate(ROOT,self.log,'english-first')
    def test_missing_marker_or_wrong_order(self):
        self.log.write_text(self.text.replace('QVOICE_INTEGRATION_COMPLETED','missing'),encoding='utf8')
        with self.assertRaises(ValueError):h.validate(ROOT,self.log,'english-first')
        self.log.write_text(self.text,encoding='utf8')
        with self.assertRaises(ValueError):h.validate(ROOT,self.log,'java-first')
    def test_previous_gate(self):
        self.row['playback']['focus']['granted']=1
        self.log.write_text('QVOICE_INTEGRATION_COMPLETED\n'+json.dumps(self.row),encoding='utf8')
        with self.assertRaises(ValueError):h.validate(ROOT,self.log,'english-first')
if __name__=='__main__':unittest.main()
