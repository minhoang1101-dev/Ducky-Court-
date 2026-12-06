(() => {
  'use strict';

  const D = window.Ducky;
  const API = window.DuckyAPI;
  if (!D || !API) return;

  let wallet = null;
  let activeTab = 'transactions';
  let topupSnapshot = null;
  let refreshSerial = 0;
  let refreshTimer;

  const escape = value => D.escape(String(value ?? ''));
  const money = value => D.money(Number(value) || 0);
  const date = value => value ? D.date(value) : '—';
  const user = () => {
    const session = D.session;
    return session && Object.prototype.hasOwnProperty.call(session, 'user') ? session.user : session;
  };
  const currentPage = () => document.querySelector('[data-page="wallet"]');
  const isExpired = record => record.status !== 'PROCESSED' && Number.isFinite(Date.parse(record.expiresAt)) && Date.parse(record.expiresAt) <= Date.now();

  function errorMessage(error) {
    return error?.message || 'Chưa thể thực hiện thao tác. Vui lòng thử lại.';
  }

  function formError(form, message = '') {
    D.formError(form, message);
    const target = form.querySelector('[data-wallet-error]');
    if (target) {
      target.textContent = message;
      target.hidden = !message;
    }
  }

  function showModal(id) {
    D.modal(id);
    const dialog = document.getElementById(id);
    if (dialog && !dialog.open) dialog.showModal();
  }

  function requireUser() {
    if (user()) return true;
    D.notify('Vui lòng đăng nhập để sử dụng ví của bạn.', 'info');
    D.navigate('login', { next: 'wallet' });
    return false;
  }

  function statusPill(status) {
    const states = {
      PENDING: ['pill-pending', 'Đang xử lí'],
      PROCESSED: ['pill-paid', 'Đã xử lí'],
      COMPLETED: ['pill-paid', 'Hoàn tất'],
      REJECTED: ['pill-cancelled', 'Đã từ chối'],
      EXPIRED: ['pill-cancelled', 'Hết hạn']
    };
    const [style, label] = states[status] || ['pill-pending', 'Đang xử lí'];
    return `<span class="pill ${style}"><span aria-hidden="true">•</span> ${label}</span>`;
  }

  function emptyState(title, description, action) {
    return `<div class="surface empty-state wallet-empty"><span class="wallet-empty-icon" aria-hidden="true">▣</span><h3>${escape(title)}</h3><p class="muted">${escape(description)}</p>${action || ''}</div>`;
  }

  function renderTransactions() {
    const records = wallet.transactions || [];
    if (!records.length) return emptyState('Chưa có giao dịch nào.', 'Các khoản nạp, thanh toán sân và tiền chờ rút sẽ xuất hiện tại đây.', '<button class="btn btn-ghost btn-small" type="button" data-wallet-action="topup">Nạp tiền vào ví →</button>');
    const labels = { BOOKING_PAYMENT: 'Thanh toán sân', TOPUP_CREDIT: 'Nạp tiền vào ví', WITHDRAWAL_RESERVE: 'Khóa tiền chờ rút', WITHDRAWAL_COMPLETE: 'Rút tiền', WITHDRAWAL_RELEASE: 'Giải phóng tiền chờ rút', ADJUSTMENT: 'Điều chỉnh số dư' };
    const rows = records.map(record => {
      const delta = Number(record.deltaBalance ?? record.amount) || 0;
      const locked = delta === 0 && Number(record.deltaReserved) > 0;
      const amount = locked ? `Khóa ${money(record.deltaReserved)}` : `${delta > 0 ? '+' : delta < 0 ? '−' : ''}${money(Math.abs(delta))}`;
      const label = record.label || labels[record.type] || 'Giao dịch ví';
      const icon = record.type === 'TOPUP_CREDIT' ? '↓' : locked ? '♙' : '▤';
      return `<tr><td><div class="wallet-row-title"><span class="wallet-row-icon" aria-hidden="true">${icon}</span><span>${escape(label)}<small>${escape(record.reference || record.id)}</small></span></div></td><td class="wallet-time">${escape(date(record.createdAt))}</td><td class="wallet-table-amount ${delta > 0 ? 'is-positive' : ''}">${escape(amount)}</td><td>${statusPill(locked ? 'PENDING' : 'COMPLETED')}</td></tr>`;
    }).join('');
    return `<div class="table-wrap wallet-table-wrap"><table class="wallet-table"><caption class="sr-only">Lịch sử giao dịch ví</caption><thead><tr><th scope="col">Giao dịch</th><th scope="col">Thời gian</th><th scope="col">Số tiền</th><th scope="col">Trạng thái</th></tr></thead><tbody>${rows}</tbody></table></div>`;
  }

  function renderTopups() {
    const records = (wallet.topups || []).filter(record => !isExpired(record));
    if (!records.length) return emptyState('Chưa có yêu cầu nạp tiền.', 'Tạo yêu cầu để xem mã đối chiếu và theo dõi trạng thái xử lí.', '<button class="btn btn-ghost btn-small" type="button" data-wallet-action="topup">Tạo yêu cầu nạp tiền →</button>');
    const rows = records.map(record => `<tr><td><span class="wallet-request-code">${escape(record.code || record.id)}</span><small class="wallet-cell-subtitle">${escape(date(record.createdAt))}</small></td><td class="wallet-table-amount">${escape(money(record.amount))}</td><td>${statusPill(record.status)}${record.reportedAt && record.status === 'PENDING' ? '<small class="wallet-cell-subtitle">Đã báo chuyển khoản</small>' : ''}</td><td><button class="wallet-text-button" type="button" data-wallet-topup-id="${escape(record.id)}">Xem chi tiết <span aria-hidden="true">↗</span></button></td></tr>`).join('');
    return `<div class="table-wrap wallet-table-wrap"><table class="wallet-table"><caption class="sr-only">Yêu cầu nạp tiền</caption><thead><tr><th scope="col">Mã yêu cầu</th><th scope="col">Số tiền</th><th scope="col">Trạng thái</th><th scope="col"><span class="sr-only">Thao tác</span></th></tr></thead><tbody>${rows}</tbody></table></div>`;
  }

  function renderWithdrawals() {
    const records = wallet.withdrawals || [];
    if (!records.length) return emptyState('Chưa có yêu cầu rút tiền.', 'Các yêu cầu rút và trạng thái xử lí của Admin sẽ hiển thị tại đây.');
    const rows = records.map(record => {
      const account = String(record.accountNumber || '').replace(/\s/g, '');
      const masked = account ? `•••• ${account.slice(-4)}` : '—';
      return `<tr><td><span class="wallet-request-code">${escape(record.code || record.id)}</span><small class="wallet-cell-subtitle">${escape(date(record.createdAt))}</small></td><td class="wallet-table-amount">${escape(money(record.amount))}</td><td>${escape(record.accountName || '—')}<small class="wallet-cell-subtitle">${escape(record.bankCode || '—')} · ${escape(masked)}</small></td><td>${statusPill(record.status)}</td></tr>`;
    }).join('');
    return `<div class="table-wrap wallet-table-wrap"><table class="wallet-table"><caption class="sr-only">Yêu cầu rút tiền</caption><thead><tr><th scope="col">Mã yêu cầu</th><th scope="col">Số tiền</th><th scope="col">Người nhận</th><th scope="col">Trạng thái</th></tr></thead><tbody>${rows}</tbody></table></div>`;
  }

  function renderWallet(error) {
    const page = currentPage();
    if (!page) return;
    page.querySelectorAll('[data-wallet-value]').forEach(element => {
      element.textContent = wallet ? money(wallet[element.dataset.walletValue]) : '—';
    });
    const panel = document.getElementById('wallet-activity-panel');
    if (!user()) {
      panel.innerHTML = emptyState('Ví dành riêng cho bạn.', 'Đăng nhập để xem số dư và theo dõi hoạt động ví.', `<a class="btn btn-primary btn-small" href="${escape(D.url('login', { next: 'wallet' }))}">Đăng nhập →</a>`);
    } else if (error) {
      panel.innerHTML = emptyState('Chưa thể tải ví.', errorMessage(error), '<button class="btn btn-ghost btn-small" type="button" data-wallet-action="refresh">Thử lại</button>');
    } else if (wallet) {
      panel.innerHTML = activeTab === 'topups' ? renderTopups() : activeTab === 'withdrawals' ? renderWithdrawals() : renderTransactions();
    }
    panel.setAttribute('aria-labelledby', `wallet-tab-${activeTab}`);
    page.querySelectorAll('[data-wallet-tab]').forEach(button => {
      const selected = button.dataset.walletTab === activeTab;
      button.setAttribute('aria-selected', String(selected));
      button.tabIndex = selected ? 0 : -1;
      button.classList.toggle('is-active', selected);
    });
  }

  async function refresh() {
    const serial = ++refreshSerial;
    if (!user()) {
      wallet = null;
      renderWallet();
      return null;
    }
    try {
      const data = await API.getWallet();
      if (serial !== refreshSerial) return wallet;
      wallet = data;
      renderWallet();
      if (topupSnapshot) {
        const updated = (data.topups || []).find(record => String(record.id) === String(topupSnapshot.id));
        if (updated) topupSnapshot = updated;
        if (document.getElementById('topup-dialog')?.open) renderTopupDetails();
      }
      const available = document.querySelector('[data-withdrawal-available]');
      if (available) available.textContent = money(data.available);
      return data;
    } catch (error) {
      if (serial !== refreshSerial) return wallet;
      wallet = null;
      renderWallet(error);
      throw error;
    }
  }

  function renderTopupCreate() {
    topupSnapshot = null;
    const form = document.getElementById('wallet-topup-form');
    form.reset();
    form.hidden = false;
    formError(form);
    document.getElementById('wallet-topup-details').hidden = true;
    document.getElementById('wallet-topup-code').textContent = 'Ducky Court';
    document.getElementById('wallet-topup-title').textContent = 'Thêm năng lượng cho ví.';
    updateQuickAmounts();
  }

  function qrMarkup(record) {
    if (typeof window.qrcode !== 'function') return '<div class="wallet-qr-unavailable muted">Chưa tải được QR minh họa.</div>';
    try {
      const qr = window.qrcode(0, 'M');
      const demo=API.mode==='demo';
      if(!demo&&!record.qrPayload)return '<p class="muted">Chưa có mã QR ngân hàng. Vui lòng liên hệ quản lý.</p>';
      qr.addData(demo?`DUCKY_COURT_DEMO_ONLY|${record.code || record.id}|${record.amount}`:record.qrPayload);
      qr.make();
      return `<img src="${escape(qr.createDataURL(6, 4))}" width="200" height="200" alt="${demo?'QR minh họa, không dùng để chuyển tiền':'QR chuyển khoản nạp ví'}">`;
    } catch (_) {
      return '<div class="wallet-qr-unavailable muted">Chưa tạo được QR minh họa.</div>';
    }
  }

  function renderTopupDetails() {
    if (!topupSnapshot) return;
    const record = topupSnapshot;
    const expired = isExpired(record) || record.status === 'EXPIRED';
    const processed = record.status === 'PROCESSED';
    const details = document.getElementById('wallet-topup-details');
    document.getElementById('wallet-topup-form').hidden = true;
    details.hidden = false;
    document.getElementById('wallet-topup-code').textContent = record.code || record.id;
    document.getElementById('wallet-topup-title').textContent = 'Yêu cầu nạp tiền.';
    const header = `<div class="wallet-request-status">${statusPill(processed ? 'PROCESSED' : expired ? 'EXPIRED' : 'PENDING')}<span class="muted">${escape(date(record.createdAt))}</span></div><p class="wallet-request-amount">${escape(money(record.amount))}</p>`;
    if (processed || expired) {
      details.innerHTML = `${header}<p class="${processed ? 'info-note' : 'wallet-expiry-note'}">${processed ? '✓ &nbsp; Khoản nạp đã được ghi nhận trong số dư ví.' : '◷ &nbsp; Yêu cầu đã hết hạn sau 24 giờ và không còn trong danh sách chờ. Bạn có thể tạo yêu cầu nạp mới.'}</p><p class="wallet-request-footer muted">${processed ? `Đã xử lí: ${escape(date(record.processedAt))}` : `Hạn xử lí: ${escape(date(record.expiresAt))}`}</p><button class="btn btn-ghost btn-block" type="button" data-wallet-topup-new>Tạo yêu cầu nạp khác</button>`;
      return;
    }
    const demo=API.mode==='demo';
    details.innerHTML = `${header}<div class="wallet-qr">${qrMarkup(record)}</div><p class="wallet-qr-caption muted">${demo?'QR minh họa · Không chuyển tiền':'Quét bằng ứng dụng ngân hàng và kiểm tra người nhận'}</p><dl class="wallet-bank-details"><div><dt>Ngân hàng nhận</dt><dd>${escape(demo?'Chưa cấu hình':record.bankName||record.bankBin||'Chưa cấu hình')}</dd></div><div><dt>Tài khoản nhận</dt><dd>${escape(demo?'Chưa cấu hình':record.accountNumber||'Chưa cấu hình')}</dd></div>${!demo?`<div><dt>Chủ tài khoản</dt><dd>${escape(record.accountName)}</dd></div>`:''}</dl><button class="wallet-reference" type="button" data-wallet-copy-reference aria-label="Sao chép mã nội dung đối chiếu"><strong>${escape(record.code || record.id)}</strong><span aria-hidden="true">▢</span></button><p class="wallet-reference-help muted">Mỗi yêu cầu có một nội dung riêng để đối chiếu.</p><p class="wallet-expiry-note">ⓘ &nbsp; ${demo?'Đây là bước chuyển khoản mô phỏng. ':''}Nút bên dưới chỉ ghi nhận thông báo chuyển khoản, không tự cộng số dư. Admin đối chiếu tiền thực nhận trước khi duyệt.</p><p class="error-note wallet-form-error" id="wallet-topup-detail-error" hidden role="alert"></p><button class="btn btn-primary btn-block" type="button" data-wallet-report-topup ${record.reportedAt ? 'disabled' : ''}>${record.reportedAt ? '✓ Đã báo · Chờ Admin xác nhận' : '▤ Tôi đã chuyển khoản'}</button><p class="wallet-request-footer muted">Hạn xử lí: ${escape(date(record.expiresAt))}<br>Yêu cầu chưa xử lí sẽ được xóa sau 24 giờ.</p><button class="wallet-text-button wallet-new-request" type="button" data-wallet-topup-new>Tạo yêu cầu nạp khác →</button>`;
  }

  async function openTopup(id) {
    await D.readyPromise;
    if (!requireUser()) return;
    try {
      const data = await refresh();
      if (id && typeof id === 'object') {
        // A scene-only snapshot can demonstrate expiry without keeping expired history.
        topupSnapshot = { ...id };
      } else if (id) {
        topupSnapshot = (data.topups || []).find(record => String(record.id) === String(id));
        if (!topupSnapshot) throw new Error('Yêu cầu không còn trong danh sách. Yêu cầu chưa xử lí sẽ được xóa sau 24 giờ.');
      } else {
        renderTopupCreate();
      }
      if (topupSnapshot) renderTopupDetails();
      showModal('topup-dialog');
    } catch (error) {
      D.notify(errorMessage(error), 'error');
    }
  }

  async function openWithdrawal() {
    await D.readyPromise;
    if (!requireUser()) return;
    try {
      const data = await refresh();
      const form = document.getElementById('wallet-withdrawal-form');
      form.reset();
      formError(form);
      form.elements.accountName.value = user()?.fullName || user()?.name || '';
      document.querySelector('[data-withdrawal-available]').textContent = money(data.available);
      showModal('withdrawal-dialog');
    } catch (error) {
      D.notify(errorMessage(error), 'error');
    }
  }

  function updateQuickAmounts() {
    const input = document.getElementById('wallet-topup-amount');
    document.querySelectorAll('[data-topup-amount]').forEach(button => {
      const selected = Number(input?.value) === Number(button.dataset.topupAmount);
      button.classList.toggle('is-selected', selected);
      button.setAttribute('aria-pressed', String(selected));
    });
  }

  function setBusy(form, busy, label) {
    form.setAttribute('aria-busy',String(busy));
    const button = form.querySelector('[type="submit"]');
    button.disabled = busy;
    if (busy) {
      button.dataset.originalHtml = button.innerHTML;
      button.textContent = label;
    } else if (button.dataset.originalHtml) {
      button.innerHTML = button.dataset.originalHtml;
    }
  }

  async function submitTopup(form) {
    if(form.getAttribute('aria-busy')==='true')return;
    formError(form);
    const raw = form.elements.amount.value.trim();
    const amount = Number(raw);
    if (!/^\d+$/.test(raw) || !Number.isSafeInteger(amount) || amount <= 0) {
      formError(form, 'Số tiền nạp phải là số nguyên VND lớn hơn 0.');
      form.elements.amount.focus();
      return;
    }
    setBusy(form, true, 'Đang tạo yêu cầu…');
    try {
      if(form.dataset.requestAmount!==raw){form.dataset.requestKey=API.requestKey();form.dataset.requestAmount=raw;}
      topupSnapshot = await API.createTopup(amount,form.dataset.requestKey);
      delete form.dataset.requestKey;delete form.dataset.requestAmount;
      renderTopupDetails();
      await refresh().catch(() => {});
      D.notify('Đã tạo yêu cầu nạp tiền. Số dư chỉ cập nhật sau khi Admin xác nhận.');
    } catch (error) {
      formError(form, errorMessage(error));
    } finally {
      setBusy(form, false);
    }
  }

  async function reportTopup(button) {
    if (!topupSnapshot || button.disabled || isExpired(topupSnapshot)) return;
    button.disabled = true;
    try {
      topupSnapshot = await API.reportTopup(topupSnapshot.id);
      renderTopupDetails();
      await refresh().catch(() => {});
      D.notify('Đã báo chuyển khoản. Số dư chưa thay đổi; vui lòng chờ Admin đối chiếu.', 'info');
    } catch (error) {
      button.disabled = false;
      const target = document.getElementById('wallet-topup-detail-error');
      if (target) {
        target.textContent = errorMessage(error);
        target.hidden = false;
      }
    }
  }

  async function submitWithdrawal(form) {
    if(form.getAttribute('aria-busy')==='true')return;
    formError(form);
    const raw = form.elements.amount.value.trim();
    const amount = Number(raw);
    if (!/^\d+$/.test(raw) || !Number.isSafeInteger(amount) || amount <= 0 || amount > Number(wallet?.available ?? -1)) {
      formError(form, 'Số tiền rút phải lớn hơn 0 và không vượt số dư khả dụng.');
      form.elements.amount.focus();
      return;
    }
    const bankCode = form.elements.bankCode.value.trim();
    const accountNumber = form.elements.accountNumber.value.trim();
    const accountName = form.elements.accountName.value.trim();
    if (!bankCode) {
      formError(form, 'Vui lòng chọn ngân hàng nhận.');
      form.elements.bankCode.focus();
      return;
    }
    if (!/^[A-Za-z0-9 -]{4,34}$/.test(accountNumber)) {
      formError(form, 'Vui lòng kiểm tra lại số tài khoản nhận.');
      form.elements.accountNumber.focus();
      return;
    }
    if (!accountName || accountName.length > 160) {
      formError(form, 'Vui lòng nhập tên người nhận hợp lệ.');
      form.elements.accountName.focus();
      return;
    }
    setBusy(form, true, 'Đang gửi yêu cầu…');
    try {
      const fingerprint=JSON.stringify([amount,bankCode,accountNumber,accountName]);
      if(form.dataset.fingerprint!==fingerprint){form.dataset.requestKey=API.requestKey();form.dataset.fingerprint=fingerprint;}
      await API.createWithdrawal({ amount, bankCode, accountNumber, accountName, requestKey:form.dataset.requestKey });
      delete form.dataset.requestKey;delete form.dataset.fingerprint;
      activeTab = 'withdrawals';
      D.closeModal('withdrawal-dialog');
      await refresh().catch(() => {});
      D.notify('Đã gửi yêu cầu rút. Số tiền được khóa trong lúc chờ Admin xử lí.');
    } catch (error) {
      formError(form, errorMessage(error));
    } finally {
      setBusy(form, false);
    }
  }

  document.addEventListener('click', async event => {
    const close = event.target.closest('[data-wallet-close]');
    if (close) D.closeModal(close.dataset.walletClose);
    const action = event.target.closest('[data-wallet-action]');
    if (action?.dataset.walletAction === 'topup') openTopup();
    if (action?.dataset.walletAction === 'withdrawal') openWithdrawal();
    if (action?.dataset.walletAction === 'refresh') refresh().catch(() => {});
    const tab = event.target.closest('[data-wallet-tab]');
    if (tab) {
      activeTab = tab.dataset.walletTab;
      renderWallet();
    }
    const quick = event.target.closest('[data-topup-amount]');
    if (quick) {
      document.getElementById('wallet-topup-amount').value = quick.dataset.topupAmount;
      updateQuickAmounts();
    }
    const topup = event.target.closest('[data-wallet-topup-id]');
    if (topup) openTopup(topup.dataset.walletTopupId);
    if (event.target.closest('[data-wallet-topup-new]')) renderTopupCreate();
    const report = event.target.closest('[data-wallet-report-topup]');
    if (report) reportTopup(report);
    if (event.target.closest('[data-wallet-copy-reference]') && topupSnapshot) {
      try {
        await navigator.clipboard.writeText(String(topupSnapshot.code || topupSnapshot.id));
        D.notify('Đã sao chép mã nội dung đối chiếu.');
      } catch (_) {
        D.notify('Chưa sao chép được. Bạn có thể chọn và sao chép mã đang hiển thị.', 'info');
      }
    }
  });

  document.addEventListener('keydown', event => {
    const tab = event.target.closest('[data-wallet-tab]');
    if (!tab || !['ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(event.key)) return;
    const tabs = [...document.querySelectorAll('[data-wallet-tab]')];
    const index = tabs.indexOf(tab);
    const next = event.key === 'Home' ? 0 : event.key === 'End' ? tabs.length - 1 : (index + (event.key === 'ArrowRight' ? 1 : -1) + tabs.length) % tabs.length;
    event.preventDefault();
    tabs[next].click();
    tabs[next].focus();
  });

  document.addEventListener('input', event => {
    if (event.target.id === 'wallet-topup-amount') updateQuickAmounts();
  });

  document.addEventListener('submit', event => {
    if (event.target.id === 'wallet-topup-form') {
      event.preventDefault();
      submitTopup(event.target);
    }
    if (event.target.id === 'wallet-withdrawal-form') {
      event.preventDefault();
      submitWithdrawal(event.target);
    }
  });

  document.addEventListener('ducky:data-changed', () => {
    clearTimeout(refreshTimer);
    if (wallet || currentPage()) refreshTimer = setTimeout(() => refresh().catch(() => {}), 30);
  });

  document.addEventListener('ducky:session-changed', () => {
    refreshSerial++;
    wallet = null;
    topupSnapshot = null;
    D.closeModal('topup-dialog');
    D.closeModal('withdrawal-dialog');
    renderWallet();
    if (currentPage()) refresh().catch(() => {});
  });

  // A request left open across its deadline becomes a read-only expiry snapshot.
  // The API owns cleanup; expired pending requests never appear in normal history.
  setInterval(() => {
    if (topupSnapshot && isExpired(topupSnapshot) && document.getElementById('topup-dialog')?.open) renderTopupDetails();
    if (wallet && currentPage() && (wallet.topups || []).some(isExpired)) renderWallet();
  }, 30000);

  window.DuckyWallet = { openTopup, openWithdrawal, refresh };
  Promise.resolve(D.readyPromise).then(() => {
    updateQuickAmounts();
    if (currentPage()) return refresh();
    return null;
  }).catch(() => {});
})();
