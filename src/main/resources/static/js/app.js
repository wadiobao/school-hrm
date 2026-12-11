// Lấy JWT Access Token từ localStorage
function getAccessToken() {
    const directToken = localStorage.getItem('accessToken');
    if (directToken) return directToken;
    const user = getCurrentUser();
    return user ? user.accessToken : null;
}

// API helper function
async function fetchApi(url, options = {}) {
    try {
        const token = getAccessToken();
        const headers = {
            'Content-Type': 'application/json',
            ...options.headers
        };

        // Kích hoạt JwtAuthFilter bằng Authorization header
        if (token) {
            headers['Authorization'] = `Bearer ${token}`;
        }

        const response = await fetch(url, {
            ...options,
            headers
        });

        // Tự động điều hướng về login nếu token hết hạn / không hợp lệ
        if (response.status === 401 && window.location.pathname !== '/login') {
            localStorage.removeItem('currentUser');
            localStorage.removeItem('accessToken');
            window.location.href = '/login';
            return;
        }

        // Handle empty body responses (e.g. 204 or void success)
        const text = await response.text();
        const data = text ? JSON.parse(text) : {};

        if (!response.ok) {
            let errorMsg = data.message;
            // Nếu backend trả về lỗi validation theo từng trường trong data.data hoặc data.errors -> hiển thị rõ chi tiết
            if ((!errorMsg || errorMsg === 'Validation failed') && data.data && typeof data.data === 'object' && !Array.isArray(data.data)) {
                const fieldMsgs = Object.values(data.data).filter(v => typeof v === 'string' && v.trim().length > 0);
                if (fieldMsgs.length > 0) {
                    errorMsg = 'Dữ liệu không hợp lệ: ' + fieldMsgs.join('; ');
                }
            }
            if (!errorMsg && data.errors && typeof data.errors === 'object') {
                errorMsg = Object.values(data.errors).join('; ');
            }
            throw new Error(errorMsg || 'Thao tác không thành công');
        }

        return data;
    } catch (error) {
        console.error('API Error:', error);
        showAlert(error.message, 'danger');
        throw error;
    }
}

// ─── Context-Aware Alert & Popup Notification Engine ────────────────────────
const APP_ALERT_CONFIG = {
    maxGlobalAlerts: 3,
    maxPopupAlerts: 2,
    dedupeWindowMs: 1000,
    promoteOnCloseWindowMs: 900,
    autoHideMs: {
        success: 4500,
        info: 4500,
        warning: 6000,
        danger: 6500
    }
};

const activePopupStack = [];

/**
 * Tìm popup (Bootstrap Modal / Offcanvas) đang mở ở lớp trên cùng và chưa bắt đầu đóng.
 * @returns {HTMLElement|null}
 */
function getActivePopupElement() {
    for (let i = activePopupStack.length - 1; i >= 0; i--) {
        const el = activePopupStack[i];
        if (el && el.isConnected && el.dataset.closing !== 'true') {
            return el;
        }
    }
    // Fallback nếu modal/offcanvas được mở trước khi listener đăng ký
    const visiblePopups = Array.from(document.querySelectorAll('.modal.show, .offcanvas.show'))
        .filter(el => el.dataset.closing !== 'true');
    return visiblePopups.length > 0 ? visiblePopups[visiblePopups.length - 1] : null;
}

/**
 * Lấy hoặc tạo vùng chứa thông báo nổi cố định theo viewport (luôn gắn trực tiếp vào body).
 * @returns {HTMLElement}
 */
function getGlobalAlertHost() {
    let host = document.getElementById('alert-container');
    if (!host) {
        host = document.createElement('div');
        host.id = 'alert-container';
        document.body.appendChild(host);
    } else if (host.parentElement !== document.body) {
        // Đảm bảo không bị kẹt trong stacking context / overflow của main content
        document.body.appendChild(host);
    }
    host.classList.add('app-alert-stack');
    host.setAttribute('aria-live', 'polite');
    host.setAttribute('aria-atomic', 'true');
    return host;
}

