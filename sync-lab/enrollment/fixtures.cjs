'use strict';
// Disposable fixtures only. Never print enrollment bytes, keys or tokens.
const fs=require('node:fs'),path=require('node:path'),crypto=require('node:crypto'),assert=require('node:assert/strict');
const {encode,fingerprint,privateHost}=require('./envelope.cjs');
const dir=process.argv[2];
if(!dir)throw Error('fixture directory required');
const cert=new crypto.X509Certificate(fs.readFileSync(path.join(dir,'leaf.pem'))).raw;
const wrongCert=new crypto.X509Certificate(fs.readFileSync(path.join(dir,'wrong.pem'))).raw;
const signingKey=crypto.generateKeyPairSync('ec',{namedCurve:'prime256v1'}).publicKey.export({type:'spki',format:'der'});
const wrongKey=crypto.generateKeyPairSync('ec',{namedCurve:'secp384r1'}).publicKey.export({type:'spki',format:'der'});
const now=Date.now(),fixture={host:'127.0.0.1',expiresMs:now+3600000,first:'a'.repeat(80),recipient:'nolgar1'+'a'.repeat(100),signingKey,tlsCert:cert,submitToken:crypto.randomBytes(32)};
const raw=encode(fixture,now);
for(const patch of [{host:'8.8.8.8'},{host:'0177.0.0.1'},{host:'127.0.0.2'},{host:'192.168.1.7'},{expiresMs:now-1},{expiresMs:now+86400001},{first:'f'.repeat(79)},{recipient:'mainnet1aaa'},{signingKey:wrongKey},{tlsCert:wrongCert},{submitToken:Buffer.alloc(31)}])assert.throws(()=>encode({...fixture,...patch},now));
for(const h of ['127.0.0.1','10.0.0.1','172.16.0.1','172.31.255.1','192.168.1.1'])assert.equal(privateHost(h),true);
for(const h of ['localhost','127.0.0.2','169.254.1.2','172.32.1.2','192.169.1.1','1.1.1.1','127.0.0.01','https://127.0.0.1','127.0.0.1/'])assert.equal(privateHost(h),false);
const write=(name,contents)=>fs.writeFileSync(path.join(dir,name),contents,{mode:0o600,flag:'wx'});
write('valid.pair',raw);write('fingerprint',fingerprint(raw));write('now',String(now));
write('wrong-key',wrongKey.toString('base64'));write('wrong-cert',wrongCert.toString('base64'));
console.log('TRIDENT_PRIVATE_ENROLLMENT_HOST_PARSER_OK');
