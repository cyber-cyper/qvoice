#!/usr/bin/env python3
"""Offline release gate for curated pre-download audio. Never downloads or plays files.

Passing means metadata and bytes are consistent, NOT proof of provenance or legal rights.
The reviewer must independently verify the evidence and listen to the sample.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import struct
import sys

MAX_AUDIO = 2 * 1024 * 1024
MAX_MANIFEST = 1024 * 1024
MAX_SAMPLES = 256
HASH = re.compile(r"[0-9a-f]{64}")
NAME = re.compile(r"[a-z0-9][a-z0-9_-]{0,119}\.wav")
FIELDS = set("pack_id pack_version archive_sha256 speaker_key language audio_file audio_sha256 transcript engine_revision provenance rights_evidence reviewer".split())


def require(condition, message):
    if not condition:
        raise ValueError(message)


def bounded_read(path, limit):
    require(path.is_file() and not path.is_symlink(), f"Not a regular local file: {path}")
    with path.open("rb") as stream:
        data = stream.read(limit + 1)
    require(len(data) <= limit, f"File exceeds limit: {path}")
    return data


def unique_keys(pairs):
    result = {}
    for key, value in pairs:
        require(key not in result, f"Duplicate JSON key: {key}")
        result[key] = value
    return result


def read_json(path):
    return json.loads(bounded_read(path, MAX_MANIFEST).decode("utf-8"), object_pairs_hook=unique_keys)


def check_wave(data):
    # Deliberately canonical RIFF PCM layout; no ancillary chunks or compressed payloads.
    require(44 <= len(data) <= MAX_AUDIO, "Invalid WAV length")
    riff, size, wave, fmt, fmt_size, codec, channels, rate, byte_rate, align, bits, chunk, count = struct.unpack_from('<4sI4s4sIHHIIHH4sI', data)
    require((riff, wave, fmt, chunk) == (b'RIFF', b'WAVE', b'fmt ', b'data'), "Not canonical PCM WAV")
    require(size == len(data) - 8 and count == len(data) - 44 and fmt_size == 16, "WAV length mismatch")
    require(codec == 1 and channels == 1 and bits == 16 and align == 2, "Expected mono PCM16")
    require(rate in (16000, 22050, 24000, 32000, 44100, 48000) and byte_rate == rate * 2, "Unsupported sample rate")
    require(count % 2 == 0 and rate * 2 <= count <= rate * 2 * 20, "Sample duration must be 1–20 seconds")
    require(any(data[44:]), "All-zero PCM is not a voice sample")
    return count / (rate * 2)


def validate(catalog, manifest, audio_dir):
    require(isinstance(manifest, dict) and set(manifest) == {'schema', 'samples'}, "Unexpected preview manifest fields")
    require(type(manifest['schema']) is int and manifest['schema'] == 1, "Unsupported preview schema")
    rows = manifest['samples']
    require(isinstance(rows, list) and len(rows) <= MAX_SAMPLES, "Invalid sample list")
    entries = {entry['manifest']['id']: entry for entry in catalog['voices']}
    seen, used_files = set(), set()
    results = []
    for row in rows:
        require(isinstance(row, dict) and set(row) == FIELDS, "Unexpected sample fields")
        require(type(row['pack_version']) is int, "Invalid pack version")
        for key in FIELDS - {'pack_version'}:
            value = row[key]
            require(isinstance(value, str) and 0 < len(value.strip()) <= 4096 and value == value.strip() and not any(ord(c) < 32 for c in value), f"Invalid {key}")
        for key in ('archive_sha256', 'audio_sha256'):
            require(HASH.fullmatch(row[key]), f"Invalid {key}")
        entry = entries.get(row['pack_id'])
        require(entry is not None, "Unknown pack")
        model = entry['manifest']
        require(row['pack_version'] == model['version'] and row['archive_sha256'] == entry['download']['sha256'], "Sample bound to another model version/archive")
        speaker = next((s for s in model['speakers'] if s['key'] == row['speaker_key']), None)
        require(speaker is not None, "Unknown speaker")
        require(row['language'] in model['languages'] and row['language'] in (speaker.get('languages') or model['languages']), "Speaker language mismatch")
        identity = (row['pack_id'], row['speaker_key'], row['language'])
        require(identity not in seen, "Duplicate preview identity")
        seen.add(identity)
        name = row['audio_file']
        require(NAME.fullmatch(name) and name not in used_files, "Unsafe or reused audio filename")
        used_files.add(name)
        data = bounded_read(audio_dir / name, MAX_AUDIO)
        require(hashlib.sha256(data).hexdigest() == row['audio_sha256'], "Audio checksum mismatch")
        seconds = check_wave(data)
        results.append((identity, seconds))
    return results


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('manifest', type=Path)
    parser.add_argument('audio_dir', type=Path)
    parser.add_argument('--catalog', type=Path, default=Path(__file__).resolve().parents[2] / 'app/src/main/assets/catalog.json')
    args = parser.parse_args()
    try:
        results = validate(read_json(args.catalog), read_json(args.manifest), args.audio_dir)
    except (OSError, ValueError, KeyError, TypeError, RecursionError) as exc:
        print(f'REJECTED: {exc}', file=sys.stderr)
        return 1
    for identity, seconds in results:
        print(f'{" / ".join(identity)}: {seconds:.2f}s')
    print(f'{len(results)} structurally consistent sample(s); independent rights, provenance and listening approval still required.')
    return 0


if __name__ == '__main__':
    sys.exit(main())
