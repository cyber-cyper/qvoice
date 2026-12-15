"""Private fixture generator using exact reviewed snapshot; no model runtime."""
import hashlib, sys
from pathlib import Path
root=Path(sys.argv[1]).resolve()
p=root/'indic_tiny_tts/textnorm/numbers.py'
assert hashlib.sha256(p.read_bytes()).hexdigest()=='5124942c90802b2d946e34202e8b59477db40e09210f0353f992b1899377d2f5'
sys.path.insert(0,str(root))
from indic_tiny_tts.textnorm.numbers import cardinal
from indic_tiny_tts.textnorm import normalize_for_inference
base=Path(__file__).resolve().parent.parent
texts=['நாளை காலை 10 மணிக்கு ₹500 செலுத்த வேண்டும்.','விலை ₹500.','₹0','₹1','₹25','₹9999','10%','0','1','2','100','101','9999','தமிழ் 1 நாள்.','தமிழ் 2 நாட்கள்.','இன்று 2026.','விலை 500 ரூபாய்.','25% தள்ளுபடி.','₹1000 செலுத்தவும்.','எண் ௧௨.','எண் 99!','எண் ௦.','எண் ௯௯௯௯.','எண் 1999.','எண் 900.','விலை ₹750. தள்ளுபடி 5%.','வணக்கம்! இன்று ஒரு நல்ல நாள்.','தமிழ் ஒரு அழகான மொழி. நாம் தமிழ் பேசலாம்.']
(base/'frontend-32B2C3-reference.tsv').write_text(''.join(t+'\t'+normalize_for_inference(t,'ta',latin='read',reading='translit').text+'\n' for t in texts),encoding='utf-8')
# Compact deterministic full cardinal reference digest, newline separated in ascending order.
data=''.join(cardinal(i,'ta')+'\n' for i in range(10000)).encode('utf-8')
(base/'cardinal-32B2C3.sha256').write_text(hashlib.sha256(data).hexdigest()+'\n',encoding='ascii')
print('28 contextual reference cases; all 10,000 cardinal outputs hashed')
