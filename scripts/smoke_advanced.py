#!/usr/bin/env python3
"""Verify all advanced lessons with real local PostgreSQL and an OpenAI protocol stub."""
import argparse
import base64
from concurrent.futures import ThreadPoolExecutor
from contextlib import contextmanager
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import os
from pathlib import Path
import re
import socket
import subprocess
import tempfile
import threading
import time
from urllib.error import HTTPError
from urllib.request import Request, urlopen
from unittest.mock import patch
from uuid import uuid4

import evaluate_advanced

ROOT = Path(__file__).resolve().parents[1]
JAR = ROOT / "advance-chapters/target/advance-chapters-1.0.0-SNAPSHOT.jar"
USAGE = {"prompt_tokens": 10, "completion_tokens": 5, "total_tokens": 15}
ALICE = ("alice", "alice-local")
BOB = ("bob", "bob-local")


def vector(text):
    if "库外测试" in text:
        position = 4
    elif "邻近词" in text:
        position = 0
    elif "RAG" in text or "向量库" in text or "新版本向量" in text:
        position = 1
    elif "ChatMemory" in text or "会话" in text:
        position = 2
    elif "MCP" in text or "Streamable" in text:
        position = 3
    else:
        position = 0
    values = [0.0] * 1024
    values[position] = 1.0
    return values


class Model(BaseHTTPRequestHandler):
    records = []
    failure = None

    def log_message(self, *_):
        pass

    def do_POST(self):
        data = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        self.records.append(data)
        if self.path.endswith("/embeddings"):
            if Model.failure == "retrieval":
                Model.failure = None
                self.send_json({"error": {"message": "fixture embedding unavailable"}}, 503)
                return
            inputs = data["input"]
            if isinstance(inputs, str):
                inputs = [inputs]
            self.send_json({"object": "list", "model": "local",
                            "data": [{"object": "embedding", "index": i, "embedding": vector(text)}
                                     for i, text in enumerate(inputs)], "usage": USAGE})
            return
        if Model.failure:
            failure, Model.failure = Model.failure, None
            if failure == "rate_limit":
                self.send_json({"error": {"message": "fixture limit", "type": "rate_limit"}}, 429)
                return
            time.sleep(6)
        messages = "\n".join(str(message.get("content", "")) for message in data["messages"])
        if data.get("stream"):
            self.send_stream()
            return
        citations = re.findall(r"\[(course/[a-z]+#\d+)\]", messages)
        if "action 为 catalog" in messages:
            answer = json.dumps({"action": "catalog"})
        elif "citations" in messages:
            text = "Java 是 PostgreSQL。" if "语义夹具" in messages else "预置答案"
            answer = json.dumps({"answer": text, "refused": not citations, "citations":
                                 ["course/unknown#1"] if "引用异常" in messages else citations[:1]})
        elif "检索短语" in messages:
            answer = "RAG"
        elif "邻近词" in messages:
            answer = "RAG"
        else:
            answer = "本地报告草稿"
        self.send_json({"id": "mock", "object": "chat.completion", "created": 1, "model": "local",
                        "choices": [{"index": 0, "message": {"role": "assistant", "content": answer},
                                     "finish_reason": "stop"}], "usage": USAGE})

    def send_stream(self):
        self.send_response(200)
        self.send_header("Content-Type", "text/event-stream")
        self.end_headers()
        for delta, reason in [({"role": "assistant", "content": "流式回答"}, None), ({}, "stop")]:
            data = {"id": "stream", "object": "chat.completion.chunk", "model": "local", "created": 1,
                    "choices": [{"index": 0, "delta": delta, "finish_reason": reason}]}
            self.wfile.write(("data: " + json.dumps(data) + "\n\n").encode())
        self.wfile.write(b"data: [DONE]\n\n")

    def send_json(self, data, status=200):
        payload = json.dumps(data).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        try:
            self.wfile.write(payload)
        except (BrokenPipeError, ConnectionResetError):
            pass


def request(port, path, body=None, *, user=None, status=200, method=None):
    headers = {"Content-Type": "application/json"}
    if user:
        headers["Authorization"] = "Basic " + base64.b64encode(":".join(user).encode()).decode()
    req = Request(f"http://127.0.0.1:{port}{path}", None if body is None else json.dumps(body).encode(),
                  headers, method=method)
    try:
        with urlopen(req, timeout=20) as reply:
            raw, actual = reply.read().decode(), reply.status
            media = reply.headers.get_content_type()
    except HTTPError as reply:
        raw, actual = reply.read().decode(), reply.code
        media = reply.headers.get_content_type()
    assert actual == status, (path, actual, status, raw[:400])
    return json.loads(raw) if media in ("application/json", "application/problem+json") else raw


