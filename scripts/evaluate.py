#!/usr/bin/env python3
"""固定问题集回归：自动检查来源与接口结构，语义仍需人工评分。会调用真实模型。"""
import argparse,json,urllib.request
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('--base',default='http://localhost:8107');p.add_argument('--output',default='/tmp/spring-ai-evaluation.json');args=p.parse_args()
cases=json.loads((Path(__file__).resolve().parents[1]/'docs/evaluation-cases.json').read_text())
results=[]
for c in cases:
 req=urllib.request.Request(args.base+'/knowledge/ask',data=json.dumps({'question':c['question']}).encode(),headers={'Content-Type':'application/json'})
 try:
  with urllib.request.urlopen(req,timeout=180) as r:data=json.load(r)
  titles=[s['title'] for s in data.get('sources',[])]
  results.append(dict(c,response=data,expected_source_retrieved=any(c['source']==s for s in titles) if c['source'] else None,semantic_score=None))
 except Exception as e:results.append(dict(c,error=str(e)))
Path(args.output).write_text(json.dumps(results,ensure_ascii=False,indent=2));print('结果已写入',args.output,'；请人工填写 semantic_score（0/1/2）。')
