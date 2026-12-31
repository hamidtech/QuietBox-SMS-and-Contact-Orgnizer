(()=>{
'use strict';
const dictionary={
fa:{nav:'بازبینی مستندات',heading:'بازبینی سند',private:'خصوصی · فقط مالک پروژه',signIn:'ورود مالک',signOut:'خروج',signInHelp:'برای مشاهده وضعیت، ثبت نظر و تاریخچه وارد شوید.',loading:'در حال دریافت…',retry:'تلاش دوباره',status:'وضعیت بازبینی',note:'بازخورد و توضیحات',placeholder:'نظر، تصمیم یا اصلاحات پیشنهادی…',save:'ذخیره در سرور',saving:'در حال ذخیره در سرور…',saved:'ذخیره شد',last:'آخرین ذخیره در سرور',never:'هنوز ذخیره نشده',dirty:'پیش‌نویس محلی · ذخیره‌نشده در سرور',localError:'پیش‌نویس در این مرورگر قابل ذخیره نیست. صفحه را نبندید.',error:'ارتباط با سرور برقرار نشد؛ پیش‌نویس شما باقی مانده است.',loadError:'دریافت اطلاعات ناموفق بود. دوباره تلاش کنید یا وارد حساب مالک شوید.',expired:'نشست ورود پایان یافته است. برای ادامه دوباره وارد شوید؛ پیش‌نویس باقی می‌ماند.',history:'تاریخچه بازبینی',emptyHistory:'هنوز بازخوردی ثبت نشده است.',more:'تاریخچه بیشتر',version:'نسخه سند',revision:'بازبینی',conflict:'نسخه سند یا بازخورد سرور تغییر کرده است. پیش‌نویس حفظ شده؛ پیش از ذخیره مقایسه کنید.',useServer:'بازیابی نسخه سرور',keepDraft:'ادامه با پیش‌نویس روی نسخه فعلی',confirmDiscard:'پیش‌نویس محلی حذف و نسخه سرور بارگذاری شود؟',confirmRebase:'پیش‌نویس شما با نسخه فعلی سند و بازبینی سرور مرتبط شود؟ پس از مقایسه، آن را ذخیره کنید.',serverNote:'آخرین بازخورد سرور',stale:'محتوای سند پس از آخرین بازبینی تغییر کرده است؛ تصمیم قبلی در تاریخچه محفوظ است.',dashboard:'پیشرفت بازبینی مستندات',dashIntro:'وضعیت بازبینی مالک، جدا از نشانک‌ها و پیشرفت مطالعه محلی.',total:'کل اسناد',reviewed:'دارای تصمیم در نسخه فعلی',progress:'پیشرفت بازبینی',search:'جست‌وجوی عنوان یا شناسه',all:'همه وضعیت‌ها',recent:'آخرین بازخوردها',noMatches:'سندی با این فیلتر پیدا نشد.',json:'خروجی JSON',md:'خروجی Markdown',exportError:'دریافت خروجی ناموفق بود.',exporting:'در حال دریافت خروجی…',date:'آخرین ذخیره',doc:'سند',savedLocally:'پیش‌نویس در این دستگاه نگهداری می‌شود؛ پس از ذخیره در سرور روی سایر دستگاه‌ها دیده می‌شود.',chars:'کاراکتر',unreviewed:'بررسی نشده',in_progress:'در حال بررسی',approved:'تأیید شده',needs_changes:'نیازمند اصلاح',needs_more_review:'نیازمند بررسی بیشتر',rejected:'رد شده',needs_review:'نیازمند بازبینی مجدد',noChanges:'تغییر ذخیره‌نشده‌ای وجود ندارد.',currentVersion:'نسخه فعلی',oldVersion:'نسخه پیشین',localRead:'نشان مطالعه محلی با تأیید مالک متفاوت است.'},
en:{nav:'Document review',heading:'Review this document',private:'Private · project owner only',signIn:'Owner sign-in',signOut:'Sign out',signInHelp:'Sign in to view review status, leave feedback, and see history.',loading:'Loading…',retry:'Retry',status:'Review status',note:'Feedback and notes',placeholder:'Your decisions, comments, or requested edits…',save:'Save to server',saving:'Saving to server…',saved:'Saved',last:'Last server save',never:'Not yet saved',dirty:'Local draft · not saved to server',localError:'Local draft storage is unavailable. Keep this page open.',error:'Server communication failed; your draft has been retained.',loadError:'Could not load review information. Retry or sign in as the owner.',expired:'Your session expired. Sign in again; the draft is retained.',history:'Review history',emptyHistory:'No feedback has been recorded yet.',more:'Load more history',version:'Document version',revision:'Revision',conflict:'The document version or server feedback has changed. Your draft is retained; compare before saving.',useServer:'Load server version',keepDraft:'Keep draft against current version',confirmDiscard:'Discard the local draft and load the server version?',confirmRebase:'Associate your draft with the current document and server revision? Compare before saving.',serverNote:'Latest server feedback',stale:'Document content changed since the previous review; the earlier decision remains in history.',dashboard:'Document review progress',dashIntro:'Owner review status is separate from local reading progress and bookmarks.',total:'All documents',reviewed:'Decided on current version',progress:'Review progress',search:'Search title or ID',all:'All statuses',recent:'Latest feedback',noMatches:'No documents match this filter.',json:'Export JSON',md:'Export Markdown',exportError:'Could not download export.',exporting:'Downloading export…',date:'Last saved',doc:'Document',savedLocally:'Drafts stay on this device; server saves are available on other devices.',chars:'characters',unreviewed:'Not reviewed',in_progress:'In review',approved:'Approved',needs_changes:'Needs changes',needs_more_review:'Needs further review',rejected:'Rejected',needs_review:'Review again',noChanges:'No unsaved changes.',currentVersion:'Current version',oldVersion:'Previous version',localRead:'Local reading progress is not owner approval.'}
};
const statuses=['unreviewed','in_progress','approved','needs_changes','needs_more_review','rejected','needs_review'];
const $=(s,root=document)=>root.querySelector(s), el=(tag,attrs={},txt)=>{let n=document.createElement(tag);for(let [k,v] of Object.entries(attrs)){if(k==='class')n.className=v;else if(k==='hidden')n.hidden=v;else n.setAttribute(k,v)}if(txt!==undefined)n.textContent=txt;return n};
const date=(v,lang)=>v?new Intl.DateTimeFormat(lang==='fa'?'fa-IR':'en-US',{dateStyle:'medium',timeStyle:'short'}).format(new Date(v)):'—';
const number=(v,lang)=>new Intl.NumberFormat(lang==='fa'?'fa-IR':'en-US').format(v);
const href=id=>'#doc/'+encodeURIComponent(id);
const login=()=>'/review/login?return='+encodeURIComponent(location.hash||'#review');
const draftKey=id=>'qb-review-draft-v1:'+id;
function readDraft(id){try{const x=JSON.parse(localStorage.getItem(draftKey(id)));return x&&typeof x.feedback==='string'&&x.feedback.length<=20000&&statuses.slice(0,6).includes(x.status)&&Number.isSafeInteger(x.expected_revision)&&typeof x.content_version==='string'?x:null}catch{return null}}
function writeDraft(id,draft){try{if(draft)localStorage.setItem(draftKey(id),JSON.stringify(draft));else localStorage.removeItem(draftKey(id));return true}catch{return false}}
class ApiError extends Error{constructor(code,status=0,data={}){super(code);this.status=status;this.data=data}}
async function api(path,options={}){
  let r;try{r=await fetch('/review/api/'+path,{credentials:'same-origin',cache:'no-store',redirect:'manual',...options})}catch{throw new ApiError('network_error')};
  if(r.type==='opaqueredirect'||r.status===401||r.status===403||r.status>=300&&r.status<400)throw new ApiError('authentication_required',401);
  let body;try{body=await r.json()}catch{throw new ApiError('invalid_response',r.status)}
  if(!r.ok)throw new ApiError(body.error||'server_error',r.status,body);return body;
}
function badge(status,w){return el('span',{class:'review-status review-tone-'+status},w[status]||status)}
function loginLink(w){return el('a',{href:login(),class:'review-button primary',referrerpolicy:'no-referrer'},w.signIn)}
function loadingBox(root,w){root.replaceChildren(el('p',{class:'review-muted',role:'status'},w.loading),loginLink(w))}
function loginBox(root,w,expired=false){root.replaceChildren(el('p',{class:'review-muted'},expired?w.expired:w.signInHelp),loginLink(w))}
function errorBox(root,w,run){root.replaceChildren(el('p',{class:'review-error',role:'alert'},w.loadError));const actions=el('div',{class:'review-auth-actions'}),b=el('button',{type:'button'},w.retry);b.onclick=run;actions.append(loginLink(w),b);root.append(actions)}
// Native radio controls preserve keyboard navigation, exclusive selection and screen-reader labels.
function statusChips(w,values,name,initial,legendText){
 const group=el('fieldset',{class:'review-chip-group'}),legend=el('legend',{},legendText),grid=el('div',{class:'review-chip-grid'}),inputs=[];
 for(const value of values){const label=el('label',{class:'review-chip-label review-tone-'+value}),input=el('input',{type:'radio',name,id:name+'-'+value,value}),chip=el('span',{class:'review-chip'});chip.append(el('span',{class:'review-chip-indicator','aria-hidden':'true'}),el('span',{class:'review-chip-text'},w[value]||value));label.append(input,chip);grid.append(label);inputs.push(input)}
 const set=value=>{(inputs.find(i=>i.value===value)||inputs[0]).checked=true};set(initial);group.append(legend,grid);
 return {group,get value(){return inputs.find(i=>i.checked)?.value||values[0]},set value(value){set(value)},set disabled(value){group.disabled=value}};
}
function panelShell(w){
 const panel=el('aside',{id:'review-panel',class:'review-panel','aria-label':w.heading});
 const details=el('details',{class:'review-details',open:''}),summary=el('summary',{class:'review-summary'}),title=el('span',{},w.heading);
 summary.append(title,el('span',{class:'review-chevron','aria-hidden':'true'}));details.append(summary);
 const content=el('div',{class:'review-content'});content.append(el('p',{class:'review-private'},w.private));const body=el('div',{class:'review-body'});content.append(body);details.append(content);panel.append(details);return {panel,body}
}
let cleanup=()=>{};
function reset(){cleanup();cleanup=()=>{};$('#review-panel')?.remove();document.querySelector('.workspace')?.classList.remove('has-review')}
function mount(doc,lang){
 reset();const w=dictionary[lang],{panel,body}=panelShell(w);const view=$('#view'),outline=$('#outline');const mq=matchMedia('(min-width: 1161px)');
 const position=()=>{if(mq.matches){outline.hidden=false;outline.prepend(panel)}else{view.querySelector('.doc-footer')?.before(panel);if(!panel.isConnected)view.append(panel)}document.querySelector('.workspace').classList.toggle('has-review',mq.matches)};
 mq.addEventListener('change',position);position();
 let active=true;cleanup=()=>{active=false;mq.removeEventListener('change',position)};
 const endpoint='document/'+encodeURIComponent(doc.id);
 async function load(){loadingBox(body,w);try{const data=await api(endpoint);if(active&&panel.isConnected)render(data)}catch(e){if(!active)return;if(e.status===401)loginBox(body,w);else errorBox(body,w,load)}}
 function render(server,retained=null){
  if(!active)return;
  let draft=retained||readDraft(doc.id),conflict=false,busy=false,localOk=true,notice='',noticeKind='';
  if(draft&&server.history.some(x=>x.request_id===draft.request_id)){
    const event=server.history.find(x=>x.request_id===draft.request_id);
    if(event.status===draft.status&&event.feedback===draft.feedback&&event.content_version===draft.content_version){writeDraft(doc.id,null);draft=null}
  }
  conflict=!!draft&&(draft.expected_revision!==server.revision||draft.content_version!==server.content_version);
  if(doc.sha256!==server.content_version)conflict=true;
  const head=el('div',{class:'review-head'});head.append(badge(server.effective_status,w));
  const updated=el('div',{class:'review-muted review-date'},w.last+': '+(server.updated_at?date(server.updated_at,lang):w.never));
  const ver=el('div',{class:'review-version',title:server.content_version},w.version+': '+server.content_version.slice(0,12));
  const stale=el('p',{class:'review-warning',hidden:server.effective_status!=='needs_review'},w.stale);
  const form=el('div',{class:'review-form'}),select=statusChips(w,statuses.slice(0,6),'review-status','unreviewed',w.status);
  const label=el('label',{for:'review-feedback'},w.note),area=el('textarea',{id:'review-feedback',dir:'auto',rows:'7',maxlength:'20000',placeholder:w.placeholder,spellcheck:'false'});
  const count=el('small',{class:'review-muted review-count'}),feedback=el('p',{class:'review-feedback-state',role:'status','aria-live':'polite'}),save=el('button',{type:'button',class:'primary review-save'},w.save);
  const conflictBox=el('div',{class:'review-conflict',hidden:!conflict}),serverText=el('p',{class:'review-server-note',dir:'auto'},server.feedback||'—'),
   discard=el('button',{type:'button'},w.useServer),rebase=el('button',{type:'button'},w.keepDraft);
  conflictBox.append(el('p',{class:'review-warning',role:'alert'},w.conflict),el('small',{},w.serverNote),serverText,discard,rebase);
  const help=el('p',{class:'review-muted review-help'},w.savedLocally),authMsg=el('div',{hidden:true});
  form.append(select.group,label,area,count,conflictBox,save,feedback,authMsg,help);
  const history=el('details',{class:'review-history'}),historyBody=el('div',{class:'review-history-body'});history.append(el('summary',{},w.history),historyBody);
  const dashboardLink=el('a',{href:'#review',class:'review-dashboard-link'},w.dashboard);
  body.replaceChildren(head,updated,ver,stale,form,history,dashboardLink);
  select.value=draft?.status||(server.effective_status==='needs_review'?'in_progress':server.status);
  area.value=draft?.feedback??server.feedback;
  const initialStatus=server.effective_status==='needs_review'?'in_progress':server.status;
  const differs=()=>select.value!==initialStatus||area.value!==server.feedback;
  function display(){
    count.textContent=number(area.value.length,lang)+' / '+number(20000,lang)+' '+w.chars;
    conflictBox.hidden=!conflict;
    const dirty=!!draft||differs();
    save.disabled=busy||conflict||(!dirty&&server.effective_status!=='needs_review');select.disabled=busy;area.disabled=busy;discard.disabled=busy;rebase.disabled=busy||doc.sha256!==server.content_version;
    save.textContent=busy?w.saving:w.save;
    feedback.className='review-feedback-state '+(noticeKind==='error'||!localOk?'review-error':noticeKind==='success'?'review-success':dirty?'review-warning':'review-muted');
    feedback.textContent=!localOk?w.localError:notice|| (busy?w.saving:dirty?w.dirty:server.updated_at?w.noChanges:w.never);
  }
  function changed(){
    notice='';noticeKind='';
    if(!differs()&&!conflict&&server.effective_status!=='needs_review'){draft=null;localOk=writeDraft(doc.id,null)}
    else{draft={status:select.value,feedback:area.value,expected_revision:draft?.expected_revision??server.revision,content_version:draft?.content_version??server.content_version,request_id:crypto.randomUUID()};localOk=writeDraft(doc.id,draft)}
    display()
  }
  area.addEventListener('input',changed);select.group.addEventListener('change',changed);
  discard.onclick=()=>{if(confirm(w.confirmDiscard)){writeDraft(doc.id,null);if(doc.sha256!==server.content_version)location.reload();else render(server)}};
  rebase.onclick=()=>{if(confirm(w.confirmRebase)){conflict=false;draft={status:select.value,feedback:area.value,expected_revision:server.revision,content_version:server.content_version,request_id:crypto.randomUUID()};localOk=writeDraft(doc.id,draft);notice='';display()}};
  save.onclick=async()=>{
    if(busy||conflict)return;
    if(!draft)draft={status:select.value,feedback:area.value,expected_revision:server.revision,content_version:server.content_version,request_id:crypto.randomUUID()};
    localOk=writeDraft(doc.id,draft);busy=true;notice='';display();
    try{
      const result=await api(endpoint,{method:'PUT',headers:{'Content-Type':'application/json'},body:JSON.stringify(draft)});
      if(result.saved_revision===result.revision){
        // Do not erase a newer draft typed in another tab.
        if(readDraft(doc.id)?.request_id===draft.request_id)writeDraft(doc.id,null);
        if(active){render(result);const msg=$('.review-feedback-state',body);msg.textContent=w.saved;msg.className='review-feedback-state review-success'}
      }else if(active){render(result)}
    }catch(e){
      if(!active)return;
      busy=false;
      if(e.status===409&&e.data.current){render(e.data.current,draft);return}
      if(e.status===401){notice=w.expired;authMsg.hidden=false;authMsg.replaceChildren(el('a',{href:login(),class:'review-button'},w.signIn))}
      else {notice=w.error;authMsg.hidden=false;authMsg.replaceChildren(loginLink(w))}noticeKind='error';display()
    }
  };
  function addHistory(events,next){
    if(!historyBody.childElementCount&&!events.length)historyBody.append(el('p',{class:'review-muted'},w.emptyHistory));
    for(const item of events){
      const row=el('div',{class:'review-history-item'}),line=el('div',{class:'review-history-meta'});
      line.append(badge(item.status,w),el('time',{datetime:item.updated_at},date(item.updated_at,lang)));
      row.append(line,el('small',{class:'review-muted',title:item.content_version},w.revision+' '+number(item.revision,lang)+' · '+(item.content_version===server.content_version?w.currentVersion:w.oldVersion)+' · '+item.content_version.slice(0,12)),el('p',{dir:'auto',class:'review-history-text'},item.feedback||'—'));historyBody.append(row);
    }
    if(next){const btn=el('button',{class:'review-more'},w.more);btn.onclick=async()=>{btn.disabled=true;try{const r=await api(endpoint+'?before='+next);btn.remove();addHistory(r.history,r.next_before)}catch(e){btn.disabled=false;btn.textContent=w.retry;if(e.status===401&&!historyBody.querySelector('.review-history-login')){const a=loginLink(w);a.classList.add('review-history-login');historyBody.append(a)}}};historyBody.append(btn)}
  }
  addHistory(server.history,server.next_before);display()
 }
 load()
}
function dashboard(data,lang){
 reset();const w=dictionary[lang],root=$('#view');let active=true;cleanup=()=>{active=false};
 const head=el('div',{class:'review-dashboard-head'});head.append(el('h1',{},w.dashboard),el('p',{class:'lead'},w.dashIntro));
 const body=el('div',{class:'review-dashboard-body'});root.replaceChildren(head,body);
 const map=new Map(data.docs.map(d=>[d.id,d]));
 const title=id=>map.get(id)?.title?.[lang]||map.get(id)?.title?.en||id;
 async function load(){loadingBox(body,w);try{const d=await api('dashboard');if(active)render(d)}catch(e){if(!active)return;if(e.status===401)loginBox(body,w);else errorBox(body,w,load)}}
 function render(d){
  const bar=el('div',{class:'review-progress'}),progress=el('progress',{max:'100',value:String(d.progress),'aria-label':w.progress});
  bar.append(el('div',{class:'review-progress-caption'},w.progress+' · '+number(d.progress,lang)+'%'),progress,el('small',{class:'review-muted'},number(d.reviewed,lang)+' / '+number(d.total,lang)+' '+w.reviewed));
  const metrics=el('div',{class:'review-metrics'}),entries=[[w.total,d.total],[w.reviewed,d.reviewed],...statuses.map(s=>[w[s],d.counts[s]])];
  for(let [label,n] of entries){const line=el('div');line.append(el('strong',{},number(n,lang)),el('span',{},label));metrics.append(line)}
  const tools=el('div',{class:'review-toolbar'}),search=el('input',{type:'search',placeholder:w.search,'aria-label':w.search}),select=statusChips(w,['all',...statuses],'review-filter','all',w.status);select.group.classList.add('review-filter-chips');
  const exp=el('div',{class:'review-export'}),message=el('p',{role:'status',class:'review-muted'});for(let [fmt,label] of [['json',w.json],['md',w.md]]){let b=el('button',{},label);b.onclick=async()=>{b.disabled=true;message.textContent=w.exporting;try{const r=await fetch('/review/api/export?format='+fmt,{credentials:'same-origin',cache:'no-store',redirect:'manual'});if(!r.ok||r.type==='opaqueredirect')throw Error('export');const url=URL.createObjectURL(await r.blob()),a=el('a',{href:url,download:'quietbox-review.'+fmt});document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);message.textContent=''}catch{message.textContent=w.exportError}finally{b.disabled=false}};exp.append(b)}
  tools.append(search,exp,select.group);
  const list=el('div',{class:'review-list'});function filter(){list.replaceChildren();let q=search.value.trim().toLowerCase();let items=d.items.filter(x=>(select.value==='all'||x.effective_status===select.value)&&(!q||(title(x.doc_id)+' '+x.doc_id+' '+(map.get(x.doc_id)?.title.en||'')+' '+(map.get(x.doc_id)?.title.fa||'')).toLowerCase().includes(q)));if(!items.length)list.append(el('p',{class:'review-muted'},w.noMatches));else for(const x of items){const row=el('div',{class:'review-list-row'});row.append(el('a',{href:href(x.doc_id),dir:'auto'},title(x.doc_id)),badge(x.effective_status,w),el('span',{class:'review-muted'},date(x.updated_at,lang)));list.append(row)}}
  search.oninput=filter;select.group.addEventListener('change',filter);filter();
  const recent=el('div',{class:'review-recent'});recent.append(el('h2',{},w.recent));if(!d.recent.length)recent.append(el('p',{class:'review-muted'},w.emptyHistory));else for(const x of d.recent){const item=el('div',{class:'review-recent-item'}),line=el('div',{class:'review-history-meta'});line.append(badge(x.status,w),el('time',{datetime:x.updated_at},date(x.updated_at,lang)));item.append(el('a',{href:href(x.doc_id),dir:'auto'},title(x.doc_id)),line,el('p',{dir:'auto',class:'review-history-text'},x.feedback||'—'));recent.append(item)}
  body.replaceChildren(el('p',{class:'review-private'},w.private),bar,metrics,tools,message,list,recent)
 }
 load()
}
window.QBReview={mount,dashboard,reset,nav:lang=>dictionary[lang].nav};
})();
