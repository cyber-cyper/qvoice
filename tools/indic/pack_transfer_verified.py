"""Verified owner-only ADB transfer for the pinned private Tamil pack (32B3A4F1)."""
import argparse
import json
import re
import subprocess
import uuid
from pathlib import Path

import pack_app_integration as previous

PACKAGE = previous.g.PACKAGE
INCOMING = 'files/private-tamil-import.zip'


def parse_identity(raw, path):
    # Only bounded ASCII metadata; never interpret binary data as console text.
    lines = raw.decode('ascii').splitlines()
    if len(lines) != 2 or not re.fullmatch(r'\s*[0-9]{1,9}\s*', lines[0]):
        raise ValueError('Unexpected device byte-count output')
    match = re.fullmatch(r'([0-9a-fA-F]{64})[ \t]+[* ]?' + re.escape(path), lines[1])
    if not match:
        raise ValueError('Unexpected device checksum output')
    return {'bytes': int(lines[0]), 'sha256': match[1].lower()}


def transfer(adb, serial, pack, stage_report, report, runner=subprocess.run):
    """Transfer via adb push (file protocol), then a device-side pipe. Fail closed.

    Never send the archive through Windows process stdin. The shell-owned temporary
    path is unique; the app's private temporary path is separately verified. No
    chmod of existing app data, no broad cleanup, no production package operations.
    """
    report.update(disposition='BLOCK_TRANSFER', package=PACKAGE, checks={}, cleanup={})
    token = uuid.uuid4().hex
    remote_dir = '/data/local/tmp/qvoice-pack-' + token
    remote = remote_dir + '/pack.zip'
    private = 'files/.private-tamil-import-' + token + '.part'
    base = [str(adb), '-s', serial]
    attempted_remote = attempted_private = False
    primary = None
    def run(*args, timeout=180):
        result = runner(base + list(args), stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                        check=True, timeout=timeout)
        return result.stdout
    def shell(command, timeout=180):
        return run('shell', '-T', command, timeout=timeout)
    def app(command):
        # All interpolated paths are constants or a generated hex UUID.
        return shell(f"run-as {PACKAGE} sh -c '{command}'")
    def identity(path, invoke):
        return parse_identity(invoke(f'wc -c < {path} && sha256sum {path}'), path)
    def verify(label, value):
        report['checks'][label] = value
        if value != expected:
            raise ValueError(label + ' differs from verified local archive')
    try:
        if not re.fullmatch(r'[A-Za-z0-9._:-]{1,128}', serial):
            raise ValueError('Invalid device serial')
        actual = previous.verify_pack(pack)
        stage = json.loads(Path(stage_report).read_text(encoding='utf-8-sig'))
        if stage.get('package') != PACKAGE or stage.get('private_pack') != actual:
            raise ValueError('Local archive differs from staging report')
        expected = {k: actual[k] for k in ('bytes', 'sha256')}
        report['expected'] = expected
        verify('local', expected)
        # Record evidence of the previous failure if the fixed private import exists.
        old = app(f'if [ -f {INCOMING} ]; then wc -c < {INCOMING} && sha256sum {INCOMING}; else echo ABSENT; fi')
        report['previous_incoming'] = None if old.strip() == b'ABSENT' else parse_identity(old, INCOMING)
        # mkdir must succeed before we claim ownership or delete anything.
        shell(f'umask 077 && mkdir {remote_dir}')
        attempted_remote = True
        run('push', str(Path(pack).resolve()), remote)
        shell(f'chmod 600 {remote}')
        verify('device_staging', identity(remote, shell))
        attempted_private = True
        shell(f"cat {remote} | run-as {PACKAGE} sh -c 'umask 077 && mkdir -p files && cat > {private}'")
        verify('app_private_staging', identity(private, app))
        app(f'mv -f {private} {INCOMING}')
        verify('app_private_published', identity(INCOMING, app))
    except Exception as exc:
        primary = exc
        report['error'] = f'{type(exc).__name__}: {exc}'
        if isinstance(exc, subprocess.CalledProcessError):
            report['adb_stderr'] = (exc.stderr or b'')[:2000].decode('utf-8', errors='replace')
    finally:
        # Independent cleanup attempts; cleanup failure also blocks instrumentation.
        for label, attempted, action in (
            ('app_private_temp', attempted_private, lambda: app(f'rm -f {private}')),
            ('device_temp', attempted_remote, lambda: shell(f'rm -f {remote} && rmdir {remote_dir}')),
        ):
            if attempted:
                try:
                    action()
                    report['cleanup'][label] = True
                except Exception as exc:
                    report['cleanup'][label] = False
                    report.setdefault('cleanup_errors', {})[label] = str(exc)
                    if primary is None:
                        primary = exc
            else:
                report['cleanup'][label] = 'not_created'
    if primary is not None:
        raise primary
    report['disposition'] = 'VERIFIED_PRIVATE_PACK_TRANSFER'
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('adb', 'serial', 'pack', 'stage_report', 'output'):
        parser.add_argument(name)
    a = parser.parse_args()
    report = {}
    # Open exclusive before changing the device; persist failures as well as success.
    with open(a.output, 'x', encoding='utf-8') as out:
        try:
            transfer(a.adb, a.serial, a.pack, a.stage_report, report)
        finally:
            json.dump(report, out, indent=2, allow_nan=False)
            out.write('\n')
            print(report.get('disposition', 'BLOCK_TRANSFER'), flush=True)
            print(a.output, flush=True)


if __name__ == '__main__':
    main()