def available_port():
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", 0))
        return listener.getsockname()[1]


@contextmanager
def chapter(number, server, port=None, **settings):
    port = available_port() if port is None else port
    env = dict(os.environ, SERVER_PORT=str(port), ZHIPU_API_KEY="local-stub",
               ZHIPU_BASE_URL=f"http://127.0.0.1:{server.server_port}",
               ADVANCED_DB_SUFFIX="_smoke", ADVANCED_MODEL_TIMEOUT="4s",
               ADVANCED_LAB_FAULTS="true", ADVANCED_ALICE_PASSWORD=ALICE[1],
               ADVANCED_BOB_PASSWORD=BOB[1], ADVANCED_READER_PASSWORD="reader-local", **settings)
    java = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java"
    with tempfile.TemporaryFile(mode="w+") as log:
        process = subprocess.Popen([java, "-jar", str(JAR), f"--spring.profiles.active=chapter-{number}"],
                                   env=env, stdout=log, stderr=log)
        try:
            for _ in range(120):
                if process.poll() is not None:
                    raise AssertionError(f"chapter {number} failed to start")
                try:
                    request(port, "/actuator/health")
                    break
                except OSError:
                    time.sleep(.25)
            else:
                raise AssertionError(f"chapter {number} startup timeout")
            yield port
        except Exception:
            log.seek(0)
            print(log.read()[-11000:], flush=True)
            raise
        finally:
            process.terminate()
            try:
                process.wait(timeout=8)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()


def evaluation_scope(_server):
    cases = json.loads((ROOT / "docs/evaluation-cases.json").read_text())
    by_question = {case["question"]: case["source"] for case in cases}

    def perfect_reply(_base, _endpoint, question, _top_k, topic):
        source = by_question[question]
        if source is None or (topic and source != f"course/{topic}"):
            return {"status": "refused", "sources": [], "citations": []}
        citation = source + "#1"
        return {"status": "answered", "sources": [{"id": citation, "documentId": source}],
                "citations": [citation]}

    with patch.object(evaluate_advanced, "call", side_effect=perfect_reply):
        baseline = evaluate_advanced.evaluate("", "", cases, 3)
        filtered = evaluate_advanced.evaluate("", "", cases, 3, "rag")
    assert (baseline["hits"], baseline["gradedRetrievalCases"]) == (17, 17), baseline
    assert (filtered["hits"], filtered["gradedRetrievalCases"], filtered["hitAtK"]) == (5, 5, 1), filtered
    assert filtered["outOfTopicCases"] == 12 and filtered["outOfTopicRefusalRate"] == 1, filtered
    assert filtered["unanswerableCases"] == 3 and filtered["unanswerableRefusals"] == 3, filtered

    with patch.object(evaluate_advanced, "call", side_effect=OSError("fixture failure")):
        failed = evaluate_advanced.evaluate("", "", cases, 3, "rag")
    assert failed["gradedRetrievalCases"] == 5 and failed["hitAtK"] == 0
    assert failed["errors"] == 20 and failed["outOfTopicRefusalRate"] == 0


def rag(server):
    with chapter(15, server) as port:
        request(port, "/knowledge/ingest", {})
        known = request(port, "/knowledge/ask", {"question": "RAG？", "topK": 1})
        assert known["citations"] == ["course/rag#1"]
        invalid = request(port, "/knowledge/ask", {"question": "RAG 引用异常"})
        assert invalid["status"] == "invalid_citation"
        wrong = request(port, "/knowledge/ask", {"question": "RAG 语义夹具"})
        assert wrong["status"] == "answered" and wrong["answer"] == "Java 是 PostgreSQL。"
        empty = request(port, "/knowledge/ask", {"question": "库外测试"})
        assert empty["status"] == "refused" and not empty["sources"]
    with chapter(16, server) as port:
        old = request(port, "/knowledge/ingest", {})
        rewrite = request(port, "/knowledge/modular?rewrite=true", {"question": "邻近词", "topK": 1})
        assert rewrite["citations"] == ["course/rag#1"], rewrite
        filtered = request(port, "/knowledge/modular", {"question": "RAG", "topic": "chat"})
        assert all(s["documentId"] == "course/chat" for s in filtered["sources"])
        # A topic filter that allows a relevant document keeps a positive result.
        filtered = request(port, "/knowledge/modular", {"question": "RAG", "topic": "rag"})
        assert filtered["citations"] == ["course/rag#1"]
        request(port, "/knowledge/ingest", {"ragText": "新版本向量资料", "interrupt": True}, status=503)
        old_result = request(port, "/knowledge/ask", {"question": "RAG"})
        assert "新版本" not in old_result["sources"][0]["text"]
        new = request(port, "/knowledge/ingest", {"ragText": "新版本向量资料"})
        assert old["revision"] != new["revision"]
        new_result = request(port, "/knowledge/ask", {"question": "RAG"})
        assert "新版本" in new_result["sources"][0]["text"]


