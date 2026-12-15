import copy, hashlib, io, unittest, wave, tempfile, zipfile
from pathlib import Path
from unittest.mock import patch
import english_control as c
from test_regression_launcher import validate_bytes

class EnglishControlTests(unittest.TestCase):
    def setUp(self):
        self.rows=[]
        for i,mode in enumerate(c.MODES):
            for j in range(2):
                entries=[dict(sid=k if k<8 else 0,start_ns=10,end_ns=20,sample_rate=24000,speakers=8,samples=2400,peak=.4,rms=.1,sha256='a'*64,wav_sha256='b'*64,file=n,bytes=4844) for k,n in enumerate(c.NAMES)]
                self.rows.append(dict(control_mode=mode,process_id=1+i*2+j,status='completed',english=entries))
    def test_pass_review_only(self):
        r=c.evaluate(self.rows);self.assertFalse(r['control_cross_process_variability_observed']);self.assertEqual(r['disposition'],'REVIEW_REQUIRED')
    def test_sherpa_variability(self):
        self.rows[1]['english'][3]['sha256']='c'*64;self.assertTrue(c.evaluate(self.rows)['control_cross_process_variability_observed'])
    def test_repeat(self):
        self.rows[0]['english'][8]['sha256']='c'*64;self.assertTrue(c.evaluate(self.rows)['review_flags'])
    def test_pid(self):
        self.rows[1]['process_id']=1
        with self.assertRaises(ValueError):c.evaluate(self.rows)
    def test_mode(self):
        self.rows[1]['control_mode']=c.MODES[1]
        with self.assertRaises(ValueError):c.evaluate(self.rows)
    def test_path(self):
        self.rows[0]['english'][0]['file']='../evil.wav'
        with self.assertRaises(ValueError):c.evaluate(self.rows)
    def test_wav(self):
        buf=io.BytesIO()
        with wave.open(buf,'wb') as w:w.setparams((1,2,24000,2400,'NONE','not compressed'));w.writeframes(b'\x00\x01'*2400)
        data=buf.getvalue();e=dict(self.rows[0]['english'][0],wav_sha256=hashlib.sha256(data).hexdigest());self.assertEqual(c.verify_wav(data,e),data)
        with self.assertRaises(ValueError):c.verify_wav(data[:-1],e)
    def test_inventory(self):
        from matched_runtime import CORE, SHERPA_JNI, JAVA_JNI
        expected={CORE:'a',SHERPA_JNI:'b',JAVA_JNI:'c'}
        with patch.object(c.m,'require_gate',return_value={'expected_arm64_libraries':expected}),patch.object(c,'inventory',return_value={'libraries':{k:{'sha256':v} for k,v in expected.items()}}):
            c.check_apk('s','o','a',c.MODES[1])
            with self.assertRaises(ValueError):c.check_apk('s','o','a',c.MODES[0])
    def test_synthetic_stage(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d); bundled=root/'bundled'; kitten=bundled/'kitten-nano-en';kitten.mkdir(parents=True)
            data=b'fake model';(kitten/'model.fp32.onnx').write_bytes(data); digest=hashlib.sha256(data).hexdigest()
            voice=b'fake voice'; voicehash=hashlib.sha256(voice).hexdigest()
            with zipfile.ZipFile(bundled/'espeak-ng-data.zip','w') as z:z.writestr('voices/!v/Mr serious',voice)
            sherpa=root/'sherpa.aar';sherpa.write_bytes(b'synthetic');ort=root/'ort.aar';ort.write_bytes(b'synthetic')
            with patch.object(c.m,'require_gate',return_value={}),patch.object(c.p,'check_english',return_value={'voices/!v/Mr serious':voicehash}),patch.object(c.p,'VOICE',{'model.fp32.onnx':digest}),patch.object(c.p,'filter_ort',side_effect=lambda src,dst: dst.write_bytes(b'java only')):
                for mode in c.MODES:
                    dest=root/mode;c.prepare(sherpa,ort,bundled,dest,mode)
                    app=dest/'app';main=app/'src/main'; java=main/'java/com/riniso/qvoice/indicprobe'
                    build=(app/'build.gradle.kts').read_text();code=(java/'EnglishControlInstrumentation.kt').read_text()
                    self.assertIn(c.PACKAGES[mode],build);self.assertIn(c.PACKAGES[mode],(main/'AndroidManifest.xml').read_text())
                    self.assertEqual('ort-java-only.aar' in build,mode==c.MODES[1]);self.assertEqual('OrtEnvironment.getEnvironment()' in code,mode==c.MODES[1])
                    self.assertEqual((main/'assets/english'/c.p.english_asset_path('espeak/voices/!v/Mr serious')).read_bytes(),voice)
                    self.assertFalse((main/'assets/hashes.json').exists());self.assertNotIn('CONTROL_MODE',code)
    def test_launcher(self):
        s=validate_bytes((Path(__file__).parent/'Run-Tamil-32B3A3C.ps1').read_bytes());self.assertIn("'english_control.py'",s);self.assertIn('@logs',s);self.assertIn('am force-stop $pkg',s)
if __name__=='__main__':unittest.main()
