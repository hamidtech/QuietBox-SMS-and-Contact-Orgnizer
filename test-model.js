/* Dependency-free state and render regression tests. Does not test browser layout. */
const vm=require('node:vm'),fs=require('node:fs'),assert=require('node:assert/strict');
const source=['ledger-v4.1.js','messaging-extra-v4.js','flows-v4.js','app-v4.1.js','finance-v4.1.js'].map(n=>fs.readFileSync(__dirname+'/public/assets/'+n,'utf8')).join('\n');
const elements=new Map();
function mock(){return {dataset:{},style:{},classList:{toggle(){},add(){}},childNodes:[],innerHTML:'',textContent:'',offsetWidth:80,offsetLeft:1,scrollTop:0,scrollHeight:1200,selectionStart:0,value:'',setAttribute(){},removeAttribute(){},toggleAttribute(){},addEventListener(){},focus(){},setSelectionRange(){},querySelector(){return mock()},querySelectorAll(){return Array.from({length:15},mock)},append(){},remove(){},scrollIntoView(){},insertAdjacentHTML(){}}}
function element(s){if(!elements.has(s))elements.set(s,mock());return elements.get(s)}
const ctx=vm.createContext({console,assert,document:{querySelector:element,getElementById:s=>element("#"+s),querySelectorAll:()=>[],addEventListener(){},createElement:mock,body:mock()},window:{addEventListener(){},scrollTo(){}},navigator:{},location:{search:'',href:'file:///tmp/index.html'},history:{replaceState(){}},localStorage:{getItem(){return null},setItem(){}},URL,URLSearchParams,requestAnimationFrame:fn=>fn(),setTimeout:()=>0,clearTimeout(){},performance:{now:()=>5000}});
vm.runInContext(source,ctx);
vm.runInContext(`
let sum=0;
for(let i=0;i<15;i++){
 current=i;
 let s=st();
 assert.equal(s.data.length,120);
 let count=s.data.reduce((n,t)=>n+t.messages.length,0);sum+=count;
 assert.ok(count>=1080);
 assert.equal(new Set(s.data.map(t=>t.id)).size,120);
 assert.ok(getList().length>=100);
 let target=s.data[7]; target.name='UniqueContact'+i;
 s.data[0].messages[0].text='UniqueContact'+i;
 s.query=target.name; assert.equal(getList()[0].id,target.id);s.query='';
 openThread(s.data[0].id);assert.equal(s.screen,'chat');assert.equal(thread().unread,0);
 showMenu('contact',s.thread);assert.ok(menuView().includes('float-menu'));assert.equal((menuView().match(/class="sheet-action /g)||[]).length,3);
 showMenu('numbers',s.thread);assert.ok(menuView().includes('+1 202-555'));
 hideMenu();
 let original=thread().messages.length, oldOther=states[(i+1)%15].data[0].messages.length;
 s.reply=thread().messages[0];assert.ok(chatView().includes('reply-draft'));
 pushMessage(thread(),'Independent test '+i,{reply:s.reply.text,replyFa:s.reply.fa});assert.equal(thread().messages.length,original+1);assert.equal(states[(i+1)%15].data[0].messages.length,oldOther);
 assert.ok(chatView().includes('Independent test '+i));
 goInbox();let t=s.data[0];mutate(t,'archived',true,'Archived');assert.ok(!getList().some(x=>x.id===t.id));undo();assert.ok(getList().some(x=>x.id===t.id));s.selection=[t.id,s.data[1].id];batch('muted',true,'Muted');assert.ok(t.muted&&s.data[1].muted);undo();assert.ok(!t.muted);
 handle('theme');assert.equal(s.dark,i!==7&&i!==12);handle('theme');handle('rtl');assert.equal(s.rtl,true);handle('rtl');
 if(isSms(i)){let otp=s.data.find(x=>x.type==='otp');assert.ok(otp.messages.at(-1).code);assert.ok(row(otp).includes(otp.messages.at(-1).code));}
 else assert.ok(!s.data.some(t=>t.type==='otp'));
 showMenu('notification');assert.ok(menuView().includes('notif-card'));handle('expandNotification');assert.ok(menuView().includes('Collapse'));hideMenu();
 console.log(APPS[i].name+': '+s.data.length+' threads, '+count+' messages · PASS');
}
console.log('Total original messages:',sum);
`,ctx);
vm.runInContext(`
let routes=0, checks=0;
for(let i=0;i<15;i++){
 current=i;states[i]=makeData(i);let s=st(),f=fxState(),c=fxCfg();
 let pages=[...new Set([...c.menu,...c.home,...c.settings].map(x=>x[0]).filter(x=>!['inbox','archive','spam'].includes(x)))];
 openThread(s.data[1].id);
 for(const p of [...pages,'info','conversation','members','media','appearance','notifications','about','onboard']){
  fxGoto(p);assert.ok(fxView().includes('fx-scroll'),p);routes++;fxBack();
 }
 fxGoto('create');f.selected=['t3'];f.draftName='Test group '+i;handle('fxCreate');assert.equal(thread().name,'Test group '+i);assert.equal(thread().type,'group');checks++;
 handle('fxPage',{dataset:{page:'info'}});assert.ok(fxView().includes('Shared media'));handle('fxPage',{dataset:{page:'members'}});handle('fxAddMember',{dataset:{id:'t4'}});assert.ok(f.members[s.thread].includes('t4'));checks++;
 handle('fxToggle',{dataset:{key:'preview',default:'true'}});assert.equal(f.prefs.preview,false);checks++;
 goInbox();fxGoto('requests');let n=f.requests.length;handle('fxAccept',{dataset:{id:f.requests[0]}});assert.equal(f.requests.length,n-1);checks++;
 openThread(s.data[0].id);let m=thread().messages[0];showMenu('message',m.id);handle('fxSaveMessage');assert.ok(f.saved.some(z=>z.m===m.id));checks++;
 if(i===9){goInbox();handle('fxTeam',{dataset:{value:'Product lab'}});assert.equal(f.team,'Product lab');assert.ok(getList().length<100);checks++}
 if(i===4||i===6||i===8){goInbox();handle('fxSwitchProfile',{dataset:{index:'1'}});assert.equal(f.activeProfile,1);assert.ok(getList().length<100);checks++}
 console.log('Flow PASS '+APPS[i].name+': '+pages.length+' native destinations');
}
console.log('Full-flow checks: '+routes+' route renders; '+checks+' state assertions.');
`,ctx);
const manifest=JSON.parse(fs.readFileSync(__dirname+'/docs/manifest.json','utf8'));ctx.manifest=manifest;
vm.runInContext(`
let auditRoutes=0;
for(let i=0;i<APPS.length;i++){
 current=i;states[i]=makeData(i);let s=st();openThread(s.data[1].id);
 let spec=manifest.messaging.find(a=>a.id===APPS[i].id);assert.ok(spec,'manifest '+APPS[i].id);
 for(let p of spec.routes){if(['settings','calls','stories'].includes(p)){s.screen=p;render();assert.ok(stage.innerHTML.length>100);openThread(s.data[1].id)}else{fxGoto(p);let html=fxView();assert.ok(html.includes('fx-scroll'),spec.id+' '+p);assert.ok(!html.includes('Message unavailable'),spec.id+' '+p+' empty thread');fxBack()}auditRoutes++}
 goInbox('financial');assert.equal(getList().filter(t=>t.source).length,QB_BANKS.length);
 let raw=QB_RAW[40];openThread(qbSourceThread(raw.id).id);assert.ok(chatView().includes('data-message="'+raw.id+'"'));assert.ok(chatView().includes('data-action="qbFinanceRef"'));assert.ok(chatView().includes(raw.text.slice(0,5)));console.log('Audit messaging '+spec.id+': '+spec.routes.length+' screens + source link');
}
current=10;let m=xmState(),rcs=m.rcs;xmAct('xmRCS',{dataset:{}});assert.notEqual(m.rcs,rcs);
openThread(st().data[1].id);document.querySelector('#xmQuestion').value='Test poll';document.querySelector('#xmOption1').value='One';document.querySelector('#xmOption2').value='Two';xmAct('xmCreatePoll',{dataset:{}});let p=thread().messages.at(-1).poll;assert.ok(p);let prev=m.polls[p].votes[0];xmAct('xmVote',{dataset:{id:p,index:'0'}});assert.equal(m.polls[p].votes[0],prev+1);
current=11;m=xmState();let n=m.connected[0];xmAct('xmConnectNetwork',{dataset:{value:n}});assert.ok(!m.connected.includes(n));xmAct('xmConnectNetwork',{dataset:{value:n}});assert.ok(m.connected.includes(n));xmAct('xmNet',{dataset:{value:n}});assert.ok(getList().length<120);document.querySelector('#xmNewLabel').value='Audit label';xmAct('xmAddLabel',{dataset:{}});assert.ok(m.labels.includes('Audit label'));document.querySelector('#xmReminder').value='Follow up';document.querySelector('#xmReminderWhen').value='2026-12-29T10:00';xmAct('xmAddReminder',{dataset:{}});assert.ok(m.reminders.some(x=>x.text==='Follow up'));
current=12;m=xmState();xmAct('xmServer',{dataset:{value:'Product lab'}});assert.equal(m.server,'Product lab');xmAct('xmJoinVoice',{dataset:{value:'Design lounge'}});assert.equal(m.voice,'Design lounge');xmAct('xmLeaveVoice',{dataset:{}});assert.equal(m.voice,null);
current=13;m=xmState();for(let k of Object.keys(m.links))if(m.links[k])xmAct('xmLink',{dataset:{value:k}});assert.equal(xmStatus(),false);openThread(st().data[0].id);pushMessage(thread(),'Queued message');assert.equal(thread().messages.at(-1).pending,true);assert.ok(m.queue.length);xmAct('xmLink',{dataset:{value:Object.keys(m.links)[0]}});xmAct('xmSync',{dataset:{}});assert.equal(thread().messages.at(-1).pending,false);assert.equal(m.queue.length,0);
current=14;m=xmState();xmAct('xmFollowTopic',{dataset:{id:'t1'}});assert.ok(m.following.includes('t1'));xmAct('xmCaughtUp',{dataset:{}});assert.ok(st().data.filter(x=>x.type==='group').every(t=>t.unread===0));
console.log('All 5 new messaging distinct features tested; manifest routes:',auditRoutes);
let rows=qbTransactions(),auditStatus=Object.fromEntries(['registered','review','duplicate','ignored'].map(s=>[s,rows.filter(t=>t.status===s).length]));
assert.equal(rows.length,QB_RAW.length);assert.equal(new Set(rows.map(t=>t.id)).size,rows.length);assert.equal(QB_RAW.length,697);
assert.ok(auditStatus.registered>600&&auditStatus.review>0&&auditStatus.duplicate>0&&auditStatus.ignored>0);
let x=qbTotals(rows);assert.equal(x.income,rows.filter(t=>t.status==='registered'&&['deposit','card_in'].includes(t.kind)).reduce((s,t)=>s+t.amount,0));assert.equal(x.expense,rows.filter(t=>t.status==='registered'&&['withdrawal','card_out'].includes(t.kind)).reduce((s,t)=>s+t.amount,0));
assert.equal(qbISO('۱۴۰۵/۱۰/۰۱'),'2026-12-22');assert.equal(qbISO('1405/13/01'),'');assert.equal(qbISO('1405/07/31'),'');
for(let t of rows){let raw=qbRaw(t.id),th=qbSourceThread(t.id);assert.ok(raw&&th);assert.equal(th.messages.find(m=>m.id===t.id).text,raw.text)}
let valid=rows.find(t=>t.status==='registered'),originalAmount=valid.amount,financeRoutes=0;
for(let i=0;i<FIN_APPS.length;i++){finSetVariant(i);let spec=manifest.finance.find(a=>a.id===FIN_APPS[i].id);for(let p of [...spec.routes,'filters']){FIN_ID=valid.id;let html=finBody(p);assert.ok(html.length>80,spec.id+' '+p);if(p==='detail')assert.ok(html.includes('data-fa="message"')&&html.includes(valid.id));financeRoutes++}assert.equal(finFilterRows().length,auditStatus.registered);console.log('Audit finance '+spec.id+': '+(spec.routes.length+1)+' screens + source link')}
FIN_DATA.filter.bank=valid.bank;assert.ok(finFilterRows().every(t=>t.bank===valid.bank));FIN_DATA.filter.account=valid.account;assert.ok(finFilterRows().every(t=>t.account===valid.account));FIN_DATA.filter.start=valid.date;FIN_DATA.filter.end=valid.date;assert.ok(finFilterRows().every(t=>t.date===valid.date));FIN_DATA.filter={...FIN_DEFAULT_FILTER};
qbOverride(valid.id,{amount:originalAmount+12345,category:'متفرقه'});for(let i=0;i<FIN_APPS.length;i++){FIN_V=i;assert.equal(qbTx(valid.id).amount,originalAmount+12345);assert.equal(finFilterRows().find(t=>t.id===valid.id).category,'متفرقه')}
let ac=QB_BANKS[0],raw=qbAddRaw(ac.id,'بانک '+ac.bank+'\\nعملیات: کارت به کارت دریافتی\\nمبلغ: ۳٬۴۰۰٬۰۰۰ ریال\\nحساب: '+qbFa(ac.last)+'\\nطرف حساب: آوا احمدی\\nمانده: ۲۳٬۵۰۰٬۰۰۰ ریال\\nشماره پیگیری: ۹۹۹۹۹۹۹');
assert.equal(qbTx(raw.id).amount,3400000);assert.equal(qbTx(raw.id).kind,'card_in');assert.equal(qbTx(raw.id).status,'registered');assert.equal(qbSourceThread(raw.id).messages.find(m=>m.id===raw.id).text,raw.text);
let du=qbAddRaw(ac.id,raw.text);assert.equal(qbTx(du.id).status,'duplicate');assert.equal(qbTotals(qbTransactions()).count,auditStatus.registered+1);qbOverride(raw.id,{reconciled:true});assert.ok(qbTx(raw.id).reconciled);
FIN_V=2;let b=finBudgetRows()[0];finVS().alloc[FIN_DATA.month][b.category]=b.allocated+1000;assert.equal(finBudgetRows()[0].allocated,b.allocated+1000);
FIN_V=4;let month=FIN_DATA.month;finAction('month',{value:'-1'});assert.notEqual(FIN_DATA.month,month);assert.ok(finCalendar().includes('fin-calendar-grid'));
qbReset();assert.equal(QB_RAW.length,697);assert.equal(qbTx(valid.id).amount,originalAmount);console.log('Ledger '+JSON.stringify(auditStatus)+'; '+financeRoutes+' finance route renders; all source and state assertions PASS');
`,ctx);
vm.runInContext(`
let registered=qbRegistered(qbTransactions()),t0=registered.find(t=>t.kind==='card_in');
for(let [key,val] of [['bank',t0.bank],['account',t0.account],['payee',t0.payee],['kind',t0.kind],['category',t0.category]]){FIN_DATA.filter={...FIN_DEFAULT_FILTER,[key]:val};assert.ok(finFilterRows().length>0);assert.ok(finFilterRows().every(t=>t[key]===val));}
FIN_DATA.filter={...FIN_DEFAULT_FILTER,status:'review'};assert.ok(finFilterRows().every(t=>t.status==='review'));FIN_DATA.filter={...FIN_DEFAULT_FILTER};
function setField(id,val){document.getElementById(id).value=String(val)}
FIN_V=0;FIN_ID=t0.id;finGoto('detail',t0.id);
setField('finEditAmount',t0.amount+1000);setField('finEditKind',t0.kind);setField('finEditStatus','registered');setField('finEditPayee','Audit person');setField('finEditCategory','متفرقه');setField('finEditNote','Audit note');finAction('saveTx',{id:t0.id});assert.equal(qbTx(t0.id).payee,'Audit person');assert.equal(qbTx(t0.id).amount,t0.amount+1000);assert.equal(qbTx(t0.id).notes,'Audit note');
finAction('reconciled',{id:t0.id});assert.ok(qbTx(t0.id).reconciled);
setField('finRuleMatch','آفتاب');setField('finRuleCategory','متفرقه');finAction('addRule');assert.ok(QB_RULES.some(r=>r.match==='آفتاب'));assert.ok(qbTransactions().filter(t=>t.payee.includes('آفتاب')&&t.status==='registered').every(t=>t.category==='متفرقه'));finAction('removeRule',{index:'0'});assert.equal(QB_RULES.length,0);
FIN_V=1;setField('finGoalName','Audit goal');setField('finGoalTarget',5000000);finAction('newGoal');let g=finVS().goals.at(-1);assert.equal(g.name,'Audit goal');setField('goal-'+g.id,10000);finAction('contribute',{id:g.id});assert.equal(g.saved,10000);
FIN_V=4;let mo=FIN_DATA.month;let day=mo+'/01';finAction('day',{value:day});assert.equal(FIN_DATA.day,day);finAction('day',{value:day});assert.equal(FIN_DATA.day,'');
let review=qbTransactions().find(t=>t.status==='review');finAction('ignore',{id:review.id});assert.equal(qbTx(review.id).status,'ignored');qbReset();
console.log('Extended finance state tests PASS: all filter dimensions, edit, reconciliation, rules, goal contribution, day selection, ignore, reset.');
`,ctx);