/**
 * Lấy hoặc tạo vùng chứa thông báo gắn ngay trong popup (ngay dưới .modal-header / .offcanvas-header)
 * để không bị che khuất bởi modal và không bị xóa khi nội dung .modal-body bị ghi đè.
 * @param {HTMLElement} popupEl
 * @returns {HTMLElement}
 */
function getOrCreatePopupAlertHost(popupEl) {
    const contentRoot = popupEl.classList.contains('modal')
        ? (popupEl.querySelector('.modal-content') || popupEl)
        : popupEl;

    let host = contentRoot.querySelector(':scope > .popup-alert-host');
    if (host) return host;

    host = document.createElement('div');
    host.className = 'popup-alert-host';
    host.setAttribute('aria-live', 'polite');
    host.setAttribute('aria-atomic', 'true');

    const header = contentRoot.querySelector(':scope > .modal-header, :scope > .offcanvas-header');
    if (header && header.nextSibling) {
        contentRoot.insertBefore(host, header.nextSibling);
    } else if (header) {
        contentRoot.appendChild(host);
    } else {
        contentRoot.insertBefore(host, contentRoot.firstChild);
    }
    return host;
}

/**
 * Gắn timer tự đóng cho phần tử thông báo (tạm dừng khi rê chuột vào).
 * @param {HTMLElement} alertEl
 * @param {number} durationMs
 */
function scheduleAlertAutoDismiss(alertEl, durationMs) {
    if (alertEl._dismissTimer) {
        clearTimeout(alertEl._dismissTimer);
    }
    const startTimer = (ms) => {
        alertEl._dismissTimer = setTimeout(() => {
            if (!alertEl.isConnected) return;
            alertEl.classList.remove('show');
            setTimeout(() => alertEl.remove(), 180);
        }, ms);
    };

    alertEl._remainingMs = durationMs;
    alertEl._timerStartedAt = Date.now();
    startTimer(durationMs);

    if (!alertEl._hoverBound) {
        alertEl._hoverBound = true;
        alertEl.addEventListener('mouseenter', () => {
            if (alertEl._dismissTimer) {
                clearTimeout(alertEl._dismissTimer);
                alertEl._dismissTimer = null;
                const elapsed = Date.now() - (alertEl._timerStartedAt || Date.now());
                alertEl._remainingMs = Math.max(1200, (alertEl._remainingMs || durationMs) - elapsed);
            }
        });
        alertEl.addEventListener('mouseleave', () => {
            if (alertEl.isConnected && !alertEl._dismissTimer) {
                alertEl._timerStartedAt = Date.now();
                startTimer(alertEl._remainingMs || 2000);
            }
        });
    }
}

/**
 * Chuyển các thông báo vừa tạo trong popup sắp đóng lên popup bên dưới (nếu còn)
 * hoặc ra vùng thông báo nổi toàn cục để người dùng không bị mất thông báo thành công.
 * @param {HTMLElement} closingPopupEl
 */
function promoteRecentPopupAlerts(closingPopupEl) {
    const host = closingPopupEl.querySelector('.popup-alert-host');
    if (!host) return;

    const now = Date.now();
    const items = Array.from(host.querySelectorAll('.app-alert-item'));
    items.forEach(item => {
        const createdAt = Number(item.dataset.createdAt || 0);
        const ageMs = now - createdAt;
        if (ageMs <= APP_ALERT_CONFIG.promoteOnCloseWindowMs) {
            const msg = item.dataset.alertMessage || '';
            const type = item.dataset.alertType || 'info';
            if (item._dismissTimer) clearTimeout(item._dismissTimer);
            item.remove();
            if (msg) {
                showAlert(msg, type, { skipDedupe: true });
            }
        }
    });
}

