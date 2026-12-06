/* Browser-only prototype state. Never used unless the visitor explicitly enables demo mode.
 * No passwords are stored. These fictional records are not bank transactions or real tickets. */
(() => {
  'use strict';
  const KEY = 'ducky-court.demo.v1';
  const DAY = 86400000;
  const user = {id:'demo-user',fullName:'Người Chơi Mẫu',displayName:'Ducky',email:'demo@example.com',phone:'090 000 0000',verified:true};
  const courts = Array.from({length:4},(_,i)=>({id:`court-${i+1}`,code:String(i+1).padStart(2,'0'),name:`Sân ${String(i+1).padStart(2,'0')}`}));
  const iso = value => new Date(value).toISOString();
  function today() {
    const p = Object.fromEntries(new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Ho_Chi_Minh',year:'numeric',month:'2-digit',day:'2-digit'}).formatToParts(new Date()).map(v=>[v.type,v.value]));
    return `${p.year}-${p.month}-${p.day}`;
  }
  function addDays(date,n) { const d=new Date(`${date}T12:00:00+07:00`);d.setUTCDate(d.getUTCDate()+n);return new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Ho_Chi_Minh'}).format(d); }
  function fail(message,code='VALIDATION') { const e=new Error(message);e.code=code;throw e; }
  const clone = v => JSON.parse(JSON.stringify(v));
  function seed() {
    const now=Date.now(),date=today();
    const booking=(id,court,start,duration,status,day)=>({id,publicId:`DC-${id.toUpperCase()}`,accountId:user.id,courtId:`court-${court}`,courtName:`Sân ${String(court).padStart(2,'0')}`,playDate:addDays(date,day),startHour:start,duration,total:duration*60000,hourlyPrice:60000,status,fullName:user.fullName,createdAt:iso(now-2*DAY),expiresAt:iso(now+300000),paidAt:status==='PAID'?iso(now-DAY):null});
    const bookings=[booking('demo01',1,6,2,'PENDING',1),booking('241198',2,18,2,'PAID',1),booking('241056',1,14,2,'PAID',3),booking('240921',3,10,1,'PAID',5),booking('demo00',1,9,1,'CANCELLED',-1)];
    bookings[4].expiresAt=iso(now-DAY);bookings[4].cancelReason='Hết thời gian thanh toán 5 phút';
    const topups=[{id:'tp-pending',code:'NP-DEMO02',amount:200000,status:'PENDING',createdAt:iso(now-2*3600000),expiresAt:iso(now+22*3600000),reportedAt:null},{id:'tp-processed',code:'NP-DEMO01',amount:750000,status:'PROCESSED',createdAt:iso(now-3*DAY),expiresAt:iso(now-2*DAY),processedAt:iso(now-3*DAY+3600000),reportedAt:iso(now-3*DAY+600000)}];
    const transactions=[{id:'tx1',type:'TOPUP',label:'Nạp tiền vào ví',amount:750000,deltaBalance:750000,deltaReserved:0,createdAt:iso(now-3*DAY),reference:'NP-DEMO01'},...bookings.filter(b=>b.status==='PAID').map((b,i)=>({id:`tx${i+2}`,type:'BOOKING_PAYMENT',label:`Thanh toán ${b.courtName}`,amount:-b.total,deltaBalance:-b.total,deltaReserved:0,createdAt:iso(now-(i+1)*3600000),reference:b.publicId}))];
    return {version:1,session:null,users:[clone(user)],bookings,wallets:{[user.id]:{balance:450000,reserved:0,transactions,topups,withdrawals:[]}},pendingRegistration:null,scene:null,overlay:null};
  }
  function load() {
    try { const data=JSON.parse(localStorage.getItem(KEY));if(data?.version===1&&Array.isArray(data.users)&&data.wallets)return data; }
    catch (_) { /* Invalid/stale prototype storage is replaced with fictional seed data. */ }
    return seed();
  }
  let state=load();
  function emit(session=false) {
    document.dispatchEvent(new CustomEvent('ducky:data-changed'));
    if(session)document.dispatchEvent(new CustomEvent('ducky:session-changed'));
  }
  function save(session=false) {
    try { localStorage.setItem(KEY,JSON.stringify(state)); } catch (_) { /* UI remains usable when local storage is unavailable. */ }
    emit(session);
  }
  function cleanup() {
    let changed=false;const now=Date.now();
    state.bookings.forEach(b=>{if(b.status==='PENDING'&&Date.parse(b.expiresAt)<=now){b.status='CANCELLED';b.cancelReason='Hết thời gian thanh toán 5 phút';changed=true;}});
    Object.values(state.wallets).forEach(w=>{const length=w.topups.length;w.topups=w.topups.filter(t=>t.status!=='PENDING'||Date.parse(t.expiresAt)>now);changed ||= length!==w.topups.length;});
    if(changed)save();
  }
  function session() { return clone(state.users.find(u=>u.id===state.session)||null); }
  function requireUser() { const u=session();if(!u)fail('Bạn cần đăng nhập để tiếp tục.','AUTH_REQUIRED');return u; }
  function wallet() { const u=requireUser();return state.wallets[u.id]; }
  function available() { const w=wallet();return w.balance-w.reserved; }
  function owned(id) {const u=requireUser();const b=state.bookings.find(v=>v.id===id&&v.accountId===u.id);if(!b)fail('Không tìm thấy lượt đặt của bạn.','NOT_FOUND');return b;}
  function ownBookings() {cleanup();const u=requireUser();return state.bookings.filter(b=>b.accountId===u.id);}
  function newId(prefix) {return `${prefix}-${crypto.randomUUID?.()||`${Date.now()}-${Math.random().toString(36).slice(2)}`}`;}
  function freeSlots(date) {
    cleanup();
    return courts.flatMap((c,index)=>Array.from({length:15},(_,i)=>{
      const h=i+6;
      const occupied=state.bookings.find(b=>b.courtId===c.id&&b.playDate===date&&h>=b.startHour&&h<b.startHour+b.duration&&['PAID','PENDING'].includes(b.status));
      // Anonymous fictional occupancy gives each scene both available and occupied slots.
      const pattern=(h*3+index*7+Number(date.slice(-2)))%19;
      return {courtId:c.id,startHour:h,status:occupied?occupied.status:pattern===0?'PAID':pattern===1?'PENDING':'FREE'};
    }));
  }
  const config={hourlyPrice:60000,openHour:6,closeHour:21,holdSeconds:300,refreshSeconds:10,courtCount:4,courts,emailVerificationRequired:false,demoMode:true};
  const operations={
    getSession:()=>session(),getConfig:()=>clone(config),
    getSchedule:date=>{if(!/^\d{4}-\d{2}-\d{2}$/.test(date))fail('Ngày chưa hợp lệ.');return {date,courts:clone(courts),slots:freeSlots(date),serverNow:iso(Date.now())};},
    getBookings:()=>clone(ownBookings()),
    getWallet:()=>{cleanup();const w=wallet();return clone({...w,available:w.balance-w.reserved,topups:state.overlay?[...w.topups,state.overlay]:w.topups});},
    useDemoAccount:()=>{state.session=user.id;save(true);return session();},
    login:({email,password})=>{if(!password)fail('Vui lòng nhập mật khẩu minh họa.');const u=state.users.find(u=>u.email.toLowerCase()===String(email).trim().toLowerCase());if(!u)fail('Email chưa khớp tài khoản trải nghiệm. Hãy kiểm tra hoặc dùng tài khoản mẫu.');state.session=u.id;save(true);return session();},
    logout:()=>{state.session=null;save(true);},
    register:input=>{
      const email=String(input.email||'').trim().toLowerCase();
      if(!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email))fail('Vui lòng nhập email hợp lệ.');
      if(state.users.some(u=>u.email===email))fail('Email đã có trong dữ liệu mẫu.');
      state.pendingRegistration={id:newId('registration'),fullName:String(input.fullName).trim(),displayName:String(input.fullName).trim().split(/\s+/).pop(),email,phone:String(input.phone).trim(),lastSentAt:iso(Date.now()),expiresAt:iso(Date.now()+600000),attempts:0,sends:1};
      if(!config.emailVerificationRequired){const u={...state.pendingRegistration,id:newId('user'),verified:true,role:'USER'};state.users.push(u);state.wallets[u.id]={balance:0,reserved:0,transactions:[],topups:[],withdrawals:[]};state.session=u.id;state.pendingRegistration=null;save(true);return clone(u);}
      save();return clone(state.pendingRegistration);
    },
    getPendingRegistration:()=>clone(state.pendingRegistration),
    verifyEmail:({code})=>{
      const p=state.pendingRegistration;if(!p)fail('Hãy đăng ký trước khi xác minh.');
      if(Date.parse(p.expiresAt)<=Date.now())fail('Mã minh họa đã hết hạn. Hãy gửi lại mã.');
      if(p.attempts>=5)fail('Bạn đã thử đủ 5 lần. Hãy gửi lại mã.');
      p.attempts++;
      if(code!=='123456'){save();fail('Mã xác minh chưa đúng. Vui lòng kiểm tra lại.');}
      const u={id:newId('user'),fullName:p.fullName,displayName:p.displayName,email:p.email,phone:p.phone,verified:true};
      state.users.push(u);state.wallets[u.id]={balance:0,reserved:0,transactions:[],topups:[],withdrawals:[]};state.session=u.id;state.pendingRegistration=null;save(true);return clone(u);
    },
    resendVerification:()=>{
      const p=state.pendingRegistration;if(!p)fail('Hãy đăng ký trước khi gửi lại mã.');
      if(Date.now()-Date.parse(p.lastSentAt)<60000)fail('Vui lòng chờ 60 giây trước khi gửi lại.');
      if((p.sends||1)>=5)fail('Đã đạt giới hạn gửi mã trong bản trải nghiệm.');
      p.lastSentAt=iso(Date.now());p.expiresAt=iso(Date.now()+600000);p.attempts=0;p.sends=(p.sends||1)+1;save();return clone(p);
    },
    holdBooking:input=>{
      cleanup();const u=requireUser();const {courtId,playDate}=input;const startHour=Number(input.startHour),duration=Number(input.duration);
      if(!Number.isInteger(startHour)||!Number.isInteger(duration)||duration<1||startHour<6||startHour+duration>21)fail('Chọn các giờ liên tiếp trong khung 06:00–21:00.');
      if(playDate<today()||playDate>addDays(today(),7)||Date.parse(`${playDate}T${String(startHour).padStart(2,'0')}:00:00+07:00`)<Date.now()+300000)fail('Giờ bắt đầu cần còn ít nhất 5 phút, trong 7 ngày tới.');
      const slots=freeSlots(playDate);for(let h=startHour;h<startHour+duration;h++)if(slots.find(s=>s.courtId===courtId&&s.startHour===h)?.status!=='FREE')fail('Một khung giờ vừa không còn trống. Hãy chọn lại.','SLOT_CONFLICT');
      const c=courts.find(c=>c.id===courtId);if(!c)fail('Không tìm thấy sân.');
      const id=newId('booking');const b={id,publicId:`DC-${id.slice(-8).toUpperCase()}`,accountId:u.id,courtId,courtName:c.name,playDate,startHour,duration,total:duration*60000,hourlyPrice:60000,status:'PENDING',fullName:u.fullName,createdAt:iso(Date.now()),expiresAt:iso(Date.now()+300000)};
      state.bookings.unshift(b);save();return clone(b);
    },
    payBooking:id=>{
      cleanup();const b=owned(id);if(b.status==='PAID')return clone(b);
      if(b.status!=='PENDING'||Date.parse(b.expiresAt)<=Date.now())fail('Lượt giữ sân đã hết hạn. Ví chưa bị trừ tiền.','BOOKING_EXPIRED');
      if(available()<b.total)fail('Số dư khả dụng chưa đủ để thanh toán.','INSUFFICIENT_BALANCE');
      const w=wallet();w.balance-=b.total;b.status='PAID';b.paidAt=iso(Date.now());
      w.transactions.unshift({id:newId('transaction'),type:'BOOKING_PAYMENT',label:`Thanh toán ${b.courtName}`,amount:-b.total,deltaBalance:-b.total,deltaReserved:0,createdAt:b.paidAt,reference:b.publicId});save();return clone(b);
    },
    getTicket:id=>{cleanup();const b=owned(id);if(b.status!=='PAID')fail('Chỉ lượt đã thanh toán mới có vé.');return clone({...b,code:`VE-${b.publicId}`,token:`DUCKY-DEMO:${b.publicId}`});},
    createTopup:amount=>{
      cleanup();amount=Number(amount);if(!Number.isSafeInteger(amount)||amount<=0)fail('Số tiền phải là số nguyên dương VND.');
      const t={id:newId('topup'),code:`NP-${Math.random().toString(36).slice(2,8).toUpperCase()}`,amount,status:'PENDING',createdAt:iso(Date.now()),expiresAt:iso(Date.now()+DAY),reportedAt:null};wallet().topups.unshift(t);save();return clone(t);
    },
    reportTopup:id=>{cleanup();const t=wallet().topups.find(t=>t.id===id);if(!t)fail('Yêu cầu đã hết hạn hoặc không còn tồn tại.','NOT_FOUND');if(t.status!=='PENDING')return clone(t);if(!t.reportedAt)t.reportedAt=iso(Date.now());save();return clone(t);},
    createWithdrawal:input=>{
      cleanup();const amount=Number(input.amount);if(!Number.isSafeInteger(amount)||amount<=0)fail('Vui lòng nhập số tiền nguyên dương.');
      if(amount>available())fail('Số tiền rút vượt số dư khả dụng.');
      if(!String(input.bankCode||'').trim()||!/^\d{6,24}$/.test(String(input.accountNumber||''))||!String(input.accountName||'').trim())fail('Vui lòng kiểm tra ngân hàng, số tài khoản và tên người nhận.');
      const t={id:newId('withdrawal'),code:`RT-${Math.random().toString(36).slice(2,8).toUpperCase()}`,amount,bankCode:input.bankCode,accountNumber:input.accountNumber,accountName:input.accountName,status:'PENDING',createdAt:iso(Date.now())};
      const w=wallet();w.reserved+=amount;w.withdrawals.unshift(t);w.transactions.unshift({id:newId('transaction'),type:'WITHDRAWAL_RESERVE',label:'Khóa tiền chờ rút',amount,deltaBalance:0,deltaReserved:amount,createdAt:t.createdAt,reference:t.code});save();return clone(t);
    }
  };
  const sceneTitles=['Trang chủ đã đăng nhập','Trang chủ dành cho khách','Chưa có cuộc hẹn','Đăng nhập','Đăng nhập chưa khớp','Đăng ký','Mật khẩu chưa khớp','Xác minh email','Mã xác minh sai','Lịch sân','Chọn nhiều giờ','Lọc buổi tối','Khách chọn sân','Giữ sân và thanh toán','Thiếu số dư','Giữ sân hết hạn','Đặt thành công','Mở lại vé QR','Lịch sử tất cả','Lượt đã đặt','Lượt đang xử lí','Lượt đã hủy','Lịch sử trống','Tìm kiếm không có kết quả','Ví và giao dịch','Yêu cầu nạp','Yêu cầu rút','Ví mới','Tạo yêu cầu nạp','QR nạp minh họa','Đã báo chuyển khoản','Nạp hết hạn minh họa','Nạp đã xử lí','Yêu cầu rút','Rút vượt số dư','Menu tài khoản','Thông tin tài khoản','Bản trải nghiệm','Khôi phục dữ liệu','Trang chủ trên điện thoại','Lịch trên điện thoại','Lịch sử trên điện thoại','Ví trên điện thoại'];
  function scenePage(n){if(n<=3||[36,37,38,39,40].includes(n))return'home';if(n<=5)return'login';if(n<=7)return'register';if(n<=9)return'verify-email';if(n<=16||n===41)return'schedule';if(n<=24||n===42)return'history';return'wallet';}
  const scenes=sceneTitles.map((title,i)=>({code:`UI${String(i+1).padStart(2,'0')}`,title,page:scenePage(i+1)}));
  function applyScene(code,force=false) {
    if(!scenes.some(s=>s.code===code))return;
    if(!force&&state.scene===code)return;
    const n=Number(code.slice(2));state=seed();state.scene=code;state.session=[2,4,5,6,7,8,9,13].includes(n)?null:user.id;
    if([3,23,28].includes(n)){state.bookings=[];if(n===28)state.wallets[user.id]={balance:0,reserved:0,transactions:[],topups:[],withdrawals:[]};}
    if(n===15)state.wallets[user.id].balance=20000;
    if(n===16){state.bookings[0].expiresAt=iso(Date.now()-1000);state.bookings[0].status='CANCELLED';}
    if([8,9].includes(n))state.pendingRegistration={id:'registration-scene',fullName:user.fullName,displayName:'Ducky',email:'ban@example.com',phone:user.phone,lastSentAt:iso(Date.now()-61000),expiresAt:iso(Date.now()+600000),attempts:0,sends:1};
    if(n===27){const w=state.wallets[user.id];w.reserved=100000;w.withdrawals=[{id:'rt-demo',code:'RT-DEMO01',amount:100000,bankCode:'VCB',accountNumber:'0123456789',accountName:'SINH VIEN MAU',status:'PENDING',createdAt:iso(Date.now()-3600000)}];}
    if(n===31)state.wallets[user.id].topups[0].reportedAt=iso(Date.now()-60000);
    if(n===32)state.overlay={id:'tp-expired-scene',code:'NP-DEMO03',amount:100000,status:'EXPIRED',createdAt:iso(Date.now()-2*DAY),expiresAt:iso(Date.now()-DAY),reportedAt:null,sceneOnly:true};
    save(true);
  }
  window.DuckyDemo={config,scenes,today,addDays,
    async call(name,...args){cleanup();if(!operations[name])fail('Chức năng demo chưa có.');return operations[name](...args);},
    reset(){state=seed();save(true);},applyScene,
    sceneContext(){return {scene:state.scene,pendingId:state.bookings.find(b=>b.publicId==='DC-DEMO01')?.id,paidId:state.bookings.find(b=>b.status==='PAID')?.id,topupId:state.scene==='UI32'?'tp-expired-scene':state.scene==='UI33'?'tp-processed':'tp-pending'};}
  };
  window.addEventListener('storage',e=>{
    if(e.key===KEY){
      const previousSession=state.session;
      state=load();
      emit(state.session!==previousSession);
    }
  });
  setInterval(()=>{if(window.DuckyAPI?.mode==='demo')cleanup();},1000);
})();
