const fs=require('fs'),vm=require('vm'),assert=require('assert/strict');
const marketSource=fs.readFileSync('work/market.js','utf8');
const invite=marketSource.match(/const shareSite='([^']+)'/)[1];
const qr=require('./qr.js')(0,'M');qr.addData(invite);qr.make();
const size=qr.getModuleCount();
assert.equal(size,33,'Review card margins if the invitation URL changes');
const matrix=Array.from({length:size},(_,y)=>Array.from({length:size},(_,x)=>Number(qr.isDark(y,x))).join(''));
const html=fs.readFileSync('work/voyage.html','utf8').replace('TOKENIMAGE',fs.readFileSync('work/npt.webp').toString('base64')).replace('/*MARKET*/',()=>marketSource.replace('/*INVITE_MATRIX*/[]',JSON.stringify(matrix))).replace('/*COMPASS*/',()=>fs.readFileSync('work/compass.js','utf8')).replace('HEROPIC',fs.readFileSync('work/hero.jpg').toString('base64')).replace('COURTPIC',fs.readFileSync('work/court.jpg').toString('base64'));
const els={'pay-send':{setAttribute(){}},'pay-receive':{setAttribute(){}},'pay-swap':{setAttribute(){}}},ctx=vm.createContext({document:{getElementById:id=>els[id]??={innerHTML:''},querySelectorAll:()=>[]},setInterval(){},URL,Blob,atob});
function run(code){return vm.runInContext(code,ctx)}
run(html.split('<script>')[1].split('</script>')[0]);
function test(s,t){run(s);assert.ok(els.panel.innerHTML.includes(t),t);for(const [,a] of els.panel.innerHTML.matchAll(/on(?:click|change)="([^"]+)"/g))new Function(a)}
test('','Pollywog');assert.equal(run("updatePass(6,'A','transfer')"),false);test('step=1;render()','Receive your first');
for(const source of ['Wallet transfer','SafeTrade withdrawal']){
 test("choose('"+source+"')",'Awaiting confirmation');
 assert.equal(run('rank()'),'Pollywog');
 test('confirmDemo();confirmDemo()','You crossed');
 assert.equal(run('rank()'),'Shellback');
 test('tab(1)','2.00 NPT available');
 assert.ok(!els.panel.innerHTML.includes('session P&amp;L'));
 run("source='';step=1;tab(0)")
}
run("choose('wNPT');confirmDemo()");assert.equal(run('rank()'),'Pollywog');
test("choose('Mining')",'Rent a miner');test('start()','Mining in progress');test('finish(false)','Rent a miner');test('rate=35;start();finish(true);collect()','You crossed');assert.equal(run('rank()'),'Shellback');
run('answerBadge(3,0)');assert.equal(run('extras.size'),0);test('openChecks();answerLesson(0,1)','Royal Doctor');assert.equal(run('passed'),0);
ctx.localStorage={data:null,getItem(){return this.data},setItem(k,v){this.data=v},removeItem(){this.data=null}};
test('keepLog(true);answerLesson(0,0);answerLesson(0,0)','Triton');
assert.equal(run('passed'),1);
test('passed=0;restoreLog();render()','1 of 3');
test('answerLesson(1,1)','Proteus');
els.induction={open:false,count:0,showModal(){this.open=true;this.count++},close(){this.open=false}};
const realCompass=ctx.compass;ctx.compass=()=>{};
run('ceremony();answerLesson(2,1)');assert.equal(els.induction.count,0);
test('answerLesson(2,0)','Golden Shellback');
assert.equal(run('rank()'),'Golden Shellback');
assert.ok(els.panel.innerHTML.includes('3 / 6'));
assert.equal(els.induction.count,1);
run('ceremony();leaveCourt(false);render();restoreLog()');assert.equal(els.induction.count,1);
run('ceremony();leaveCourt(false)');assert.equal(els.induction.count,2);ctx.compass=realCompass;
assert.ok(els.panel.innerHTML.includes('Replay my ceremony'));
els.story={open:false,showModal(){this.open=true}};
run('tab(3);inspectBadge(3);answerBadge(3,1)');assert.equal(run('extras.size'),0);
test('answerBadge(3,0);answerBadge(3,0)','4 / 6');
test('answerBadge(4,1);answerBadge(5,1)','6 / 6');
assert.equal(run('rank()'),'Golden Shellback');
test('extras.clear();restoreLog();render()','6 / 6');
for(let i=0;i<7;i++){
 ctx.idx=i;
 assert.equal(run("updatePass(idx,'A','transfer')"),true);
 assert.equal(run("updatePass(idx,'A','redeem')"),false);
 assert.equal(run("updatePass(idx,'B','redeem')"),true);
 assert.equal(run("updatePass(idx,'B','transfer')"),true);
 assert.equal(run("updatePass(idx,'A','redeem')"),false);
}
run("updatePass(6,'A','transfer');ownership=titles.map(record);restoreLog()");
assert.equal(run('ownership[6].owner'),'B');assert.equal(run('ownership[6].used'),true);
assert.equal(run('rank()'),'Golden Shellback');
run('keepLog(false)');assert.equal(ctx.localStorage.data,null);
test('tab(1)','Social card');assert.equal(run('cardText()'),'Crossing the Line');assert.equal(run('$(\'pl\').checked=true;cardText()'),'Demo P&L  −$1.10');test('tab(3)','Neptune’s Court');assert.ok(!els.panel.innerHTML.includes('Proteus'));run('tab(2)');assert.ok(els.payForm.innerHTML.includes('Send NPT'));
// Mobile routes must preserve the saved journey, including pending and timed runs.
run("step=1;source='';won=false;passed=0;extras.clear();choose('Wallet transfer');keepLog(true)");
test("tab(4)",'Payment pending');
run("start();source='';step=0;restoreLog()");
assert.equal(run("source"),'Wallet transfer');
assert.equal(run("step"),1);
test('tab(1)','Awaiting confirmation');
test('confirmDemo();confirmDemo()','You crossed');
test('tab(1)','2.00 NPT available');
run('hiddenBalance=true;render()');
assert.ok(!els.panel.innerHTML.includes('2.00 NPT'));
test('tab(0)','Show balances');
assert.ok(!els.panel.innerHTML.includes('2.00 NPT'));
run("keepLog(false);step=0;hiddenBalance=false;source='';tab(4);rate=35;start();keepLog(true)");
const started=run('t0');
run("step=0;source='';t0=0;rate=20;restoreLog();start()");
assert.equal(run('t0'),started);
assert.equal(run('rate'),35);
test('tab(4)','Mining in progress');
test('t0=Date.now()-21601000;tick()','Rent a miner');
assert.equal(run('step'),1);
assert.equal(JSON.parse(ctx.localStorage.data).stage,1);
test('start();finish(true);finish(true);collect();collect()','You crossed');
test("tab(1)",'1.00 NPT available');
els.rig={value:'20'};
test('tab(4)','Start mining demo');assert.match(els.estimate.innerHTML,/Compare rental costs/);
assert.ok(els.estimate.innerHTML.includes('$1.20'));
els.erase={close(){}};
test('resetDemo()','Pollywog');
assert.equal(ctx.localStorage.data,null);
assert.equal(run('step'),0);
assert.equal(run('extras.size'),0);

// A malformed save cannot be interpreted as an earned receipt.
for(const stage of [0,4,8,null,'3']){
 ctx.localStorage.data=JSON.stringify({stage,source:'Mining',passed:0});
 run('restoreLog()');assert.equal(run('step'),0)
}
ctx.localStorage.data=null;
test('start();t0=Date.now()-21600100;finish(true)','Rent a miner');
assert.equal(run('won'),false);
run("resetDemo();tab(2);beginReceive();beginReceive()");
assert.equal(run('availableUnits()'),0);
run('acceptDemo();acceptDemo()');assert.equal(run('availableUnits()'),2000000);
for(const val of ['0','-1','0.0000001','2e3',' ','1.2.3','0x12'])assert.equal(run('parseDemoUnits('+JSON.stringify(val)+')'),0);
els.payAmount={value:'2.000001'};els.payTo={value:'0'};
run("selectPay('send');reviewSend()");assert.equal(run('review'),null);
els.payAmount.value='0.500001';run('reviewSend()');
const id=run('review.id');run('commitSend('+id+');commitSend('+id+')');
assert.equal(run('availableUnits()'),1499999);
run("selectPay('receive');beginReceive();beginReceive();acceptDemo();acceptDemo()");
assert.equal(run('availableUnits()'),3499999);
run('keepLog(true);adjustment=0;restoreLog()');assert.equal(run('availableUnits()'),3499999);
els.payAsset={value:'USDT'};run("selectPay('swap')");assert.match(els.routeInfo.innerHTML,/NPT\/USDT/);
els.payAsset.value='ETH';run("describeRoute()");assert.match(els.routeInfo.innerHTML,/wNPT on Base/);
run("resetDemo();start();finish(true);collect();tab(2)");els.payAmount.value='1.01';run('reviewSend()');assert.equal(run('review'),null);
assert.equal(run('availableUnits()'),1000000);run('resetDemo()');assert.equal(run('availableUnits()'),0);
assert.doesNotMatch(html,/Split Pay|Track receipts|Split the bill|BASE64APP/);
els.courtHelp={open:false,showModal(){this.open=true},close(){this.open=false}};
run('tab(3);court()');assert.match(els.helpBody.innerHTML,/Queen Amphitrite/);
for(let i=0;i<=6;i++){
 run('guide('+i+')');
 for(const [,a] of els.helpBody.innerHTML.matchAll(/onclick="([^"]+)"/g))new Function(a)
}
assert.doesNotMatch(html,/id=guides|id=people|Today’s guide/);
for(const i of [0,1,2,4]){
 run('tab('+i+')');assert.doesNotMatch(els.panel.innerHTML,/askList|My badges|Meet your/)
}
run('tab(4);rate=35;contextGuide()');assert.match(els.helpBody.innerHTML,/2\.10/);
run("tab(2);selectPay('swap')");els.payAsset.value='ETH';run('contextGuide()');assert.match(els.helpBody.innerHTML,/gas on Base/);
run("selectPay('receive');beginReceive();acceptDemo();selectPay('send')");
els.payAmount.value='0.75';run("reviewSend();contextGuide();closeHelp()");
assert.equal(run('review.amount'),750000);
run('privateView();guide(3)');assert.doesNotMatch(els.helpBody.innerHTML,/2\.00 NPT/);
run('tab(3);openChecks()');assert.equal(els.rankChecks.open,true);
run('guide(1);safetyReply(false)');assert.match(els.safetyReply.textContent,/Never share/);
run('resetDemo()');
els.deal={open:false,close(){this.open=false},showModal(){this.open=true}};
run("step=1;choose('Wallet transfer');confirmDemo();tab(4);again();endRun(true);endRun(true);collect();collect()");
assert.equal(run('availableUnits()'),3000000);
run('again();market.run-=21601000;tick()');assert.equal(run('availableUnits()'),3000000);
run("tab(2);selectPay('swap');reviewDeal('usdt',1000000);settle(serial);settle(serial)");
assert.equal(run('market.usdt'),500000);assert.equal(run('availableUnits()'),2000000);
run("reviewDeal('reverse',500000);settle(serial);reviewDeal('eth',1000000);settle(serial)");
assert.equal(run('market.usdt'),0);assert.equal(run('market.eth'),2000000);assert.equal(run('availableUnits()'),3000000);
run("reviewDeal('otc',1000000,-1,600000);showPeer(serial);cancelOffer();settle(serial)");
assert.equal(run('availableUnits()'),3000000);
run("reviewDeal('otc',1000000,-1,600000);showPeer(serial);offer.until=0;settle(serial)");
assert.equal(run('market.usdt'),0);
run("reviewDeal('otc',1000000,-1,600000);showPeer(serial);settle(serial);settle(serial)");
assert.equal(run('market.usdt'),600000);assert.equal(run('market.bUsdt'),9400000);
assert.equal(run('availableUnits()'),2000000);
run("reviewDeal('usdt',3000000)");assert.equal(run('offer'),null);
run("tab(3);step=4;passed=3;selected=6;reviewDeal('sell',500000,6);showPeer(serial);settle(serial)");
assert.equal(run('ownership[6].owner'),'B');assert.equal(run('rank()'),'Golden Shellback');
assert.equal(run('availableUnits()'),2500000);
run("reviewDeal('buy',500000,6);showPeer(serial);settle(serial);nftAction('use');settle(serial)");
assert.equal(run('market.credit'),25);assert.equal(run('availableUnits()'),2000000);
run("nftAction('gift');settle(serial);keepLog(true);market=freshMarket();restoreLog()");
assert.equal(run('market.credit'),25);assert.equal(run('ownership[6].owner'),'B');assert.equal(run('ownership[6].used'),true);
run('tab(4);again();endRun(false)');assert.equal(run('market.credit'),0);
run('resetDemo()');assert.equal(run('market.usdt'),0);
test("tab(4);start();t0-=30000;tick()","Estimated NPT");
assert.ok(Number(els.rolling.textContent)>0);
test("finish(true);keepLog(true)","Collect to my wallet");
assert.equal(run("availableUnits()"),0);
run("mining.ready=0;restoreLog();t0-=22000000;tick()");
assert.equal(run("mining.ready"),2);
run("collect();collect();restoreLog();collect()");
assert.equal(run('availableUnits()'),1000000);
assert.equal(run('mining.collected'),2);
run("tab(4);again();endRun(true);mining.ready=0;restoreLog()");
assert.equal(run('mining.ready'),1);
assert.equal(run('availableUnits()'),1000000);
run("again();collect();collect()");
assert.equal(run('market.run'),0);
assert.equal(run('mining.collected'),3);
assert.equal(run('availableUnits()'),2000000);
run("tab(4);again();endRun(false);collect()");
assert.equal(run('mining.collected'),3);
run('resetDemo()');assert.equal(run('mining.collected'),0);
ctx.location={hash:'#join'};
test('tab(0)','Try mining NPT');
run('start()');assert.equal(run('voyageMilestone()[0]'),'start');
run('finish(true)');assert.equal(run('voyageMilestone()[0]'),'ready');
run('collect()');assert.equal(run('voyageMilestone()[0]'),'crossed');
test('tab(0)','Share my voyage');
assert.ok(!els.panel.innerHTML.includes('Try mining NPT'));
run('passed=1');assert.equal(run('voyageMilestone()[2]'),'1 of 7 compasses earned');
run("step=4;passed=3;extras.add(4);updatePass(6,'A','transfer')");
assert.equal(run('voyageMilestone()[2]'),'5 of 7 compasses earned');
assert.equal(run('voyageMilestone()[0]'),'gold');
assert.equal(run('shareSite'),'https://stephen-1981.github.io/TRIDENT/join/');
assert.doesNotMatch(run('JSON.stringify(voyageMilestone())'),/wallet|address|balance|NPT|USDT/i);
console.log('Voyage, mobile, wallet and Court checks passed');fs.writeFileSync('outputs/Trident-Voyage.html',html)
