"""Export exact source and notices for static review; no upstream import or inference."""
import argparse
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
from tamil_probe import verify, GRAPHS

ACQUIRED_MANIFEST = '0642a3c8e238fdc0ba60beaa6df29764e3ab9ea4a924870b86bbd348f00fbc73'


def export_review(snapshot, output, expected=ACQUIRED_MANIFEST):
    snapshot, output = Path(snapshot).resolve(), Path(output).resolve()
    if output == snapshot or snapshot in output.parents:
        raise ValueError('output must be outside snapshot')
    inventory = verify(snapshot, expected)
    # Exclusive creation prevents overwriting an earlier evidence archive.
    with output.open('xb') as stream:
        try:
            with ZipFile(stream, 'w', compression=ZIP_DEFLATED, compresslevel=6) as z:
                for name, metadata in sorted(inventory['files'].items()):
                    if name in GRAPHS:
                        continue
                    data = (snapshot / name).read_bytes()
                    if len(data) != metadata['bytes'] or hashlib.sha256(data).hexdigest() != metadata['sha256']:
                        raise ValueError('file changed during export: ' + name)
                    z.writestr('snapshot/' + name, data)
                data = (snapshot / 'MANIFEST.json').read_bytes()
                if hashlib.sha256(data).hexdigest() != expected:
                    raise ValueError('manifest changed during export')
                z.writestr('snapshot/MANIFEST.json', data)
                z.writestr('inventory.json', json.dumps(inventory, indent=2))
                z.writestr('REVIEW.txt', 'Static review only. Three ONNX graphs omitted; their hashes are in inventory.json. No upstream code executed. Do not treat manifest consistency as publisher authentication or approval.\n')
        except BaseException:
            stream.close()
            output.unlink(missing_ok=True)
            raise
    return inventory


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('snapshot', type=Path)
    p.add_argument('output', type=Path)
    a = p.parse_args()
    report = export_review(a.snapshot, a.output)
    print('Verified source snapshot:', report['manifest_sha256'])
    print('Review archive:', a.output)
    print('No upstream Python code or ONNX model executed.')
