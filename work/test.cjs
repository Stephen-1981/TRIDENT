const {test}=require('node:test'),assert=require('node:assert/strict'),vm=require('node:vm');
const {split,address,payload}=require('./core.js'),{build,render}=require('./connect.cjs');
function fixture(i){
 const chars='qpzry9x8gf2tvdw0s3jn54khce6mua7l',words=Array(3469).fill(i);
 let chk=1;
 for(let x of [3,3,3,3,3,3,0,14,15,12,7,1,18,...words,0,0,0,0,0,0]){
 let hi=chk>>>25;chk=(chk&0x1ffffff)*32^x;
 for(let j=0;j<5;j++)if(hi&(1<<j))chk^=[996825010,642813549,513874426,1027748829,705979059][j];
 }
 chk^=0x2bc830a3;
 for(let j=5;j>=0;j--)words.push(chk>>5*j&31);
 return 'nolgar1'+words.map(x=>chars[x]).join('');
}
const a=fixture(1),b=fixture(2);
function mock(list){return cmd=>cmd==='network'?'regtest':cmd==='block-height'?'Block height: 42':list.shift()}
test('exact unequal split',()=>assert.deepEqual(split('12.50',3),['4.166667','4.166667','4.166666']));
test('exact sums across sizes',()=>{for(let n=1;n<=12;n++)for(let i=15;i<800;i++){let v=split('0.'+String(i).padStart(6,'0'),n);assert.equal(v.reduce((s,x)=>s+Number(x.split('.')[1].padEnd(6,'0')),0),i)}});
test('reject ambiguous input',()=>{for(let x of ['1e3','0','01','-1','0.0000001','<img>','0.000001'])assert.throws(()=>split(x,2))});
test('block main before address generation',()=>{let calls=[];assert.throws(()=>build(1,c=>{calls.push(c);return 'main'}));assert.deepEqual(calls,['network'])});
test('reject duplicate',()=>assert.throws(()=>build(2,mock([a,a])),/Repeated/));
test('reject damaged checksum, mixed case, mainnet, short address',()=>{for(let s of [a.slice(0,-1)+(a.endsWith('q')?'p':'q'),a.replace('g','G'),a.replace('r','m'),'nolgar1qq'])assert.throws(()=>address(s))});
test('wallet prefix',()=>assert.equal(payload(a),'NPT:'+a.toUpperCase()));
function page(data){
 const nodes={total:{value:"12.50"}},make=()=>({children:[],add(){},setAttribute(){},replaceChildren(){this.children=[]},append(x){this.children.push(x)}});
 const ctx=vm.createContext({document:{getElementById:id=>nodes[id]??=make(),createElement:make},Option:function(){}});
 for(let [,src] of render(data).matchAll(/<script>([\s\S]*?)<\/script>/g))vm.runInContext(src,ctx);
 return {nodes,get:s=>vm.runInContext(s,ctx)};
}
test('demo renders and clears stale request',()=>{const {nodes,get}=page(null);assert.equal(nodes.value.textContent,'4.166667 NPT');assert.match(get('svg'),/DEMO/);nodes.total.oninput();assert.equal(nodes.view.hidden,true)});
test('batch QR and request isolation',()=>{const {nodes,get}=page(build(2,mock([a,b])));nodes.total.value='5.000001';get('calculate()');assert.equal(nodes.error.textContent,'');assert.equal(get('msg'),'neptunecash:'+a+'?amount=2.500001');assert.ok(!get('msg').includes(b));assert.match(get('svg'),/shape-rendering/);nodes.list.children[1].onclick();assert.equal(nodes.value.textContent,'2.5 NPT');assert.ok(!get('msg').includes(a));assert.ok(get('msg').includes(b));assert.ok(!get('svg').includes(a.slice(0,14)));nodes.fmt.value='old';nodes.fmt.onchange();assert.ok(get('msg').includes('Address only'));assert.ok(!get('msg').includes(a))});


