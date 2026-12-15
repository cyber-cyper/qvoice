import hashlib,json,re,subprocess,tempfile,unittest
from pathlib import Path
from unittest.mock import patch
import pack_transfer_recoverable as v
from test_regression_launcher import validate_bytes

class Clock:
    t=0
    def now(self):return self.t
    def sleep(self,n):self.t+=n

class Device:
    def __init__(self,data, faults=None):
        self.data=data;self.faults=faults or {};self.calls=[];self.files={v.INCOMING:b'old'};self.modes={};self.states=[];self.pushes=0;self.moves=0
    def __call__(self,args,**kw):
        assert args[:3]==['adb','-s','SERIAL'] and kw['check'] and kw['timeout']>0
        self.calls.append(args[3:]);c=args[-1]
        def result(s=b''):return subprocess.CompletedProcess(args,0,s,b'')
        def mutate(label,fn):
            fault=self.faults.pop(label,None)
            if fault=='before':
                self.states.extend([b'offline',b'device']);raise subprocess.CalledProcessError(255,args,stderr=b'device offline')
            if fault=='denied':raise subprocess.CalledProcessError(1,args,stderr=b'Permission denied')
            fn()
            if fault=='partial':
                self.files[c]=self.files[c][:-1];self.states.extend([b'offline',b'device']);raise subprocess.CalledProcessError(255,args,stderr=b'connection reset')
            if fault=='after':
                self.states.extend([b'offline',b'device']);raise subprocess.CalledProcessError(255,args,stderr=b'')
            if fault=='corrupt':self.files[c]=self.files[c][:-1]
            return result()
        if c=='get-state':return result(self.states.pop(0) if self.states else b'device')
        if args[3]=='push':
            self.pushes+=1
            return mutate('push',lambda:(self.files.__setitem__(c,Path(args[-2]).read_bytes()),self.modes.__setitem__(c,'644')))
        if c.startswith('run-as '):c=c.split("sh -c '",1)[1][:-1]
        if c.startswith('am force-stop '):return mutate('stop',lambda:None)
        if c.startswith('if pidof '):return result(b'STOPPED\n')
        if c.startswith('if [ -L '):
            path=c.split()[3];
            if 'stat -c %a' in c:return result((self.modes.get(path,'ABSENT')+'\n').encode())
            if path not in self.files:return result(b'ABSENT\n')
            data=self.files[path];return result(f'{len(data)}\n{hashlib.sha256(data).hexdigest()}  {path}\n'.encode())
        if c.startswith('umask 077 && mkdir '):return mutate('mkdir',lambda:self.modes.__setitem__(c.split()[-1],'700'))
        if c.startswith('chmod 600 '):return mutate('chmod',lambda:self.modes.__setitem__(c.split()[-1],'600'))
        if c.startswith('cat /data/local/tmp/'):
            src=c.split()[1];dest=c.split('cat > ')[1][:-1]
            return mutate('copy',lambda:self.files.__setitem__(dest,self.files[src]))
        if c.startswith('mv -f '):
            _,_,src,dst=c.split();self.moves+=1;return mutate('publish',lambda:self.files.__setitem__(dst,self.files.pop(src)))
        if c.startswith('if [ ! -e '):
            path=c.split()[4];return result(b'PRESENT\n' if path in self.files or path in self.modes else b'ABSENT\n')
        if c.startswith('rm -f '):return mutate('private_cleanup',lambda:self.files.pop(c.split()[-1],None))
        if c.startswith('if [ -d '):
            path=c.split()[3];return mutate('cleanup',lambda:(self.files.pop(path+'/pack.zip',None),self.modes.pop(path+'/pack.zip',None),self.modes.pop(path,None)))
        raise AssertionError(c)

