import copy, tempfile, unittest
from pathlib import Path
import test_regression_runtime as fixtures
import concurrent_runtime as c
import regression_runtime as g
from test_regression_launcher import validate_bytes

class ConcurrentTests(unittest.TestCase):
    def setUp(self):
        fixture=fixtures.RegressionTests(); fixture.setUp(); self.rows=fixture.rows
        for i,r in enumerate(self.rows):
            r['process_id']=i+1
            e=dict(r['english_after'],sid=0,start_ns=100,end_ns=300)
            matrix=[dict(e,sid=j) for j in range(8)]
            pairs=[dict(voice=v,english=copy.deepcopy(e),tamil=dict(voice=v,samples=48000,sha256='a'*64,peak=.4,clipped_samples=0,rtf=.4,start_ns=200,end_ns=400),overlap_ns=100) for v in ('female','male')]
            r['concurrent_regression']=dict(english_speakers=matrix,pairs=pairs)
    def evaluate(self):return c.evaluate(self.rows)
    def test_pass(self):self.assertEqual(self.evaluate()['disposition'],'PRELIMINARY_PASS')
    def test_no_overlap(self):
        self.rows[0]['concurrent_regression']['pairs'][0]['tamil']['start_ns']=301
        self.assertEqual(self.evaluate()['disposition'],'BLOCK_REGRESSION')
    def test_tamil_hash(self):
        self.rows[0]['concurrent_regression']['pairs'][0]['tamil']['sha256']='b'*64
        self.assertEqual(self.evaluate()['disposition'],'BLOCK_REGRESSION')
    def test_speaker_missing(self):
        self.rows[0]['concurrent_regression']['english_speakers'].pop()
        self.assertEqual(self.evaluate()['disposition'],'BLOCK_REGRESSION')
    def test_english_variability(self):
        self.rows[0]['concurrent_regression']['pairs'][0]['english']['sha256']='c'*64
        self.assertEqual(self.evaluate()['disposition'],'REVIEW_REQUIRED')
    def test_same_process(self):
        self.rows[1]['process_id']=1
        self.assertEqual(self.evaluate()['disposition'],'BLOCK_REGRESSION')
    def test_original_threshold_preserved(self):
        self.rows[0]['voices']['male']['errors']['pcm']['relative_l2']=.000100374
        self.assertEqual(self.evaluate()['disposition'],'REVIEW_REQUIRED')
    def test_launcher(self):
        p=Path(__file__).parent/'Run-Tamil-32B3A3B.ps1'; s=validate_bytes(p.read_bytes())
        self.assertIn("Join-Path $indic 'concurrent_runtime.py'",s)
        self.assertIn(c.PACKAGE,s);self.assertIn("@('english-first','tamil-first')",s)
        self.assertIn('& $py $regressionScript compare',s)
    def test_patch(self):
        with tempfile.TemporaryDirectory() as d:
            app=Path(d); main=app/'src/main'; java=main/'java/com/riniso/qvoice/indicprobe';java.mkdir(parents=True)
            (app/'build.gradle.kts').write_text(g.PACKAGE);(main/'AndroidManifest.xml').write_text(g.PACKAGE)
            (java/'EnglishSmoke.kt').write_bytes((Path(__file__).parent/'shared-runtime/EnglishSmoke.kt').read_bytes())
            p=java/'ProbeInstrumentation.kt';p.write_text('report.put("english_repeat_hash_equal",first.getString("sha256")==second.getString("sha256"))')
            template=Path(__file__).parent/'shared-runtime/ConcurrentRegression.kt'
            c.patch_concurrent(app,template)
            self.assertIn('ConcurrentRegression.run(ctx)',p.read_text());self.assertIn('beforeGenerate()', (java/'EnglishSmoke.kt').read_text()); self.assertEqual((java/template.name).read_bytes(),template.read_bytes())
