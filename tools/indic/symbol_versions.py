"""Read-only GNU ELF symbol-version inspection for the private runtime experiment."""
import struct, zipfile
from native_inventory import elf, file_digest, SHERPA_SHA

SYMBOL = 'OrtGetApiBase'

def symbol_versions(data):
    elf(data) # validate the existing bounded ELF inventory first
    wide = data[4] == 2
    def get(fmt, pos):
        if pos < 0 or pos + struct.calcsize('<'+fmt) > len(data): raise ValueError('ELF version metadata out of bounds')
        return struct.unpack_from('<'+fmt,data,pos)
    hdr=get('HHIQQQIHHHHHH' if wide else 'HHIIIIIHHHHHH',16)
    shoff, shsize, shnum=hdr[5],hdr[10],hdr[11]
    if not shnum: return {'inspectable':False,'symbols':[]}
    sections=[get('IIQQQQIIQQ' if wide else 'IIIIIIIIII',shoff+i*shsize) for i in range(shnum)]
    def section_bytes(s):
        if s[4]+s[5]>len(data): raise ValueError('section bounds')
        return data[s[4]:s[4]+s[5]]
    def strings(s):
        if s[6]>=len(sections) or sections[s[6]][1]!=3: raise ValueError('version string link')
        table=section_bytes(sections[s[6]])
        def read(i):
            end=table.find(b'\0',i)
            if not 0<=i<len(table) or end<0: raise ValueError('version string bounds')
            return table[i:end].decode('utf-8',errors='strict')
        return read
    def records(b, fmt, next_index, start=0, maximum=65536):
        pos=start; stride=struct.calcsize('<'+fmt)
        for _ in range(maximum):
            if pos<0 or pos+stride>len(b): raise ValueError('version record bounds')
            row=struct.unpack_from('<'+fmt,b,pos); yield pos,row
            n=row[next_index]
            if not n:return
            if n<stride:raise ValueError('version record offset')
            pos+=n
        raise ValueError('version record count')
    defs={}; needs={}
    for s in sections:
        if s[1]==0x6ffffffd: # verdef
            b=section_bytes(s); read=strings(s)
            for pos,row in records(b,'HHHHIII',6):
                _,_,ndx,cnt,_,aux,_=row
                if cnt<1 or aux<20 or pos+aux+8>len(b): raise ValueError('verdef auxiliary bounds')
                name,_=struct.unpack_from('<II',b,pos+aux); defs[ndx]=read(name)
        elif s[1]==0x6ffffffe: # verneed
            b=section_bytes(s); read=strings(s)
            for pos,row in records(b,'HHIII',4):
                _,cnt,filename,aux,_=row
                if cnt<1 or aux<16: raise ValueError('verneed auxiliary bounds')
                entries=list(records(b,'IHHII',4,pos+aux))
                if len(entries)!=cnt:raise ValueError('verneed auxiliary count')
                for _,(_,_,other,name,_) in entries: needs[other&0x7fff]=(read(filename),read(name))
    result=[]; found=False
    for idx,s in enumerate(sections):
        if s[1]!=11:continue
        found=True; b=section_bytes(s); read=strings(s); stride=24 if wide else 16
        versions=[section_bytes(v) for v in sections if v[1]==0x6fffffff and v[6]==idx]
        if len(versions)>1 or (versions and len(versions[0])!=2*(len(b)//stride)):raise ValueError('versym size')
        for n,pos in enumerate(range(0,len(b),stride)):
            sym=struct.unpack_from('<IBBHQQ' if wide else '<IIIBBH',b,pos)
            name,info,other,ndx=(sym[0],sym[1],sym[2],sym[3]) if wide else (sym[0],sym[3],sym[4],sym[5])
            if info>>4 not in (1,2) or read(name)!=SYMBOL:continue
            raw=struct.unpack_from('<H',versions[0],n*2)[0] if versions else 1
            vi=raw&0x7fff; definition=bool(ndx)
            if vi>=2 and (vi not in (defs if definition else needs)):raise ValueError('unknown symbol version')
            version=defs.get(vi) if definition else needs.get(vi,(None,None))[1]
            result.append({'defined':definition,'version':version,'needed_library':None if definition else needs.get(vi,(None,None))[0], 'default':not bool(raw&0x8000),'visibility':other&3})
    return {'inspectable':found,'symbols':result}

def assess(consumer,provider):
    if not consumer['inspectable'] or not provider['inspectable']:return 'INCONCLUSIVE'
    imports=[s for s in consumer['symbols'] if not s['defined']]
    exports=[s for s in provider['symbols'] if s['defined'] and s['visibility'] in (0,3)]
    if not imports:return 'INCONCLUSIVE'
    if not exports:return 'BLOCK_NO_EXPORT'
    for i in imports:
        if i['needed_library'] not in (None,'libonnxruntime.so'):return 'INCONCLUSIVE'
        if i['version'] and all(e['version'] is not None and e['version']!=i['version'] for e in exports):return 'BLOCK_VERSION_MISMATCH'
        if i['version'] and not any(e['version']==i['version'] for e in exports):return 'INCONCLUSIVE'
        if not i['version'] and not any(e['default'] for e in exports):return 'INCONCLUSIVE'
    return 'RUNTIME_TEST_REQUIRED'

def inspect_pair(sherpa,ort,ort_sha):
    if file_digest(sherpa)!=SHERPA_SHA or file_digest(ort)!=ort_sha:raise ValueError('input AAR hash mismatch')
    def read(z,n):
        i=z.getinfo('jni/arm64-v8a/'+n)
        if not 0<i.file_size<=128*1024*1024:raise ValueError('native size limit')
        return symbol_versions(z.read(i))
    with zipfile.ZipFile(sherpa) as s, zipfile.ZipFile(ort) as o:
        a=read(s,'libonnxruntime.so'); b=read(o,'libonnxruntime.so'); c=read(s,'libsherpa-onnx-jni.so'); d=read(o,'libonnxruntime4j_jni.so')
    return {'sherpa_core':a,'ort_core':b,'sherpa_jni':c,'ort_java_jni':d,'original_candidate':assess(d,a),'reverse_candidate':assess(c,b),'note':'Selected symbol only; not a full linker or C API compatibility check.'}