/**
 * Hiển thị thông báo đúng ngữ cảnh:
 * - Nếu đang có popup (Modal / Offcanvas) mở: hiển thị ngay trong popup đó (sticky dưới header).
 * - Nếu không có popup mở (hoặc popup vừa gọi đóng): hiển thị nổi góc trên-phải viewport (z-index cao nhất).
 *
 * @param {string} message Nội dung thông báo
 * @param {'success'|'danger'|'warning'|'info'} [type='success'] Mức độ thông báo
 * @param {{ forceGlobal?: boolean, durationMs?: number, skipDedupe?: boolean }} [options]
 */
function showAlert(message, type = 'success', options = {}) {
    const cleanMessage = String(message ?? '').trim();
    if (!cleanMessage) return;

    const normalizedType = ['success', 'danger', 'warning', 'info'].includes(type) ? type : 'info';
    const activePopup = options.forceGlobal ? null : getActivePopupElement();
    const isInPopup = Boolean(activePopup);
    const host = isInPopup ? getOrCreatePopupAlertHost(activePopup) : getGlobalAlertHost();
    const maxItems = isInPopup ? APP_ALERT_CONFIG.maxPopupAlerts : APP_ALERT_CONFIG.maxGlobalAlerts;
    const durationMs = options.durationMs || APP_ALERT_CONFIG.autoHideMs[normalizedType] || 4500;
    const now = Date.now();

    // Tránh hiện trùng 2 thông báo giống hệt nhau trong cùng khoảng ngắn (VD: fetchApi + catch block)
    if (!options.skipDedupe) {
        const existing = Array.from(host.querySelectorAll('.app-alert-item')).find(el =>
            el.dataset.alertType === normalizedType &&
            el.dataset.alertMessage === cleanMessage &&
            (now - Number(el.dataset.createdAt || 0)) <= APP_ALERT_CONFIG.dedupeWindowMs
        );
        if (existing) {
            existing.dataset.createdAt = String(now);
            existing.classList.remove('app-alert-pulse');
            void existing.offsetWidth;
            existing.classList.add('app-alert-pulse');
            scheduleAlertAutoDismiss(existing, durationMs);
            if (isInPopup) {
                existing.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            }
            return;
        }
    }

    const iconMap = {
        success: 'bi-check-circle-fill',
        danger: 'bi-exclamation-triangle-fill',
        warning: 'bi-exclamation-circle-fill',
        info: 'bi-info-circle-fill'
    };
    const icon = iconMap[normalizedType] || 'bi-info-circle-fill';

    const alertEl = document.createElement('div');
    alertEl.className = `alert alert-${normalizedType} alert-dismissible fade show app-alert-item d-flex align-items-start mb-0`;
    alertEl.setAttribute('role', 'alert');
    alertEl.dataset.alertType = normalizedType;
    alertEl.dataset.alertMessage = cleanMessage;
    alertEl.dataset.createdAt = String(now);

    const iconEl = document.createElement('i');
    iconEl.className = `bi ${icon} me-2 fs-5 flex-shrink-0 app-alert-icon`;

    const bodyEl = document.createElement('div');
    bodyEl.className = 'app-alert-message flex-grow-1';
    bodyEl.textContent = cleanMessage;

    const closeBtn = document.createElement('button');
    closeBtn.type = 'button';
    closeBtn.className = 'btn-close ms-2 flex-shrink-0';
    closeBtn.setAttribute('aria-label', 'Đóng thông báo');
    closeBtn.addEventListener('click', () => {
        if (alertEl._dismissTimer) clearTimeout(alertEl._dismissTimer);
        alertEl.classList.remove('show');
        setTimeout(() => alertEl.remove(), 150);
    });

    alertEl.appendChild(iconEl);
    alertEl.appendChild(bodyEl);
    alertEl.appendChild(closeBtn);

    // Giới hạn số lượng thông báo hiển thị đồng thời
    const currentItems = host.querySelectorAll('.app-alert-item');
    if (currentItems.length >= maxItems) {
        const oldest = currentItems[0];
        if (oldest._dismissTimer) clearTimeout(oldest._dismissTimer);
        oldest.remove();
    }

    host.appendChild(alertEl);
    scheduleAlertAutoDismiss(alertEl, durationMs);

    // Nếu thông báo nằm trong popup đang cuộn xuống dưới, đảm bảo người dùng nhìn thấy ngay
    if (isInPopup) {
        requestAnimationFrame(() => {
            if (alertEl.isConnected) {
                alertEl.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            }
        });
    }
}

