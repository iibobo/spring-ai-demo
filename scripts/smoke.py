#!/usr/bin/env python3
"""真实 Spring Boot 进程 + 本地 OpenAI 协议桩；不读取 .env、不调用云端。"""
import json, os, subprocess, threading, time, urllib.request, urllib.error, tempfile, sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
requests=[]
class Model(BaseHTTPRequestHandler):
 def log_message(self,*args): pass
 def do_POST(self):
  data=json.loads(self.rfile.read(int(self.headers['Content-Length'])))
  requests.append((self.path,data))
  if self.path.endswith('/embeddings'):
   inputs=data['input'];inputs=[inputs] if isinstance(inputs,str) else inputs
   result={'object':'list','model':'embedding-3','data':[{'object':'embedding','index':i,'embedding':[1.0]+[0.0]*1023} for i,_ in enumerate(inputs)],'usage':{'prompt_tokens':4,'total_tokens':4}}
  else:
   messages=data['messages'];text=json.dumps(messages,ensure_ascii=False)
   if data.get('stream'):
    self.send_response(200);self.send_header('Content-Type','text/event-stream');self.end_headers()
    for token in ['Spring ','AI']:
     chunk={'id':'mock','object':'chat.completion.chunk','created':1,'model':'mock','choices':[{'index':0,'delta':{'content':token},'finish_reason':None}]}
     self.wfile.write(('data: '+json.dumps(chunk)+'\n\n').encode())
    self.wfile.write(b'data: [DONE]\n\n');return
   content='本地协议模拟回答'
   if 'estimatedHours' in text:content=json.dumps({'topic':'Spring AI','steps':['调用模型','验收'],'estimatedHours':2})
   elif 'Decision' in text or ('finish' in text and 'action' in text):
    content=json.dumps({'action':'course','argument':'rag'}) # 强制一直调用，验证步数上限
   elif '我叫什么' in text:
    content='小林' if '小林' in text else '不知道'
   message={'role':'assistant','content':content};reason='stop'
   # 真正触发 Spring AI 工具执行循环，而非仅返回一段看似正确的文字。
   tools=data.get('tools',[])
   if tools and not any(m.get('role')=='tool' for m in messages):
    name=next((t['function']['name'] for t in tools if 'course' in t['function']['name'].lower()),tools[0]['function']['name'])
    message={'role':'assistant','content':None,'tool_calls':[{'id':'call_1','type':'function','function':{'name':name,'arguments':'{"topic":"rag"}'}}]};reason='tool_calls'
   result={'id':'mock','object':'chat.completion','created':1,'model':'mock','choices':[{'index':0,'message':message,'finish_reason':reason}],'usage':{'prompt_tokens':10,'completion_tokens':5,'total_tokens':15}}
  payload=json.dumps(result).encode();self.send_response(200);self.send_header('Content-Type','application/json');self.send_header('Content-Length',str(len(payload)));self.end_headers();self.wfile.write(payload)
def call(port,path,body=None,method=None,headers=None):
 raw=None if body is None else json.dumps(body).encode()
 req=urllib.request.Request(f'http://127.0.0.1:{port}{path}',data=raw,headers=headers or {'Content-Type':'application/json'},method=method)
 try:
  with urllib.request.urlopen(req,timeout=30) as r:return r.status,r.read().decode()
 except urllib.error.HTTPError as e:return e.code,e.read().decode()
def start(module,port,extra=None):
 env=dict(os.environ,ZHIPU_API_KEY='offline-test',ZHIPU_BASE_URL=f'http://127.0.0.1:{server.server_port}',SERVER_PORT=str(port))
 env.update(extra or {})
 log=tempfile.TemporaryFile(mode='w+')
 p=subprocess.Popen(['java','-jar',str(ROOT/module/'target'/f'{module}-1.0.0-SNAPSHOT.jar')],env=env,stdout=log,stderr=log)
 for _ in range(120):
  if p.poll() is not None:log.seek(0);raise AssertionError(f'{module} failed:\n'+log.read()[-10000:])
  try:call(port,'/');return p,log
  except (OSError,TimeoutError):time.sleep(.25)
 p.terminate();raise AssertionError(f'{module} startup timeout')
def stop(p,log):
 p.terminate()
 try:p.wait(timeout=10)
 except subprocess.TimeoutExpired:p.kill();p.wait()
 log.close()
