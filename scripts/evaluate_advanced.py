#!/usr/bin/env python3
"""Compare the advanced RAG endpoints using the introductory course fixture."""
import argparse
import hashlib
import json
from pathlib import Path
from time import perf_counter
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]


def call(base, endpoint, question, top_k, topic):
    body = {"question": question, "topK": top_k}
    if topic:
        body["topic"] = topic
    request = Request(base + endpoint, json.dumps(body).encode(),
                      headers={"Content-Type": "application/json"})
    with urlopen(request, timeout=120) as response:
        return json.load(response)


def evaluate(base, endpoint, cases, top_k, topic=None):
    rows = []
    for case in cases:
        start = perf_counter()
        expected = case["source"]
        if expected is None:
            scope = "unanswerable"
        elif topic and expected != f"course/{topic}":
            scope = "out_of_topic"
        else:
            scope = "in_scope"
        row = {"question": case["question"], "expectedDocumentId": expected, "scope": scope,
               "semanticScore": None}
        try:
            reply = call(base, endpoint, case["question"], top_k, topic)
            sources = reply["sources"]
            hits = {s["documentId"] for s in sources}
            candidates = {s["id"] for s in sources}
            row.update(
                reply=reply,
                hitAtK=expected in hits if scope == "in_scope" else None,
                validCitations=reply["status"] == "answered" and bool(reply["citations"])
                and set(reply["citations"]).issubset(candidates),
                correctRefusal=reply["status"] == "refused" if scope != "in_scope" else None,
            )
        except (OSError, ValueError, KeyError) as error:
            row["error"] = str(error)
            row["hitAtK"] = False if scope == "in_scope" else None
            row["correctRefusal"] = False if scope != "in_scope" else None
        row["requestMillis"] = round((perf_counter() - start) * 1000)
        rows.append(row)
    targets = [row for row in rows if row["scope"] == "in_scope"]
    hits = sum(row["hitAtK"] for row in targets)
    out_of_topic = [row for row in rows if row["scope"] == "out_of_topic"]
    out_of_topic_refusals = sum(row["correctRefusal"] for row in out_of_topic)
    unanswerable = [row for row in rows if row["scope"] == "unanswerable"]
    unanswerable_refusals = sum(row["correctRefusal"] for row in unanswerable)
    return {
        "topK": top_k, "topic": topic, "hits": hits, "gradedRetrievalCases": len(targets),
        "hitAtK": hits / len(targets) if targets else None,
        "invalidCitations": sum(row.get("reply", {}).get("status") == "invalid_citation" for row in rows),
        "correctRefusals": unanswerable_refusals,
        "outOfTopicCases": len(out_of_topic),
        "outOfTopicRefusals": out_of_topic_refusals,
        "outOfTopicRefusalRate": out_of_topic_refusals / len(out_of_topic) if out_of_topic else None,
        "unanswerableCases": len(unanswerable),
        "unanswerableRefusals": unanswerable_refusals,
        "errors": sum("error" in row for row in rows), "cases": rows,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", default="http://127.0.0.1:8115")
    parser.add_argument("--compare", action="store_true", help="run the chapter 16 experiments")
    parser.add_argument("--top-k", type=int, choices=range(1, 11), default=3)
    parser.add_argument("--model", help="model and version for the experiment report")
    parser.add_argument("--output", type=Path, default=Path("/tmp/spring-ai-advanced-evaluation.json"))
    args = parser.parse_args()
    fixture = ROOT / "docs/evaluation-cases.json"
    cases = json.loads(fixture.read_text())
    result = {"model": args.model, "fixtureSha256": hashlib.sha256(fixture.read_bytes()).hexdigest(),
              "baseline": evaluate(args.base, "/knowledge/ask", cases, args.top_k)}
    if args.compare:
        result["modular"] = evaluate(args.base, "/knowledge/modular", cases, args.top_k)
        result["rewrite"] = evaluate(args.base, "/knowledge/modular?rewrite=true", cases, args.top_k)
        result["topicFilter"] = evaluate(args.base, "/knowledge/modular", cases, args.top_k, "rag")
    args.output.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n")
    print(args.output)
    return int(any(group["errors"] for group in result.values() if isinstance(group, dict)))


if __name__ == "__main__":
    raise SystemExit(main())
