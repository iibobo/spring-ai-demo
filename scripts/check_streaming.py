"""Real HTTP regression: reasoning must produce progress before answer/completion."""
import http.server
import json
from pathlib import Path
import socket
import subprocess
import tempfile
import threading
import time
import urllib.request


def port():
    with socket.socket() as s:
        s.bind(('127.0.0.1', 0))
        return s.getsockname()[1]


class Model(http.server.BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers['Content-Length'])))
        if any(m.get('content') == 'stream error fixture' for m in body['messages']):
            self.send_response(400)
            self.send_header('Content-Type', 'application/json')
            self.end_headers()
            self.wfile.write(b'{"error":{"message":"upstream fixture"}}')
            return
        self.send_response(200)
        self.send_header('Content-Type', 'text/event-stream')
        self.end_headers()
        def chunk(delta, finish=None):
            payload = dict(id='test', object='chat.completion.chunk', created=1, model='test',
                           choices=[dict(index=0, delta=delta, finish_reason=finish)])
            self.wfile.write(('data: ' + json.dumps(payload) + '\n\n').encode())
            self.wfile.flush()
        chunk(dict(role='assistant', reasoning_content='private thinking'))
        time.sleep(2)
        chunk(dict(content='hello'))
        time.sleep(2)
        chunk({}, 'stop')
        self.wfile.write(b'data: [DONE]\n\n')
        self.wfile.flush()


root = Path(__file__).resolve().parents[1]
server = http.server.ThreadingHTTPServer(('127.0.0.1', 0), Model)
threading.Thread(target=server.serve_forever, daemon=True).start()
app_port = port()
with tempfile.TemporaryFile() as log:
    app = subprocess.Popen(['java', '-jar', str(root / 'chapter-04-streaming/target/chapter-04-streaming-1.0.0-SNAPSHOT.jar'),
        f'--server.port={app_port}', f'--spring.ai.openai.base-url=http://127.0.0.1:{server.server_port}',
        '--spring.ai.openai.api-key=test'], stdout=log, stderr=log)
    try:
        for _ in range(100):
            try:
                urllib.request.urlopen(f'http://127.0.0.1:{app_port}/', timeout=1).close()
                break
            except OSError:
                if app.poll() is not None:
                    log.seek(0)
                    raise RuntimeError(log.read().decode())
                time.sleep(.1)
        start = time.monotonic()
        events = []
        with urllib.request.urlopen(f'http://127.0.0.1:{app_port}/stream?question=test', timeout=10) as response:
            block = []
            for raw in response:
                line = raw.decode().strip()
                if line:
                    block.append(line)
                elif block:
                    events.append((time.monotonic() - start, '\n'.join(block)))
                    block = []
        statuses = [t for t, e in events if 'event:status' in e and '思考' in e]
        tokens = [t for t, e in events if 'event:token' in e and 'hello' in e]
        done = [t for t, e in events if 'event:done' in e]
        assert len(statuses) == 1 and statuses[0] < 2, f'Unexpected thinking progress: {events}'
        assert tokens and done and tokens[0] < done[0] - 1, events
        assert all('private thinking' not in e for _, e in events), events
        print('PASS: thinking progress, incremental answer, done; reasoning text stays private')
        url = f'http://127.0.0.1:{app_port}/stream?question=stream%20error%20fixture'
        with urllib.request.urlopen(url, timeout=10) as response:
            failed = response.read().decode()
        assert 'event:failure' in failed and 'event:done' not in failed, failed
        assert 'upstream fixture' not in failed, failed
        print('PASS: failed upstream call ends with failure and hides upstream details')
    finally:
        app.terminate()
        app.wait(timeout=10)
        server.shutdown()
