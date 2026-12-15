import unittest,tempfile,shutil,hashlib,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_review_integration as stream
import test_pack_playback_integration as prevplay
import json,io,wave
from types import SimpleNamespace
import test_pack_stream_integration as prevn
import pack_routing_integration as i
import test_pack_transition_integration as prev
import prepare_shared_runtime as shared
import production_runtime_packaging as packaging
from test_regression_launcher import validate_bytes

class ReviewTests(unittest.TestCase):
    def report(self,order='english-first',pid=1):
        r=prevplay.PlaybackTests().report(order,pid)
        for x,n in zip(r['speed_control']['trials'],stream.SPEED_NAMES):x.update(file=n,bytes=44+2*x['samples'])
        docs=[]
        for sid,name in enumerate(stream.DOC_NAMES):
            docs.append(dict(file=name,sid=sid,voice_id='ta-in-research-'+('female','male')[sid],speed=1.0,rate=24000,samples=3000,bytes=6044,sha256='a'*64,segments=[dict(index=0,samples=1000,pause_samples=0),dict(index=1,samples=2000,pause_samples=1440)],session_opens=1))
        r['review']=dict(text=stream.TEXT,normalized='தமிழ்',documents=docs,closed=True)
        return r
    def test_compare(self):
        a,b=self.report(),self.report('java-first',2)
        self.assertEqual(stream.compare(a,b)['disposition'],'PRIVATE_TAMIL_REVIEW_EXPORT_PASSED_NOT_RELEASE_APPROVAL')
        b['review']['documents'][0]['sha256']='b'*64
        with self.assertRaises(ValueError):stream.compare(a,b)
    def test_bad_identity(self):
        for k,v in [('file','../bad.wav'),('samples',3000001),('bytes',1),('session_opens',2),('voice_id','bad'),('sha256','x')]:
            r=self.report();r['review']['documents'][0][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):stream.validate(r)
    def test_bad_segments(self):
        for k,v in [('index',2),('pause_samples',0),('samples',2001)]:
            r=self.report();r['review']['documents'][0]['segments'][1][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):stream.validate(r)
    def test_speed_gate(self):
        r=self.report();r['speed_control']['trials'][0]['file']='fresh-female.wav'
        with self.assertRaises(ValueError):stream.validate(r)
    def test_prior_gate(self):
        r=self.report();r['playback']['drained']=False
        with self.assertRaises(ValueError):stream.validate(r)
    def test_launcher(self):
        s=validate_bytes((stream.g.HERE/'Run-Tamil-32B3A4O.ps1').read_bytes());self.assertIn('pack_review_integration.py',s);self.assertIn('20% track gain',s);self.assertIn('pack_transfer_recoverable.py',s);self.assertIn('private_apk_install.py',s)
    def test_long_pair_and_path_safety(self):
        from test_pack_wav_export import fixture
        b=fixture(400000);rows=[dict(file=n,bytes=len(b),samples=800000,sha256=hashlib.sha256(b).hexdigest()) for n in stream.DOC_NAMES]
        def runner(cmd,**kw):
            self.assertEqual(cmd[-2:],['files/'+n for n in stream.DOC_NAMES]);return SimpleNamespace(stdout=b+b)
        self.assertEqual(stream.wav.collect_pair('adb','SERIAL',rows,runner=runner,names=stream.DOC_NAMES,max_samples=3000000),dict.fromkeys(stream.DOC_NAMES,b))
        with self.assertRaises(ValueError):stream.wav.collect_pair('adb','SERIAL',rows,runner=runner,names=stream.DOC_NAMES)
        rows[0]['file']='../bad.wav'
        with self.assertRaises(ValueError):stream.wav.collect_pair('adb','SERIAL',rows,runner=runner,names=('../bad.wav',stream.DOC_NAMES[1]),max_samples=3000000)
    def test_export_complete_or_fail(self):
        r=self.report()
        def fake_pair(adb,serial,rows,**kw):
            files={}
            for row in rows:
                b=io.BytesIO()
                with wave.open(b,'wb') as w:
                    w.setnchannels(1);w.setsampwidth(2);w.setframerate(24000)
                    if row['file'] in stream.DOC_NAMES:
                        for seg in row['segments']:w.writeframes(b'\x00\x00'*seg['pause_samples']+b'\x01\x00'*(seg['samples']-seg['pause_samples']))
                    else:w.writeframes(b'\x01\x00'*row['samples'])
                files[row['file']]=b.getvalue()
            return files
        with tempfile.TemporaryDirectory() as td:
            path=Path(td)/'export.zip'
            with patch.object(stream.g,'read_report',return_value=r),patch.object(stream.wav,'collect_pair',side_effect=fake_pair):stream.export('adb','SERIAL','report',path)
            with zipfile.ZipFile(path) as z:self.assertEqual(set(z.namelist()),set(stream.wav.NAMES+stream.SPEED_NAMES+stream.DOC_NAMES+('report.json','LISTENING-GUIDE.txt')));self.assertIsNone(z.testzip())
            path.unlink()
            with patch.object(stream.g,'read_report',return_value=r),patch.object(stream.wav,'collect_pair',side_effect=ValueError('bad hash')):
                with self.assertRaises(ValueError):stream.export('adb','SERIAL','report',path)
            self.assertFalse(path.exists())
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4O-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
            for rel in ('build.gradle.kts','src/main/AndroidManifest.xml','src/debug/res/xml/shortcuts.xml','src/debug/res/values/strings.xml'):
                f=app/rel;f.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(orig/rel,f)
            bundled=base/'bundled';(bundled/'kitten-nano-en').mkdir(parents=True)
            for n in shared.VOICE:(bundled/'kitten-nano-en'/n).write_bytes(b'voice')
            (bundled/'espeak-ng-data.zip').write_bytes(b'espeak');s=base/'s.aar';s.write_bytes(b'sherpa');o=base/'o.zip'
            with zipfile.ZipFile(o,'w') as z:
                for n in shared.CORE_MEMBERS:z.writestr(n,b'core')
                z.writestr('classes.jar',b'java')
            snap=base/'snapshot';(snap/'onnx').mkdir(parents=True);graphs={n:hashlib.sha256(n.encode()).hexdigest() for n in t.GRAPHS}
            for n in graphs:(snap/'onnx'/n).write_bytes(n.encode())
            sizes={n:len(n.encode()) for n in graphs}
            gate={'expected':{k:v for k,v in g.reference()['native_hashes'].items() if 'androidx' not in k}}
            with patch.object(packaging,'expected_libraries',return_value=gate),patch.object(shared,'check_english'),patch.object(packaging,'SHERPA_SHA',hashlib.sha256(b'sherpa').hexdigest()),patch.object(t,'verify'),patch.object(t,'GRAPHS',graphs),patch.object(p,'SIZES',sizes):
                result=stream.stage(root,s,o,bundled,snap)
            self.assertIn('-private32B3A4O',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
            checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'
            self.assertIn('router.generate(selection.copy(voiceId = voiceId)',(checks/'TamilAdapterChecks.kt').read_text());self.assertTrue((checks/'PrivateVoiceRouter.kt').is_file());self.assertEqual(result['private_routing']['voice_ids'],list(i.IDS));self.assertTrue((checks/'SpeedChecks.kt').is_file());self.assertIn('synthesizeAtSpeed', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('SpeedChecks.run(access', (checks/'RuntimeInstrumentation.kt').read_text())
            self.assertTrue((checks/'DocumentChecks.kt').is_file());self.assertIn('DocumentChecks.run(access, targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertEqual(result['private_document']['segment_limit'],80);self.assertEqual(result['private_document_session']['max_native_session_opens'],1);self.assertIn('activeEngine', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('withDocumentSession', (checks/'PrivateDocumentReader.kt').read_text())

            self.assertIn('TransitionChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'DocumentTransitions.kt').is_file());self.assertEqual(result['private_transitions']['continuation_pause_samples'],1440)

            self.assertIn('StreamChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'BoundedDocumentStream.kt').is_file());self.assertEqual(result['private_stream']['max_queued_frames'],1)

            self.assertIn('PlaybackChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'PlaybackDrain.kt').is_file());self.assertEqual(result['private_playback']['max_write_samples'],2048)

            self.assertIn('ReviewChecks.run(access,targetContext.filesDir)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'ReviewWaveWriter.kt').is_file());self.assertIn('writeBytes(wav)',(checks/'SpeedChecks.kt').read_text());self.assertEqual(result['private_review']['files'],list(stream.SPEED_NAMES+stream.DOC_NAMES))