// Theo dõi vòng đời Bootstrap Modal & Offcanvas để định tuyến thông báo chính xác và xử lý xếp lớp popup
(function initPopupNotificationLifecycle() {
    const handlePopupShow = (event) => {
        const el = event.target;
        if (!el || (!el.classList.contains('modal') && !el.classList.contains('offcanvas'))) return;

        el.dataset.closing = 'false';

        // Xóa các thông báo cũ còn sót trong popup trước khi mở mới
        const oldHost = el.querySelector('.popup-alert-host');
        if (oldHost) {
            oldHost.querySelectorAll('.app-alert-item').forEach(item => {
                if (item._dismissTimer) clearTimeout(item._dismissTimer);
            });
            oldHost.innerHTML = '';
        }

        const existingIdx = activePopupStack.indexOf(el);
        if (existingIdx !== -1) activePopupStack.splice(existingIdx, 1);
        activePopupStack.push(el);

        // Nếu mở popup chồng lên popup khác (stacked modals), tự tăng z-index để popup mới luôn ở trên cùng
        if (el.classList.contains('modal') && activePopupStack.length > 1) {
            const modalLevel = activePopupStack.filter(p => p.classList.contains('modal')).length - 1;
            const targetModalZ = 1055 + modalLevel * 20;
            const targetBackdropZ = 1050 + modalLevel * 20;
            el.style.zIndex = String(targetModalZ);
            setTimeout(() => {
                const backdrops = document.querySelectorAll('.modal-backdrop');
                if (backdrops.length > 1) {
                    backdrops[backdrops.length - 1].style.zIndex = String(targetBackdropZ);
                }
            }, 0);
        }
    };

    const handlePopupHide = (event) => {
        const el = event.target;
        if (!el || (!el.classList.contains('modal') && !el.classList.contains('offcanvas'))) return;

        el.dataset.closing = 'true';
        const idx = activePopupStack.indexOf(el);
        if (idx !== -1) activePopupStack.splice(idx, 1);

        promoteRecentPopupAlerts(el);
    };

    const handlePopupHidden = (event) => {
        const el = event.target;
        if (!el || (!el.classList.contains('modal') && !el.classList.contains('offcanvas'))) return;

        delete el.dataset.closing;
        const idx = activePopupStack.indexOf(el);
        if (idx !== -1) activePopupStack.splice(idx, 1);

        const host = el.querySelector('.popup-alert-host');
        if (host) {
            host.querySelectorAll('.app-alert-item').forEach(item => {
                if (item._dismissTimer) clearTimeout(item._dismissTimer);
            });
            host.innerHTML = '';
        }
        el.style.removeProperty('z-index');
    };

    document.addEventListener('show.bs.modal', handlePopupShow);
    document.addEventListener('hide.bs.modal', handlePopupHide);
    document.addEventListener('hidden.bs.modal', handlePopupHidden);
    document.addEventListener('show.bs.offcanvas', handlePopupShow);
    document.addEventListener('hide.bs.offcanvas', handlePopupHide);
    document.addEventListener('hidden.bs.offcanvas', handlePopupHidden);
})();

// Format Date Utility (tránh lệch ngày do UTC khi parse YYYY-MM-DD bằng new Date)
function formatDate(dateStr) {
    if (!dateStr) return 'N/A';
    try {
        const s = String(dateStr).trim();
        const isoMatch = s.match(/^(\d{4})-(\d{2})-(\d{2})/);
        if (isoMatch) {
            return `${isoMatch[3]}/${isoMatch[2]}/${isoMatch[1]}`;
        }
        const d = new Date(s);
        if (isNaN(d.getTime())) return dateStr;
        return d.toLocaleDateString('vi-VN');
    } catch (e) {
        return dateStr;
    }
}

