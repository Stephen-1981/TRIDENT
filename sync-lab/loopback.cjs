'use strict';
// CI host only, bind exclusively to loopback in an isolated network namespace.
// The adapter must obtain the agreed public checkpoint from two actual nodes.
const http=require('node:http');
const {MAX_BYTES}=require('./protocol.cjs');
function readLimited(stream,max){
  return new Promise((resolve,reject)=>{
    let chunks=[],size=0;
    stream.on('data',chunk=>{
      size+=chunk.length;
      if(size>max){stream.destroy();reject(Error('sync size limit'))}
      else chunks.push(chunk)
    });
    stream.on('end',()=>resolve(Buffer.concat(chunks)));
    stream.on('error',reject);
  });
}
function createServer(sign,readSnapshot){
  if(typeof sign!=='function'||typeof readSnapshot!=='function')throw Error('missing trusted test adapter');
  const server=http.createServer({requestTimeout:6000,headersTimeout:5000},async(req,res)=>{
    try{
      if(req.socket.remoteAddress!=='127.0.0.1'||req.method!=='POST'||req.url!=='/v1/checkpoint'||
        req.headers['content-type']!=='application/json')throw Error('invalid sync request');
      const request=JSON.parse((await readLimited(req,512)).toString('utf8'));
      const result=sign(request,await readSnapshot());
      res.writeHead(200,{'content-type':'application/json','cache-control':'no-store'});
      res.end(JSON.stringify(result));
    }catch{
      if(!res.destroyed){res.writeHead(400,{'content-type':'application/json','cache-control':'no-store'});res.end('{"error":"test checkpoint unavailable"}')}
    }
  });
  return {
    listen:()=>new Promise((resolve,reject)=>{server.once('error',reject);server.listen(0,'127.0.0.1',()=>{server.off('error',reject);resolve(server.address().port)})}),
    close:()=>new Promise((resolve,reject)=>server.close(e=>e?reject(e):resolve()))
  }
}
async function requestCheckpoint(port,verify,validate){
  if(!Number.isInteger(port)||port<1||port>65535)throw Error('invalid loopback port');
  const response=await fetch('http://127.0.0.1:'+port+'/v1/checkpoint',{method:'POST',redirect:'error',headers:{'content-type':'application/json'},body:JSON.stringify(verify.challenge()),signal:AbortSignal.timeout(8000)});
  if(response.status!==200||response.headers.get('content-type')!=='application/json'||!response.body)throw Error('test checkpoint unavailable');
  const reader=response.body.getReader(),chunks=[];let size=0;
  for(;;){
    const {done,value}=await reader.read();if(done)break;
    size+=value.length;if(size>4*Math.ceil(MAX_BYTES/3)+4096){await reader.cancel();throw Error('sync response too large')}
    chunks.push(Buffer.from(value))
  }
  return verify.accept(JSON.parse(Buffer.concat(chunks).toString('utf8')),validate);
}
module.exports={createServer,requestCheckpoint};