server=ThreadingHTTPServer(('127.0.0.1',0),Model);threading.Thread(target=server.serve_forever,daemon=True).start()
tests=[('chapter-01-chat','/chat',{'question':'你好'}),('chapter-02-prompts','/explain',{'topic':'Java','level':2}),('chapter-03-structured','/plan',{'question':'学习计划'}),('chapter-04-streaming','/stream?question=SpringAI',None),('chapter-05-memory','/conversations/a/chat',{'question':'我叫小林'}),('chapter-06-tools','/tools/chat',{'question':'查询rag课程'}),('chapter-09-observability','/chat',{'question':'你好'}),('chapter-12-vision','/vision',None),('chapter-13-agent','/agent',{'question':'学习rag'})]
if '--database-only' in sys.argv: tests=[]
try:
 for n,(module,path,body) in enumerate(tests):
  p,log=start(module,18200+n)
  try:
   if module=='chapter-12-vision':
    boundary='SmokeBoundary';png=bytes.fromhex('89504e470d0a1a0a')
    raw=b'--'+boundary.encode()+b'\r\nContent-Disposition: form-data; name="image"; filename="a.png"\r\nContent-Type: image/png\r\n\r\n'+png+b'\r\n--'+boundary.encode()+b'--\r\n'
    req=urllib.request.Request(f'http://127.0.0.1:{18200+n}/vision',data=raw,headers={'Content-Type':'multipart/form-data; boundary='+boundary})
    with urllib.request.urlopen(req) as r:assert r.status==200
    assert 'image_url' in json.dumps(requests[-1][1])
   else:
    status,text=call(18200+n,path,body);assert status==200,(module,status,text)
    if n==2:assert json.loads(text)['estimatedHours']==2
    if n==3:assert 'event:token' in text and 'event:done' in text,text
    if n==4:
     assert '小林' in call(18200+n,'/conversations/a/chat',{'question':'我叫什么'})[1]
     assert '不知道' in call(18200+n,'/conversations/b/chat',{'question':'我叫什么'})[1]
     assert call(18200+n,'/conversations/a',method='DELETE')[0]==200
     assert '不知道' in call(18200+n,'/conversations/a/chat',{'question':'我叫什么'})[1]
    if n==5:assert any(m.get('role')=='tool' for m in requests[-1][1]['messages'])
    if n==6:
     assert call(18200+n,'/actuator/health')[0]==200
     codes=[call(18200+n,'/chat',{'question':''})[0] for _ in range(21)]
     assert 429 in codes,codes
    if n==8:assert json.loads(text)['exhausted'] and len(json.loads(text)['trace'])==4
   if n==0:assert call(18200+n,path,{'question':''})[0]==400
   print('PASS',module,flush=True)
  finally:stop(p,log)
 if '--database' in sys.argv or '--database-only' in sys.argv:
  for module,port in [('chapter-07-rag',18230),('chapter-14-assistant',18231)]:
   p,log=start(module,port)
   try:
    status,text=call(port,'/knowledge/ingest',method='POST');assert status==200,(status,text)
    assert json.loads(text)['chunks']==4
    assert call(port,'/knowledge/ingest',method='POST')[0]==200
    status,imported=call(port,'/knowledge/documents',{'documentId':'smoke-notes','text':'依赖注入由容器创建对象。'})
    assert status==200 and json.loads(imported)['chunks']==1,(status,imported)
    assert call(port,'/knowledge/documents',{'documentId':'invalid id','text':'测试'})[0]==400
    status,text=call(port,'/knowledge/ask',{'question':'什么是RAG'});assert status==200,(status,text)
    assert len(json.loads(text)['sources'])>0
    if module=='chapter-07-rag':
     assert call(port,'/knowledge/ask',{'question':'什么是RAG','topK':0})[0]==400
    if module=='chapter-14-assistant':
     assert call(port,'/workflow',{'question':'学习RAG'})[0]==200
     assert call(port,'/agent',{'question':'学习RAG'})[0]==200
     assert call(port,'/actuator/health')[0]==200
    print('PASS',module,'real pgvector ingest/upsert/retrieval',flush=True)
   finally:stop(p,log)
  for module,port in [('chapter-08-persistence',18232),('chapter-14-assistant',18233)]:
   p,log=start(module,port)
   try:
    assert call(port,'/conversations/smoke-persistence',method='DELETE')[0]==200
    assert call(port,'/conversations/smoke-persistence/chat',{'question':'我叫小林'})[0]==200
   finally:stop(p,log)
   p,log=start(module,port)
   try:
    status,text=call(port,'/conversations/smoke-persistence/chat',{'question':'我叫什么'})
    assert status==200 and '小林' in text,(status,text)
    assert call(port,'/conversations/smoke-persistence',method='DELETE')[0]==200
    status,text=call(port,'/conversations/smoke-persistence/chat',{'question':'我叫什么'})
    assert status==200 and '不知道' in text,(status,text)
    assert call(port,'/conversations/smoke-persistence',method='DELETE')[0]==200
    print('PASS',module,'JDBC session survives application restart and clears on DELETE',flush=True)
   finally:stop(p,log)
 # MCP 两端使用真实协议握手、工具发现与远程执行。
 p,log=start('chapter-10-mcp-server',8110)
 try:
  c,clog=start('chapter-11-mcp-client',18220)
  try:
   status,text=call(18220,'/mcp/tools');assert status==200 and 'course' in text.lower(),text
   status,text=call(18220,'/mcp/chat',{'question':'查询rag课程'});assert status==200,(status,text)
   assert any(m.get('role')=='tool' for m in requests[-1][1]['messages'])
   print('PASS MCP Server + Client discovery and remote tool execution',flush=True)
   if '--database' in sys.argv or '--database-only' in sys.argv:
    integrated,ilog=start('chapter-14-assistant',18240,{'SPRING_PROFILES_ACTIVE':'mcp'})
    try:
     status,tools=call(18240,'/mcp/tools');assert status==200 and 'course' in tools.lower(),(status,tools)
     assert call(18240,'/mcp/chat',{'question':'查询rag课程'})[0]==200
     assert 'event:done' in call(18240,'/stream?question=SpringAI')[1]
     print('PASS chapter-14-assistant optional MCP profile and streaming',flush=True)
    finally:stop(integrated,ilog)
  finally:stop(c,clog)
 finally:stop(p,log)
 print('All offline smoke checks passed. Cloud model quality is not tested.')
finally:server.shutdown()
