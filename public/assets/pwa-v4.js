'use strict';
(function(){
 const install=document.getElementById('installApp');
 let promptEvent=null;
 window.addEventListener('beforeinstallprompt',e=>{e.preventDefault();promptEvent=e;install.hidden=false;});
 install?.addEventListener('click',async()=>{if(!promptEvent)return;const e=promptEvent;promptEvent=null;install.hidden=true;await e.prompt();await e.userChoice;});
 window.addEventListener('appinstalled',()=>{install.hidden=true;promptEvent=null;});
 if('serviceWorker' in navigator && /^https?:$/.test(location.protocol)){
   window.addEventListener('load',()=>{navigator.serviceWorker.register('./sw.js',{updateViaCache:'none'}).catch(e=>console.warn('Offline registration unavailable',e));});
 }
})();
