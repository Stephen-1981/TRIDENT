'use strict';
// Exercise exact relay marker guard with local dummy fixture metadata, no networking.
const fs=require('node:fs'),path=require('node:path'),vm=require('node:vm'),crypto=require('node:crypto'),assert=require('node:assert/strict');
const bytes=Buffer.from('disposable exact wallet projection');
const c={first:'1'.repeat(80),tip:'2'.repeat(80)};
const canonical={version:1,policy:'native-regtest-mock-v1',height:2,first:c.first,tip:c.tip,walletBytes:bytes.length,walletSha256:crypto.createHash('sha256').update(bytes).digest('hex')};
let marker=canonical;
const source=fs.readFileSync(path.join(__dirname,'relay-validation.cjs'),'utf8');
const check=vm.runInNewContext(source+'\nrequireHostValidation',{crypto,read:(name,max)=>{assert.equal(name,'host-validation-2.json');assert.equal(max,8192);if(!marker)throw Error('missing');return Buffer.from(JSON.stringify(marker))},need:ok=>{if(!ok)throw Error('rejected')}});
assert.doesNotThrow(()=>check(2,c,bytes));
for(const m of [{...canonical,policy:'production'}, {...canonical,height:3}, {...canonical,tip:'0'.repeat(80)}, {...canonical,walletBytes:bytes.length+1}, {...canonical,walletSha256:'0'.repeat(64)}, {...canonical,extra:true}, null]){
  marker=m;assert.throws(()=>check(2,c,bytes));
}
marker=canonical;
assert.throws(()=>check(2,c,Buffer.from('different wallet projection')));
console.log('TRIDENT_OWNER_HOST_VALIDATION_MARKER_NEGATIVES_OK');
