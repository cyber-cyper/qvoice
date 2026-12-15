"""Bounded, serial-pinned ADB readiness for private WAV export only.

Never restart ADB, switch devices, use TCP, or replay mutating commands.
"""
import re
import subprocess
import time


class DeviceReadyRunner:
    def __init__(self, adb, serial, runner=subprocess.run, sleep=time.sleep,
                 clock=time.monotonic, budget=240, wait=90, poll=2):
        if not re.fullmatch(r'[A-Za-z0-9._:-]{1,128}', serial):
            raise ValueError('Invalid serial')
        self.prefix = [str(adb), '-s', serial]
        self.runner, self.sleep, self.clock = runner, sleep, clock
        self.deadline = clock() + budget
        self.wait, self.poll = wait, poll

    def remaining(self):
        left = self.deadline - self.clock()
        if left <= 0:
            raise TimeoutError('Private ADB recovery budget exhausted')
        return left

    def ready(self):
        end = min(self.deadline, self.clock() + self.wait)
        announced = False
        detail = ''
        while self.clock() < end:
            try:
                r = self.runner(self.prefix + ['get-state'], stdin=subprocess.DEVNULL,
                                capture_output=True, check=True,
                                timeout=min(5, end-self.clock()))
                if r.stdout.strip() == b'device':
                    if announced:
                        print('ADB target reconnected; continuing private verification', flush=True)
                    return
                detail = repr(r.stdout[:200])
            except (OSError, subprocess.SubprocessError) as exc:
                detail = str(exc)
            if not announced:
                print('ADB target unavailable. Reconnect/unlock the same phone and authorize USB debugging if prompted.', flush=True)
                announced = True
            left = end-self.clock()
            if left > 0:
                self.sleep(min(self.poll, left))
        raise TimeoutError('ADB target did not become ready: '+detail)

    def __call__(self, cmd, **kw):
        if cmd[:3] != self.prefix:
            raise ValueError('Unexpected ADB target')
        direct = cmd[3:] == ['exec-out','run-as','com.riniso.qvoice.debug.integration','cat',
                             'files/fresh-female.wav','files/fresh-male.wav']
        # Only the fixed read-only direct pair may be repeated. All writes and
        # cleanup commands are submitted once per caller invocation.
        for attempt in range(2 if direct else 1):
            self.ready()
            options = dict(kw)
            options['timeout'] = min(kw.get('timeout',60),self.remaining())
            try:
                result = self.runner(cmd, **options)
            except (OSError, subprocess.SubprocessError):
                if not direct or attempt: raise
            else:
                if not direct or result.stdout or attempt: return result
            self.sleep(min(self.poll,self.remaining()))
        raise AssertionError('unreachable')