def sessions(server):
    with chapter(17, server) as port:
        order = request(port, "/sessions/advisors", user=ALICE)
        assert len(order) == 2 and "SessionTurnAdvisor" in order[0], order
        for marker in ("oldest", "middle", "recent"):
            request(port, "/sessions/shared/chat", {"question": marker}, user=ALICE)
        reply = request(port, "/sessions/shared/stream", {"question": "stream"}, user=ALICE)
        assert "流式回答" in reply
        messages = str(Model.records[-1]["messages"])
        assert "oldest" not in messages and "recent" in messages, messages
        request(port, "/sessions/shared/chat", {"question": "other owner"}, user=BOB)
        assert "recent" not in str(Model.records[-1]["messages"])
        request(port, "/sessions/different/chat", {"question": "other session"}, user=ALICE)
        assert "recent" not in str(Model.records[-1]["messages"])


def approved(port):
    approval = str(uuid4())
    request(port, "/progress/actions", {"requestId": approval, "percent": 42}, user=ALICE)
    return approval


def confirm(port, approval):
    request(port, f"/progress/actions/{approval}/confirm", {}, user=ALICE)


def tools(server):
    with chapter(18, server) as port:
        request(port, "/mcp", {}, status=401)
        request(port, "/mcp", {}, user=ALICE, status=403)
        request(port, "/progress/alice", user=("reader", "reader-local"), status=403)
        assert "RAG" in request(port, "/catalog/rag", user=ALICE)["content"]
        request(port, "/progress/bob", user=ALICE, status=403)
        approval = approved(port)
        before = request(port, "/progress/alice", user=ALICE)["updates"]
        request(port, f"/progress/actions/{approval}/apply", {}, user=ALICE, status=409)
        request(port, f"/progress/actions/{approval}/confirm", {}, user=BOB, status=404)
        assert request(port, "/progress/alice", user=ALICE)["updates"] == before
        confirm(port, approval)
        with ThreadPoolExecutor(max_workers=2) as workers:
            results = workers.map(lambda _: request(
                port, f"/progress/actions/{approval}/apply", {}, user=ALICE), range(2))
            assert all(reply["applied"] for reply in results)
        result = request(port, "/progress/alice", user=ALICE)
        assert result == {"percent": 42, "updates": before + 1}
        audit = request(port, "/progress/audit", user=ALICE)
        assert {a["event"] for a in audit if a["approval"] == approval} == {"proposed", "confirmed", "applied"}


def start_job(port, *, approval=None, steps=8, seconds=120, mode="FIXED"):
    job = str(uuid4())
    request(port, "/reports", {"jobId": job, "mode": mode, "question": "RAG 学习报告",
                               "approvalId": approval, "maxSteps": steps, "maxSeconds": seconds}, user=ALICE)
    return job


def step(port, job, *, path="/advance", status=200):
    return request(port, f"/reports/{job}{path}", {}, user=ALICE, status=status)


def recovery(server):
    with chapter(19, server) as port:
        approval = approved(port)
        confirm(port, approval)
        job = start_job(port, approval=approval)
        before = request(port, "/progress/alice", user=ALICE)["updates"]
        for stage in ("DRAFT", "REVIEW", "APPLY"):
            assert step(port, job)["job"]["stage"] == stage
        step(port, job, path="/advance?interrupt=true", status=503)
        assert request(port, "/progress/alice", user=ALICE)["updates"] == before + 1
    with chapter(19, server) as port:
        assert request(port, f"/reports/{job}", user=ALICE)["job"]["stage"] == "APPLY"
        assert step(port, job)["job"]["status"] == "completed"
        assert request(port, "/progress/alice", user=ALICE)["updates"] == before + 1
        request(port, f"/reports/{job}", user=BOB, status=404)
        short = start_job(port, mode="AGENT", steps=1)
        assert step(port, short)["job"]["status"] == "exhausted"
        expired = start_job(port, seconds=1)
        time.sleep(1.1)
        assert step(port, expired)["trace"][-1]["detail"] == "time_budget"


