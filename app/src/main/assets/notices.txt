# Third-party software

| Component | License | Source |
|---|---|---|
| PRoot (downloaded at build time) | GPL-2.0 | https://github.com/termux/proot , build recipe https://github.com/termux/termux-packages/tree/master/packages/proot |
| talloc (libtalloc) | LGPL-3.0 | https://talloc.samba.org |
| libandroid-shmem | BSD-3-Clause | https://github.com/termux/libandroid-shmem |
| Termux terminal-view, terminal-emulator v0.118.3 | Apache-2.0 | https://github.com/termux/termux-app |
| AndroidX, Jetpack Compose, CameraX | Apache-2.0 | https://android.googlesource.com/platform/frameworks/support |
| Apache Commons Compress | Apache-2.0 | https://commons.apache.org/proper/commons-compress/ |
| XZ for Java | 0BSD | https://tukaani.org/xz/java.html |

The Kali Linux root filesystem is not part of the APK. The user downloads it from kali.download,
and its packages carry their own licenses. "Kali Linux" is a trademark of OffSec; this project is
not affiliated with or endorsed by OffSec or the Termux project.

The exact PRoot, talloc and libandroid-shmem versions of a build are printed in its build log.
Anyone who distributes the APK must provide the license texts (GPL-2.0:
https://www.gnu.org/licenses/old-licenses/gpl-2.0.txt) and the matching source of the GPL/LGPL parts.
