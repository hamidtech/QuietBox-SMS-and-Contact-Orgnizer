const statuses = new Set(['unreviewed','in_progress','approved','needs_changes','needs_more_review','rejected']);
const headers={'Cache-Control':'private, no-store, max-age=0','Pragma':'no-cache','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer','X-Frame-Options':'DENY','Content-Security-Policy':"default-src 'none'; frame-ancestors 'none'"};
const json=(data,status=200)=>new Response(JSON.stringify(data),{status,headers:{...headers,'Content-Type':'application/json; charset=utf-8'}});
const err=(error,status,extra={})=>json({error,...extra},status);
const utf8=new TextEncoder(), decoder=new TextDecoder('utf-8',{fatal:true});
const from64=s=>Uint8Array.from(atob(s.replace(/-/g,'+').replace(/_/g,'/')),c=>c.charCodeAt(0));
let keyCache={issuer:'',until:0,keys:[]};
async function keys(issuer,force=false){
  if(!force&&keyCache.issuer===issuer&&Date.now()<keyCache.until)return keyCache.keys;
  const r=await fetch(issuer+'/cdn-cgi/access/certs',{redirect:'error'});
  if(!r.ok)throw Error('jwks');
  const body=await r.json();
  if(!Array.isArray(body.keys))throw Error('jwks');
  keyCache={issuer,until:Date.now()+300000,keys:body.keys};return body.keys;
}
export async function authenticate(request,env){
  try{
    const token=request.headers.get('Cf-Access-Jwt-Assertion');
    if(!token||token.length>16000)return false;
    const parts=token.split('.');if(parts.length!==3)return false;
    const [h,p,s]=parts,head=JSON.parse(decoder.decode(from64(h))),claims=JSON.parse(decoder.decode(from64(p)));
    const now=Math.floor(Date.now()/1000);
    if(head.alg!=='RS256'||typeof head.kid!=='string'||claims.iss!==env.ACCESS_ISSUER||
      !(Array.isArray(claims.aud)?claims.aud:[claims.aud]).includes(env.ACCESS_AUD)||
      !Number.isFinite(claims.exp)||claims.exp<=now|| (claims.nbf!=null&&(!Number.isFinite(claims.nbf)||claims.nbf>now+30))||
      typeof claims.sub!=='string'||!claims.sub||typeof claims.email!=='string'||claims.email.toLowerCase()!==env.OWNER_EMAIL.toLowerCase()||
      (claims.type&&claims.type!=='app'))return false;
    let jwk=(await keys(env.ACCESS_ISSUER)).find(k=>k.kid===head.kid);
    if(!jwk)jwk=(await keys(env.ACCESS_ISSUER,true)).find(k=>k.kid===head.kid);
    if(!jwk||jwk.kty!=='RSA')return false;
    const key=await crypto.subtle.importKey('jwk',jwk,{name:'RSASSA-PKCS1-v1_5',hash:'SHA-256'},false,['verify']);
    return await crypto.subtle.verify('RSASSA-PKCS1-v1_5',key,from64(s),utf8.encode(h+'.'+p));
  }catch{return false}
}
async function catalog(env,url){
  const r=await env.ASSETS.fetch(new Request(new URL('/data/catalog.json',url)));
  if(!r.ok)throw Error('catalog');
  return (await r.json()).docs;
}
const fields='doc_id,revision,content_version,status,feedback,updated_at,request_id';
const latestSQL='SELECT '+fields+' FROM review_events WHERE doc_id=? ORDER BY revision DESC LIMIT 1';
const latest=(env,id)=>env.REVIEW_DB.prepare(latestSQL).bind(id).first();
function state(doc,row){
  return {doc_id:doc.id,content_version:doc.sha256,revision:row?.revision??0,
    status:row?.status??'unreviewed',effective_status:row&&row.status!=='unreviewed'&&row.content_version!==doc.sha256?'needs_review':row?.status??'unreviewed',
    reviewed_version:row?.content_version??null,feedback:row?.feedback??'',updated_at:row?.updated_at??null};
}
async function history(env,id,before=Number.MAX_SAFE_INTEGER){
  const r=await env.REVIEW_DB.prepare('SELECT '+fields+' FROM review_events WHERE doc_id=? AND revision<? ORDER BY revision DESC LIMIT 51').bind(id,before).all();
  return {history:r.results.slice(0,50),next_before:r.results.length>50?r.results[49].revision:null};
}
async function getDocument(env,doc,before){return {...state(doc,await latest(env,doc.id)),...await history(env,doc.id,before)}}
const reviewed=new Set(['approved','needs_changes','needs_more_review','rejected']);
function dashboard(docs,rows){
  const byId=new Map(rows.map(r=>[r.doc_id,r])), items=docs.map(d=>state(d,byId.get(d.id)));
  const counts={unreviewed:0,in_progress:0,approved:0,needs_changes:0,needs_more_review:0,rejected:0,needs_review:0};
  for(const item of items)counts[item.effective_status]++;
  const count=items.filter(i=>reviewed.has(i.effective_status)).length;
  return {total:items.length,reviewed:count,progress:items.length?Math.round(count*100/items.length):0,counts,items};
}
const latestAll=env=>env.REVIEW_DB.prepare('SELECT '+fields+' FROM review_events e WHERE revision=(SELECT MAX(revision) FROM review_events WHERE doc_id=e.doc_id)').all();
function mdExport(docs,events){
  const map=new Map(docs.map(d=>[d.id,d.title.en]));
  const safe=s=>String(s).replace(/[\r\n]/g,' ');
  return '# QuietBox — Private document review export\n\n'+events.map(e=>{
    const feedback=e.feedback.split(/\r?\n/).map(l=>'> '+l).join('\n');
    return '## '+safe(map.get(e.doc_id)||e.doc_id)+'\n\n- ID: '+e.doc_id+'\n- Revision: '+e.revision+'\n- Document version: '+e.content_version+'\n- Status: '+e.status+'\n- Saved: '+e.updated_at+'\n\n'+feedback+'\n';
  }).join('\n');
}
export default {async fetch(request,env){
  const url=new URL(request.url),path=url.pathname;
  if(path!=='/review'&&!path.startsWith('/review/'))return env.ASSETS.fetch(request);
  if(url.hostname!==env.PUBLIC_HOST)return err('forbidden',403);
  if(!await authenticate(request,env))return err('authentication_required',401);
  try{
    if(path==='/review/login'||path==='/review'){
      if(request.method!=='GET')return err('method_not_allowed',405);
      const back=url.searchParams.get('return')||'#review';
      const target=/^#(?:review|home|catalog|bookmarks|doc\/[a-zA-Z0-9_-]+)(?:\?[^\r\n#]*)?$/.test(back)?back:'#review';
      return new Response(null,{status:303,headers:{...headers,Location:'/'+target}});
    }
    if(path==='/review/api/session'&&request.method==='GET')return json({authenticated:true});
    const docs=await catalog(env,url);
    if(path==='/review/api/dashboard'&&request.method==='GET'){
      const rows=(await latestAll(env)).results;
      const recent=(await env.REVIEW_DB.prepare('SELECT '+fields+' FROM review_events ORDER BY updated_at DESC,doc_id,revision DESC LIMIT 20').all()).results;
      return json({...dashboard(docs,rows),recent});
    }
    if(path==='/review/api/export'&&request.method==='GET'){
      const format=url.searchParams.get('format');
      if(!['json','md'].includes(format))return err('invalid_format',400);
      const events=(await env.REVIEW_DB.prepare('SELECT '+fields+' FROM review_events ORDER BY doc_id, revision').all()).results;
      const rows=(await latestAll(env)).results;
      const body=format==='json'?JSON.stringify({schema_version:1,exported_at:new Date().toISOString(),documents:dashboard(docs,rows).items,events},null,2):mdExport(docs,events);
      return new Response(body,{headers:{...headers,'Content-Type':format==='json'?'application/json; charset=utf-8':'text/markdown; charset=utf-8','Content-Disposition':'attachment; filename="quietbox-review.'+format+'"'}});
    }
    const match=path.match(/^\/review\/api\/document\/([a-zA-Z0-9_-]+)$/);
    if(!match)return err('not_found',404);
    const doc=docs.find(d=>d.id===match[1]);if(!doc)return err('unknown_document',404);
    if(request.method==='GET'){
      const before=url.searchParams.has('before')?Number(url.searchParams.get('before')):Number.MAX_SAFE_INTEGER;
      if(!Number.isSafeInteger(before)||before<1)return err('invalid_cursor',400);
      return json(await getDocument(env,doc,before));
    }
    if(request.method!=='PUT')return err('method_not_allowed',405);
    if(request.headers.get('Origin')!==url.origin)return err('invalid_origin',403);
    if(!/^application\/json(?:\s*;|$)/i.test(request.headers.get('Content-Type')||''))return err('invalid_content_type',415);
    const length=Number(request.headers.get('Content-Length')||0);
    if(length>130000)return err('body_too_large',413);
    let bytes=0,text='';const reader=request.body?.getReader(),dec=new TextDecoder('utf-8',{fatal:true});
    if(!reader)return err('invalid_body',400);
    try{while(true){const {done,value}=await reader.read();if(done)break;bytes+=value.byteLength;if(bytes>130000){await reader.cancel();return err('body_too_large',413)}text+=dec.decode(value,{stream:true})}text+=dec.decode()}catch{return err('invalid_body',400)}
    let input;try{input=JSON.parse(text)}catch{return err('invalid_body',400)}
    if(!input||typeof input!=='object'||Array.isArray(input)||!statuses.has(input.status)||typeof input.feedback!=='string'||input.feedback.length>20000||input.feedback.includes('\0')||
      !Number.isSafeInteger(input.expected_revision)||input.expected_revision<0||typeof input.content_version!=='string'||!/^[a-f0-9]{64}$/.test(input.content_version)||
      typeof input.request_id!=='string'||!/^[a-f0-9-]{36}$/i.test(input.request_id))return err('invalid_input',400);
    const prior=await env.REVIEW_DB.prepare('SELECT '+fields+' FROM review_events WHERE request_id=?').bind(input.request_id).first();
    if(prior){
      if(prior.doc_id!==doc.id||prior.revision!==input.expected_revision+1||prior.content_version!==input.content_version||prior.status!==input.status||prior.feedback!==input.feedback)return err('request_id_reused',409);
      return json({...await getDocument(env,doc),saved_revision:prior.revision});
    }
    if(input.content_version!==doc.sha256)return err('document_changed',409,{current:await getDocument(env,doc)});
    const result=await env.REVIEW_DB.prepare(
      'INSERT INTO review_events(doc_id,revision,content_version,status,feedback,request_id) SELECT ?,COALESCE(MAX(revision),0)+1,?,?,?,? FROM review_events WHERE doc_id=? HAVING COALESCE(MAX(revision),0)=? ON CONFLICT DO NOTHING RETURNING revision'
    ).bind(doc.id,input.content_version,input.status,input.feedback,input.request_id,doc.id,input.expected_revision).first();
    if(!result){
      const retry=await env.REVIEW_DB.prepare('SELECT '+fields+' FROM review_events WHERE request_id=?').bind(input.request_id).first();
      if(retry&&retry.doc_id===doc.id&&retry.revision===input.expected_revision+1&&retry.content_version===input.content_version&&retry.status===input.status&&retry.feedback===input.feedback)return json({...await getDocument(env,doc),saved_revision:retry.revision});
      return err('revision_conflict',409,{current:await getDocument(env,doc)});
    }
    return json({...await getDocument(env,doc),saved_revision:result.revision});
  }catch{return err('server_error',500)}
}};
