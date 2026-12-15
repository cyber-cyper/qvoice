"""Read a limited ONNX protobuf metadata subset, without importing model code or running ONNX.
Not an ONNX validator, security audit, shape inference tool or compatibility test.
Schema: https://github.com/onnx/onnx/blob/main/onnx/onnx.proto
"""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path
from tamil_probe import GRAPHS, verify, MAX_FILE
from export_review import ACQUIRED_MANIFEST


def varint(data, pos):
    n = 0
    for shift in range(0, 70, 7):
        if pos >= len(data):
            raise ValueError('truncated varint')
        b = data[pos]; pos += 1
        if shift == 63 and b > 1:
            raise ValueError('varint overflow')
        n |= (b & 127) << shift
        if b < 128:
            return n, pos
    raise ValueError('varint overflow')


def fields(data):
    data = memoryview(data)
    p = 0
    count = 0
    while p < len(data):
        count += 1
        if count > 200000:
            raise ValueError('too many fields')
        tag, p = varint(data, p)
        number, wire = tag >> 3, tag & 7
        if not 1 <= number < 2**29:
            raise ValueError('invalid field number')
        if wire == 0:
            value, p = varint(data, p)
        elif wire in (1, 2, 5):
            if wire == 2:
                size, p = varint(data, p)
            else:
                size = 8 if wire == 1 else 4
            if size > len(data)-p:
                raise ValueError('truncated field')
            value = data[p:p+size]; p += size
        else:
            raise ValueError('unsupported wire type')
        yield number, wire, value


def selected(data, number, wire):
    for n, w, v in fields(data):
        if n == number:
            if w != wire:
                raise ValueError('unexpected wire type')
            yield v


def one(data, number, wire, default=None):
    found = list(selected(data, number, wire))
    if len(found) > 1:
        raise ValueError('duplicate singular field')
    return found[0] if found else default


def text(data, number, default=''):
    value = one(data, number, 2)
    if value is None:
        return default
    if len(value) > 4096:
        raise ValueError('oversized metadata string')
    return bytes(value).decode('utf-8', errors='strict')


def value_info(data):
    name = text(data, 1)
    tp = one(data, 2, 2)
    tensor = None if tp is None else one(tp, 1, 2)
    if tensor is None:
        return {'name': name, 'kind': 'non-tensor or absent'}
    shape = one(tensor, 2, 2)
    dims = None if shape is None else []
    if shape is not None:
        for d in selected(shape, 1, 2):
            value = one(d, 1, 0)
            symbol = text(d, 2, None)
            if value is not None and symbol is not None:
                raise ValueError('ambiguous dimension')
            if value is not None and value >= 2**63:
                value -= 2**64
            dims.append(value if value is not None else symbol)
            if len(dims) > 64:
                raise ValueError('too many dimensions')
    return {'name': name, 'kind': 'tensor', 'element_type_id': one(tensor, 1, 0), 'shape': dims}


def describe(data):
    graph = one(data, 7, 2)
    if graph is None:
        raise ValueError('missing graph')
    opsets = [{'domain': text(o, 1), 'version': one(o, 2, 0)} for o in selected(data, 8, 2)]
    counts = Counter()
    inputs, outputs = [], []
    initializers = 0
    for n, w, v in fields(graph):
        if n not in (1, 5, 11, 12):
            continue
        if w != 2:
            raise ValueError('unexpected graph field wire type')
        if n == 1:
            counts[(text(v, 7), text(v, 4))] += 1
        elif n == 5:
            initializers += 1
        else:
            (inputs if n == 11 else outputs).append(value_info(v))
    return {'ir_version': one(data, 1, 0), 'producer': text(data, 2),
            'opsets': opsets, 'inputs': inputs, 'outputs': outputs,
            'top_level_initializer_count': initializers,
            'top_level_operators': [{'domain': d, 'operator': op, 'count': c}
                                    for (d, op), c in sorted(counts.items())]}


def inspect(snapshot, output, expected=ACQUIRED_MANIFEST):
    snapshot, output = Path(snapshot).resolve(), Path(output).resolve()
    if output == snapshot or snapshot in output.parents:
        raise ValueError('output must be outside snapshot')
    inv = verify(snapshot, expected)
    report = {'repo': inv['repo'], 'revision': inv['requested_revision'],
              'manifest_sha256': inv['manifest_sha256'], 'graphs': {},
              'note': 'Static top-level metadata only; no model loaded into a runtime, no inference, no compatibility or security approval.'}
    for name in GRAPHS:
        with (snapshot / name).open('rb') as f:
            data = f.read(MAX_FILE+1)
        if len(data) != inv['files'][name]['bytes'] or hashlib.sha256(data).hexdigest() != inv['files'][name]['sha256']:
            raise ValueError('graph changed during inspection: ' + name)
        report['graphs'][name] = {'sha256': inv['files'][name]['sha256'], **describe(data)}
    with output.open('x', encoding='utf-8') as f:
        json.dump(report, f, indent=2, ensure_ascii=False, allow_nan=False)
    return report


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('snapshot', type=Path)
    p.add_argument('output', type=Path)
    args = p.parse_args()
    inspect(args.snapshot, args.output)
    print('Static graph report:', args.output)
    print('No upstream source imported, no ONNX runtime loaded, no speech generated.')
