'use strict';
// Private pilot asset from approved Android Test 6 source, not a re-rendered shell.
const fs=require('node:fs'),path=require('node:path'),crypto=require('node:crypto'),assert=require('node:assert/strict');
const root=path.resolve(__dirname,'../..'),raw=fs.readFileSync(path.join(root,'outputs/Trident-Voyage.html'));
assert.equal(crypto.createHash('sha1').update('blob '+raw.length+'\0').update(raw).digest('hex'),'675c7930a2aa21c8d5df950e566facb1d1106ac7');
let html=raw.toString('utf8');
function change(a,b){const n=html.replace(a,b);assert(n!==html,String(a));html=n;}
change(/<link rel=manifest.*?<title>/,'<title>');
change(/<a [^>]*>TRIDENT whitepaper<\/a>/,'Private owner test');
change(/<meta http-equiv="Content-Security-Policy" content="[^"]*">/,'<meta http-equiv="Content-Security-Policy" content="default-src \'none\';script-src \'unsafe-inline\';style-src \'unsafe-inline\';img-src data: blob:;connect-src \'none\';worker-src \'none\';form-action \'none\';frame-src \'none\';base-uri \'none\'">');
change(/function installHelp\(\)\{[\s\S]*?async function installApp/, "function installHelp(){return '<p class=muted>Private test pilot · Demo progress is not stored · No real funds.</p>'}\nasync function installApp");
change(/ if\(\(location.protocol===[\s\S]*?offlineText=.{0,130}Keep this browser online.';.*?\}\);/,'');
change('<script>','<script>window.androidDemo=true;');
// Native links reuse exact approved gold/button styling; no new layout.
change('</style>','a.gold.wide,a.wide:link,a.wide:visited{box-sizing:border-box;display:inline-block;text-align:center;text-decoration:none;border:1px solid #416079;border-radius:9px;padding:13px 18px;color:white;font-weight:600;background:#102d41}a.gold.wide,a.gold:link,a.gold:visited{display:inline-block;text-align:center;text-decoration:none;background:linear-gradient(115deg,#ffe7ae,#f3ba62);color:#10212d;border:1px solid #ffe9b6;padding:14px 24px;font-weight:700;border-radius:9px;margin:8px 0}button:disabled{opacity:.55;cursor:not-allowed}</style>');
const patch=fs.readFileSync(path.join(__dirname,'pilot-guard.js'),'utf8');
change('restoreLog();setInterval(tick,250);tab(0,true)',patch);
assert.doesNotMatch(html,/navigator\.serviceWorker|addJavascriptInterface|<script[^>]+src=/);
for(const m of html.matchAll(/<script>([\s\S]*?)<\/script>/g))new Function(m[1]);
const out=path.join(root,'mobile-native','pilot-assets');fs.mkdirSync(out,{recursive:true});fs.writeFileSync(path.join(out,'pilot-voyage.html'),html,{mode:0o600});
console.log('TRIDENT_APPROVED_DOM_PILOT_ASSET_OK');
