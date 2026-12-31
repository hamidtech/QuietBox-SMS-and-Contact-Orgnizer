const fs=require('fs'),path=require('path'),crypto=require('crypto'),{Marked,Renderer}=require('marked');
const ROOT=path.resolve(__dirname,'..'), DOC=path.join(ROOT,'docs/project-intelligence'), SITE=path.join(ROOT,'site'),repo='https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer',branch='docs/project-intelligence';
const groups=[
{id:'00-overview',en:'Executive overview',fa:'خلاصه مدیریتی'},
{id:'01-foundations',en:'Product foundations & history',fa:'بنیان محصول و تاریخچه'},
{id:'02-research',en:'Market & references',fa:'بازار و مراجع'},
{id:'03-ux',en:'UX & Design Lab',fa:'تجربه کاربری و آزمایشگاه طراحی'},
{id:'04-engineering',en:'Engineering audit',fa:'ممیزی مهندسی'},
{id:'05-security',en:'Security, performance & delivery',fa:'امنیت، کارایی و تحویل'},
{id:'06-requirements',en:'Requirements & finance',fa:'نیازمندی‌ها و ماژول مالی'},
{id:'07-decisions',en:'Decisions, roadmap & reuse',fa:'تصمیمات، نقشه راه و بازاستفاده'},
{id:'08-quality',en:'Quality, publication & evidence',fa:'کیفیت، انتشار و شواهد'},
{id:'09-registers',en:'Structured registers',fa:'رجیسترهای ساخت‌یافته'}
];
const titles={
'branch-inventory':['Branch inventory','فهرست برنچ‌ها'],'evidence':['Evidence register','رجیستر شواهد'],'feature-inventory':['Feature inventory','فهرست قابلیت‌ها'],'historical-requirements':['Historical requirements','نیازمندی‌های تاریخی'],'issue-inventory':['Issue inventory','فهرست Issueها'],'owner-decisions':['Owner decisions','تصمیم‌های مالک'],'pull-requests':['Pull request inventory','فهرست Pull Requestها'],'reference-registry':['Reference data','داده مراجع'],'benchmark-matrix':['Benchmark matrix','ماتریس بنچمارک'],'screen-inventory':['Design Lab screen inventory','فهرست صفحات آزمایشگاه طراحی'],'technical-inventory':['Technical inventory','فهرست فنی'],'current-requirements':['Current requirements','نیازمندی‌های فعلی'],'engineering-evidence':['Engineering evidence','شواهد مهندسی'],'research-evidence':['Research evidence','شواهد پژوهش'],'reuse-decisions':['Reuse decisions','تصمیم‌های بازاستفاده']
};
const escape=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const slug=s=>s.toLowerCase().replace(/[^\p{L}\p{N}\-]+/gu,'-').replace(/^-|-$/g,'');
const strip=s=>String(s).replace(/<[^>]*>/g,'').replace(/&amp;/g,'&').replace(/&lt;/g,'<').replace(/&gt;/g,'>').replace(/&quot;/g,'"').replace(/&#39;/g,"'");
const sha=b=>crypto.createHash('sha256').update(b).digest('hex');
function walk(p){return fs.readdirSync(p,{withFileTypes:true}).filter(e=>!e.name.startsWith('.')).flatMap(e=>e.isDirectory()?walk(path.join(p,e.name)):[path.join(p,e.name)])}
function csv(txt){let out=[],row=[],cell='',quoted=false;for(let i=0;i<txt.length;i++){let c=txt[i];if(c==='"'){if(quoted&&txt[i+1]==='"'){cell+='"';i++}else quoted=!quoted}else if(c===','&&!quoted){row.push(cell);cell=''}else if(c==='\n'&&!quoted){row.push(cell.replace(/\r$/,''));out.push(row);row=[];cell=''}else cell+=c;}if(cell||row.length){row.push(cell);out.push(row)}return out}
function value(v){if(v===null)return 'Unknown / نامشخص';if(typeof v==='object')return JSON.stringify(v);return String(v??'')}
function cell(v){let s=value(v);return escape(s).replace(/https?:\/\/[^\s;&quot;]+/g, url=>url); }
function table(head,rows){return '<table><thead><tr>'+head.map(x=>'<th>'+escape(x)+'</th>').join('')+'</tr></thead><tbody>'+rows.map(r=>'<tr>'+r.map(x=>'<td dir="auto">'+cell(x)+'</td>').join('')+'</tr>').join('')+'</tbody></table>'}
const identities=JSON.parse(fs.readFileSync(path.join(ROOT,'tools/document-identities.json'),'utf8'));
function idForFile(f){const rel=path.relative(ROOT,f).split(path.sep).join('/');const id=identities[rel];if(!id||!/^[a-z0-9_-]+$/.test(id))throw Error('Missing stable identity: '+rel);return id}
function mdRender(raw,f){
const headings=[],used=new Map(),r=new Renderer();
r.html=token=>escape(token.text||token.raw||'');
r.heading=function(tok){const html=this.parser.parseInline(tok.tokens),text=strip(html);let base=slug(text)||'section';let n=(used.get(base)||0)+1;used.set(base,n);let id=base+(n>1?'-'+n:'');headings.push({id,level:tok.depth,text});const dir=/[\u0600-\u06ff]/u.test(text)&&!/^\w/.test(text)?'rtl':'auto';return '<h'+tok.depth+' id="'+escape(id)+'" dir="'+dir+'">'+html+'</h'+tok.depth+'>'};
r.link=function(tok){const href=tok.href||'',text=this.parser.parseInline(tok.tokens);if(!/^https?:\/\//i.test(href)){if(href.startsWith('#'))return '<a href="#doc/'+encodeURIComponent(idForFile(f))+'?section='+encodeURIComponent(href.slice(1))+'">'+text+'</a>';const [rel,frag]=href.split('#'),target=path.resolve(path.dirname(f),rel);if(target.startsWith(DOC+path.sep)&&fs.existsSync(target)&&fs.statSync(target).isFile())return '<a href="#doc/'+encodeURIComponent(idForFile(target))+(frag?'?section='+encodeURIComponent(frag):'')+'">'+text+'</a>';return text+' <code>'+escape(href)+'</code>'}return '<a href="'+escape(href)+'" '+(href.startsWith('#')?'':'target="_blank" rel="noopener noreferrer"')+'>'+text+'</a>'};
r.image=function(tok){return '<span>'+escape(tok.text||'Image')+' <code>'+escape(tok.href||'')+'</code></span>'};
r.paragraph=function(tok){return '<p dir="auto">'+this.parser.parseInline(tok.tokens)+'</p>'};
const marked=new Marked({renderer:r,gfm:true,breaks:false});
let html=marked.parse(raw).replace(/<li>/g,'<li dir="auto">').replace(/<td>/g,'<td dir="auto">').replace(/<th>/g,'<th dir="auto">');
return {html,headings};
}
const dataDir=path.join(SITE,'data');fs.rmSync(dataDir,{recursive:true,force:true});fs.mkdirSync(path.join(dataDir,'docs'),{recursive:true});
const docs=[],search=[];for(const g of groups){const dir=path.join(DOC,g.id);if(!fs.existsSync(dir))continue;for(const f of walk(dir).sort()){
const ext=path.extname(f).toLowerCase();if(!['.md','.csv','.json'].includes(ext))continue;
const rel=path.relative(ROOT,f).split(path.sep).join('/'),raw=fs.readFileSync(f,'utf8'),stem=path.basename(f,ext),id=idForFile(f),display=stem.replace(/^\d+-/,'').replace(/-/g,' ');let en,fa,render,kind=ext.slice(1).toUpperCase();
if(ext==='.md'){let h=raw.match(/^#\s+(.+)$/m)?.[1]||display;let parts=h.split(/\s+[|/·–—]\s+/).map(x=>x.trim());en=parts.find(x=>!/[\u0600-\u06ff]/.test(x))||h;fa=parts.find(x=>/[\u0600-\u06ff]/.test(x))||en;render=mdRender(raw,f);}
else{let nt=titles[stem.toLowerCase()]||[display,display];[en,fa]=nt;let final='',headings=[];if(ext==='.csv'){let rows=csv(raw),head=rows.shift();final=table(head,rows)}else{let obj=JSON.parse(raw);if(Array.isArray(obj)&&obj.every(x=>x&&typeof x==='object'&&!Array.isArray(x))){const keys=[...new Set(obj.flatMap(x=>Object.keys(x)))];final=table(keys,obj.map(x=>keys.map(k=>x[k])))}else final='<pre dir="ltr"><code>'+escape(JSON.stringify(obj,null,2))+'</code></pre>'}render={html:final,headings};}
let file='data/docs/'+id+'.json';if(docs.some(x=>x.id===id))throw Error('Duplicate '+id);
fs.writeFileSync(path.join(SITE,file),JSON.stringify(render));
docs.push({id,group:g.id,title:{en,fa},kind,path:rel,file,words:raw.trim().split(/\s+/).length,source:repo+'/blob/'+branch+'/'+rel.split('/').map(encodeURIComponent).join('/'),sha256:sha(Buffer.from(raw))});search.push({id,text:raw});
}}
const usedGroups=groups.filter(g=>docs.some(d=>d.group===g.id));
const paths=[];let chunk=[],bytes=0;function flush(){if(!chunk.length)return;const f='data/search-'+String(paths.length+1).padStart(2,'0')+'.json';fs.writeFileSync(path.join(SITE,f),JSON.stringify(chunk));paths.push(f);chunk=[];bytes=0}
for(const d of search){const size=Buffer.byteLength(JSON.stringify(d));if(chunk.length&&bytes+size>68000)flush();chunk.push(d);bytes+=size}flush();
const findings=[
{en:{title:'Measured evidence is not uniform',description:'The owner observed Inbox opening in less than one second; the latest documentation-only CI did not run Android build steps.'},fa:{title:'شواهد هم‌سطح نیستند',description:'بازشدن Inbox زیر یک ثانیه توسط مالک گزارش شده؛ آخرین CI مستندات مراحل بیلد اندروید را اجرا نکرده است.'}},
{en:{title:'Document drift needs correction',description:'Current Room version is 5. Full optional backup can contain SMS and drafts, contrary to older architecture wording.'},fa:{title:'اختلاف مستندات با منبع',description:'نسخه فعلی Room پنج است. بکاپ کامل اختیاری می‌تواند شامل SMS و پیش‌نویس باشد؛ خلاف متن معماری قدیمی.'}},
{en:{title:'Finance is proposed, not released',description:'The laboratory demonstrates synthetic SMS-to-transaction links. Production financial extraction requires review, duplicate handling and evidence of accuracy.'},fa:{title:'مالی هنوز پیشنهاد است، نه قابلیت انتشار یافته',description:'آزمایشگاه ارتباط پیامک مصنوعی و تراکنش را نمایش می‌دهد. استخراج مالی واقعی به بازبینی، رفع تکرار و شواهد دقت نیاز دارد.'}},
{en:{title:'Design refinement remains open',description:'Floating contact actions and phone selection are candidates for curved, consistent and accessible refinement—not feature failures.'},fa:{title:'اصلاح زبان طراحی در انتظار تصمیم',description:'منوی شناور مخاطب و انتخاب شماره برای اصلاح کرو، هماهنگ و دسترس‌پذیر پیشنهاد شده‌اند؛ نه به‌عنوان شکست قابلیت.'}}
];for(let f of findings){let match=docs.find(d=>d.title.en.toLowerCase().includes(f===findings[0]?'delivery':f===findings[1]?'data architecture':f===findings[2]?'finance':'ux'));if(match)f.doc=match.id}
const readRegister=n=>JSON.parse(fs.readFileSync(path.join(DOC,'09-registers',n),'utf8'));const issues=readRegister('issue-inventory.json'),refs=readRegister('reference-registry.json'),req=readRegister('current-requirements.json');const facts={open:issues.filter(x=>x.state.toLowerCase()==='open').length,closed:issues.filter(x=>x.state.toLowerCase()==='closed').length,references:refs.length,messaging:refs.filter(x=>x.kind==='messaging').length,finance:refs.filter(x=>x.kind==='finance').length,requirements:req.length,historical:readRegister('historical-requirements.json').length,prs:readRegister('pull-requests.json').length};
const catalog={facts,date:'2026-12-30',baseline:'Source baseline: main bd3454e21c7d1c71d795a55668548cf9fddf5db8 · Lab 41d8cce02f5d9ff267834a5d120902cc56692400 · documentation-only snapshot',branchUrl:repo+'/tree/'+branch,groups:usedGroups,docs,search:paths,findings};
fs.writeFileSync(path.join(dataDir,'catalog.json'),JSON.stringify(catalog));
const manifest=walk(SITE).filter(f=>!f.endsWith('/manifest.json')).map(f=>({path:'/'+path.relative(SITE,f).split(path.sep).join('/'),bytes:fs.statSync(f).size,sha256:sha(fs.readFileSync(f))}));fs.writeFileSync(path.join(dataDir,'manifest.json'),JSON.stringify({algorithm:'SHA-256',date:'2026-12-30',files:manifest},null,2));
console.log(JSON.stringify({documents:docs.length,groups:usedGroups.length,assets:manifest.length+1,bytes:manifest.reduce((s,x)=>s+x.bytes,0),largest:manifest.sort((a,b)=>b.bytes-a.bytes).slice(0,5)},null,2))