// Format Time Utility
function formatTime(timeStr) {
    if (!timeStr) return '--:--';
    return timeStr.substring(0, 5);
}

// Lấy ngày hiện tại theo múi giờ máy local (YYYY-MM-DD), tránh lệch ngày do UTC của toISOString()
function getLocalDateIso(date = new Date()) {
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
}

// Global modal helpers
function openModal(modalId) {
    const modalEl = document.getElementById(modalId);
    if (modalEl) {
        const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
        modal.show();
    }
}

function closeModal(modalId) {
    const modalEl = document.getElementById(modalId);
    if (modalEl) {
        modalEl.dataset.closing = 'true';
        const idx = activePopupStack.indexOf(modalEl);
        if (idx !== -1) activePopupStack.splice(idx, 1);
        promoteRecentPopupAlerts(modalEl);

        const modal = bootstrap.Modal.getInstance(modalEl);
        if (modal) modal.hide();
    }
}

// ─── Authentication & Session Helpers ───────────────────────────────────────
function getCurrentUser() {
    try {
        const raw = localStorage.getItem('currentUser');
        return raw ? JSON.parse(raw) : null;
    } catch (e) {
        return null;
    }
}

function checkAuth() {
    const user = getCurrentUser();
    // Nếu đang ở trang login thì không redirect
    if (window.location.pathname === '/login') {
        if (user) {
            window.location.href = '/';
        }
        return;
    }

    if (!user) {
        window.location.href = '/login';
        return;
    }

    // Render thông tin người dùng lên topbar
    const avatarEl = document.getElementById('topbar-avatar');
    const fullnameEl = document.getElementById('topbar-fullname');
    const roleEl = document.getElementById('topbar-role');

    if (fullnameEl && user.fullName) {
        fullnameEl.textContent = user.fullName;
    }
    if (roleEl && (user.roleName || user.roleCode)) {
        roleEl.textContent = `${user.roleName || user.roleCode} (${user.email || user.username})`;
    }
    if (avatarEl && user.fullName) {
        const names = user.fullName.trim().split(' ');
        const initials = names.length > 1
            ? (names[0][0] + names[names.length - 1][0]).toUpperCase()
            : user.fullName.substring(0, 2).toUpperCase();
        avatarEl.textContent = initials;
    }

    // Áp dụng phân quyền UI (Sidebar menus & Action buttons)
    applyRoleBasedUI(user);
}

// ─── Role-Based Access Control (RBAC) Helpers ──────────────────────────────
/**
 * Kiểm tra xem user hiện tại có thuộc danh sách roles cho phép hay không.
 * Tuân thủ theo permission.md: SUPER_ADMIN chỉ có quyền quản trị kỹ thuật & danh mục,
 * KHÔNG tự động có quyền sửa lương, chấm công, duyệt phép của nghiệp vụ.
 *
 * @param  {...string} allowedRoles - Danh sách RoleCode (ví dụ: 'HR_MANAGER', 'BOARD_OF_DIRECTORS')
 * @returns {boolean}
 */
function hasRole(...allowedRoles) {
    const user = getCurrentUser();
    if (!user || !user.roleCode) return false;
    return allowedRoles.includes(user.roleCode);
}

/**
 * Ẩn hoặc hiện các phần tử có thuộc tính `data-roles` trên toàn bộ trang:
 * - Nếu user có role khớp với danh sách data-roles: hiển thị.
 * - Nếu không có role phù hợp: ẩn khỏi DOM.
 */
