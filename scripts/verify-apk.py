"""Check the packaged artifacts, including the architecture of each JNI binary."""
import re
import subprocess
import sys
import zipfile


def require(condition, message):
    if not condition:
        raise SystemExit(message)


apk, target, aapt = sys.argv[1:]
# ELF class and e_machine, from the little-endian ELF header.
architectures = {"arm64-v8a": (2, 183), "armeabi-v7a": (1, 40), "x86_64": (2, 62)}
expected = set(architectures) if target == "universal" else {target}
with zipfile.ZipFile(apk) as archive:
    require(archive.testzip() is None, "Corrupt APK")
    require("classes.dex" in archive.namelist(), "No bytecode")
    libs = {p.split("/")[1] for p in archive.namelist() if p.startswith("lib/")}
    require(libs == expected, f"Unexpected ABI set: {libs}")
    for abi in sorted(expected):
        with archive.open(f"lib/{abi}/libva++.so") as stream:
            header = stream.read(20)
        require(header[:4] == b"\x7fELF" and header[5] == 1, f"Invalid ELF for {abi}")
        elf = (header[4], int.from_bytes(header[18:20], "little"))
        require(elf == architectures[abi], f"Wrong JNI architecture for {abi}")
        print(f"Verified libva++.so for {abi}")

badging = subprocess.check_output([aapt, "dump", "badging", apk], text=True)
require("package: name='io.va.exposed64'" in badging, "Incorrect application ID")
require("launchable-activity: name='io.virtualapp.splash.SplashActivity'" in badging,
        "Launcher missing")
manifest = subprocess.check_output([aapt, "dump", "xmltree", apk, "AndroidManifest.xml"], text=True)
receivers = re.findall(r'E: receiver .*?\n((?: +A: .*\n)+)', manifest)
require(any('"io.virtualapp.dev.CmdReceiver"' in r and '"android.permission.DUMP"' in r
            for r in receivers), "Command receiver permission missing")
