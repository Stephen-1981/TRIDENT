// Cache only this demo. Never store a user-generated request batch.
const cacheName='trident-voyage-v035-1';
const files=['Trident-Voyage.html','manifest.webmanifest','trident-192.png','trident-512.png'].map(name=>new URL(name,self.registration.scope).href);
self.addEventListener('install',e=>e.waitUntil((async()=>{
 const c=await caches.open(cacheName);
 await c.addAll(files.map(url=>new Request(url,{cache:'reload'})));
 await self.skipWaiting()
})()));
self.addEventListener('activate',e=>e.waitUntil((async()=>{
 for(const name of await caches.keys())if(name.startsWith('trident-voyage-')&&name!==cacheName)await caches.delete(name);
 await self.clients.claim()
})()));
self.addEventListener('fetch',e=>{
 const r=e.request;
 if(r.method!=='GET'||!files.includes(r.url))return;
 e.respondWith((async()=>{
  const c=await caches.open(cacheName);
  try{
   const res=await fetch(r);
   if(res.ok&&!res.redirected){try{await c.put(r,res.clone())}catch{}}
   return res
  }catch{return await c.match(r)||Response.error()}
 })())
});
