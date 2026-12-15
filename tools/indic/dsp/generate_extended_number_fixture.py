"""Private reference fixture generator, pinned reviewed numbers implementation."""
import hashlib, sys, random
from pathlib import Path
root=Path(sys.argv[1]).resolve()
p=root/'indic_tiny_tts/textnorm/numbers.py'
assert hashlib.sha256(p.read_bytes()).hexdigest()=='5124942c90802b2d946e34202e8b59477db40e09210f0353f992b1899377d2f5'
sys.path.insert(0,str(root))
from indic_tiny_tts.textnorm.numbers import cardinal
from indic_tiny_tts.textnorm import normalize_for_inference
base=Path(__file__).resolve().parent.parent
# Full old domain, all thousands multipliers and scale boundaries; deterministic random larger integers.
r=random.Random(2026)
values=sorted(set(range(10000)) | {i*1000+j for i in range(1,100) for j in (0,1,99,999)} | {i*d+j for d in (100000,10000000) for i in range(1,100) for j in (0,1,d-1)} | {r.randrange(1000000000) for _ in range(20000)})
(base/'cardinal-32B2C3B-values.txt').write_text(''.join(str(v)+'\n' for v in values),encoding='ascii')
(base/'cardinal-32B2C3B.sha256').write_text(hashlib.sha256(''.join(cardinal(i,'ta')+'\n' for i in values).encode()).hexdigest()+'\n',encoding='ascii')
texts=['10000','11000','12000','21000','99000','100000','100001','123456','10000000','10000001','999999999','1,000','10,000','1,00,000','1,23,456','1,234,567','12,34,56,789','999,999,999','௧௨,௩௪௫','0.00','3.05','12.0000','5.25%','1,000.5%','௧௨.௦௫','₹12.50','₹12.00','₹0.05','₹0.50','₹0.00','₹12.01','₹1.01','₹0.01','₹12,345.05','₹1,23,456.78','₹௧௨.௫௦','₹100000','₹10,000','விலை ₹12,345.50.','தள்ளுபடி 5.25%.','எண் 100000.','விலை ₹1,00,000. தள்ளுபடி 5.25%.','விலை ₹12,345.50. தள்ளுபடி 5.25%.']
(base/'frontend-32B2C3B-reference.tsv').write_text(''.join(t+'\t'+normalize_for_inference(t,'ta',latin='read',reading='translit').text+'\n' for t in texts),encoding='utf-8')
print(len(values),'cardinal reference values;',len(texts),'extended contextual cases')
