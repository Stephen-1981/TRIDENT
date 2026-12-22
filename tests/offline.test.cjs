const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const scope='https://stephen-1981.github.io/TRIDENT/outputs/';
const app=scope+'Trident-Voyage.html';
function worker(){
 const hooks={},files=new Map();
 const self={registration:{scope},addEventListener:(name,fn)=>hooks[name]=fn,skipWaiting(){}};
 const cache={
  addAll:async requests=>requests.forEach(req=>files.set(req.url,'installed')),
  match:async key=>files.get(key),
  put:async (key,value)=>files.set(key,value)
 };
 let online=false;
 const fetch=async()=>{if(!online)throw Error('offline');return {ok:true,clone:()=> 'updated'}};
 vm.runInNewContext(fs.readFileSync('outputs/sw.js','utf8'),{self,caches:{open:async()=>cache},URL,Request,Response,fetch});
 return {
  async install(){let job;hooks.install({waitUntil:p=>job=p});await job},
  get(url,method='GET'){let result;hooks.fetch({request:new Request(url,{method}),respondWith:p=>result=p});return result},
  connect(flag){online=flag}
 }
}
test('bookmark and invitation share the public offline copy',async()=>{
 const w=worker();await w.install();
 const url=app+'?v=0.3.7';
 assert.equal(await w.get(url),'installed');
 w.connect(true);await w.get(url);w.connect(false);
 assert.equal(await w.get(app),'updated');
 assert.equal(await w.get(url),'updated')
});
test('unknown queries, private batches and writes bypass the worker',async()=>{
 const w=worker();await w.install();
 for(const url of [app+'?v=0.3.7&private=1',scope+'Trident.html',app+'?request=demo',app+'?v=unknown'])assert.equal(w.get(url),undefined);
 assert.equal(w.get(app,'POST'),undefined)
});
