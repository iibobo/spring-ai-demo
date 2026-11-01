#!/usr/bin/env python3
"""验证日志的实际调用链，使用本地模型协议桩，不读取 .env、不访问云端。"""
import json
import os
import subprocess
import tempfile
import threading
import time
import urllib.error
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
KEY = 'logging-test-authorization-must-not-appear'
seen = []


class Model(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers['Content-Length'])))
        assert self.headers['Authorization'] == 'Bearer ' + KEY
        seen.append(body)
        if body.get('stream'):
            self.send_response(200)
            self.send_header('Content-Type', 'text/event-stream')
            self.end_headers()
            for token in ['Spring ', 'AI']:
                chunk = {'id': 'logging', 'object': 'chat.completion.chunk', 'created': 1,
                         'model': 'mock', 'choices': [{'index': 0, 'delta': {'content': token},
                                                       'finish_reason': None}]}
                self.wfile.write(('data: ' + json.dumps(chunk) + '\n\n').encode())
            self.wfile.write(b'data: [DONE]\n\n')
            return
        text = json.dumps(body['messages'])
        content = json.dumps({'topic': 'Spring AI', 'steps': ['ChatClient'], 'estimatedHours': 1}) \
            if 'estimatedHours' in text else '记忆回答'
        result = {'id': 'logging', 'object': 'chat.completion', 'created': 1, 'model': 'mock',
                  'choices': [{'index': 0, 'message': {'role': 'assistant', 'content': content},
                               'finish_reason': 'stop'}],
                  'usage': {'prompt_tokens': 10, 'completion_tokens': 5, 'total_tokens': 15}}
        payload = json.dumps(result).encode()
        self.send_response(200)
        self.send_header('Content-Type', 'application/json')
        self.send_header('Content-Length', str(len(payload)))
        self.end_headers()
        self.wfile.write(payload)


def request(port, path, body=None):
    req = urllib.request.Request(
        f'http://127.0.0.1:{port}{path}',
        data=json.dumps(body).encode() if body else None,
        headers={'Content-Type': 'application/json'})
    with urllib.request.urlopen(req, timeout=20) as response:
        return response.read().decode()


def check(module, port, invoke, enabled=True):
    env = dict(os.environ, ZHIPU_API_KEY=KEY,
               ZHIPU_BASE_URL=f'http://127.0.0.1:{server.server_port}',
               ZHIPU_CHAT_MODEL='mock', SERVER_PORT=str(port),
               AI_PROMPT_LOG_LEVEL='DEBUG' if enabled else 'OFF',
               AI_HTTP_LOG_LEVEL='DEBUG' if enabled else 'OFF',
               SPRING_PROFILES_ACTIVE='default')
    # 测试日志留在临时文件，避免受外部文件日志配置影响。
    env.pop('LOGGING_FILE_NAME', None)
    env.pop('LOGGING_FILE_PATH', None)
    with tempfile.TemporaryFile(mode='w+') as log:
        jar = ROOT / module / 'target' / f'{module}-1.0.0-SNAPSHOT.jar'
        p = subprocess.Popen(['java', '-jar', str(jar)], env=env, stdout=log, stderr=log)
        try:
            for _ in range(160):
                if p.poll() is not None:
                    log.seek(0)
                    raise AssertionError(log.read()[-6000:])
                try:
                    request(port, '/')
                    break
                except urllib.error.HTTPError:
                    break
                except OSError:
                    time.sleep(.25)
            else:
                raise AssertionError(f'{module} startup timeout')
            invoke(port)
        finally:
            p.terminate()
            try:
                p.wait(timeout=10)
            except subprocess.TimeoutExpired:
                p.kill()
                p.wait()
        log.seek(0)
        output = log.read()
    assert KEY not in output, 'Authorization leaked to logs'
    if enabled:
        assert 'SimpleLoggerAdvisor' in output and 'request:' in output, output[-4000:]
        assert 'response:' in output, 'Advisor response missing'
        assert 'LLM request JSON' in output, 'HTTP JSON missing'
        assert 'status=200' in output and 'elapsedMs=' in output, 'HTTP metadata missing'
    else:
        assert 'LLM request JSON' not in output and 'SimpleLoggerAdvisor' not in output
    return output


server = ThreadingHTTPServer(('127.0.0.1', 0), Model)
threading.Thread(target=server.serve_forever, daemon=True).start()
try:
    def plan(port):
        result = json.loads(request(port, '/plan', {'question': '生成学习计划'}))
        assert result['estimatedHours'] == 1
        # 检查服务端真正收到的请求，以及日志打印的最终 JSON。
        actual = json.dumps(seen[-1], ensure_ascii=False)
        for field in ('topic', 'steps', 'estimatedHours'):
            assert field in actual
    output = check('chapter-03-structured', 18303, plan)
    for field in ('topic', 'steps', 'estimatedHours'):
        assert field in output
    print('PASS structured schema in actual HTTP JSON + Advisor response', flush=True)

    def memory(port):
        request(port, '/conversations/logging/chat', {'question': '记住logging-marker'})
        request(port, '/conversations/logging/chat', {'question': '继续'})
        assert 'logging-marker' in json.dumps(seen[-1])
    output = check('chapter-05-memory', 18305, memory)
    assert output.count('LLM request JSON') == 2
    assert output.count('request: ChatClientRequest') == 2, 'Advisor missing or duplicated'
    print('PASS separately built memory ChatClient inherits global logging', flush=True)

    def stream(port):
        response = request(port, '/stream?question=SpringAI')
        assert 'event:token' in response and 'event:done' in response
    check('chapter-04-streaming', 18304, stream)
    print('PASS streaming remains intact', flush=True)

    check('chapter-03-structured', 18313, plan, enabled=False)
    print('PASS OFF switches and no Authorization in logs', flush=True)
finally:
    server.shutdown()
    server.server_close()
