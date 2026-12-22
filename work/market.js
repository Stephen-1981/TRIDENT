// Isolated examples. All amounts are integer millionths, except ETH (10 decimals).
function freshMarket(){return {usdt:0,wrapped:2000000,eth:0,bNpt:10000000,bUsdt:10000000,run:0,gpu:20,credit:0}}
let market=freshMarket(),offer=null,serial=0;
const credits=[5,8,10,12,15,20,25];
const dollars=c=>'$'+(c/100).toFixed(2);
function restoreMarket(m){
 const clean=freshMarket();
 if(m&&Object.keys(clean).every(k=>Number.isSafeInteger(m[k])&&m[k]>=0&&m[k]<=Number.MAX_SAFE_INTEGER/4)
 &&[20,35].includes(m.gpu)&&m.credit<=25&&m.run<=Date.now()&&m.bUsdt<=10000000&&m.wrapped<=2000000&&m.eth===2*(2000000-m.wrapped))market={...clean,...Object.fromEntries(Object.keys(clean).map(k=>[k,m[k]]))}
}
const saveDemo=()=>{if(remember)keepLog(true)};
function amountField(id,label,value='1'){
 return '<label>'+label+'<input inputmode=decimal autocomplete=off maxlength=13 id='+id+' value="'+value+'"></label>'
}
function desk(title,body){
 const d=$('deal');
 $('terms').innerHTML='<small>TRIDENT · Simulation</small><h2>'+title+'</h2>'+body;
 if(!d.open)d.showModal();
 d.scrollTop=0
}
function cancelOffer(){
 offer=null;$('deal').close()
}
function nftLink(){
 const count=ownership.filter((p,i)=>unlocked(i)&&p.owner==='A').length;
 return '<button class="vault" onclick="gallery('+Math.max(0,titles.findIndex((_,i)=>unlocked(i)&&ownership[i].owner==='A'))+')">'+medal(1)+'<span><b>Compass NFTs · '+count+' / 7</b><em>Explore perks · Send · Trade</em></span>›</button>'
}
function drawPass(){
 const i=selected,p=ownership[i],mine=p.owner==='A',earned=unlocked(i);
 let h='<div class=perk><small>Holder benefit · Demo</small><h3>'+dollars(credits[i])+' off a GPU rental</h3>'+(p.used?'Used · stays spent after transfer':'One use · follows the compass')+'</div>';
 if(!earned){
  h+='<p>'+(i>=3&&i<6?'Complete the '+titles[i]+' challenge after Gold.':i===6?'Pass all three Court checks.':insignia[i][2]+'.')+'</p>';
  h+=btn(step<3?'Get your first NPT':step===4?'Try challenge':'Open Court checks',"$('treasure').close();"+(step<3?"tab(2);selectPay('receive')":step===4?'inspectBadge('+i+')':'openChecks()'),'gold wide')
 }else{
  h+=row('Owner',mine?'You · A':'Triton · B');
  if(mine)h+='<div class=pair>'+btn('Send NFT',"nftAction('gift')",'wide')+btn('Sell for NPT',"nftAction('sell')",'gold wide')+'</div>'+(p.used?'':btn('Apply to next rental',"nftAction('use')",'wide'));
  else h+=btn('Buy back for NPT',"nftAction('buy')",'wide');
  h+='<p class=caption>Rank stays earned. Only unused benefits transfer.</p>'
 }
 $('holder').innerHTML=h
}
function nftAction(kind){
 const i=selected;
 if(!unlocked(i))return;
 const title=titles[i],p=ownership[i];
 if(kind==='use'){
  if(market.run)return desk('Rental in progress','<p>Finish your current session before applying a credit.</p>'+btn('Close','cancelOffer()'));
  if(market.credit||p.owner!=='A'||p.used)return desk('Credit unavailable','<p>Use any existing credit in Mine first.</p>'+btn('Close','cancelOffer()'));
  return reviewDeal('use',0,i)
 }
 if(kind==='gift')return reviewDeal(kind,0,i);
 desk(kind==='sell'?'Sell '+title:'Buy '+title,'<p>Private demo with Triton · Wallet B</p>'+row('Buyer budget',hiddenBalance?'••••':fmtUnits(kind==='sell'?market.bNpt:availableUnits())+' NPT')+amountField('ask','Price in NPT','0.5')+'<p id=tradeError role=alert></p>'+btn('Review offer',"reviewDeal('"+kind+"',parseDemoUnits($('ask').value),"+i+")",'gold wide')+btn('Cancel','cancelOffer()','plain'))
}
function directSale(){
 if(!availableUnits())return desk('No spendable NPT','<p>Confirm a demo payment or mining payout first.</p>'+btn('Close','cancelOffer()'));
 desk('Sell NPT directly','<p>Offer spendable NPT to Triton, a simulated buyer. Fictional amounts. No exchange or live escrow.</p>'+row('Available',hiddenBalance?'••••':fmtUnits(availableUnits())+' NPT')+amountField('ask','NPT to sell',hiddenBalance||availableUnits()>=1000000?'1':fmtUnits(availableUnits()))+amountField('bid','Total USDT requested','0.50')+'<p id=tradeError role=alert></p>'+btn('Review offer',"reviewDeal('otc',parseDemoUnits($('ask').value),-1,parseDemoUnits($('bid').value))",'gold wide')+btn('Cancel','cancelOffer()','plain'))
}
const ethText=x=>(x/1e10).toFixed(10).replace(/0+$/,'').replace(/\.$/,'');
function validDeal(o){
 const {kind:k,n,i,out}=o;
 if(!Number.isSafeInteger(n)||n<0||n>999999999999||!Number.isSafeInteger(out)||out<0)return false;
 if(k==='eth')return n>0&&n<=market.wrapped&&out===2*n;
 if(k==='usdt'||k==='otc')return n>0&&n<=availableUnits()&&out>0&&market.usdt+out<=999999999999&&(k==='usdt'?out*2===n:out<=market.bUsdt);
 if(k==='reverse')return step>=3&&n>0&&n<=market.usdt&&out===2*n&&adjustment+out<=999995000000;
 if(!unlocked(i)||i!==selected||ownership[i].owner!==(k==='buy'?'B':'A')||o.used!==ownership[i].used)return false;
 return k==='gift'||k==='use'&&!market.credit&&!ownership[i].used||k==='sell'&&n>0&&n<=market.bNpt&&adjustment+n<=999995000000||k==='buy'&&n>0&&n<=availableUnits()
}
function reviewDeal(kind,n,i=-1,bid=0){
 const out=kind==='usdt'?n/2:kind==='eth'||kind==='reverse'?2*n:bid;
 const o={kind,n,out,i,id:++serial,used:ownership[i]?.used,until:Date.now()+120000};
 offer=null;
 if(!validDeal(o)){
  $(i>=0||kind==='otc'?'tradeError':'swapError').textContent=kind==='usdt'&&n%2?'Use up to five decimal places at this rate.':'Check the amount and buyer funds. Use positive amounts within the available balance.';
  return
 }
 offer=o;
 const value=fmtUnits(n)+' NPT';
 let h=kind==='otc'?row('You sell',value)+row('Buyer pays',fmtUnits(out)+' USDT'):i>=0?row('Compass',titles[i])+row('Benefit',o.used?'Spent':dollars(credits[i])+' rental credit')+row(kind==='gift'?'Send to':kind==='use'?'Apply to':kind==='sell'?'You receive':'You pay',kind==='gift'?'Triton · B':kind==='use'?'Next demo rental':value):row('You pay',fmtUnits(n)+(kind==='eth'?' wNPT':kind==='reverse'?' USDT':' NPT'))+row('You get',kind==='eth'?ethText(out)+' ETH':fmtUnits(out)+(kind==='reverse'?' NPT':' USDT'));
 const peer=['sell','buy','otc'].includes(kind);
 h+='<p class=caption>'+(peer?'Triton · Wallet B. Both sides update together in this demo. No live escrow.':kind==='use'?'This spends the one-time perk.':kind==='gift'?'Your rank stays with you.':'Example rate · Zero demo fees.')+' Expires in 2 minutes.</p>';
 o.summary=h;
 desk(peer?'Review private offer':kind==='gift'?'Send compass':kind==='use'?'Use credit':'Review swap',h+btn(peer?'Make demo offer':'Confirm demo',peer?'showPeer('+o.id+')':'settle('+o.id+')','gold wide')+btn('Cancel','cancelOffer()','plain'))
}
function showPeer(id){
 if(!offer||offer.id!==id)return;
 offer.sent=true;
 desk('Triton’s response',offer.summary+'<p>Choose the other wallet’s simulated response.</p>'+btn('Simulate acceptance','settle('+id+')','gold wide')+btn('Decline offer','cancelOffer()','wide'))
}
function settle(id){
 if(!offer||offer.id!==id||!$('deal').open)return;
 const o=offer,{kind:k,n,out,i}=o;offer=null;
 if(Date.now()>=o.until||!validDeal(o)||(['otc','buy','sell'].includes(k)&&!o.sent))return desk('Offer unavailable','<p>Expired or changed. Nothing moved.</p>'+btn('Close','cancelOffer()'));
 if(k==='eth'){market.wrapped-=n;market.eth+=out}
 if(k==='reverse'){market.usdt-=n;adjustment+=out}
 if(k==='usdt'||k==='otc'){adjustment-=n;market.usdt+=out}
 if(k==='otc'){market.bNpt+=n;market.bUsdt-=out}
 if(k==='sell'||k==='buy'){const delta=k==='sell'?n:-n;market.bNpt-=delta;adjustment+=delta}
 if(k==='use')market.credit=credits[i];
 if(i>=0)updatePass(i,ownership[i].owner,k==='use'?'redeem':'transfer');
 lastPayment=({eth:'Swapped wNPT for ETH',usdt:'Swapped NPT for USDT',reverse:'Swapped USDT for NPT',otc:'Sold NPT to Triton',sell:'Sold compass',buy:'Bought compass',gift:'Sent compass',use:'Rental credit applied'})[k];
 saveDemo();render();if(view===2)paintPay();
 if(i>=0)drawPass();
 desk(lastPayment,'<p>Demo complete · No real funds moved.</p>'+(hiddenBalance?'':row('Available',fmtUnits(availableUnits())+' NPT')+row('USDT',fmtUnits(market.usdt))+row('ETH',ethText(market.eth)))+btn('Done','cancelOffer()','gold wide'))
}

