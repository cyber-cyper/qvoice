"""L1 host-only recovery entry point. Uses the unchanged L Android payload."""
import sys
import pack_session_integration as base
import pack_wav_export as wav
from adb_reconnect import DeviceReadyRunner


def main():
    if len(sys.argv)>1 and sys.argv[1]=='export':
        if len(sys.argv)!=6: raise SystemExit('export adb serial report output')
        _,_,adb,serial,report,output=sys.argv
        base.validate(base.g.read_report(report))
        wav.export(adb,serial,report,output,runner=DeviceReadyRunner(adb,serial))
    else:
        base.main()

if __name__=='__main__': main()
