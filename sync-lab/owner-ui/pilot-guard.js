
// Private functional pilot: original DOM/render/navigation/artwork retained.
// No simulated transition or share action is enabled in this copy.
const nativeBase='https://trident.invalid/native/';
const pilotOriginalRender=render,pilotOriginalPaint=paintPay;
const pilotLink=(label,key,cl='gold wide')=>'<a class="'+cl+'" href="'+nativeBase+key+'">'+label+'</a>';
function pilotReplaceButton(root,text,href){
 const b=Array.from(root.querySelectorAll('button')).find(x=>x.textContent.trim()===text);
 if(!b)return false;
 const a=document.createElement('a');a.className=b.className||'gold wide';a.href=href;
 a.innerHTML=b.innerHTML;b.replaceWith(a);return true;
}
function pilotAllowed(b){
 if(b.closest('nav')||['pay-send','pay-receive','pay-swap'].includes(b.id))return true;
 // Public artwork navigation / contextual explanations only. Nothing here
 // creates a simulated wallet, payment, reward, rank, rental or share.
 const h=b.getAttribute('onclick')||'';
 return /^(?:court\(\)|contextGuide\(\)|guide\([0-9]+\)|gallery\((?:[0-9]+|\(selected\+[16]\)%7)\)|spin\.(?:toggle|flip)\(\)|closeHelp\(\)|\$\('(?:treasure|deal|courtHelp|cardPreview)'\)\.close\(\))$/.test(h);
}
function pilotGate(){
 for(const b of document.querySelectorAll('button')){
  if(!pilotAllowed(b))b.disabled=true;
 }
 for(const el of document.querySelectorAll('input,select,textarea'))el.disabled=true;
}
for(const event of ['paste','drop','change','input','submit'])document.addEventListener(event,e=>{e.preventDefault();e.stopImmediatePropagation()},true);
document.addEventListener('click',e=>{
 const b=e.target.closest('button');
 if(b&&!pilotAllowed(b)){e.preventDefault();e.stopImmediatePropagation();}
},true);
new MutationObserver(pilotGate).observe(document.body,{childList:true,subtree:true});
// Preserve public guidance/gallery visuals but never display sample values as a live wallet or benefit.
const pilotHelp=showHelp,pilotDrawPass=drawPass;
showHelp=function(html){
 pilotHelp(html);
 const body=$('helpBody');if(body){
  body.insertAdjacentHTML('afterbegin','<p class=caption>Reference guidance only · Not native wallet data.</p>');
  for(const row of body.querySelectorAll('.row')){const label=row.querySelector('span'),amount=row.querySelector('b');if(label&&amount&&/^(Available|Pending|Time-locked|Spendable|Balance)$/i.test(label.textContent.trim()))amount.textContent='See native wallet';}
 }
};
drawPass=function(){
 pilotDrawPass();
 const holder=$('holder');if(holder){const reward=holder.querySelector('.perk h3');if(reward)reward.textContent='Not connected';holder.insertAdjacentHTML('afterbegin','<p class=caption>Unminted compass preview · No actual ownership, reward or rental entitlement.</p>');}
};
// Defense in depth: simulator and share mutators are inert even if someone
// triggers a stale DOM event. These are original global function declarations.
// Public guide, gallery and compass presentation functions remain unchanged.
const pilotDisabled=()=>{};
for(const name of [
 'beginReceive','acceptDemo','reviewSend','commitSend','start','finish','again','endRun','collect','choose','confirmDemo','resetDemo',
 'answerLesson','answerBadge','reviewDeal','settle','directSale','nftAction','updatePass','restorePasses','restoreMarket','restoreMining',
 'shareHonour','miningPreview','card','ceremony','leaveCourt','installApp','restoreLog','keepLog','tick'
]){
 if(typeof window[name]!=='function')throw Error('Approved demo action changed: '+name);
 window[name]=pilotDisabled;
}
// Never restore persisted simulator state or schedule tick. Original render
// calls tick and pageshow calls tick, both inert. Compass requestAnimationFrame
// presentation (rotation) remains independent; no synthetic wallet events.
paintPay=function(message=''){
 pilotOriginalPaint(message);
 $('paySum').textContent='— test NPT';
 $('maskPay').disabled=true;
 $('payMessage').textContent='Verified balance is shown only inside the protected native test wallet.';
 const mode=payMode;
 $('payForm').innerHTML=mode==='receive'?'<h2>Receive test NPT</h2><p>Open the protected native wallet for its isolated regtest receiving address. Never send mainnet NPT.</p>'+pilotLink('Open native receive','receive'):
  mode==='send'?'<h2>Send test NPT</h2><p>Review the fixed disposable test payment inside the protected native wallet. Preparation is not submission.</p>'+pilotLink('Open native send','send'):
   '<h2>Swap</h2><p>Swap is not connected in the private test pilot.</p>';
 pilotGate();
};
render=function(){
 pilotOriginalRender();
 const tag=document.querySelector('.headEnd .tag');if(tag)tag.textContent='Private test';
 if(view===0){
  const b=Array.from($('panel').querySelectorAll('button')).find(x=>(x.getAttribute('onclick')||'')==='step=1;render();window.scrollTo(0,0)');
  if(b){const a=document.createElement('a');a.className=b.className;a.href=nativeBase+'wallet';a.innerHTML=b.innerHTML;b.replaceWith(a);}
  else if(!pilotReplaceButton($('panel'),'Start your voyage →',nativeBase+'wallet'))$('panel').insertAdjacentHTML('beforeend',pilotLink('Start your voyage →','wallet'));
  $('panel').insertAdjacentHTML('beforeend','<p class=muted>REGTEST ONLY · No native rank or funds shown in this page.</p>');
 }
 if(view===3){
  pilotReplaceButton($('panel'),'My wallet',nativeBase+'wallet');
  const title=$('panel').querySelector('small');if(title)title.textContent='My profile · Private test preview';
  const collectible=$('panel').querySelector('.vault b');if(collectible)collectible.textContent='Compass NFTs · Preview';
  $('panel').insertAdjacentHTML('beforeend',pilotLink('Private test node','pair','wide')+pilotLink('Recovery rehearsal','recovery','wide')+'<p class=muted>Original compass and Court previews remain unminted; no native rank or ownership shown here. Sharing remains disabled in this pilot.</p>');
 }
 if(view===4){
  const status=$('status');if(status)status.textContent='Original illustrative design · No provider connected.';
  $('panel').insertAdjacentHTML('beforeend','<p class=muted>No mining session, payout or rental is active in this private pilot.</p>');
 }
 pilotGate();
};
tab(0,true)
