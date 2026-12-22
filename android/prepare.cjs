// Generate from the same tested HTML as Pages. Fail if upstream markup drifts.
const fs = require('node:fs');
const assert = require('node:assert/strict');
process.chdir(__dirname + '/..');
let html = fs.readFileSync('outputs/Trident-Voyage.html','utf8');
function change(pattern, replacement) {
  const updated = html.replace(pattern, replacement);
  assert(updated !== html, String(pattern));
  html = updated;
}
change(/<link rel=manifest.*?<title>/, '<title>');
change(/<a [^>]*>TRIDENT whitepaper<\/a>/, 'Android demo 5');
change(/function installHelp\(\)\{[\s\S]*?async function installApp/, `function installHelp(){
  return '<p class=muted>Android demo · Works offline. Save progress before leaving. No real funds.</p>'
}
async function installApp`);
change(/ if\(\(location.protocol===[\s\S]*?offlineText=.{0,130}Keep this browser online.';.*?\}\);/, '');
change('<script>', '<script>window.androidDemo=true;');
change('Share my rank','Preview my rank');
change('Save branded PNG','Preview branded card');
change(/async function shareHonour\(\)[\s\S]*?function answerLesson/, `function shareHonour(){
  if(step===4&&$('induction').open) previewCanvas(honourCard())
}
function previewCanvas(c){
 const d=document.createElement('dialog');
 const close=document.createElement('button');
 close.textContent='Close preview';close.onclick=()=>d.close();
 c.style.width='100%';c.style.height='auto';
 d.id='cardPreview';d.append(c,close);document.body.append(d);
 d.onclose=()=>d.remove();d.showModal()
}
function answerLesson`);
change(/const a=document.createElement\('a'\);a.href=c.toDataURL\(\);a.download='Trident-demo.png';a.click\(\)/,'previewCanvas(c)');
assert.doesNotMatch(html,/navigator\.serviceWorker|\.download=|href="https?:/);
for (const match of html.matchAll(/<script>([\s\S]*?)<\/script>/g)) new Function(match[1]);
fs.mkdirSync('android/out/assets',{recursive:true});
fs.writeFileSync('android/out/assets/voyage.html', html);
