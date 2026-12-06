(() => {
  'use strict';
  const page=document.querySelector('[data-admin]');if(!page)return;
  const D=window.Ducky,base=window.DuckyAPI.base;
  const escape=D.escape;
  const error=message=>{const el=page.querySelector('[data-admin-error]');el.textContent=message||'';el.hidden=!message;};
  const notice=message=>{const el=page.querySelector('[data-admin-notice]');el.textContent=message||'';el.hidden=!message;};
  async function request(path,payload){
    const headers={Accept:'application/json'};
    const options={method:payload===undefined?'GET':'POST',headers,credentials:'same-origin'};
    if(payload!==undefined){headers['Content-Type']='application/json';headers['X-CSRF-Token']=document.querySelector('meta[name="csrf-token"]').content;options.body=JSON.stringify(payload);}
    let response;try{response=await fetch(base+'/api/admin/'+path,options);}catch(_){throw new Error('Không thể kết nối máy chủ. Vui lòng thử lại.');}
    const csrf=response.headers.get('X-CSRF-Token');if(csrf)document.querySelector('meta[name="csrf-token"]').content=csrf;
    if(!response.headers.get('Content-Type')?.includes('application/json'))throw new Error('Máy chủ chưa trả về dữ liệu hợp lệ.');
    const data=await response.json();
    if(!response.ok||data.success===false)throw new Error(data.message||'Không thể xử lí yêu cầu.');
    return data.data;
  }
  const status=value=>`<span class="pill ${['PAID','PROCESSED','COMPLETED'].includes(value)?'pill-paid':value==='PENDING'?'pill-pending':'pill-cancelled'}">${escape(({PENDING:'Đang xử lí',PAID:'Đã đặt',FREE:'Trống',PROCESSED:'Đã xử lí',COMPLETED:'Hoàn tất',REJECTED:'Đã từ chối',CANCELLED:'Đã hủy'})[value]||value)}</span>`;
  const empty=message=>`<div class="empty-state"><p>${escape(message)}</p></div>`;
  const busy=(form,value)=>{form.setAttribute('aria-busy',String(value));form.querySelectorAll('[type="submit"]').forEach(b=>b.disabled=value);};
  const date=value=>value?new Intl.DateTimeFormat('vi-VN',{dateStyle:'short',timeStyle:'short',timeZone:'Asia/Ho_Chi_Minh'}).format(new Date(value)):'—';
  const ready=D.readyPromise.then(()=>{if(D.session?.role!=='ADMIN')throw new Error('Bạn cần đăng nhập bằng tài khoản Admin.');page.querySelectorAll('[data-admin-page]').forEach(a=>a.classList.toggle('is-active',a.dataset.adminPage===page.dataset.admin));});
  ready.catch(e=>error(e.message));
  window.DuckyAdmin={D,page,escape,error,notice,request,status,empty,busy,date,ready};
})();
