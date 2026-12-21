const fs=require('fs'),vm=require('vm'),assert=require('assert/strict');
const html=fs.readFileSync('work/voyage.html','utf8').replace('/*COMPASS*/',()=>fs.readFileSync('work/compass.js','utf8')).replace('/*RECEIPTS*/',()=>fs.readFileSync('work/receipts.js','utf8')).replace('HEROPIC',fs.readFileSync('work/hero.jpg').toString('base64')).replace('COURTPIC',fs.readFileSync('work/court.jpg').toString('base64')).replace('BASE64APP',fs.readFileSync('outputs/Trident.html').toString('base64'));
const els={calcMode:{setAttribute(){}},trackMode:{setAttribute(){}}},ctx=vm.createContext({document:{getElementById:id=>els[id]??={innerHTML:''},querySelectorAll:()=>[]},setInterval(){},URL,Blob,atob});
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
test("choose('Mining')",'Rent a miner');test('start()','Mining in progress');test('finish(false)','Rent a miner');test('rate=35;start();finish(true)','You crossed');assert.equal(run('rank()'),'Shellback');
run('answerBadge(3,0)');assert.equal(run('extras.size'),0);test('answerLesson(0,1)','Royal Doctor');assert.equal(run('passed'),0);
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
run('inspectBadge(3);answerBadge(3,1)');assert.equal(run('extras.size'),0);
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
test('tab(1)','Social card');assert.equal(run('cardText()'),'Crossing the Line');assert.equal(run('$(\'pl\').checked=true;cardText()'),'Demo P&L  −$1.10');test('tab(3)','Meet your');assert.ok(els.people.innerHTML.includes('Proteus'));run('tab(2)');assert.ok(els.pay.src.startsWith('blob:'));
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
test('start();finish(true);finish(true)','You crossed');
test("tab(1)",'1.00 NPT available');
els.rig={value:'20'};
test('tab(4)','Compare rental costs');
assert.ok(els.estimate.innerHTML.includes('$1.20'));
els.erase={close(){}};els.pay.removeAttribute=()=>{els.pay.src=''};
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
run("tab(2);selectPay(true);simulateReceipt(1,'detected');simulateReceipt(1,'locked');simulateReceipt(1,'locked')");
assert.equal(run('receiptEvents.length'),2);
assert.equal(run('currentReceipts().rows[0].state'),'open');
assert.equal(run('currentReceipts().available'),'0');
for(const [,a] of els.settle.innerHTML.matchAll(/onclick="([^"]+)"/g))new Function(a);
run("tab(3);tab(2);simulateReceipt(1,'available')");
assert.equal(run('currentReceipts().available'),'4000000');
run("simulateReceipt(1,'reversed')");
assert.equal(run('currentReceipts().available'),'0');
assert.equal(run('rank()'),'Pollywog');
run('resetDemo()');assert.equal(run('receiptEvents.length'),0);
console.log('Voyage, mobile and receipt checks passed');fs.writeFileSync('outputs/Trident-Voyage.html',html)