function describeRoute(){
 const asset=$('payAsset').value,eth=asset==='ETH',reverse=asset==='NPT';
 const n=eth?market.wrapped:reverse?market.usdt:availableUnits();
 const unit=eth?'wNPT':reverse?'USDT':'NPT';
 const kind=eth?'eth':reverse?'reverse':'usdt';
 $('routeInfo').innerHTML=row('Example rate',eth?'1 wNPT = 0.0002 ETH':'1 NPT = 0.50 USDT')+row('Available','<span id=routeAvailable data-amount="'+fmtUnits(n)+' '+unit+'">'+(hiddenBalance?'••••':fmtUnits(n)+' '+unit)+'</span>')+
 (n?amountField('swapQty','You pay · '+unit,hiddenBalance||n>=1000000?'1':fmtUnits(n))+'<div id=swapError role=alert></div>'+btn('Review swap',"reviewDeal('"+kind+"',parseDemoUnits($('swapQty').value))",'gold wide'):btn(reverse?'Swap NPT first':'Receive demo NPT',reverse?"selectPay('swap')":"selectPay('receive')",'wide'))+
 '<p class=caption>'+(eth?'Separate practice balance of 2 wNPT on Base. Public network, gas required in real use. No bridge.':'NPT/USDT · Illustrative only. No SafeTrade connection.')+'</p>'+
 (availableUnits()?btn('Sell NPT directly','directSale()','wide'):'')
}
function marketRows(){
 if(hiddenBalance)return '';
 return (market.usdt?row('USDT · Demo',fmtUnits(market.usdt)):'')+(market.eth?row('ETH · Base demo',ethText(market.eth))+row('wNPT · Base demo',fmtUnits(market.wrapped)):'')
}
function again(){
 if(step<3||market.run||mining.ready)return;
 market.gpu=$('rig').value==='35'?35:20;
 market.run=Date.now();mining.applied=market.credit;market.credit=0;saveDemo();render()
}
function endRun(paid){
 if(!market.run)return;
 const elapsedMs=Date.now()-market.run;
 const ok=paid===true&&elapsedMs>=0&&elapsedMs<21600000&&adjustment<=999994000000;
 market.run=0;
 if(ok)mining.ready=1;
 lastPayment=ok?'Mining payout · 1 NPT':'Session ended · No reward';
 saveDemo();render();
 if(view===4&&!ok&&$('resultMine'))$('resultMine').textContent=lastPayment
}
function repeatMine(){
 if(market.run||mining.ready)return miningDash();
 return mineTotals()+'<small>Mining · Simulation</small><h1>Rent a miner</h1><div id=resultMine role=status></div><label>Six-hour session<select id=rig onchange="market.gpu=Number(this.value);quoteDemo()"><option value=20>Single GPU · $0.20 / hour</option><option value=35 '+(market.gpu===35?'selected':'')+'>Faster GPU · $0.35 / hour</option></select></label><div id=estimate></div>'+btn('Start mining demo','again()','gold wide')+row('Available',hiddenBalance?'••••':fmtUnits(availableUnits())+' NPT')+btn('Sell NPT directly','directSale()','wide')+btn('Review wallet','tab(1)','plain')+shareMineButton()
}
function quoteDemo(){
 if(!$('rig')||!$('estimate'))return;
 const total=Number($('rig').value)*6;
 $('estimate').innerHTML='<small>Compare rental costs</small>'+row('Maximum cost',dollars(total))+(market.credit?row('Compass credit','−'+dollars(market.credit)):'')+row('If no reward','−'+dollars(total-market.credit))+row('Actual charge','$0.00')
}

