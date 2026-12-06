/* Shared presentation shell backed by the Servlet API. */
(() => {
  'use strict';
  const api=window.DuckyAPI;
  const routes={home:'/home',schedule:'/schedule',history:'/bookings/history',wallet:'/wallet',login:'/auth/login',register:'/auth/register','verify-email':'/auth/verify-email','admin-check-in':'/admin/check-in'};
  const titles={home:'Hẹn nhau trên sân',schedule:'Đặt sân',history:'Lịch sử đặt sân',wallet:'Ví của tôi',login:'Đăng nhập',register:'Đăng ký','verify-email':'Xác minh email',error:'Không tìm thấy trang'};
  const page=document.querySelector('main[data-page]')?.dataset.page||'home';
  const main=document.querySelector('main');if(main&&!main.id)main.id='main-content';
  document.title=`${titles[page]||'Ducky Court'} · Ducky Court`;
  let pending=null,chromeSerial=0;
  const esc=value=>String(value??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const D={api,session:null,config:{hourlyPrice:null,courtCount:null,openHour:6,closeHour:21,demoMode:false},connectionError:null,
    $:(selector,scope=document)=>scope.querySelector(selector),all:(selector,scope=document)=>[...scope.querySelectorAll(selector)],escape:esc,
    money:value=>Number.isFinite(Number(value))?`${new Intl.NumberFormat('vi-VN',{maximumFractionDigits:0}).format(Number(value))} đ`:'—',
    date(value,options={}){
      if(!value)return'—';const d=new Date(/^\d{4}-\d{2}-\d{2}$/.test(value)?`${value}T12:00:00+07:00`:value);
      return Number.isNaN(d.getTime())?'—':new Intl.DateTimeFormat('vi-VN',{day:'2-digit',month:'2-digit',...(options.short?{}:{year:'numeric'}),timeZone:'Asia/Ho_Chi_Minh'}).format(d);
    },
    hour:value=>`${String(Number(value)).padStart(2,'0')}:00`,now:()=>api.now(),
    url(route,params={}){const url=new URL(api.base+(routes[route]||routes.home),location.origin);if(api.mode==='demo')url.searchParams.set('demo','1');Object.entries(params).forEach(([k,v])=>{if(v!==null&&v!==undefined&&v!=='')url.searchParams.set(k,String(v));});return url.pathname+url.search;},
    navigate(route,params={}){location.assign(D.url(route,params));},
    notify(message,type='success'){
      const stack=document.getElementById('toast-stack');if(!stack)return;
      const toast=document.createElement('div');toast.className=`toast${type==='error'?' toast-error':''}`;
      const text=document.createElement('span');text.textContent=message;
      const close=document.createElement('button');close.type='button';close.textContent='×';close.setAttribute('aria-label','Đóng thông báo');close.onclick=()=>toast.remove();
      toast.append(text,close);stack.append(toast);setTimeout(()=>toast.remove(),5500);
    },
    modal(id){const dialog=document.getElementById(id);if(!dialog)return;document.querySelectorAll('dialog[open]').forEach(d=>{if(d!==dialog)d.close();});if(!dialog.open)dialog.showModal();},
    closeModal(id){const dialog=typeof id==='string'?document.getElementById(id):id;if(dialog?.open)dialog.close();},
    formError(form,message=''){if(!form)return;const error=form.querySelector('[data-form-error]');if(error){error.textContent=message;error.hidden=!message;}},
    async enableDemo(){api.enableDemo();await loadConfiguration();await syncChrome();},
    refresh:()=>syncChrome()
  };
  window.Ducky=D;
  function updateLinks(){document.querySelectorAll('a[data-route]').forEach(a=>{a.href=D.url(a.dataset.route);});document.querySelectorAll('.main-nav a').forEach(a=>a.classList.toggle('is-active',a.dataset.route===page));}
  async function loadConfiguration(){try{D.config=await api.getConfig();D.connectionError=null;}catch(error){D.connectionError=error.message;D.config={hourlyPrice:null,courtCount:null,openHour:6,closeHour:21,demoMode:false};}D.config.demoMode=api.mode==='demo';}
  function updateMode(){document.querySelectorAll('[data-demo-only]').forEach(el=>el.hidden=api.mode!=='demo');document.querySelectorAll('[data-mode-label]').forEach(el=>el.textContent=api.mode==='demo'?'Bản trải nghiệm':'Xem bản trải nghiệm');document.querySelectorAll('[data-demo-tools]').forEach(el=>el.hidden=api.mode!=='demo');document.querySelectorAll('[data-use-demo],[data-action="open-demo"]').forEach(el=>el.hidden=!api.demoEnabled);const enable=document.querySelector('[data-action="enable-demo"]');if(enable)enable.hidden=!api.demoEnabled||api.mode==='demo';updateLinks();}
  async function syncChrome(){
    const serial=++chromeSerial;
    try{const session=await api.getSession();if(serial!==chromeSerial)return;D.session=session;}catch(_){if(serial!==chromeSerial)return;D.session=null;}
    const u=D.session;
    document.querySelectorAll('[data-admin-link]').forEach(el=>el.hidden=u?.role!=='ADMIN');
    document.querySelectorAll('[data-guest-login]').forEach(el=>el.hidden=!!u);
    document.querySelectorAll('[data-account-switch],[data-header-balance]').forEach(el=>{const target=el.matches('[data-header-balance]')?el.closest('.wallet-quick'):el;if(target)target.hidden=!u;});
    document.querySelectorAll('[data-display-name]').forEach(el=>el.textContent=u?.displayName||u?.fullName?.split(' ').pop()||'Bạn');
    document.querySelectorAll('[data-session-email]').forEach(el=>el.textContent=u?.email||'');
    document.querySelectorAll('[data-avatar]').forEach(el=>el.textContent=(u?.fullName||'Người chơi').split(/\s+/).slice(-2).map(p=>p[0]).join('').toUpperCase());
    if(u){
      const result=await Promise.allSettled([api.getWallet(),api.getBookings()]);
      if(serial!==chromeSerial)return;
      const w=result[0].status==='fulfilled'?result[0].value:null;
      document.querySelectorAll('[data-header-balance]').forEach(el=>el.textContent=w?D.money(w.available):'—');
      const bookings=result[1].status==='fulfilled'?result[1].value:[];
      pending=bookings.filter(b=>b.status==='PENDING'&&Date.parse(b.expiresAt)>D.now()).sort((a,b)=>Date.parse(a.expiresAt)-Date.parse(b.expiresAt))[0]||null;
    }else pending=null;
    updateMode();updatePending();renderAccount();if(page==='home')renderHome();
  }
  function updatePending(){
    const banner=document.querySelector('[data-held-banner]');if(!banner)return;
    const seconds=pending?Math.max(0,Math.ceil((Date.parse(pending.expiresAt)-D.now())/1000)):0;
    banner.hidden=!pending||seconds<=0||page==='history'||['login','register','verify-email'].includes(page);
    const text=document.querySelector('[data-held-text]');if(text&&pending)text.textContent=`Bạn đang giữ ${pending.courtName} · Còn ${String(Math.floor(seconds/60)).padStart(2,'0')}:${String(seconds%60).padStart(2,'0')}`;
  }
  function renderAccount(){
    const u=D.session;const details=document.querySelector('[data-account-details]');if(!details)return;
    if(!u){details.innerHTML='<p class="muted">Bạn chưa đăng nhập.</p>';return;}
    details.innerHTML=[['Họ và tên',u.fullName],['Email',u.email],['Số điện thoại',u.phone]].map(([label,value])=>`<div><dt>${esc(label)}</dt><dd>${esc(value)}</dd></div>`).join('');
    const status=document.querySelector('[data-account-verified]');status.textContent=api.mode==='demo'?'Đã xác minh · Mô phỏng':u.verified?'Đã xác minh':'Chưa xác minh';
  }
  let homeSerial=0;
  async function renderHome(){
    const serial=++homeSerial,u=D.session;
    const greeting=document.querySelector('[data-home-greeting]');if(!greeting)return;
    greeting.innerHTML=u?`Chào ${esc(u.displayName||u.fullName.split(' ').pop())},<br>sẵn sàng ra sân?`:'Hẹn nhau<br>trên sân.';
    document.querySelector('[data-court-count]').textContent=D.config.courtCount?String(D.config.courtCount).padStart(2,'0'):'—';
    document.querySelector('[data-home-price]').textContent=D.config.hourlyPrice?D.money(D.config.hourlyPrice):'Theo cấu hình';
    const today=new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Ho_Chi_Minh'}).format(new Date(D.now()));
    const tomorrow=new Date(`${today}T12:00:00Z`);tomorrow.setUTCDate(tomorrow.getUTCDate()+1);
    const day=tomorrow.toISOString().slice(0,10);
    const suggestions=document.querySelector('[data-home-suggestions]'),next=document.querySelector('[data-next-booking]');
    try{
      const schedule=await api.getSchedule(day);if(serial!==homeSerial)return;
      const items=schedule.courts.map(c=>({court:c,slot:schedule.slots.find(s=>s.courtId===c.id&&s.status==='FREE'&&s.startHour>=8)})).filter(item=>item.slot).slice(0,3);
      suggestions.innerHTML=items.length?items.map(({court,slot})=>`<button class="suggestion-card" data-suggest-court="${esc(court.id)}" data-suggest-hour="${slot.startHour}" data-suggest-date="${day}"><span class="suggestion-card-head">${esc(court.name)}<span class="pill pill-paid">Sẵn sàng</span></span><span class="suggestion-art"><img src="${esc(api.base)}/assets/images/court.svg" alt=""><span>${esc(court.code)}</span></span><span class="suggestion-card-foot"><strong>${D.hour(slot.startHour)} – ${D.hour(slot.startHour+1)}</strong><span>Ngày mai · ${D.money(D.config.hourlyPrice)} / giờ</span></span></button>`).join(''):'<div class="surface suggestion-placeholder"><p>Hãy mở lịch để chọn một ngày khác.</p><a class="text-link" href="'+D.url('schedule')+'">Xem lịch sân</a></div>';
    }catch(_){if(serial!==homeSerial)return;suggestions.innerHTML=`<div class="surface suggestion-placeholder"><p>Chưa tải được lịch sân. Vui lòng thử lại.</p><a class="btn btn-ghost btn-small" href="${D.url('schedule')}">Xem lịch sân</a></div>`;}
    if(!u){next.innerHTML=`<p class="eyebrow">CUỘC HẸN TIẾP THEO</p><h3>Một chiếc vé.<br>Một cuộc hẹn.</h3><p class="muted">Đăng nhập để giữ sân và lưu những giờ chơi của riêng bạn.</p><a class="btn btn-ghost btn-block btn-small" href="${D.url('login')}">Đăng nhập</a>`;return;}
    try{
      const bookings=await api.getBookings();if(serial!==homeSerial)return;
      const upcoming=bookings.filter(b=>b.status==='PAID'&&Date.parse(`${b.playDate}T${String(b.startHour).padStart(2,'0')}:00:00+07:00`)>D.now()).sort((a,b)=>a.playDate.localeCompare(b.playDate)||a.startHour-b.startHour)[0];
      next.innerHTML=upcoming?`<p class="eyebrow">CUỘC HẸN TIẾP THEO</p><p class="next-time">${D.hour(upcoming.startHour)} – ${D.hour(upcoming.startHour+upcoming.duration)}</p><p class="next-date">${esc(upcoming.courtName)} · ${D.date(upcoming.playDate)}</p><span class="pill pill-paid">Đã đặt</span><button class="btn btn-ghost btn-small btn-block" data-home-ticket="${esc(upcoming.id)}">Xem vé của bạn</button>`:`<p class="eyebrow">CUỘC HẸN TIẾP THEO</p><h3>Chưa có cuộc hẹn nào.</h3><p class="muted">Một trận cầu hay đang chờ bạn. Cùng tìm giờ chơi phù hợp nhé.</p><a class="btn btn-ghost btn-small btn-block" href="${D.url('schedule')}">Tìm sân trống</a>`;
    }catch(_){next.innerHTML='<p class="eyebrow">CUỘC HẸN TIẾP THEO</p><h3>Chưa thể tải lượt đặt.</h3><p class="muted">Vui lòng thử lại sau.</p>';}
  }
  function closeMenu(){const menu=document.getElementById('account-menu');if(menu)menu.hidden=true;document.querySelector('[data-action="toggle-account"]')?.setAttribute('aria-expanded','false');}
  document.addEventListener('click',async event=>{
    const close=event.target.closest('[data-close-dialog]');if(close){D.closeModal(close.closest('dialog'));return;}
    const suggestion=event.target.closest('[data-suggest-court]');if(suggestion){D.navigate('schedule',{date:suggestion.dataset.suggestDate,courtId:suggestion.dataset.suggestCourt,startHour:suggestion.dataset.suggestHour,duration:1});return;}
    const ticket=event.target.closest('[data-home-ticket]');if(ticket){window.DuckyTicket?.open(ticket.dataset.homeTicket);return;}
    if(!event.target.closest('.account-switch'))closeMenu();
    const button=event.target.closest('[data-action]');if(!button)return;
    const action=button.dataset.action;
    try{
      if(action==='toggle-account'){const menu=document.getElementById('account-menu');menu.hidden=!menu.hidden;button.setAttribute('aria-expanded',String(!menu.hidden));}
      else if(action==='open-wallet')D.navigate('wallet');
      else if(action==='open-account'){closeMenu();renderAccount();D.modal('account-dialog');}
      else if(action==='logout'){await api.logout();D.closeModal('account-dialog');D.navigate('home');}
      else if(action==='open-demo'){updateMode();D.modal('demo-dialog');}
      else if(action==='enable-demo'){await D.enableDemo();await api.useDemoAccount();D.navigate('home');}
      else if(action==='disable-demo'){api.disableDemo();location.assign(api.base+'/home');}
      else if(action==='confirm-reset')D.modal('reset-demo-dialog');
      else if(action==='reset-demo'){window.DuckyDemo.reset();D.navigate('home');}
      else if(action==='continue-payment'&&pending)window.DuckyBooking?.openPayment(pending.id);
    }catch(error){D.notify(error.message,'error');}
  });
  document.addEventListener('keydown',event=>{if(event.key==='Escape')closeMenu();});
  document.querySelectorAll('dialog').forEach(dialog=>dialog.addEventListener('click',event=>{if(event.target!==dialog)return;const r=dialog.getBoundingClientRect();if(event.clientX<r.left||event.clientX>r.right||event.clientY<r.top||event.clientY>r.bottom)dialog.close();}));
  const picker=document.getElementById('demo-scene');
  (window.DuckyDemo?.scenes||[]).forEach(scene=>{const option=document.createElement('option');option.value=scene.code;option.textContent=`${scene.code} · ${scene.title}`;picker?.append(option);});
  picker?.addEventListener('change',()=>{const scene=window.DuckyDemo.scenes.find(s=>s.code===picker.value);if(!scene)return;api.enableDemo();window.DuckyDemo.applyScene(scene.code,true);D.navigate(scene.page,{scene:scene.code});});
  document.addEventListener('ducky:data-changed',()=>{syncChrome();});
  document.addEventListener('ducky:session-changed',()=>{syncChrome();});
  document.addEventListener('ducky:modechanged',()=>{updateMode();});
  D.ready=D.readyPromise=(async()=>{await loadConfiguration();await syncChrome();updateLinks();return D;})();
  setInterval(updatePending,1000);
  async function showScene(){
    await D.ready;await new Promise(requestAnimationFrame);await new Promise(requestAnimationFrame);
    if(api.mode!=='demo')return;const code=new URLSearchParams(location.search).get('scene');const context=window.DuckyDemo.sceneContext();
    if(!code)return;const n=Number(code.slice(2));
    if([14,15,16].includes(n))window.DuckyBooking?.openPayment(context.pendingId);
    if([17,18].includes(n))window.DuckyTicket?.open(context.paidId,{success:n===17});
    const historyFilter={20:'PAID',21:'PENDING',22:'CANCELLED'}[n];if(historyFilter)document.querySelector(`[data-history-filter="${historyFilter}"]`)?.click();
    if(n===24){const search=document.getElementById('history-search');if(search){search.value='KHONG-TIM-THAY';search.dispatchEvent(new Event('input',{bubbles:true}));}}
    if([11,13].includes(n)){
      const date=window.DuckyDemo.addDays(window.DuckyDemo.today(),1),schedule=await api.getSchedule(date);
      const court=schedule.courts.find(c=>[14,15].every(h=>schedule.slots.find(v=>v.courtId===c.id&&v.startHour===h)?.status==='FREE'));
      if(court)await window.DuckySchedule?.select({date,courtId:court.id,startHour:14,duration:n===11?2:1});
    }
    if(n===12){const select=document.getElementById('schedule-daypart');if(select){select.value='evening';select.dispatchEvent(new Event('change',{bubbles:true}));}}
    if([26,27].includes(n))document.querySelector(`[data-wallet-tab="${n===26?'topups':'withdrawals'}"]`)?.click();
    if(n===29)window.DuckyWallet?.openTopup();
    if([30,31,32,33].includes(n))window.DuckyWallet?.openTopup(context.topupId);
    if([34,35].includes(n)){await window.DuckyWallet?.openWithdrawal();if(n===35){const form=document.querySelector('#withdrawal-dialog form');if(form){const amount=form.querySelector('input[name="amount"]');if(amount)amount.value='500000';const bank=form.querySelector('select');if(bank)bank.selectedIndex=1;form.querySelectorAll('input').forEach(input=>{if(input===amount)return;if(/account.*name|recipient.*name|name/i.test(input.name))input.value='SINH VIEN MAU';else if(/account|number/i.test(input.name))input.value='0123456789';});form.requestSubmit();}}}
    if(n===36)document.querySelector('[data-action="toggle-account"]')?.click();
    if(n===37)D.modal('account-dialog');if(n===38)D.modal('demo-dialog');if(n===39)D.modal('reset-demo-dialog');
    if(n===5){const form=document.getElementById('login-form');if(form){form.elements.email.value='khongkhop@example.com';form.elements.password.value='demo12345';form.requestSubmit();}}
    if(n===9){const form=document.getElementById('verify-form');if(form){form.elements.code.value='000000';form.requestSubmit();}}
    if(n===7){const form=document.getElementById('register-form');if(form){const values={fullName:'Người Chơi Mẫu',email:'ban@example.com',phone:'0901234567',password:'Minhhoa123456789',confirmPassword:'Khacnhau123456789'};Object.entries(values).forEach(([name,value])=>{if(form.elements[name])form.elements[name].value=value;});form.requestSubmit();}}
  }
  if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',showScene,{once:true});else showScene();
})();