def capstone(server):
    with chapter(20, server) as port:
        request(port, "/knowledge/ingest", {}, user=ALICE)
        screenshot(port)
        job = start_job(port, mode="AGENT")
        result = step(port, job, path="/run")
        assert result["job"]["status"] == "completed", result
        assert result["job"]["citations"] == ["course/rag#1"]
        assert "course/rag#1" in result["job"]["report"]
        assert {event["stage"] for event in result["trace"]} >= {"COLLECT", "CHOOSE", "CATALOG", "DRAFT", "REVIEW"}
        assert len({event["traceId"] for event in result["trace"]}) == 1
        request(port, "/actuator/metrics/advanced.workflow.tokens")
        for failure, expected in (("retrieval", "retrieval"), ("rate_limit", "model")):
            job = start_job(port)
            Model.failure = failure
            reply = step(port, job)
            assert reply["job"]["status"] == "retry" and reply["job"]["stage"] == "COLLECT", reply
            assert reply["trace"][-1]["detail"] == expected, reply
            recovered = step(port, job)
            assert recovered["job"]["stage"] == "CATALOG", recovered
            assert recovered["trace"][-1]["stage"] == "COLLECT", recovered
            assert step(port, job, path="/run")["job"]["status"] == "completed"
        for failure in ("rate_limit", "timeout"):
            job = start_job(port)
            assert step(port, job)["job"]["stage"] == "CATALOG"
            assert step(port, job)["job"]["stage"] == "DRAFT"
            Model.failure = failure
            reply = step(port, job)
            assert reply["job"]["status"] == "retry" and reply["trace"][-1]["detail"] == "model", reply
            assert step(port, job, path="/run")["job"]["status"] == "completed"
    remote_port = available_port()
    with chapter(20, server, ADVANCED_MCP_BASE_URL=f"http://127.0.0.1:{remote_port}") as port:
        job = start_job(port)
        first = step(port, job, path="/run")
        assert first["job"]["status"] == "retry" and first["trace"][-1]["detail"] == "mcp"
        short = start_job(port, steps=3)
        assert step(port, short, path="/run")["job"]["status"] == "retry"
        assert step(port, short, path="/run")["job"]["status"] == "exhausted"
        with chapter(18, server, port=remote_port):
            assert step(port, job, path="/run")["job"]["status"] == "completed"


def screenshot(port):
    image = base64.b64decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMBAAZ/iYQAAAAASUVORK5CYII=")
    body = (b'--fixture\r\nContent-Disposition: form-data; name="image"; filename="fixture.png"\r\n'
            b"Content-Type: image/png\r\n\r\n" + image + b"\r\n--fixture--\r\n")
    req = Request(f"http://127.0.0.1:{port}/knowledge/screenshot", body, {
        "Content-Type": "multipart/form-data; boundary=fixture",
        "Authorization": "Basic " + base64.b64encode(":".join(ALICE).encode()).decode(),
    })
    with urlopen(req, timeout=15) as reply:
        result = json.load(reply)
    assert result["query"] == "RAG" and result["result"]["citations"] == ["course/rag#1"]
    assert any("image_url" in str(item.get("messages")) for item in Model.records[-4:])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    checks = {check.__name__: check for check in (rag, sessions, tools, recovery, capstone)}
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--serve-model", type=int, metavar="PORT", help="start only the local model stub")
    modes.add_argument("--check", choices=["evaluation_scope", *checks], help="run only the selected check")
    args = parser.parse_args()
    if args.serve_model is not None:
        with ThreadingHTTPServer(("127.0.0.1", args.serve_model), Model) as server:
            print(f"ZHIPU_BASE_URL=http://127.0.0.1:{server.server_port}", flush=True)
            try:
                server.serve_forever()
            except KeyboardInterrupt:
                pass
        return
    if args.check in (None, "evaluation_scope"):
        evaluation_scope(None)
        print("PASS evaluation_scope", flush=True)
        if args.check:
            return
    assert JAR.is_file(), "Package advance-chapters first"
    selected = [checks[args.check]] if args.check else checks.values()
    with ThreadingHTTPServer(("127.0.0.1", 0), Model) as server:
        threading.Thread(target=server.serve_forever, daemon=True).start()
        try:
            for check in selected:
                check(server)
                print(f"PASS {check.__name__}", flush=True)
        finally:
            server.shutdown()


if __name__ == "__main__":
    main()
