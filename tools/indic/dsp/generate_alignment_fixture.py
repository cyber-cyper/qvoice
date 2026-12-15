"""Extract only the two reviewed pure numerical functions from the exact source.
No upstream imports, model runtime or downloads. Local review archive required.
"""
import ast
import hashlib
import pathlib
import sys
import numpy as np

source = pathlib.Path(sys.argv[1]).read_bytes()
assert hashlib.sha256(source).hexdigest() == '8da9a8e649af0fbdf8f8db09c66b76dc0e2569f9c2b7e3b45a8dbfc8af45ac8c'
tree = ast.parse(source)
functions = [n for n in tree.body if isinstance(n, ast.FunctionDef) and n.name in ('durations', 'length_regulate')]
assert len(functions) == 2
scope = {'np': np}
exec(compile(ast.Module(body=functions, type_ignores=[]), '<reviewed arithmetic>', 'exec'), scope)
rng = np.random.default_rng(322)
with open(sys.argv[2], 'w', encoding='ascii') as f:
    for i in range(120):
        n = int(rng.integers(1, 65)); c = 3
        logs = rng.uniform(-4, 3, n).astype(np.float32)
        scale = np.float32([0.9596, 0.9784, 0.5, 1.25, 2.0][i % 5])
        features = rng.normal(size=(c,n)).astype(np.float32)
        d, frames, padded = scope['durations'](logs, scale, 2)
        values, mask = scope['length_regulate'](features, d, frames, padded)
        def line(a): return ' '.join(str(float(x)) for x in np.asarray(a).ravel())
        f.write(f'{n} {c} {scale} {frames} {padded}\n')
        for a in (logs, features, d, mask, values): f.write(line(a)+'\n')
