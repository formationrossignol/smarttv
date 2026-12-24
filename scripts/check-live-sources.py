#!/usr/bin/env python3
"""Check documented public YouTube metadata, not media streams. Key stays local."""
import argparse
import getpass
import json
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request

CHANNELS = {
    "France 24": "UCCCPCZNChQdGa9EkATeye4g",
    "franceinfo": "UCO6K_kkdP-lnSCiO3tPx7WA",
}
ID = re.compile(r"[A-Za-z0-9_-]{11}\Z")

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None

def request(endpoint, params, key):
    # Only official, fixed Google API endpoints. No key in URLs/logs or repo.
    url = "https://youtube.googleapis.com/youtube/v3/" + endpoint + "?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={"X-Goog-Api-Key": key, "Accept": "application/json"})
    with urllib.request.build_opener(NoRedirect()).open(req, timeout=12) as res:
        data = res.read(1024 * 1024 + 1)
    if len(data) > 1024 * 1024:
        raise ValueError("Réponse trop volumineuse")
    return json.loads(data)

def discover(channel, key, fetch=request):
    hits = fetch("search", {"part": "snippet", "channelId": channel, "type": "video",
        "eventType": "live", "videoEmbeddable": "true", "regionCode": "FR",
        "maxResults": 10}, key)
    ids = []
    for item in hits.get("items", []):
        video = item.get("id", {}).get("videoId", "")
        if isinstance(video, str) and ID.fullmatch(video) and item.get("snippet", {}).get("channelId") == channel and video not in ids:
            ids.append(video)
    if not ids:
        return []
    videos = fetch("videos", {"part": "snippet,status,liveStreamingDetails", "id": ",".join(ids)}, key)
    results = []
    for item in videos.get("items", []):
        video = item.get("id")
        snippet = item.get("snippet", {})
        status = item.get("status", {})
        live = item.get("liveStreamingDetails", {})
        if (video not in ids or snippet.get("channelId") != channel or status.get("privacyStatus") != "public"
                or status.get("embeddable") is not True or snippet.get("liveBroadcastContent") != "live"
                or not live.get("actualStartTime") or live.get("actualEndTime")):
            continue
        results.append({"id": video, "title": snippet.get("title", ""), "start": live["actualStartTime"],
                        "watch": "https://www.youtube.com/watch?v=" + video})
    return results

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--channel", choices=list(CHANNELS), help="Ne vérifier qu'une chaîne")
    args = parser.parse_args()
    key = os.environ.get("YOUTUBE_API_KEY") or getpass.getpass("Clé locale YouTube Data API (masquée) : ")
    if not key.strip():
        print("Clé requise ; ne pas la partager ni la committer.", file=sys.stderr)
        return 2
    names = [args.channel] if args.channel else list(CHANNELS)
    failed = False
    for name in names:
        print("\n" + name + " :")
        try:
            candidates = discover(CHANNELS[name], key.strip())
            if not candidates:
                print("  Aucun direct public intégrable trouvé.")
            for c in candidates:
                print(" ", c["title"].replace("\n", " ").replace("\r", " "), "\n ", c["watch"])
            print("  Métadonnées seulement ; lecture et correspondance à l'antenne TNT à confirmer.")
        except urllib.error.HTTPError as error:
            print("  API HTTP", error.code, "— vérifier clé, activation de l'API, restrictions et quota.", file=sys.stderr)
            failed = True
        except (urllib.error.URLError, TimeoutError, ValueError, OSError):
            print("  API inaccessible ou réponse invalide.", file=sys.stderr)
            failed = True
    return 1 if failed else 0

if __name__ == "__main__":
    sys.exit(main())
