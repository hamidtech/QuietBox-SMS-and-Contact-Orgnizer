'use strict';
let QB_MODE='home',QB_FIN_READY=false;
function qbUrl(mode,sid=null){try{let u=new URL(location.href);u.searchParams.set('mode',mode);u.searchParams.set('v',current+1);u.searchParams.set('f',FIN_V+1);if(sid)u.searchParams.set('sms',sid);else u.searchParams.delete('sms');history.replaceState(null,'',u)}catch{}}
function qbGoMode(mode,{sid=null,keepURL=false}={}){
 if(!['home','messages','finance'].includes(mode))mode='home';QB_MODE=mode;
 document.getElementById('labHome').hidden=mode!=='home';
 document.getElementById('messageWorkspace').hidden=mode!=='messages';
 document.getElementById('messagePicker').hidden=mode!=='messages';
 document.getElementById('financeWorkspace').hidden=mode!=='finance';
 if(mode==='messages'){render();updateLab();requestAnimationFrame(moveHighlight)}
 if(mode==='finance'){if(!QB_FIN_READY){QB_FIN_READY=true;finSetVariant(FIN_DATA.lastFin||0)}else finRender()}
 document.getElementById('qbSharedSummary').textContent=QB_RAW.length+' synthetic SMS · '+QB_BANKS.length+' accounts · exact two-way references';
 window.scrollTo(0,0);if(!keepURL)qbUrl(mode,sid)
}
function qbGoFinance(sid){qbGoMode('finance',{sid});if(sid&&qbTx(sid))finGoto('detail',sid);else finGoto(finApp().home);qbUrl('finance',sid)}
function qbGoMessage(sid){let t=qbSourceThread(sid);if(!t)return;qbGoMode('messages',{sid});goInbox('financial');openThread(t.id);requestAnimationFrame(()=>{let b=document.querySelector('[data-message="'+sid+'"]');if(b){let sc=document.getElementById('messages');if(sc){let r=b.getBoundingClientRect(),box=sc.getBoundingClientRect();sc.scrollTop+=r.top-box.top-(sc.clientHeight-r.height)/2;}b.classList.add('qb-ref-highlight')}});qbUrl('messages',sid)}
document.addEventListener('click',e=>{let b=e.target.closest('[data-qb-mode]');if(b)qbGoMode(b.dataset.qbMode)});
document.getElementById('finVariantSelect').addEventListener('change',()=>qbUrl('finance'));
finBind();
(function(){let p=new URLSearchParams(location.search),mode=p.get('mode')||'home',sid=p.get('sms'),f=Number(p.get('f'))-1;if(p.has('f')&&f>=0&&f<FIN_APPS.length){FIN_DATA.lastFin=f;FIN_V=f}
if(mode==='messages'&&sid&&qbRaw(sid))qbGoMessage(sid);else if(mode==='finance'&&sid&&qbRaw(sid))qbGoFinance(sid);else qbGoMode(mode)})();
