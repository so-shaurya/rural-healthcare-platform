"""Transport-only HTTP wrapper for the frozen referral engine. Run: python referral_service.py"""
import json
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import importlib.util

HOST = os.environ.get("HOST", "127.0.0.1")
PORT = int(os.environ.get("PORT", "8002"))
ROOT = Path(__file__).resolve().parent / "referral engine"
spec = importlib.util.spec_from_file_location("frozen_referral_engine", ROOT / "referral_engine.py")
module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
engine = module.ReferralEngine(ROOT)

class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path != "/health": self.send_error(404); return
        raw=json.dumps({"status":"ok","service":"referral-engine"}).encode()
        self.send_response(200); self.send_header("Content-Type","application/json"); self.send_header("Content-Length",str(len(raw))); self.end_headers(); self.wfile.write(raw)
    def do_POST(self):
        if self.path != "/api/referral": self.send_error(404); return
        try:
            body=json.loads(self._read_body())
            result=engine.recommend(body["payload"], top_k=body.get("top_k",3))
            raw=json.dumps(result).encode(); self.send_response(200); self.send_header("Content-Type","application/json"); self.send_header("Content-Length",str(len(raw))); self.end_headers(); self.wfile.write(raw)
        except Exception as exc:
            raw=json.dumps({"error":str(exc)}).encode(); self.send_response(400); self.send_header("Content-Type","application/json"); self.send_header("Content-Length",str(len(raw))); self.end_headers(); self.wfile.write(raw)
    def _read_body(self):
        length = self.headers.get("Content-Length")
        if length is not None:
            return self.rfile.read(int(length))
        if self.headers.get("Transfer-Encoding", "").lower() != "chunked":
            raise ValueError("Missing request body")
        chunks = []
        while True:
            size = int(self.rfile.readline().strip().split(b";", 1)[0], 16)
            if size == 0:
                self.rfile.readline()
                break
            chunks.append(self.rfile.read(size))
            self.rfile.read(2)
        return b"".join(chunks)
    def log_message(self,*args): pass

if __name__ == "__main__":
    print(f"Referral wrapper listening on http://{HOST}:{PORT}")
    ThreadingHTTPServer((HOST, PORT), Handler).serve_forever()
