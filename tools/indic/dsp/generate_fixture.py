"""Independent NumPy FFT fixtures; synthetic audio, no model execution."""
import sys
from pathlib import Path
import numpy as np
out = Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(20261211)
for name, n, hop, frames, trim, hann in [('tiny',8,4,5,0,False),('wide',1024,256,9,512,True),('overlap',1024,320,12,512,True)]:
    length = (frames-1)*hop+n
    w = (0.5-0.5*np.cos(2*np.pi*np.arange(n)/n)) if hann else np.ones(n)
    signal = rng.uniform(-0.7,0.7,length)
    spec = np.stack([np.fft.rfft(signal[i*hop:i*hop+n]*w) for i in range(frames)], axis=1)
    with (out/(name+'.txt')).open('w',encoding='ascii') as f:
        f.write(f'{n} {hop} {frames} {trim} {trim}\n')
        for arr in (w, spec.real.astype(np.float32), spec.imag.astype(np.float32), signal[trim:length-trim]):
            f.write(' '.join(map(str,arr.ravel()))+'\n')
