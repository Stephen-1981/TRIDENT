'use strict';
// Pure private regtest envelope builder, no listen/network/file release.
const crypto=require('node:crypto');
const HEADER='TRIDENT-REGTEST-PAIR-V1',MAX=32768,MAX_AGE=86400000;
function requireOk(ok){if(!ok)throw Error('Private test pairing rejected')}
function privateHost(host){
 if(typeof host!=='string')return false;
 const p=host.split('.');
 if(p.length!==4||p.some(v=>!/^(0|[1-9][0-9]{0,2})$/.test(v)||Number(v)>255))return false;
 const [a,b]=p.map(Number);
 return host==='127.0.0.1'||a===10||(a===172&&b>=16&&b<=31)||(a===192&&b===168);
}
function fingerprint(raw){requireOk(Buffer.isBuffer(raw)&&raw.length>0&&raw.length<=MAX);return crypto.createHash('sha256').update(raw).digest('hex')}
function encode({host,expiresMs,first,recipient,signingKey,tlsCert,submitToken},now=Date.now()){
 requireOk(privateHost(host)&&Number.isSafeInteger(expiresMs)&&Number.isSafeInteger(now)&&now>0&&expiresMs>now&&expiresMs-now<=MAX_AGE&&/^[1-9][0-9]{12}$/.test(String(expiresMs)));
 requireOk(typeof first==='string'&&/^[0-9a-f]{80}$/.test(first)&&typeof recipient==='string'&&/^nolgar1[a-z0-9]{10,4089}$/.test(recipient));
 requireOk(Buffer.isBuffer(signingKey)&&signingKey.length<=512&&Buffer.isBuffer(tlsCert)&&tlsCert.length<=16384&&Buffer.isBuffer(submitToken)&&submitToken.length===32);
 const publicKey=crypto.createPublicKey({key:signingKey,format:'der',type:'spki'});
 requireOk(publicKey.asymmetricKeyType==='ec'&&publicKey.asymmetricKeyDetails.namedCurve==='prime256v1'&&publicKey.export({type:'spki',format:'der'}).equals(signingKey));
 const certificate=new crypto.X509Certificate(tlsCert);
 requireOk(certificate.raw.equals(tlsCert)&&certificate.subject===certificate.issuer&&certificate.verify(certificate.publicKey)&&certificate.checkIP(host)===host&&
   certificate.publicKey.asymmetricKeyType==='rsa'&&certificate.publicKey.asymmetricKeyDetails.modulusLength>=2048&&Date.parse(certificate.validFrom)<=now&&Date.parse(certificate.validTo)>=expiresMs);
 const raw=Buffer.from([HEADER,'host='+host,'port=19473','expiresMs='+expiresMs,'first='+first,'recipient='+recipient,'signingKey='+signingKey.toString('base64'),'tlsCert='+tlsCert.toString('base64'),'submitToken='+submitToken.toString('hex'),''].join('\n'),'ascii');
 requireOk(raw.length<=MAX);return raw;
}
module.exports={encode,fingerprint,privateHost};
