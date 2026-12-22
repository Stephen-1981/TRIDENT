'use strict';
const fs=require('node:fs'),https=require('node:https'),path=require('node:path');
const root=path.resolve(process.argv[2]||''),mode=process.argv[3];
if(!path.basename(root).startsWith('trident-device-send-')||!['unauthorized','duplicate'].includes(mode))throw Error('test probe args');
const pair=JSON.parse(fs.readFileSync(path.join(root,'pair.json')));
const body=mode==='duplicate'?fs.readFileSync(path.join(root,'transaction.json')):Buffer.from('{}');
const req=https.request({hostname:'127.0.0.1',port:19473,path:'/v1/test-submit',method:'POST',ca:fs.readFileSync(path.join(root,'tls-good.crt')),
    minVersion:'TLSv1.2',rejectUnauthorized:true,headers:{'content-type':'application/json','content-length':body.length,authorization:'Bearer '+(mode==='duplicate'?pair.submitToken:'unauthorized')}},
    res=>{
        let size=0,parts=[];
        res.on('data',b=>{size+=b.length;if(size>1024)req.destroy(Error('response bound'));else parts.push(b)});
        res.on('end',()=>{
            if(mode==='unauthorized'){if(res.statusCode!==403)process.exitCode=1;return}
            try{if(res.statusCode!==200||JSON.parse(Buffer.concat(parts).toString('utf8')).status!=='queued')process.exitCode=1}
            catch{process.exitCode=1}
        });
    });
req.on('error',()=>{console.error('Pinned HTTPS probe failed');process.exitCode=1});
req.setTimeout(8000,()=>req.destroy(Error('deadline')));
req.end(body);
