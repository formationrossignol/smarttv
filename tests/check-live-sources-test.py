import importlib.util
from pathlib import Path
import unittest

spec = importlib.util.spec_from_file_location("live_sources", Path(__file__).resolve().parents[1] / "scripts/check-live-sources.py")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)

class DiscoveryTest(unittest.TestCase):
    def test_metadata_filters(self):
        channel = module.CHANNELS["France 24"]
        ids = ["Abcdef12345", "Abcdef12346", "Abcdef12347", "Abcdef12348", "Abcdef12349"]
        def video(i, **kwargs):
            item = {"id": ids[i], "snippet": {"channelId": channel, "title": "Synthetic", "liveBroadcastContent": "live"},
                    "status": {"privacyStatus": "public", "embeddable": True},
                    "liveStreamingDetails": {"actualStartTime": "2026-01-01T00:00:00Z"}}
            for k, v in kwargs.items():
                item[k].update(v)
            return item
        def fetch(endpoint, params, key):
            self.assertEqual(key, "fake-key")
            if endpoint == "search":
                self.assertEqual(params["eventType"], "live")
                self.assertEqual(params["videoEmbeddable"], "true")
                return {"items": [{"id": {"videoId": v}, "snippet": {"channelId": channel}} for v in ids]}
            return {"items": [video(0), video(1, status={"embeddable": False}),
                    video(2, liveStreamingDetails={"actualEndTime": "2026-01-01T01:00:00Z"}),
                    video(3, snippet={"channelId": "other"}), video(4, status={"privacyStatus": "private"})]}
        result = module.discover(channel, "fake-key", fetch)
        self.assertEqual([x["id"] for x in result], [ids[0]])

    def test_empty(self):
        self.assertEqual(module.discover("example", "fake", lambda *args: {"items": []}), [])

if __name__ == "__main__":
    unittest.main()