class Tests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
        self.pack=Path(self.tmp.name)/'pack.zip';self.data=b'PK\x00\x1a\r\n'*1000;self.pack.write_bytes(self.data)
        self.meta={'bytes':len(self.data),'sha256':hashlib.sha256(self.data).hexdigest(),'graphs':{},'graph_bytes':len(self.data)}
        self.stage=Path(self.tmp.name)/'stage.json';self.stage.write_text(json.dumps({'package':v.PACKAGE,'private_pack':self.meta}));self.report={};self.clock=Clock()
    def run_device(self,d,budget=600):
        with patch.object(v.previous,'verify_pack',return_value=self.meta):return v.transfer('adb','SERIAL',self.pack,self.stage,self.report,runner=d,sleep=self.clock.sleep,clock=self.clock.now,budget=budget)
    def test_normal(self):
        d=Device(self.data);r=self.run_device(d);self.assertEqual(r['disposition'],'VERIFIED_PRIVATE_PACK_TRANSFER');self.assertEqual(len(r['checks']),4);self.assertEqual(d.files,{v.INCOMING:self.data});self.assertFalse(d.modes)
    def test_existing_exact(self):
        d=Device(self.data);d.files[v.INCOMING]=self.data;r=self.run_device(d);self.assertEqual(r['mode'],'existing_exact');self.assertEqual(d.pushes,0);self.assertEqual(d.moves,0)
    def test_chmod_disconnection_before(self):
        d=Device(self.data,{'chmod':'before'});self.run_device(d);self.assertEqual(d.pushes,1);self.assertEqual(len([x for x in self.report['operations'] if x['step']=='chmod']),2)
    def test_chmod_disconnection_after(self):
        d=Device(self.data,{'chmod':'after'});self.run_device(d);self.assertEqual(d.pushes,1);self.assertEqual(len([x for x in self.report['operations'] if x['step']=='chmod']),1)
    def test_push_committed(self):
        d=Device(self.data,{'push':'after'});self.run_device(d);self.assertEqual(d.pushes,1)
    def test_partial_push_retried(self):
        d=Device(self.data,{'push':'partial'});self.run_device(d);self.assertEqual(d.pushes,2)
    def test_acknowledged_corruption_blocks(self):
        d=Device(self.data,{'push':'corrupt'});self.assertRaisesRegex(ValueError,'postcondition',self.run_device,d);self.assertEqual(d.pushes,1);self.assertEqual(d.files,{v.INCOMING:b'old'});self.assertEqual(self.report['disposition'],'BLOCK_TRANSFER')
    def test_copy_and_publish_committed(self):
        d=Device(self.data,{'copy':'after','publish':'after'});self.run_device(d);self.assertEqual(d.moves,1);self.assertEqual(d.files,{v.INCOMING:self.data})
    def test_mkdir_ack_lost(self):
        d=Device(self.data,{'mkdir':'after'});self.run_device(d);self.assertFalse(d.modes)
    def test_denied_no_retry(self):
        d=Device(self.data,{'chmod':'denied'});self.assertRaises(subprocess.CalledProcessError,self.run_device,d);self.assertEqual(d.pushes,1);self.assertEqual(d.moves,0);self.assertFalse(d.modes)
    def test_cleanup_ack_lost(self):
        d=Device(self.data,{'cleanup':'after'});self.run_device(d);self.assertTrue(self.report['cleanup']['device_temp'])
    def test_cleanup_failure_blocks(self):
        d=Device(self.data,{'cleanup':'denied'});self.assertRaises(subprocess.CalledProcessError,self.run_device,d);self.assertFalse(self.report['cleanup']['device_temp']);self.assertEqual(self.report['disposition'],'BLOCK_TRANSFER')
    def test_stage_mismatch_before_adb(self):
        self.stage.write_text('{}');d=Device(self.data);self.assertRaisesRegex(ValueError,'staging report',self.run_device,d);self.assertFalse(d.calls)
    def test_reconnect_exhausted(self):
        d=Device(self.data);d.states=[b'offline']*100;self.assertRaises(TimeoutError,self.run_device,d,5);self.assertEqual(d.pushes,0)
    def test_launcher(self):
        s=validate_bytes((Path(__file__).parent/'Run-Tamil-32B3A4L3.ps1').read_bytes());self.assertIn('pack_transfer_recoverable.py',s);self.assertIn('private_apk_install.py',s);self.assertIn("-cne 'RUN'",s);self.assertLess(s.index('Private pack transfer blocked'),s.index('am instrument'));self.assertIn('source-32B3A4L-$stamp',s)
