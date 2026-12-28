'use strict';
// QuietBox evidence corpus: all data is fictional, generated locally.
// The parser consumes raw SMS text. No real banking or SMS permissions.
const QB_LEDGER_KEY='quietbox.lab.ledger.v4';
const QB_BANKS=[
{id:'mellat-1284',bank:'ملت',en:'Mellat',name:'حساب جاری',last:'1284',color:'#ba434b',opening:420000000},
{id:'melli-4317',bank:'ملی',en:'Melli',name:'پس‌انداز',last:'4317',color:'#a7792c',opening:340000000},
{id:'saman-0932',bank:'سامان',en:'Saman',name:'هزینه‌های روزانه',last:'0932',color:'#1581a4',opening:152000000},
{id:'pasargad-6721',bank:'پاسارگاد',en:'Pasargad',name:'حساب شخصی',last:'6721',color:'#8b5e32',opening:284000000},
{id:'tejarat-9086',bank:'تجارت',en:'Tejarat',name:'کارت خرید',last:'9086',color:'#355ca3',opening:180000000},
{id:'mellat-5503',bank:'ملت',en:'Mellat',name:'حساب پروژه',last:'5503',color:'#ba434b',opening:248000000},
{id:'sepah-2440',bank:'سپه',en:'Sepah',name:'حساب ذخیره',last:'2440',color:'#11806c',opening:290000000}
];
const QB_PAYEES=[
['فروشگاه نوبهار','خرید روزمره'],['تاکسی شهر','حمل و نقل'],['کافه آبان','غذا و کافه'],['کتاب‌فروشی سپید','آموزش'],['سوپرمارکت آفتاب','خرید روزمره'],['اینترنت نمونه','قبوض'],['داروخانه بهار','سلامت'],['رستوران سرو','غذا و کافه'],['پوشاک سپهر','پوشاک'],['باشگاه انرژی','سلامت'],['فروشگاه دیجیتال آریا','خرید روزمره'],['استودیو طراحی','درآمد پروژه'],['شرکت نمونه','حقوق'],['آوا احمدی','اشخاص'],['رضا بهرامی','اشخاص'],['مینا کریمی','اشخاص'],['سارا نوری','اشخاص'],['علی رضایی','اشخاص'],['شهر کتاب','آموزش'],['آژانس سفر','حمل و نقل'],['بیمه نمونه','قبوض'],['خدمات ساختمان','مسکن']
];
const QB_CATEGORIES=[...new Set(QB_PAYEES.map(x=>x[1])),'انتقال داخلی','متفرقه','نیاز به بررسی'];
const QB_KIND={deposit:'واریز',withdrawal:'برداشت',card_in:'کارت‌به‌کارت دریافتی',card_out:'کارت‌به‌کارت ارسالی',own_in:'انتقال داخلی دریافتی',own_out:'انتقال داخلی ارسالی',unknown:'نامشخص',nonfinance:'غیرمالی'};
const QB_IN=['deposit','card_in','own_in'],QB_OUT=['withdrawal','card_out','own_out'];
const QB_DATE_FORMAT=new Intl.DateTimeFormat('en-US-u-ca-persian-nu-latn',{year:'numeric',month:'2-digit',day:'2-digit',timeZone:'Asia/Tehran'});
function qbFa(x){return String(x).replace(/\d/g,d=>'۰۱۲۳۴۵۶۷۸۹'[d])}
function qbNorm(x){return String(x??'').replace(/[۰-۹]/g,c=>String('۰۱۲۳۴۵۶۷۸۹'.indexOf(c))).replace(/[٠-٩]/g,c=>String('٠١٢٣٤٥٦٧٨٩'.indexOf(c))).replace(/ي/g,'ی').replace(/ك/g,'ک').replace(/\u200c/g,' ')}
function qbDate(iso){let d=new Date(iso);if(!Number.isFinite(+d))return '';let p=Object.fromEntries(QB_DATE_FORMAT.formatToParts(d).map(x=>[x.type,x.value]));return p.year+'/'+p.month+'/'+p.day}
const QB_ISO_CACHE=new Map();function qbISO(pdate){if(QB_ISO_CACHE.has(pdate))return QB_ISO_CACHE.get(pdate);let [y,m,d]=qbNorm(pdate).split('/').map(Number);if(!y||!m||!d)return '';let p=y+'/'+String(m).padStart(2,'0')+'/'+String(d).padStart(2,'0');let t=Date.UTC(y+621,2,20,12);for(let i=-5;i<375;i++){let iso=new Date(t+i*86400000).toISOString();if(qbDate(iso)===p){let out=iso.slice(0,10);QB_ISO_CACHE.set(pdate,out);return out}}QB_ISO_CACHE.set(pdate,'');return ''}
function qbMoney(n){return qbFa(Math.round(n).toLocaleString('en-US').replace(/,/g,'٬'))}
function qbRng(seed){return()=>{seed=(seed*1664525+1013904223)>>>0;return seed/4294967296}}
function qbGenerate(){
 let rand=qbRng(843761),pick=a=>a[Math.floor(rand()*a.length)],data=[],balances=Object.fromEntries(QB_BANKS.map(b=>[b.id,b.opening])),serial=1;
 const push=(a,kind,amount,payee,iso,ref,style=0)=>{
  let inFlow=QB_IN.includes(kind);balances[a.id]+=inFlow?amount:-amount;let unit=style===2?'تومان':'ریال',num=unit==='تومان'?amount/10:amount,fmt=style===1?String(num.toLocaleString('en-US')):qbMoney(num),balance=qbMoney(balances[a.id]);
  let type=QB_KIND[kind],lines=style===1?['بانک '+a.bank,type+' مبلغ: '+fmt+' '+unit,'حساب: '+a.last,'طرف حساب: '+payee,'مانده: '+balance+' ریال','پیگیری: '+ref]:['بانک '+a.bank,'عملیات: '+type,'مبلغ: '+fmt+' '+unit,'حساب/کارت: '+qbFa(a.last),'طرف حساب: '+payee,'مانده: '+balance+' ریال','شماره پیگیری: '+qbFa(ref)];
  const row={id:'sms-'+String(serial++).padStart(5,'0'),sender:'بانک '+a.bank,account:a.id,iso,text:lines.join('\n')};data.push(row);return row;
 };
 const start=Date.UTC(2026,6,1,8),end=Date.UTC(2026,11,28,12),days=Math.round((end-start)/86400000);
 for(let d=0;d<days;d++){
  let day=new Date(start+d*86400000),count=2+Math.floor(rand()*4);
  for(let j=0;j<count;j++){const a=pick(QB_BANKS),k=pick(['withdrawal','withdrawal','withdrawal','withdrawal','card_out','card_in','deposit']),p=k==='deposit'?pick(QB_PAYEES.slice(11,13)):k==='card_in'||k==='card_out'?pick(QB_PAYEES.slice(13,18)):pick(QB_PAYEES.slice(0,11));let amount=k==='deposit'?(300+Math.floor(rand()*2700))*100000:k==='card_in'||k==='card_out'?(10+Math.floor(rand()*280))*100000:(7+Math.floor(rand()*170))*100000;
   let iso=new Date(+day+(j*70+Math.floor(rand()*60))*60000).toISOString();let row=push(a,k,amount,p[0],iso,String(870000+serial),j%3);if(serial%79===0){data.push({...row,id:'sms-'+String(serial++).padStart(5,'0'),iso:new Date(+new Date(iso)+30000).toISOString()})}
  }
  if(d%9===0){let a=QB_BANKS[d%QB_BANKS.length],b=QB_BANKS[(d+3)%QB_BANKS.length],amount=(40+Math.floor(rand()*160))*100000,ref=String(990000+d),iso=new Date(+day+10*3600000).toISOString();push(a,'own_out',amount,'حساب خودم · '+b.last,iso,ref);push(b,'own_in',amount,'حساب خودم · '+a.last,new Date(+day+10*3600000+60000).toISOString(),ref)}
  if(d%13===0){let a=pick(QB_BANKS);data.push({id:'sms-'+String(serial++).padStart(5,'0'),sender:'بانک '+a.bank,account:a.id,iso:day.toISOString(),text:'بانک '+a.bank+'\nتراکنش انجام شد\nحساب: '+a.last+'\nمبلغ: نامشخص\nلطفا جزئیات را بررسی کنید'})}
  if(d%17===0){let a=pick(QB_BANKS);data.push({id:'sms-'+String(serial++).padStart(5,'0'),sender:'بانک '+a.bank,account:a.id,iso:day.toISOString(),text:'کد تایید ورود آزمایشی شما: '+Math.floor(100000+rand()*900000)+'\nاین کد را با دیگران به اشتراک نگذارید.'})}
 }
 return data.sort((a,b)=>a.iso.localeCompare(b.iso)||a.id.localeCompare(b.id));
}
let QB_RAW=qbGenerate();let QB_OVER={},QB_RULES=[],QB_EXTRA=[],QB_REV=0;
try{let old=JSON.parse(localStorage.getItem(QB_LEDGER_KEY)||'{}');QB_OVER=old.over||{};QB_RULES=old.rules||[];QB_EXTRA=Array.isArray(old.extra)?old.extra:[];QB_RAW.push(...QB_EXTRA)}catch{}
function qbSave(){try{localStorage.setItem(QB_LEDGER_KEY,JSON.stringify({over:QB_OVER,rules:QB_RULES,extra:QB_EXTRA}))}catch{}QB_REV++}
function qbParse(raw){
 let t=qbNorm(raw.text),lower=t.toLowerCase(),account=QB_BANKS.find(b=>b.id===raw.account)||QB_BANKS.find(b=>t.includes(b.last)),date=qbDate(raw.iso),base={id:raw.id,sourceId:raw.id,account:account?.id||'',bank:account?.bank||'',last:account?.last||'',iso:raw.iso,date,amount:0,balance:null,kind:'unknown',category:'نیاز به بررسی',payee:'نامشخص',status:'review',confidence:0,ref:'',notes:''};
 if(/کد\s*(?:تایید|تأیید|ورود)|verification|otp|رمز\s*پویا|تبلیغ/.test(lower)&&!/(?:مبلغ[:：]|برداشت|واریز)/.test(lower))return {...base,kind:'nonfinance',status:'ignored',confidence:1};
 const isOwn=/انتقال\s+داخلی|حساب خودم/.test(t),out=/ارسالی|برداشت|خرید|خروج/.test(t),inn=/دریافتی|واریز|ورود/.test(t),card=/کارت\s*به\s*کارت/.test(t);
 let kind=isOwn?(out?'own_out':inn?'own_in':'unknown'):card?(out?'card_out':inn?'card_in':'unknown'):out?'withdrawal':inn?'deposit':'unknown';
 const amountMatch=t.match(/مبلغ\s*[:：]?\s*([0-9][0-9,٬.\s]*?)\s*(ریال|تومان|IRR|IRT)/i);
 const balMatch=t.match(/مانده\s*[:：]?\s*([\-−]?[0-9][0-9,٬.\s]*?)\s*(ریال|تومان|IRR|IRT)/i);
 const toRial=m=>m?Number(m[1].replace(/[^0-9\-]/g,''))*(/تومان|IRT/i.test(m[2])?10:1):null;
 const amount=toRial(amountMatch),balance=toRial(balMatch),payee=(t.match(/طرف\s*حساب\s*[:：]\s*([^\n]+)/)||[])[1]?.trim()||'نامشخص',ref=(t.match(/(?:شماره\s*)?پیگیری\s*[:：]\s*(\d+)/)||[])[1]||'';
 let category=isOwn?'انتقال داخلی':QB_PAYEES.find(z=>qbNorm(z[0])===payee)?.[1]||(card?'اشخاص':'متفرقه');
 let status=amount>0&&kind!=='unknown'&&account?'registered':'review',confidence=status==='registered'?(payee==='نامشخص'?.86:.98):.48;
 return {...base,amount:amount||0,balance,kind,category,payee,ref,status,confidence};
}
let QB_TX_CACHE={rev:-1,rows:[]};function qbTransactions(){if(QB_TX_CACHE.rev===QB_REV)return QB_TX_CACHE.rows;let seen=new Set(),rows=QB_RAW.map(raw=>{let z=qbParse(raw);if(z.status==='registered'&&z.ref){let key=[z.account,z.kind,z.amount,z.ref].join('|');if(seen.has(key))z={...z,status:'duplicate',confidence:1};else seen.add(key)}
 for(const rule of QB_RULES){if(z.status==='registered'&&qbNorm(z.payee+' '+raw.text).toLowerCase().includes(qbNorm(rule.match).toLowerCase()))z.category=rule.category}
 if(QB_OVER[z.id])z={...z,...QB_OVER[z.id]};return z});QB_TX_CACHE={rev:QB_REV,rows};return rows}