function applyRoleBasedUI(user) {
    if (!user) return;
    const currentRole = user.roleCode || '';

    // 1. Áp dụng cho các phần tử có thuộc tính [data-roles]
    document.querySelectorAll('[data-roles]').forEach(el => {
        const rolesAttr = el.getAttribute('data-roles');
        if (!rolesAttr) return;

        const allowedList = rolesAttr.split(',').map(r => r.trim());
        if (allowedList.includes(currentRole)) {
            el.style.removeProperty('display');
            el.classList.remove('d-none');
        } else {
            el.style.setProperty('display', 'none', 'important');
            el.classList.add('d-none');
        }
    });

    // 1b. Hiển thị các mục điều hướng chỉ dành cho Hiệu trưởng (PRINCIPAL)
    const isPrincipalUser = Boolean(
        user.positionCode === 'PRINCIPAL'
        || (user.positionName && user.positionName.trim().toLowerCase().includes('hiệu trưởng') && !user.positionName.trim().toLowerCase().includes('phó'))
        || (user.roleCode === 'BOARD_OF_DIRECTORS' && (
            (user.username && user.username.toLowerCase() === 'principal')
            || (user.email && user.email.toLowerCase().startsWith('principal@'))
        ))
    );
    document.querySelectorAll('.principal-only-nav-item').forEach(el => {
        if (isPrincipalUser) {
            el.style.removeProperty('display');
            el.classList.remove('d-none');
        } else {
            el.style.setProperty('display', 'none', 'important');
            el.classList.add('d-none');
        }
    });

    // 2. Chặn truy cập trực tiếp nếu người dùng vào URL ngoài quyền hạn (theo ma trận permission.md)
    enforcePageAccess(currentRole);
}

/**
 * Kiểm tra quyền truy cập đường dẫn hiện tại của trang theo Ma trận quyền permission.md:
 * - /employees: SUPER_ADMIN (kỹ thuật), BOARD_OF_DIRECTORS (view), HR_MANAGER (CRUD), HEAD_OF_DEPARTMENT (unit)
 * - /departments, /positions: SUPER_ADMIN (danh mục), BOARD_OF_DIRECTORS (view), HR_MANAGER (CRUD), HEAD_OF_DEPARTMENT (dept)
 * - /payroll: BOARD_OF_DIRECTORS (approve/view), HR_MANAGER (quản lý/đề xuất), TEACHER & STAFF (view own)
 * - /teaching: BOARD_OF_DIRECTORS (view), HEAD_OF_DEPARTMENT (quản lý/duyệt), TEACHER (giảng dạy/nhật ký)
 * - /attendance, /leaves: Tất cả nhân viên đều có quyền truy cập (xem cá nhân hoặc quản lý)
 */
function enforcePageAccess(roleCode) {
    const path = window.location.pathname;

    const pagePermissions = {
        '/employees': ['SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT'],
        '/departments': ['SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT'],
        '/positions': ['SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS'],
        '/payroll': ['SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'TEACHER', 'STAFF'],
        '/teaching': ['SUPER_ADMIN', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT', 'TEACHER'],
        '/scheduling': ['SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT', 'TEACHER', 'STAFF']
    };

    for (const [route, roles] of Object.entries(pagePermissions)) {
        if (path === route || path.startsWith(route + '/')) {
            if (!roles.includes(roleCode)) {
                sessionStorage.setItem('pendingFlashAlert', JSON.stringify({
                    message: `Bạn không có quyền truy cập chức năng này (Vai trò: ${roleCode}).`,
                    type: 'warning'
                }));
                window.location.href = '/';
                break;
            }
        }
    }
}

function logout() {
    localStorage.removeItem('currentUser');
    localStorage.removeItem('accessToken');
    window.location.href = '/login';
}

// Tự động kiểm tra phiên đăng nhập và hiển thị flash alert (nếu có) khi trang tải xong
document.addEventListener('DOMContentLoaded', () => {
    checkAuth();

    try {
        const pendingRaw = sessionStorage.getItem('pendingFlashAlert');
        if (pendingRaw) {
            sessionStorage.removeItem('pendingFlashAlert');
            const pending = JSON.parse(pendingRaw);
            if (pending && pending.message) {
                showAlert(pending.message, pending.type || 'info', { forceGlobal: true });
            }
        }
    } catch (e) {
        sessionStorage.removeItem('pendingFlashAlert');
    }
});


