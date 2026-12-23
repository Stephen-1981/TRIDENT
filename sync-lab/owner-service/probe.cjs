'use strict';
const fs=require('node:fs'),https=require('node:https'),path=require('node:path'),crypto=require('node:crypto');
const root=path.resolve(process.argv[2]||''),mode=process.argv[3];
if(!path.basename(root).startsWith('trident-device-send-')||!['unauthorized','duplicate','different'].includes(mode))throw Error('owner test probe args');
const fields=Object.fromEntries(fs.readFileSync(path.join(root,'pair.envelope'),'utf8').trim().split('\n').slice(1).map(x=>[x.slice(0,x.indexOf('=')),x.slice(x.indexOf('=')+1)]));
const file=path.join(root,'transaction.json'),original=mode==='unauthorized'?null:fs.readFileSync(file);
const body=mode==='unauthorized'?Buffer.from('{}'):mode==='duplicate'?original:Buffer.concat([original,Buffer.from('\n')]);
const req=https.request({hostname:'127.0.0.1',port:19473,path:'/v1/test-submit',method:'POST',ca:fs.readFileSync(path.join(root,'tls-good.crt')),
    minVersion:'TLSv1.2',rejectUnauthorized:true,headers:{'content-type':'application/json','content-length':body.length,authorization:'Bearer '+(mode==='unauthorized'?'unauthorized':fields.submitToken)}},
    res=>{
        let size=0,parts=[];
        res.on('data',b=>{size+=b.length;if(size>1024)req.destroy(Error('response bound'));else parts.push(b)});
        res.on('end',()=>{
            try{
                if(mode==='unauthorized'){if(res.statusCode!==403||fs.existsSync(file))throw Error('unauthorized mutation');return}
                if(!fs.readFileSync(file).equals(original))throw Error('queue mutation');
                if(mode==='different'){if(res.statusCode!==400)throw Error('different bytes accepted');return}
                const ack=JSON.parse(Buffer.concat(parts).toString('utf8'));
                if(res.statusCode!==200||ack.status!=='queued'||ack.sha256!==crypto.createHash('sha256').update(body).digest('hex'))throw Error('duplicate ack');
            }catch{console.error('Owner test probe rejected expected outcome');process.exitCode=1}
        });
    });
req.on('error',()=>{console.error('Pinned HTTPS owner probe failed');process.exitCode=1});
req.setTimeout(8000,()=>req.destroy(Error('deadline')));
req.end(body);
