const {execFileSync}=require('node:child_process'),fs=require('node:fs'),path=require('node:path');
const {address,split}=require('./core.js');
function build(n,call){
 split('1',n);
 function check(){if(call('network')!=='regtest')throw Error('Only regtest is allowed. Check your local node.')}
 check();
 const height=call('block-height').match(/^Block height: (\d+)$/)?.[1];
 if(!height)throw Error('Unknown block height format.');
 const addresses=[];
 for(let i=0;i<n;i++){
 check();
 const a=address(call('next-receiving-address'));
 if(addresses.includes(a))throw Error('Repeated address.');
 addresses.push(a);
 }
 check(); return {height,addresses};
}
function render(data){
 const read=f=>fs.readFileSync(path.join(__dirname,f),'utf8');
 return read('template.html').replace('/*LIB*/',()=>read('qr.js')+'\n'+read('core.js')).replace('/*BATCH*/null',()=>JSON.stringify(data));
}
if(require.main===module){
 try{
 const mode=process.argv[2], demo=mode==='demo';
 const data=demo?null:build(Number(mode),cmd=>execFileSync('neptune-cli',[cmd],{encoding:'utf8',timeout:20000,stdio:['ignore','pipe','ignore']}).trim());
 const file=demo?'Trident.html':'Trident-regtest-'+Date.now()+'.html';
 fs.writeFileSync(file,render(data),{flag:'wx',mode:0o600}); console.log('Open '+file+' locally. Keep the full batch private.');
 }catch(e){console.error(e.code==='ENOENT'?'Install neptune-cli and check PATH.':e.message);process.exitCode=1}
}
module.exports={build,render};
