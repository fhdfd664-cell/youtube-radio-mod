#!/usr/bin/env python3
"""YouTube Radio relay server.

Pulls audio from YouTube with yt-dlp, transcodes it to raw PCM (signed 16-bit
little-endian, 44.1 kHz, stereo) with ffmpeg and streams it over HTTP to the
Minecraft mod.

Endpoints:
    GET /pcm?v=<youtube url>   -> streaming raw PCM (audio/L16)
    GET /title?v=<youtube url> -> {"title": "..."} JSON
    GET /health                -> "ok"
    GET /                      -> small info page

Requirements: yt-dlp and ffmpeg must be installed and on PATH.
"""

import json
import os
import shlex
import shutil
import subprocess
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

SAMPLE_RATE = "44100"
CHANNELS = "2"
CHUNK = 16384

HOST = os.environ.get("RADIO_HOST", "0.0.0.0")
PORT = int(os.environ.get("RADIO_PORT", "8080"))

# YouTube blocks many datacenter IPs with "Sign in to confirm you're not a bot".
# Provide cookies to work around this:
#   YTDLP_COOKIES=/path/to/cookies.txt           (Netscape cookies file)
#   YTDLP_COOKIES_FROM_BROWSER=chrome            (read cookies from a browser)
#   YTDLP_EXTRA_ARGS="--extractor-args ..."       (any extra yt-dlp args)
COOKIES = os.environ.get("YTDLP_COOKIES", "").strip()
COOKIES_FROM_BROWSER = os.environ.get("YTDLP_COOKIES_FROM_BROWSER", "").strip()
EXTRA_ARGS = os.environ.get("YTDLP_EXTRA_ARGS", "").strip()


def _ytdlp_auth_args():
    args = []
    if COOKIES:
        args += ["--cookies", COOKIES]
    if COOKIES_FROM_BROWSER:
        args += ["--cookies-from-browser", COOKIES_FROM_BROWSER]
    if EXTRA_ARGS:
        args += shlex.split(EXTRA_ARGS)
    return args


def _check_tools():
    missing = [t for t in ("yt-dlp", "ffmpeg") if shutil.which(t) is None]
    if missing:
        sys.stderr.write(
            "ERROR: missing required tool(s): %s\n"
            "Install them, e.g.:\n"
            "  pip install yt-dlp\n"
            "  sudo apt-get install ffmpeg   (or download from ffmpeg.org)\n"
            % ", ".join(missing)
        )
        sys.exit(1)


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):
        sys.stderr.write("[radio] %s - %s\n" % (self.address_string(), fmt % args))

    def _query_url(self):
        qs = parse_qs(urlparse(self.path).query)
        values = qs.get("v") or qs.get("url")
        if not values:
            return None
        return values[0]

    def do_GET(self):
        path = urlparse(self.path).path
        if path == "/health":
            self._send_text("ok")
        elif path == "/":
            self._send_text(
                "YouTube Radio relay server is running.\n"
                "Use /pcm?v=<youtube url> to stream audio.\n"
            )
        elif path == "/title":
            self._handle_title()
        elif path == "/pcm":
            self._handle_pcm()
        else:
            self._send_text("not found", code=404)

    def _send_text(self, text, code=200, content_type="text/plain; charset=utf-8"):
        body = text.encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()
        try:
            self.wfile.write(body)
        except (BrokenPipeError, ConnectionResetError):
            pass

    def _handle_title(self):
        url = self._query_url()
        if not url:
            self._send_text("missing 'v' parameter", code=400)
            return
        try:
            out = subprocess.check_output(
                ["yt-dlp", "--no-playlist", "--no-warnings"]
                + _ytdlp_auth_args()
                + ["--get-title", url],
                stderr=subprocess.DEVNULL,
                timeout=30,
            )
            title = out.decode("utf-8", "replace").strip()
        except Exception as exc:  # noqa: BLE001
            self._send_text(json.dumps({"error": str(exc)}), code=500,
                            content_type="application/json")
            return
        self._send_text(json.dumps({"title": title}),
                        content_type="application/json")

    def _handle_pcm(self):
        url = self._query_url()
        if not url:
            self._send_text("missing 'v' parameter", code=400)
            return

        ytdlp_cmd = [
            "yt-dlp",
            "-f", "bestaudio/best",
            "--no-playlist",
            "--no-warnings",
            "--quiet",
        ] + _ytdlp_auth_args() + [
            "-o", "-",
            url,
        ]
        ffmpeg_cmd = [
            "ffmpeg",
            "-hide_banner",
            "-loglevel", "error",
            "-i", "pipe:0",
            "-vn",
            "-f", "s16le",
            "-ar", SAMPLE_RATE,
            "-ac", CHANNELS,
            "pipe:1",
        ]

        self.log_message("streaming %s", url)
        ytdlp = None
        ffmpeg = None
        try:
            ytdlp = subprocess.Popen(ytdlp_cmd, stdout=subprocess.PIPE,
                                     stderr=subprocess.DEVNULL)
            ffmpeg = subprocess.Popen(ffmpeg_cmd, stdin=ytdlp.stdout,
                                      stdout=subprocess.PIPE,
                                      stderr=subprocess.DEVNULL)
            # Allow ytdlp to receive SIGPIPE if ffmpeg exits.
            ytdlp.stdout.close()

            self.send_response(200)
            self.send_header("Content-Type", "audio/L16; rate=%s; channels=%s"
                             % (SAMPLE_RATE, CHANNELS))
            self.send_header("Connection", "close")
            self.send_header("Access-Control-Allow-Origin", "*")
            self.end_headers()

            while True:
                data = ffmpeg.stdout.read(CHUNK)
                if not data:
                    break
                self.wfile.write(data)
        except (BrokenPipeError, ConnectionResetError):
            self.log_message("client disconnected: %s", url)
        except Exception as exc:  # noqa: BLE001
            self.log_message("error streaming %s: %s", url, exc)
        finally:
            for proc in (ffmpeg, ytdlp):
                if proc and proc.poll() is None:
                    try:
                        proc.kill()
                    except Exception:  # noqa: BLE001
                        pass


def main():
    _check_tools()
    server = ThreadingHTTPServer((HOST, PORT), Handler)
    server.daemon_threads = True
    print("YouTube Radio relay server listening on http://%s:%d" % (HOST, PORT))
    print("Stream endpoint: http://<host>:%d/pcm?v=<youtube url>" % PORT)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nShutting down.")
        server.shutdown()


if __name__ == "__main__":
    main()