let mining={ready:0,collected:0,applied:0};
function restoreMining(data){
 const m=data.mining;
 const collected=step>=3&&Number.isSafeInteger(m?.collected)&&m.collected>=(won?2:0)&&m.collected<1e9?m.collected:won?2:0;
 const ready=step===2&&m?.ready===2?2:step>=3&&!market.run&&m?.ready===1?1:0;
 mining={ready,collected,applied:credits.includes(m?.applied)?m.applied:0}
}
const mineAmount=n=>hiddenBalance?'••••':n.toFixed(2)+' NPT';
function mineTotals(){
 return '<div class=mineMeter><small>Mining payouts · Demo</small><strong>'+mineAmount(mining.collected+mining.ready)+'</strong>'+row('Collected to wallet',mineAmount(mining.collected))+row('Ready to collect',mineAmount(mining.ready))+'</div>'
}
function collect(){
 const n=mining.ready;
 if(!n||n===2&&step!==2||n===1&&(step<3||market.run))return;
 if(n===1&&adjustment>999997000000)return;
 mining.ready=0;mining.collected+=n;
 if(n===2){won=true;step=3}else adjustment+=1000000;
 lastPayment='Collected mining payout · '+n+' NPT';
 saveDemo();tab(n===2?0:4);
 if(n===1&&$('resultMine'))$('resultMine').textContent='Payout collected to your wallet.'
}
const shareSite='https://stephen-1981.github.io/TRIDENT/join/';
const inviteCode=/*INVITE_MATRIX*/[];
function inviteQR(x,left,top,scale){
 const side=(inviteCode.length+8)*scale;
 x.save();x.shadowBlur=0;x.fillStyle='#fff';x.fillRect(left,top,side,side);
 x.fillStyle='#021628';
 inviteCode.forEach((row,y)=>{for(let i=0;i<row.length;i++)if(row[i]==='1')x.fillRect(left+(4+i)*scale,top+(4+y)*scale,scale,scale)});
 x.restore()
}
function voyageMilestone(){
 const earned=titles.filter((_,i)=>unlocked(i)).length;
 const progress=earned+' of 7 compasses earned';
 if(step===4)return ['gold','Golden Shellback',progress,earned];
 if(step===3)return ['crossed','Shellback',earned?progress:'First demo NPT received',earned];
 if(mining.ready)return ['ready','First payout ready','Next stop  •  Shellback',0];
 const guesses=step===2?Math.floor(Math.max(0,Date.now()-t0)*(rate===20?1.2:1.9)):0;
 return ['start','Pollywog',guesses?guesses.toLocaleString('en-GB')+' simulated guesses':'My first mining run',0]
}
function inviteCaption(key){
 return ({gold:'I earned Golden Shellback.',crossed:'I crossed the Line and became a Shellback.',ready:'My first demo payout is ready.',start:'I started mining in the TRIDENT demo.'})[key]+' Can you earn your first compass? Try the free Neptune Cash demo.'
}
function voyageArt(c,milestone){
 const [key,title,detail,earned]=milestone;
 const x=c.getContext('2d');
 x.fillStyle='#031523';x.fillRect(0,0,1000,1160);
 if($('scene').naturalWidth)x.drawImage($('scene'),-298,-18,1460,836);
 const g=x.createLinearGradient(0,0,0,705);
 g.addColorStop(0,'#021424bc');g.addColorStop(.35,'#03152305');g.addColorStop(.68,'#03152398');g.addColorStop(1,'#031523');
 x.fillStyle=g;x.fillRect(0,0,1000,836);
 x.strokeStyle='#d8ac68';x.lineWidth=2;x.strokeRect(22,22,956,1116);
 x.textAlign='center';x.shadowBlur=10;x.shadowColor='#031523';
 function line(s,y,size,color='#fff',family='Georgia',left=500,width=880){x.fillStyle=color;x.font='bold '+size+'px '+family;x.fillText(s,left,y,width)}
 line('T R I D E N T    /    N E P T U N E   C A S H',88,30,'#ffe3a8');
 if(earned){
  const coin=document.createElement('canvas');coin.width=coin.height=900;
  compass(coin,key==='gold'?6:passed-1,true);
  x.save();x.beginPath();x.arc(500,402,157,0,Math.PI*2);x.clip();x.drawImage(coin,330,232,340,340);x.restore()
 }else{
  x.save();x.beginPath();x.arc(500,430,95,0,Math.PI*2);x.clip();x.drawImage($('nptToken'),404,334,192,192);x.restore()
 }
 line('M Y   V O Y A G E    /    D E M O',592,27,'#8debe7','Arial');
 line(title,690,87,'#fff1cf');line(detail,754,42,'#fff','Arial');
 if(earned){
  for(let i=0;i<7;i++){x.fillStyle=i<earned?'#ffd078':'#285164';x.fillRect(155+i*100,792,88,10)}
 }else line(key==='crossed'?'✦   EQUATOR CROSSED   ✦':'✦   VOYAGE  01   ✦',813,26,'#ffcf82','Arial');
 x.shadowBlur=0;x.fillStyle='#ffcf80';x.fillRect(65,873,574,98);
 line('Try mining NPT  →',938,49,'#071c2b','Arial',352,540);
 line('Free demo  ·  No sign-up',1026,33,'#99eee1','Arial',352,575);
 line('stephen-1981.github.io/TRIDENT/join/',1087,29,'#fff','Arial',352,584);
 inviteQR(x,682,858,6)
}