function qbTx(id){return qbTransactions().find(t=>t.id===id)}
function qbRaw(id){return QB_RAW.find(t=>t.id===id)}
function qbRegistered(rows){return rows.filter(z=>z.status==='registered')}
function qbTotals(rows){let r=qbRegistered(rows);return {count:r.length,income:r.filter(z=>['deposit','card_in'].includes(z.kind)).reduce((n,z)=>n+z.amount,0),expense:r.filter(z=>['withdrawal','card_out'].includes(z.kind)).reduce((n,z)=>n+z.amount,0),transfers:r.filter(z=>z.kind==='own_out').reduce((n,z)=>n+z.amount,0),cardIn:r.filter(z=>z.kind==='card_in').reduce((n,z)=>n+z.amount,0),cardOut:r.filter(z=>z.kind==='card_out').reduce((n,z)=>n+z.amount,0)}}
function qbAddRaw(account,text,iso=new Date('2026-12-28T12:00:00+03:30').toISOString()){let bank=QB_BANKS.find(b=>b.id===account);if(!bank||!text.trim())return null;let id='sms-added-'+Date.now()+'-'+QB_EXTRA.length,raw={id,sender:'بانک '+bank.bank,account,iso,text:text.trim()};QB_EXTRA.push(raw);QB_RAW.push(raw);qbSave();return raw}
function qbOverride(id,partial){let t=qbTx(id);if(!t)return false;QB_OVER[id]={...(QB_OVER[id]||{}),...partial};qbSave();return true}
function qbReset(){QB_OVER={};QB_RULES=[];QB_EXTRA=[];QB_RAW=qbGenerate();qbSave()}
let QB_THREAD_CACHE={rev:-1,threads:[]};function qbThreads(){if(QB_THREAD_CACHE.rev===QB_REV)return QB_THREAD_CACHE.threads;let old=Object.fromEntries(QB_THREAD_CACHE.threads.map(t=>[t.id,t])),rows=QB_BANKS.map((a,i)=>{let ms=QB_RAW.filter(x=>x.account===a.id).sort((a,b)=>a.iso.localeCompare(b.iso)).map(raw=>({id:raw.id,sourceId:raw.id,text:raw.text,fa:raw.text,out:false,day:qbDate(raw.iso),time:new Date(raw.iso).toLocaleTimeString('en-GB',{hour:'2-digit',minute:'2-digit',timeZone:'Asia/Tehran'})}));return {id:'bank-'+a.id,source:true,name:'Bank '+a.en+' · '+a.last,fa:'بانک '+a.bank+' · '+a.last,color:a.color,type:'bank',unread:old['bank-'+a.id]?.unread??(i<3?2:0),pinned:old['bank-'+a.id]?.pinned??false,archived:false,muted:false,deleted:false,spam:false,category:'Banking',numbers:['SMS demo · '+a.last],time:ms.at(-1)?.day||'',rank:900-i,messages:ms}});
 QB_THREAD_CACHE={rev:QB_REV,threads:rows};return rows}
function qbThread(id){return qbThreads().find(t=>t.id===id)}
function qbSourceThread(sid){let raw=qbRaw(sid);return raw?qbThread('bank-'+raw.account):null}
