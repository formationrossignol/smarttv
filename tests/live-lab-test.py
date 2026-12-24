"""Integration check on the real FFmpeg live producer; no Android or external media."""
import functools
import http.server
import importlib.util
from pathlib import Path
import re
import subprocess
import tempfile
import threading
import time
import urllib.request

spec = importlib.util.spec_from_file_location("live_lab", Path(__file__).resolve().parents[1] / "scripts/live-lab.py")
lab = importlib.util.module_from_spec(spec)
spec.loader.exec_module(lab)
with tempfile.TemporaryDirectory() as tmp:
    directory = Path(tmp)
    server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), functools.partial(lab.Handler, directory=tmp))
    thread = threading.Thread(target=server.serve_forever, daemon=True)
    thread.start()
    p = subprocess.Popen(lab.encoder(directory))
    try:
        base = f"http://127.0.0.1:{server.server_port}/"
        def playlist():
            return urllib.request.urlopen(base+"live.m3u8", timeout=2).read().decode()
        deadline = time.monotonic()+35
        while not (directory/"live.m3u8").exists():
            assert p.poll() is None and time.monotonic()<deadline
            time.sleep(.2)
        first = playlist()
        assert "#EXT-X-ENDLIST" not in first
        seq = int(re.search(r"#EXT-X-MEDIA-SEQUENCE:(\d+)", first)[1])
        segment = re.search(r"^seg\d+\.ts$", first, re.M)[0]
        data = urllib.request.urlopen(base+segment, timeout=2).read()
        assert data and data[0]==0x47
        # Verify the actual Full HD fixture, not a downscaled substitute.
        import json
        probe=json.loads(subprocess.check_output(["ffprobe","-v","error","-show_entries","stream=codec_type,width,height","-of","json",str(directory/segment)],text=True))
        assert len(probe["streams"])==1 and probe["streams"][0]=={"codec_type":"video","width":1920,"height":1080}, probe
        subprocess.run(["ffmpeg","-v","error","-xerror","-i",str(directory/segment),"-an","-f","null","-"],check=True)
        while True:
            new = playlist()
            assert "#EXT-X-ENDLIST" not in new
            if int(re.search(r"#EXT-X-MEDIA-SEQUENCE:(\d+)", new)[1])>seq:
                break
            assert p.poll() is None and time.monotonic()<deadline
            time.sleep(.4)
        print("Live HLS: local HTTP, video decoded, sliding manifest advances")
    finally:
        p.terminate()
        try:
            p.wait(timeout=5)
        except subprocess.TimeoutExpired:
            p.kill()
            p.wait()
        server.shutdown()
        thread.join()
        server.server_close()