function shareMineButton(){
 return btn('Share my voyage  ↗','miningPreview()','plain launchShare')
}
function instrument(ready=false){
 const gpu=step===2?rate:market.gpu;
 const ticks=Array.from({length:61},(_,i)=>'<path d="M150 9v'+(i%5?5:11)+'" transform="rotate('+(i*4-120)+' 150 150)" stroke="'+(i%5?'#5993a7':'#fdd48e')+'"/>').join('');
 return '<div class=bridge><div class=shipHead><small>♆ &nbsp; MINING DECK</small><span>'+(ready?'PAYOUT READY':'LIVE DEMO')+'</span></div>'+
 '<div class=instrument><svg viewBox="0 0 300 240" aria-hidden=true>'+ticks+'<path d="M40 213 A127 127 0 1 1 260 213" fill="none" stroke="#244458" stroke-width="4"/><path class=sonar d="M40 213 A127 127 0 1 1 260 213" fill="none" stroke="#6cf7ee" stroke-width="4" stroke-linecap="round" pathLength="100" stroke-dasharray="'+(ready?100:gpu===20?63:100)+' 100"/></svg>'+
 '<img class=token alt="Neptune Cash" src="'+$('nptToken').src+'"><small>'+(ready?'Ready to collect':'Estimated NPT')+'</small><strong id=rolling>'+(ready?mineAmount(mining.ready):'0.000000')+'</strong><em>'+(ready?'Confirmed · Demo':'Mining in progress')+'</em></div></div>'
}
function miningDash(){
 const first=step===2,gpu=first?rate:market.gpu;
 if(mining.ready)return instrument(true)+
 row('Destination','My TRIDENT wallet')+row('Already collected',mineAmount(mining.collected))+
 (first?'<p class=caption>Half becomes available now. Half stays locked in this example.</p>':'<p class=caption>The full demo payout becomes available.</p>')+
 btn('Collect to my wallet','collect()','gold wide')+shareMineButton();
 return instrument()+'<div class=instruments><div>Guesses / s<b>'+(gpu===20?'1,200':'1,900')+'</b></div><div>Time left<b id=seconds>06:00:00</b></div><div>Cost cap<b>'+dollars(gpu*6-(first?0:mining.applied))+'</b></div></div>'+
 '<progress id=mineProgress max=21600 value=0 aria-label="Session progress"></progress>'+
 row('Guesses','<span id=work>0</span>')+row('Collected to wallet',mineAmount(mining.collected))+
 '<p class=caption>Estimated only · A session may pay zero.</p>'+
 btn('Simulate confirmed payout',first?'finish(true)':'endRun(true)','gold wide')+
 '<div class=mineTools>'+btn('End at zero',first?'finish(false)':'endRun(false)','plain')+shareMineButton()+'</div>'
}
function miningPreview(){
 const milestone=voyageMilestone(),caption=inviteCaption(milestone[0]);
 desk('Share my voyage','<canvas id=mineCard width=1000 height=1160></canvas><p class=caption>Shares your demo milestone. No amounts or addresses.</p><div id=shareMineAction></div>'+btn('Cancel','cancelOffer()','plain'));
 const c=$('mineCard');
 c.setAttribute('aria-label',milestone[1]+'. '+milestone[2]+'. Try mining NPT in the free demo.');
 voyageArt(c,milestone);
 const controls=$('shareMineAction'),nativeUrl='https://trident.invalid/share/';
 if(window.androidDemo){
  controls.innerHTML='<p>'+caption+'</p><a class="gold wide nativeShare" href="'+nativeUrl+milestone[0]+'">Share card &amp; link</a>';
  return
 }
 controls.innerHTML=btn('Share card & link','shareMiningCard()','gold wide')+'<a id=downloadMine class=plain download="TRIDENT-voyage.png">Save image</a>';
 $('downloadMine').href=c.toDataURL();
 c.toBlob(blob=>{if(blob)c.shareFile=new File([blob],'TRIDENT-voyage.png',{type:'image/png'})});
 window.shareMiningCard=async()=>{
  try{
   if(!navigator.share){await navigator.clipboard.writeText(caption+' '+shareSite);controls.querySelector('button').textContent='Message & link copied';return}
   const data={text:caption,url:shareSite};
   if(c.shareFile&&navigator.canShare?.({files:[c.shareFile]}))data.files=[c.shareFile];
   await navigator.share(data)
  }catch(e){if(e.name!=='AbortError')controls.querySelector('button').textContent='Share unavailable · Save below'}
 };
 if(!navigator.share)controls.querySelector('button').textContent='Copy invitation & link'
}
