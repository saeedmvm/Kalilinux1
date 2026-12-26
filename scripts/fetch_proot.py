#!/usr/bin/env python3
"""Downloads PRoot and its libraries from the official Termux repository into jniLibs.

Android only extracts files named lib*.so, hence the renaming. Every package is checked
against the SHA256 listed in the repository index (fetched over HTTPS; versions are not pinned).
"""
import argparse
import hashlib
import shutil
import subprocess
import tempfile
import urllib.request
from pathlib import Path

ABIS = {"aarch64": "arm64-v8a", "arm": "armeabi-v7a", "x86_64": "x86_64"}
PACKAGES = ("proot", "libtalloc", "libandroid-shmem")
PREFIX = "data/data/com.termux/files/usr"
FILES = {
    "bin/proot": "libproot.so",
    "libexec/proot/loader": "libproot_loader.so",
    "lib/libtalloc.so.2": "libtalloc.so",
    "lib/libandroid-shmem.so": "libandroid-shmem.so",
}


def download(url):
    request = urllib.request.Request(url, headers={"User-Agent": "kali-mobile-build"})
    with urllib.request.urlopen(request, timeout=60) as response:
        return response.read()


def parse_index(text):
    packages = {}
    for block in text.split("\n\n"):
        fields = dict(
            line.split(": ", 1)
            for line in block.splitlines()
            if ": " in line and not line.startswith(" ")
        )
        if "Package" in fields:
            packages[fields["Package"]] = fields
    return packages


def fetch_abi(repo, arch, out):
    index = parse_index(download(f"{repo}/dists/stable/main/binary-{arch}/Packages").decode())
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp, "root")
        for name in PACKAGES:
            info = index[name]
            data = download(f"{repo}/{info['Filename']}")
            if hashlib.sha256(data).hexdigest() != info["SHA256"]:
                raise SystemExit(f"Checksum mismatch: {name} ({arch})")
            deb = Path(tmp, f"{name}.deb")
            deb.write_bytes(data)
            subprocess.run(["dpkg-deb", "-x", str(deb), str(root)], check=True)
            print(f"{arch}: {name} {info['Version']}")
        target = out / ABIS[arch]
        target.mkdir(parents=True, exist_ok=True)
        for source, renamed in FILES.items():
            shutil.copyfile(root / PREFIX / source, target / renamed)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out", required=True, type=Path)
    parser.add_argument("--repo", default="https://packages.termux.dev/apt/termux-main")
    args = parser.parse_args()
    for arch in ABIS:
        fetch_abi(args.repo, arch, args.out)


if __name__ == "__main__":
    main()
