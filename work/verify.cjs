const fs=require('fs'),vm=require('vm'),assert=require('assert/strict');
const html=fs.readFileSync('work/voyage.html','utf8').replace('HEROPIC',fs.readFileSync('work/hero.jpg').toString('base64')).replace('COURTPIC',fs.readFileSync('work/court.jpg').toString('base64')).replace('BASE64APP',fs.readFileSync('outputs/Trident.html').toString('base64'));
const els={},ctx=vm.createContext({document:{getElementById:id=>els[id]??={innerHTML:''},querySelectorAll:()=>[]},setInterval(){},URL,Blob,atob});
function run(code){return vm.runInContext(code,ctx)}
run(html.split('<script>')[1].split('</script>')[0]);
function test(s,t){run(s);assert.ok(els.panel.innerHTML.includes(t),t);for(const [,a] of els.panel.innerHTML.matchAll(/on(?:click|change)="([^"]+)"/g))new Function(a)}
test('','Pollywog');test('step=1;render()','Receive your first');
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
test('answerLesson(0,1)','Royal Doctor');assert.equal(run('passed'),0);
ctx.localStorage={data:null,getItem(){return this.data},setItem(k,v){this.data=v},removeItem(){this.data=null}};
test('keepLog(true);answerLesson(0,0);answerLesson(0,0)','Triton');
assert.equal(run('passed'),1);
test('passed=0;restoreLog();render()','1 of 3');
test('answerLesson(1,1)','Proteus');
test('answerLesson(2,0)','Golden Shellback');
assert.equal(run('rank()'),'Golden Shellback');
run('keepLog(false)');assert.equal(ctx.localStorage.data,null);
test('tab(1)','Social card');assert.equal(run('cardText()'),'Crossing the Line');assert.equal(run('$(\'pl\').checked=true;cardText()'),'Demo P&L  −$1.10');test('tab(3)','Meet your');assert.ok(els.people.innerHTML.includes('Proteus'));run('tab(2)');assert.ok(els.pay.src.startsWith('blob:'));console.log('OK');fs.writeFileSync('outputs/Trident-Voyage.html',html)
