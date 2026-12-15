"""Explicit owner-only download. Does not execute upstream code or install it."""
import argparse
from pathlib import Path
from tamil_probe import REPO, REVISION, verify


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('destination', type=Path)
    args = parser.parse_args()
    args.destination.mkdir(parents=True, exist_ok=False)
    from huggingface_hub import snapshot_download
    snapshot_download(repo_id=REPO, revision=REVISION, local_dir=str(args.destination),
                      allow_patterns=['MANIFEST.json','LICENSE.md','README.md','config.json','pyproject.toml','indic_tiny_tts/*','onnx/*'],
                      token=False, max_workers=2)
    report = verify(args.destination)
    print('Manifest SHA-256:', report['manifest_sha256'])
    print('Verified bytes:', report['bytes'])
    print('STOP: review exact upstream code and notices before running inference.')

if __name__ == '__main__':
    main()
