import hashlib, io, json, tempfile, unittest, wave, zipfile
from pathlib import Path
from unittest.mock import patch
from types import SimpleNamespace
from export_android_wavs import export

class WavExportTests(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory(); self.addCleanup(self.temp.cleanup)
        self.root=Path(self.temp.name); self.report=self.root/'report.txt'; self.out=self.root/'out.zip'
        b=io.BytesIO()
        with wave.open(b,'wb') as w: w.setparams((1,2,24000,0,'NONE','')); w.writeframes(b'\x01\x00'*32)
        self.wav=b.getvalue()
        self.data={'status':'completed','fresh_synthesis':{v:{'file':f'fresh-{v}.wav','samples':32,'bytes':len(self.wav),'sha256':hashlib.sha256(self.wav).hexdigest()} for v in ('female','male')}}
    def write(self,encoding='utf-8-sig',marker='QVOICE_INDIC_PROBE_COMPLETED'):
        self.report.write_text(marker+'\n'+json.dumps(self.data),encoding=encoding)
    def run_export(self):
        with patch('export_android_wavs.subprocess.run',return_value=SimpleNamespace(stdout=self.wav)) as p:
            export('adb','serial',self.report,self.out); self.assertEqual(p.call_count,2)
    def test_valid_utf8(self):
        self.write(); self.run_export()
        with zipfile.ZipFile(self.out) as z: self.assertEqual(set(z.namelist()),{'report.json','fresh-female.wav','fresh-male.wav'})
    def test_valid_utf16(self): self.write('utf-16'); self.run_export()
    def test_wrong_hash(self):
        self.data['fresh_synthesis']['male']['sha256']='0'*64; self.write()
        with self.assertRaises(ValueError): self.run_export()
        self.assertFalse(self.out.exists())
    def test_incomplete(self):
        self.write(marker='QVOICE_INDIC_PROBE_FAILED')
        with self.assertRaises(ValueError): self.run_export()
    def test_unsafe_name(self):
        self.data['fresh_synthesis']['female']['file']='../private'; self.write()
        with self.assertRaises(ValueError): self.run_export()
    def test_shell_v2_fallback(self):
        self.write()
        with patch('export_android_wavs.subprocess.run',side_effect=[SimpleNamespace(stdout=x) for x in (b'bad',self.wav,self.wav)]) as p:
            export('adb','serial',self.report,self.out)
            self.assertEqual(p.call_count,3)
            self.assertIn('-T',p.call_args_list[1].args[0])
    def test_base64_fallback(self):
        import base64
        self.write()
        encoded=base64.encodebytes(self.wav).replace(b'\n',b'\r\n')
        with patch('export_android_wavs.subprocess.run',side_effect=[SimpleNamespace(stdout=x) for x in (b'bad',b'bad',encoded,self.wav)]) as p:
            export('adb','serial',self.report,self.out)
            self.assertEqual(p.call_count,4)
            self.assertIn('base64',p.call_args_list[2].args[0])
        with zipfile.ZipFile(self.out) as z: self.assertEqual(z.read('fresh-female.wav'),self.wav)
    def test_all_transports_reject_wrong_data(self):
        import base64
        self.write(); wrong=self.wav[:-1]+b'\xff'
        with patch('export_android_wavs.subprocess.run',side_effect=[SimpleNamespace(stdout=x) for x in (wrong,wrong,base64.b64encode(wrong))]):
            with self.assertRaisesRegex(ValueError,'all verified transports failed'): export('adb','serial',self.report,self.out)
        self.assertFalse(self.out.exists())
    def test_transport_command_error_fallback(self):
        import subprocess
        self.write()
        with patch('export_android_wavs.subprocess.run',side_effect=[subprocess.CalledProcessError(1,['adb']),SimpleNamespace(stdout=self.wav),SimpleNamespace(stdout=self.wav)]):
            export('adb','serial',self.report,self.out)
    def test_existing_output_preserved(self):
        self.write(); self.out.write_bytes(b'keep')
        with patch('export_android_wavs.subprocess.run') as p:
            with self.assertRaises(FileExistsError): export('adb','serial',self.report,self.out)
            p.assert_not_called()
        self.assertEqual(self.out.read_bytes(),b'keep')
    def test_invalid_digest_rejected(self):
        self.data['fresh_synthesis']['female']['sha256']='x'; self.write()
        with patch('export_android_wavs.subprocess.run') as p:
            with self.assertRaises(ValueError): export('adb','serial',self.report,self.out)
            p.assert_not_called()
