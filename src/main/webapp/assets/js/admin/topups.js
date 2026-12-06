(() => {
  'use strict';const A=window.DuckyAdmin;if(A?.page.dataset.admin!=='topups')return;
  const {D,escape:e}=A;let records=[],selected=null;
  const form=document.getElementById('admin-topup-form'),results=document.getElementById('admin-topups-results');
  async function load(){A.error('');try{records=await A.request('topups');results.innerHTML=records.length?`<table><caption class="sr-only">Yêu cầu nạp tiền</caption><thead><tr><th>Tài khoản</th><th>Mã và thời gian</th><th>Số tiền</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>${records.map(r=>`<tr><td>${e(r.fullName)}<small>${e(r.email)}</small></td><td>${e(r.code)}<small>${e(A.date(r.createdAt))}</small><small>Hạn: ${e(A.date(r.expiresAt))}</small></td><td>${e(D.money(r.amount))}</td><td>${A.status(r.status)}<small>${r.reportedAt?'Đã báo chuyển khoản':'Chưa báo chuyển khoản'}</small></td><td>${r.status==='PENDING'?`<button class="btn btn-primary btn-small" data-approve="${e(r.id)}">Đối chiếu và duyệt</button>`:'Đã ghi nhận'}</td></tr>`).join('')}</tbody></table>`:A.empty('Không có yêu cầu nạp tiền.');}catch(error){A.error(error.message);}}
  A.page.querySelector('[data-admin-refresh]').onclick=load;
  results.onclick=event=>{const b=event.target.closest('[data-approve]');if(!b)return;selected=records.find(r=>String(r.id)===b.dataset.approve);if(!selected)return;form.reset();D.formError(form);form.querySelector('[data-topup-summary]').textContent=`${selected.fullName} · ${selected.code} · ${D.money(selected.amount)}`;D.modal('admin-topup-confirm');};
  form.onsubmit=async event=>{event.preventDefault();if(!selected||form.getAttribute('aria-busy')==='true'||!form.reportValidity())return;A.busy(form,true);D.formError(form);try{await A.request('topups/approve',{id:selected.id});D.closeModal('admin-topup-confirm');A.notice('Đã xác nhận khoản nạp và cập nhật ví.');await load();}catch(error){D.formError(form,error.message);}finally{A.busy(form,false);}};
  A.ready.then(load).catch(()=>{});
})();
