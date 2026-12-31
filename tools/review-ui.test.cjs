/* Run with Playwright installed and Chromium available. Uses fake server data only. */
const {chromium}=require('playwright'),assert=require('node:assert/strict'),fs=require('node:fs'),http=require('node:http'),path=require('node:path');
const catalog=JSON.parse(fs.readFileSync('site/data/catalog.json'));
const doc=catalog.docs[0],originPath='document/'+doc.id;
const events=[];let signedIn=true,offline=false;
const current=()=>({doc_id:doc.id,content_version:doc.sha256,revision:events.length,status:events.at(-1)?.status||'unreviewed',effective_status:events.at(-1)?.status||'unreviewed',reviewed_version:events.at(-1)?.content_version||null,feedback:events.at(-1)?.feedback||'',updated_at:events.at(-1)?.updated_at||null,history:[...events].reverse(),next_before:null});
const server=http.createServer(async(req,res)=>{
 const u=new URL(req.url,'http://localhost');
 if(u.pathname.startsWith('/review/api/')){
  if(offline){res.destroy();return}
  res.setHeader('Content-Type','application/json');if(!signedIn){res.statusCode=401;return res.end('{}')}
  if(u.pathname==='/review/api/'+originPath){
   if(req.method==='PUT'){
    let buf='';for await(const c of req)buf+=c;const p=JSON.parse(buf);
    if(p.expected_revision!==events.length){res.statusCode=409;return res.end(JSON.stringify({error:'revision_conflict',current:current()}))}
    events.push({...p,revision:events.length+1,doc_id:doc.id,updated_at:new Date().toISOString()});
    return res.end(JSON.stringify({...current(),saved_revision:events.length}))
   }
   return res.end(JSON.stringify(current()))
  }
  if(u.pathname==='/review/api/dashboard')return res.end(JSON.stringify({total:catalog.docs.length,reviewed:events.length?1:0,progress:3,counts:{unreviewed:catalog.docs.length-1,approved:1,in_progress:0,needs_changes:0,needs_more_review:0,rejected:0,needs_review:0},items:catalog.docs.map(d=>d.id===doc.id?current():{doc_id:d.id,effective_status:'unreviewed'}),recent:events.slice().reverse()}));
  return res.end('{}')
 }
 const f=path.join('site',u.pathname==='/'?'index.html':u.pathname);if(!fs.existsSync(f)){res.statusCode=404;return res.end('')}
 const ext=path.extname(f),mime={'.html':'text/html','.js':'application/javascript','.css':'text/css','.json':'application/json','.woff2':'font/woff2','.svg':'image/svg+xml'};res.setHeader('Content-Type',mime[ext]||'application/octet-stream');res.end(fs.readFileSync(f))
});
(async()=>{
 await new Promise(r=>server.listen(0,'127.0.0.1',r));const url='http://127.0.0.1:'+server.address().port;
 const browser=await chromium.launch({...(process.env.CHROMIUM?{executablePath:process.env.CHROMIUM}:{}),headless:true,args:['--no-sandbox']});
 const page=await browser.newPage({viewport:{width:1440,height:1000}});const errors=[];page.on('pageerror',e=>errors.push(String(e)));
 try{
  await page.goto(url+'/#doc/'+doc.id);await page.locator('#review-feedback').waitFor();
  assert.equal(await page.locator('#outline #review-panel').count(),1);
  assert.equal(await page.locator('html').getAttribute('dir'),'rtl');
  await page.locator('#review-feedback').fill('بازخورد فارسی English');
  await page.locator('label:has(#review-status-approved)').click();assert.ok(await page.locator('#review-status-approved').isChecked());assert.equal(await page.locator('.review-form input[type=radio]').count(),6);
  await page.reload();await page.locator('#review-feedback').waitFor();assert.equal(await page.locator('#review-feedback').inputValue(),'بازخورد فارسی English');assert.ok(await page.locator('#review-status-approved').isChecked());
  await page.locator('.review-save').click();await page.locator('.review-success').waitFor();assert.equal(events.length,1);
  assert.equal(await page.evaluate(id=>localStorage.getItem('qb-review-draft-v1:'+id),doc.id),null);
  await page.screenshot({path:'/tmp/quietbox-review-desktop.png'});
  await page.locator('#review-feedback').fill('پیش‌نویس آفلاین');
  offline=true;await page.locator('.review-save').click();await page.locator('.review-error').waitFor();assert.equal(await page.locator('#review-feedback').inputValue(),'پیش‌نویس آفلاین');
  offline=false;
  events.push({...events[0],revision:2,request_id:crypto.randomUUID(),feedback:'Newer server response'});
  await page.locator('.review-save').click();await page.locator('.review-conflict').waitFor({state:'visible'});assert.equal(await page.locator('#review-feedback').inputValue(),'پیش‌نویس آفلاین');assert.ok(await page.locator('.review-save').isDisabled());
  page.once('dialog',d=>d.accept());await page.locator('.review-conflict button').nth(1).click();assert.ok(await page.locator('.review-save').isEnabled());await page.locator('.review-save').click();await page.locator('.review-success').waitFor();assert.equal(events.length,3);
  await page.setViewportSize({width:390,height:844});await page.waitForTimeout(100);assert.equal(await page.locator('#view #review-panel').count(),1);
  await page.locator('#review-panel').scrollIntoViewIfNeeded();await page.screenshot({path:'/tmp/quietbox-review-mobile.png'});
  assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),true);
  await page.locator('.review-summary').click();assert.equal(await page.locator('.review-details').getAttribute('open'),null);await page.locator('.review-summary').click();
  await page.locator('#lang').click();await page.locator('#review-feedback').waitFor();assert.equal(await page.locator('html').getAttribute('dir'),'ltr');
  await page.locator('#theme').selectOption('dark');assert.equal(await page.locator('html').getAttribute('data-theme'),'dark');
  await page.goto(url+'/#review');await page.locator('.review-list-row').first().waitFor();assert.equal(await page.locator('.review-list-row').count(),catalog.docs.length);
  await page.locator('.review-toolbar input').fill('not-a-real-doc-123');assert.equal(await page.locator('.review-list-row').count(),0);
  await page.locator('.review-toolbar input').fill('');await page.locator('label:has(#review-filter-approved)').click();assert.ok(await page.locator('#review-filter-approved').isChecked());assert.equal(await page.locator('.review-list-row').count(),1);
  await page.setViewportSize({width:1440,height:1000});await page.screenshot({path:'/tmp/quietbox-review-dashboard.png'});
  signedIn=false;await page.goto(url+'/#doc/'+doc.id);await page.locator('.review-body a').waitFor();assert.equal(await page.locator('#review-feedback').count(),0);assert.match(await page.locator('.review-body a').getAttribute('href'),/^\/review\/login/);
  offline=true;await page.reload();await page.locator('.review-body .review-error').waitFor();assert.ok(await page.locator('.review-auth-actions a').isVisible());assert.match(await page.locator('.review-auth-actions a').getAttribute('href'),/^\/review\/login/);offline=false;await page.locator('.review-auth-actions button').click();await page.locator('.review-body a').waitFor();assert.equal(await page.locator('#review-feedback').count(),0);assert.deepEqual(errors,[]);console.log('PASS: desktop/mobile, RTL/LTR, dark theme, refresh draft, save, network failure, conflict/rebase, collapse, dashboard filters, unauthenticated');
 }finally{await browser.close();server.close()}
})().catch(e=>{console.error(e);process.exitCode=1;server.close()});
