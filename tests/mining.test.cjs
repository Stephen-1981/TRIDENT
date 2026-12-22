'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const {catalogue, readClore, modelCost} = require('../mining/market.cjs');
const server = {id:6, owner:4, mrl:73, rented:false,
  specs:{gpu:'1x NVIDIA GeForce GTX 1080 Ti',net:{cc:'CZ'}},
  price:{on_demand:{bitcoin:0.00001},spot:{bitcoin:0.000001}}};
test('only a single GET, with a fixed origin and no redirects or identity fields', async () => {
  let calls = 0;
  const result = await readClore('fixture', async (url, opts) => {
    calls++;
    assert.equal(url,'https://api.clore.ai/v1/marketplace');
    assert.equal(opts.headers.auth,'fixture');
    assert.equal(opts.method,'GET');
    assert.equal(opts.redirect,'error');
    return new Response(JSON.stringify({code:0,servers:[server]}));
  });
  assert.equal(calls,1);
  assert.deepEqual(result,[{gpu:server.specs.gpu,maxHours:73,listedSats:1000,
    billingPeriod:'unverified',miningAllowed:'unverified',bookable:false}]);
});
test('reject unavailable, incomplete or sub-satoshi offers', () => {
  assert.deepEqual(catalogue({code:0,servers:[null,...[{rented:true},{rented:null},
    {mrl:-1},{price:{}},{price:{on_demand:{bitcoin:1e-9}}},{specs:{gpu:'<script>'}}]
    .map(patch=>({...server,...patch}))]}),[]);
});
test('auth, oversize, invalid JSON and transport errors fail closed without key disclosure', async () => {
  for (const request of [()=>new Response('{"code":3}'),()=>new Response('fixture',{status:403}),
    ()=>new Response('fixture'),()=>new Response(' '.repeat(4194305)),()=>{throw Error('fixture')}])
    await assert.rejects(readClore('fixture',request),{message:'Marketplace unavailable'});
  await assert.rejects(readClore(''),/invalid key/);
});
const example = {dailySats:1001,feeSats:10,hours:6,maxHours:8,capSats:261,expiresMs:101};
test('round fractional satoshis up, add fee and allow exact budget only as simulation', () => {
  assert.deepEqual(modelCost(example,100),{totalSats:261,simulation:true,bookable:false});
  assert.throws(()=>modelCost({...example,capSats:260},100),/Budget exceeded/);
});
test('no stale, overlong, fractional or missing-fee estimates and no implicit daily rate', () => {
  for (const patch of [{expiresMs:100},{hours:9},{hours:0.5},{feeSats:undefined},{dailySats:undefined}])
    assert.throws(()=>modelCost({...example,...patch},100),/Invalid/);
});
