'use strict';
const CACHE='quietbox-lab-20261228-v4.2';
const ASSETS=['/', '/index.html', '/manifest.webmanifest', '/assets/studio-v4.2.css', '/assets/hub-v4.1.js', '/assets/pwa-v4.js', '/assets/flows-v4.css', '/assets/styles-v4.css', '/assets/finance-v4.1.js', '/assets/ledger-v4.1.js', '/assets/flows-v4.js', '/assets/app-v4.1.js', '/assets/messaging-extra-v4.js', '/assets/icons/maskable-512.png', '/assets/icons/icon-512.png', '/assets/icons/icon-192.png', '/assets/fonts/Vazirmatn.woff2', '/assets/fonts/OFL.txt'];
self.addEventListener('install',e=>e.waitUntil(caches.open(CACHE).then(c=>c.addAll(ASSETS)).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith('quietbox-lab-')&&k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{
 const req=e.request,url=new URL(req.url);
 if(req.method!=='GET'||url.origin!==self.location.origin)return;
 if(req.mode==='navigate'){
    e.respondWith(fetch(req).catch(()=>caches.match('/')).then(r=>r||new Response('Offline content not yet cached',{status:503})));return;
 }
 if(!ASSETS.includes(url.pathname))return;
 e.respondWith(caches.match(url.pathname).then(cached=>cached||fetch(req)));
});
