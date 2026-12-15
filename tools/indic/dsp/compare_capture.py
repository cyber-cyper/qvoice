"""Verify captured tensor metadata and compare Kotlin arithmetic; no inference."""
import hashlib
import json
from pathlib import Path
import subprocess
import sys

MANIFEST='0642a3c8e238fdc0ba60beaa6df29764e3ab9ea4a924870b86bbd348f00fbc73'

def validated(root):
    root=Path(root)
    report=json.loads((root/'report.json').read_text(encoding='utf-8-sig'))
    if report['manifest_sha256']!=MANIFEST or report['status']!='capture completed; Kotlin comparison pending':
        raise ValueError('incomplete or wrong manifest')
    cases=report['cases']
    if len(cases)!=2 or {c['voice'] for c in cases}!={'female','male'}:
        raise ValueError('wrong cases')
    for c in cases:
        v=c['voice']; t=len(c['tokens']); f=c['frames']; p=c['padded']
        if not 1<=t<=2048 or not 2<=f<=p<=5626 or p%2 or p-f>1:
            raise ValueError('invalid dimensions')
        if c['length_scale']!={'female':.9596,'male':.9784}[v]:
            raise ValueError('wrong scale')
        shapes={'mu_x':[1,100,t],'logw':[1,1,t],'cond':[1,112],'durations':[t],'mu_y':[100,p],'mask':[p],'z':[1,100,p], 'mel':[1,100,f],'real':[1,513,f],'imag':[1,513,f],'pcm':[(f-1)*256]}
        shapes.update({f'{n}{i}':[1,100,p] for i in range(4) for n in ('velocity','state')})
        if set(c['arrays'])!=set(shapes): raise ValueError('wrong tensor names')
        for name,shape in shapes.items():
            import math
            a=c['arrays'][name]; path=root/f'{v}-{name}.f32'
            if a['file']!=path.name or a['shape']!=shape or path.is_symlink() or path.stat().st_size!=math.prod(shape)*4:
                raise ValueError('wrong tensor file or shape')
            if hashlib.sha256(path.read_bytes()).hexdigest()!=a['sha256']: raise ValueError('wrong tensor hash')
        yield [str(root),v,str(t),str(f),str(p)]

if __name__=='__main__':
    cases=list(validated(sys.argv[1]))
    for args in cases:
        subprocess.run(['java','-jar',sys.argv[2],*args],check=True)
