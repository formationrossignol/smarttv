#!/usr/bin/env python3
"""Local silent Full HD live HLS producer for Antenne.tv; never uses broadcast media."""
import argparse
import functools
import http.server
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import threading
import time

PORT = 18765

def encoder(directory, size="1920x1080"):
    return ["ffmpeg", "-nostdin", "-hide_banner", "-loglevel", "error", "-re",
            "-f", "lavfi", "-i", f"testsrc2=size={size}:rate=24", "-an",
            "-c:v", "libx264", "-threads", "4", "-preset", "ultrafast", "-pix_fmt", "yuv420p",
            "-g", "48", "-keyint_min", "48", "-sc_threshold", "0",
            "-b:v", "2500k", "-maxrate", "3500k", "-bufsize", "5000k",
            "-f", "hls", "-hls_time", "2", "-hls_list_size", "8",
            "-hls_flags", "delete_segments+omit_endlist+independent_segments+temp_file",
            "-hls_segment_filename", str(directory / "seg%06d.ts"), str(directory / "live.m3u8")]

class Handler(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *_):
        pass
    def end_headers(self):
        self.send_header("Cache-Control", "no-store")
        super().end_headers()

def find_adb():
    sdk = Path(os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
               or Path.home() / "Library/Android/sdk")
    adb = shutil.which("adb") or str(sdk / "platform-tools/adb")
    if not Path(adb).is_file():
        raise SystemExit("ADB introuvable. Installer Android SDK Platform Tools.")
    return adb

def run(serial=None):
    if not shutil.which("ffmpeg"):
        raise SystemExit("FFmpeg absent. Sur Mac : brew install ffmpeg")
    adb = [find_adb()] + (["-s", serial] if serial else [])
    port = f"tcp:{PORT}"
    subprocess.run(adb+["get-state"], check=True, stdout=subprocess.DEVNULL)
    # Never overwrite an existing reverse binding.
    existing = subprocess.check_output(adb+["reverse", "--list"], text=True).splitlines()
    if any(port in row.split()[1:2] for row in existing):
        raise SystemExit(f"Port ADB {PORT} déjà utilisé. Arrêter l'ancien laboratoire.")
    with tempfile.TemporaryDirectory(prefix="antenne-live-") as tmp:
        directory = Path(tmp)
        handler = functools.partial(Handler, directory=tmp)
        server = http.server.ThreadingHTTPServer(("127.0.0.1", PORT), handler)
        process = None
        bound = False
        worker = None
        try:
            subprocess.run(adb+["reverse", "--no-rebind", port, port], check=True)
            bound = True
            process = subprocess.Popen(encoder(directory))
            worker = threading.Thread(target=server.serve_forever, daemon=True)
            worker.start()
            for _ in range(120):
                if process.poll() is not None:
                    raise RuntimeError("FFmpeg s'est arrêté.")
                if (directory / "live.m3u8").exists() and len(list(directory.glob("seg*.ts"))) >= 3:
                    break
                time.sleep(.25)
            else:
                raise RuntimeError("Le flux ne démarre pas assez vite.")
            print("Direct Full HD silencieux prêt. Antenne.tv > Réglages > Direct de test HD.", flush=True)
            print("Laisser ce terminal ouvert. Ctrl+C pour arrêter et nettoyer le laboratoire.", flush=True)
            while process.poll() is None:
                time.sleep(1)
            raise RuntimeError("FFmpeg s'est arrêté.")
        except KeyboardInterrupt:
            print("\nArrêt du laboratoire.")
        finally:
            if worker:
                server.shutdown()
                worker.join()
            server.server_close()
            if process and process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=5)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait()
            if bound:
                subprocess.run(adb+["reverse", "--remove", port], check=False)

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", help="Identifiant ADB si plusieurs appareils sont connectés")
    run(parser.parse_args().serial)
