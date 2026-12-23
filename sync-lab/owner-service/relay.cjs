'use strict';
// REVIEW PROTOTYPE: private owner regtest relay. No direct node RPC here.
// Assumes an isolated, independently verified fixture worker and its supervisor.
const fs=require('node:fs'),path=require('node:path'),https=require('node:https'),crypto=require('node:crypto'),os=require('node:os');
const {makePair,signer,MAX_BYTES}=require('../protocol.cjs');
const {encode,fingerprint,privateHost}=require('../enrollment/envelope.cjs');
let startupStage='arguments';
const safeCode=e=>['EACCES','EPERM','ENOENT','EEXIST','EADDRINUSE','ELOOP','EISDIR','ENOTDIR','EMFILE','ENOSPC','ERR_OSSL_X509_KEY_VALUES_MISMATCH'].includes(e?.code)?e.code:'REJECTED';
function startupMark(stage){startupStage=stage;console.log('TRIDENT_OWNER_START_'+stage)}
function startupFail(e){console.error('TRIDENT_OWNER_START_FAILED_'+startupStage+'_'+safeCode(e));}
process.on('uncaughtException',e=>{startupFail(e);process.exit(1)});
function need(ok,category){if(!ok){if(category)console.error('TRIDENT_OWNER_READ_REJECTED_'+category);throw Error('owner relay unavailable')}}
const [rootArg,host='127.0.0.1',peer='127.0.0.1']=process.argv.slice(2);
need(rootArg&&privateHost(host)&&privateHost(peer));
need(host==='127.0.0.1'&&peer==='127.0.0.1');
startupMark('ROOT');
const root=path.resolve(rootArg),st=fs.statSync(root);
need(st.isDirectory()&&(st.mode&0o077)===0&&st.uid===process.getuid());
const file=n=>path.join(root,n);
function read(n,max){
 const p=file(n),fd=fs.openSync(p,fs.constants.O_RDONLY|fs.constants.O_NOFOLLOW);
 try{const s=fs.fstatSync(fd);need(s.isFile(),'NOT_REGULAR');need(s.size>0&&s.size<=max,'SIZE_BOUND');need((s.mode&0o077)===0,'MODE_PRIVATE');need(s.uid===process.getuid(),'UID_OWNER');const bytes=fs.readFileSync(fd);need(bytes.length===s.size,'SHORT_READ');return bytes}
 finally{fs.closeSync(fd)}
}
function cp(h){const c=JSON.parse(read('checkpoint-'+h+'.json',8192));need(c.network==='regtest'&&c.height===h&&/^[0-9a-f]{80}$/.test(c.first)&&/^[0-9a-f]{80}$/.test(c.tip)&&typeof c.recipient==='string'&&/^nolgar1[a-z0-9]{10,4089}$/.test(c.recipient));return c}
startupMark('CHECKPOINT');
const initial=cp(2);startupMark('SIGNER');
const pair=makePair(),sign=signer(pair.privateKey),token=crypto.randomBytes(32);
startupMark('CERT_FILES');
const key=read('tls-good.key',16384),cert=read('tls-good.crt',16384);startupMark('CERT_PARSE');
const leaf=new crypto.X509Certificate(cert);
const expires=Date.now()+15*60*1000;
startupMark('ENVELOPE');
const config=encode({host,expiresMs:expires,first:initial.first,recipient:initial.recipient,signingKey:pair.publicKey.export({type:'spki',format:'der'}),tlsCert:leaf.raw,submitToken:token});
function immutable(n,bytes){
 const fd=fs.openSync(file(n),'wx',0o600);try{fs.writeFileSync(fd,bytes);fs.fsyncSync(fd)}finally{fs.closeSync(fd)}
 // Linux sync the directory containing this exclusive file.
 const d=fs.openSync(root,fs.constants.O_RDONLY|fs.constants.O_DIRECTORY);try{fs.fsyncSync(d)}finally{fs.closeSync(d)}
}
function current(){
 // Producer publishes checkpoint JSON last via atomic rename only after
 // independently observing both nodes and comparing exact wallet block bytes.
 const h=fs.existsSync(file('session.frozen'))?3:2,c=cp(h);
 if(h===3)need(read('session.frozen',16).toString('ascii')==='verified\n');
 need(c.first===initial.first&&c.recipient===initial.recipient&&c.address===initial.address);
 const bytes=read('blocks-'+h+'.json',MAX_BYTES);
 const payload=JSON.parse(bytes.toString('utf8'));
 need(payload.jsonrpc==='2.0'&&payload.id===73&&!payload.error&&payload.result?.blocks?.length===h);
 return {network:'regtest',height:h,tip:c.tip,bytes,tipAt:i=>i===1?initial.first:i===2?initial.tip:i===3&&h===3?c.tip:undefined};
}
function reply(res,status,body){res.writeHead(status,{'content-type':'application/json','cache-control':'no-store','connection':'close'});res.end(JSON.stringify(body))}
async function bounded(req,max){
 if(req.headers['content-length']!==undefined)need(/^(0|[1-9][0-9]*)$/.test(req.headers['content-length'])&&Number(req.headers['content-length'])<=max);
 const chunks=[];let n=0;for await(const b of req){n+=b.length;need(n<=max);chunks.push(b)}need(n>0);return Buffer.concat(chunks);
}
startupMark('HTTPS');
const server=https.createServer({key,cert,minVersion:'TLSv1.2',requestTimeout:8000,headersTimeout:5000,maxHeaderSize:4096},async(req,res)=>{
 try{
  need(Date.now()<expires&&req.socket.remoteAddress===peer&&req.method==='POST'&&req.headers['content-type']==='application/json');
  if(req.url==='/v1/checkpoint'){
   const body=JSON.parse((await bounded(req,512)).toString('utf8'));
   const snap=current(),answer=sign(body,snap);
   console.log('TRIDENT_OWNER_CHECKPOINT_'+snap.height+'_PRIOR_'+body.afterHeight);
   return reply(res,200,answer);
  }
  need(req.url==='/v1/test-submit');
  const auth=req.headers.authorization,expected='Bearer '+token.toString('hex');
  if(typeof auth!=='string'||auth.length!==expected.length||!crypto.timingSafeEqual(Buffer.from(auth),Buffer.from(expected))){console.log('TRIDENT_OWNER_SUBMIT_UNAUTHORIZED');return reply(res,403,{error:'not authorized'})}
  const raw=await bounded(req,MAX_BYTES),p=JSON.parse(raw.toString('utf8'));
  need(Object.keys(p).sort().join(',')==='kernel,proof'&&p.kernel?.inputs?.length===1&&p.kernel?.outputs?.length===1&&p.kernel.coinbase===null&&typeof p.proof==='string'&&/^0x[0-9a-f]{16,64}$/i.test(p.proof));
  if(fs.existsSync(file('transaction.json'))){
   need(read('transaction.json',MAX_BYTES).equals(raw));
   console.log('TRIDENT_OWNER_SUBMIT_DUPLICATE');
  }else{
   need(current().height===2);
   // Publication must be atomic; the isolated worker only polls final name.
   // If the temp exists after a crash this session is permanently unavailable.
   immutable('owner-submit.tmp',raw);
   fs.linkSync(file('owner-submit.tmp'),file('transaction.json'));
   const d=fs.openSync(root,fs.constants.O_RDONLY|fs.constants.O_DIRECTORY);try{fs.fsyncSync(d)}finally{fs.closeSync(d)}
   fs.unlinkSync(file('owner-submit.tmp'));
   console.log('TRIDENT_OWNER_SUBMIT_QUEUED_ONCE');
  }
  return reply(res,200,{status:'queued',sha256:crypto.createHash('sha256').update(raw).digest('hex')});
 }catch{if(!res.headersSent&&!res.destroyed)reply(res,400,{error:'private test unavailable'});else res.destroy()}
});
server.maxConnections=4;server.maxRequestsPerSocket=1;server.setTimeout(10000,s=>s.destroy());
server.once('error',e=>{startupFail(e);process.exitCode=1});
startupMark('BIND');
server.listen(19473,host,()=>{
 startupMark('PUBLISH');
 try{immutable('pair.envelope',config);immutable('pair.fingerprint',Buffer.from(fingerprint(config),'ascii'));console.log('TRIDENT private session ready, compare this SHA-256 from host console:',fingerprint(config));startupMark('READY');}
 catch(e){startupFail(e);server.close();process.exitCode=1}
 finally{config.fill(0)}
});
const stop=()=>{server.close(()=>{token.fill(0);process.exit(0)});server.closeAllConnections();};
const timer=setTimeout(stop,Math.max(1,expires-Date.now()));timer.unref();
process.on('SIGINT',stop);process.on('SIGTERM',stop);
