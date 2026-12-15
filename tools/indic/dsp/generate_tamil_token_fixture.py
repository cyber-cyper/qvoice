"""Regenerate private token fixture using reviewed config and the exact _chunks/_ids functions.
Run with reviewed snapshot directory; no model runtime or upstream module imports."""
import ast, hashlib, json, re, sys, unicodedata
from pathlib import Path
root=Path(sys.argv[1]); base=Path(__file__).resolve().parent.parent
source=root/'indic_tiny_tts/frontend/textproc.py'; config=root/'config.json'
assert hashlib.sha256(source.read_bytes()).hexdigest()=='10884377cdf915cffecae86d7901eebf03569591a416c062fdd35a403d050a00'
assert hashlib.sha256(config.read_bytes()).hexdigest()=='d113ecb455b9936654f48e73553a267048944f9999437316322c834a87be14c8'
from types import SimpleNamespace
vocab=json.loads(config.read_text(encoding='utf-8'))['vocab']
assert vocab['hash']=='e6bbf167fd879618' and vocab['mode']=='chr' and vocab['add_blank']
cls=next(n for n in ast.parse(source.read_text(encoding='utf-8')).body if isinstance(n,ast.ClassDef) and n.name=='TextFrontendMixin')
methods=[n for n in cls.body if isinstance(n,ast.FunctionDef) and n.name in ('_chunks','_ids')]
assert len(methods)==2
ns={'_SENTENCE_END':re.compile(r'(?<=[।?!.])\s+'),'_MAX_CHUNK':250,'_ZW':('\u200c','\u200d'),'unicodedata':unicodedata}
exec(compile(ast.Module(body=methods,type_ignores=[]),str(source),'exec'),ns)
ctx=SimpleNamespace(tokenizer=SimpleNamespace(id={s:i for i,s in enumerate(vocab['symbols'])},add_blank=True))
old=json.loads((base/'frontend-32B1C-reference.json').read_text(encoding='utf-8'))
texts=[v['normalized'] for v in old.values()]+['தமிழ் மொழி இனிமையானது.', 'நன்றி! மீண்டும் சந்திப்போம்.', 'எப்படி இருக்கிறீர்கள்?', 'அறம் செய விரும்பு.', 'காலை வணக்கம்.', 'மழை பெய்கிறது.', 'வாழைப்பழம், மாம்பழம்.', 'காற்று வீசுகிறது.', 'நான் பள்ளிக்குச் செல்கிறேன்.', 'புத்தகம் படிக்கலாம்.', 'தமிழ் – அழகான மொழி.', '“வணக்கம்” என்று சொன்னார்.', 'கேள்வி? பதில்!', 'நல்ல நாள்! இனிய மாலை.', 'அ ஆ இ ஈ உ ஊ எ ஏ ஐ ஒ ஓ ஔ', 'க ங ச ஜ ஞ ட ண த ந ன ப ம ய ர ற ல ள ழ வ ஶ ஷ ஸ ஹ', 'கா கி கீ கு கூ கெ கே கை கொ கோ கௌ க்', 'ஃ', 'க'*250]
rows=[]
for t in texts:
    assert unicodedata.normalize('NFC',t)==t
    chunks=ns['_chunks'](ctx,t); ids=[ns['_ids'](ctx,c) for c in chunks]
    assert chunks and all(len(c)<=250 for c in chunks)
    rows.append((t,'|'.join(chunks),'|'.join(','.join(map(str,a)) for a in ids)))
for v in old.values():
    assert ns['_chunks'](ctx,v['normalized'])==v['chunks']
    assert [ns['_ids'](ctx,c) for c in v['chunks']]==v['token_ids']
(base/'frontend-32B2C1-reference.tsv').write_text(''.join('\t'.join(row)+'\n' for row in rows),encoding='utf-8')
print(f'{len(rows)} normalized reference cases generated')
