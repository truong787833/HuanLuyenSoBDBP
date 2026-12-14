(function () {
  "use strict";

  var LS_SOLDIERS = "bdbp_atgt_soldiers_v2";
  var LS_RECORDS = "bdbp_atgt_records_v2";
  var LS_CUSTOM_Q = "bdbp_atgt_questions_custom_v1";

  var DEFAULT_SOLDIERS = [
    {
      id: "s_1",
      fullName: "Trần Thanh Tuấn",
      rankUnit: "Đại úy / Đội Vũ trang / Đồn BP Cồn Cỏ",
      vehicleType: "Xe mô tô",
      licenseNo: "450182004512",
      username: "tuantt.ttkd",
      password: "12345"
    },
    {
      id: "s_2",
      fullName: "Nguyễn Văn Hùng",
      rankUnit: "Thiếu tá / Ban Chỉ huy / Đồn BP Cồn Cỏ",
      vehicleType: "Xe ô tô",
      licenseNo: "450151009821",
      username: "hungnv.ttkd",
      password: "12345"
    },
    {
      id: "s_3",
      fullName: "Lê Minh Đức",
      rankUnit: "Trung úy / Đội Trinh sát / Đồn BP Cồn Cỏ",
      vehicleType: "Xe mô tô",
      licenseNo: "450203001189",
      username: "duclm.ttkd",
      password: "12345"
    },
    {
      id: "s_4",
      fullName: "Phạm Quốc Bảo",
      rankUnit: "Thượng úy / Đội Vận động quần chúng / Đồn BP Cồn Cỏ",
      vehicleType: "Xe ô tô",
      licenseNo: "450174006632",
      username: "baopq.ttkd",
      password: "12345"
    }
  ];

  function buildDefaultRecords() {
    var now = new Date();
    var m = now.getMonth() + 1;
    var y = now.getFullYear();
    var dd = function (day) {
      return String(day).padStart(2, "0") + "/" + String(m).padStart(2, "0") + "/" + y;
    };
    return [
      {
        id: "rec_1",
        soldierId: "s_2",
        vehicleType: "Xe ô tô",
        month: m,
        year: y,
        testDate: dd(5),
        method: "Tuyến hình chữ chi",
        theoryScore: "38/40",
        practiceResult: "Đạt",
        note: "Ghép xe hàng ngang, chữ chi đúng quy trình"
      },
      {
        id: "rec_2",
        soldierId: "s_1",
        vehicleType: "Xe mô tô",
        month: m,
        year: y,
        testDate: dd(6),
        method: "Hình số 8 hạng A1",
        theoryScore: "24/25",
        practiceResult: "Đạt",
        note: "Không chạm vạch, giữ thăng bằng tốt"
      },
      {
        id: "rec_3",
        soldierId: "s_1",
        vehicleType: "Xe mô tô",
        month: Math.max(1, m - 1),
        year: y,
        testDate: "15/" + String(Math.max(1, m - 1)).padStart(2, "0") + "/" + y,
        method: "Hình số 8 hạng A1",
        theoryScore: "23/25",
        practiceResult: "Đạt",
        note: "Đạt chỉ tiêu năm"
      }
    ];
  }

  var DOCS_LIST = [
    {
      tag: "Chỉ thị 23-CT/TW",
      title: "Tăng cường sự lãnh đạo của Đảng đối với công tác bảo đảm TTATGT",
      body: "Xác định bảo đảm trật tự, an toàn giao thông là nhiệm vụ thường xuyên; siết chặt kỷ luật, kỷ cương; mỗi cán bộ, đảng viên phải gương mẫu chấp hành nghiêm quy định 'Đã uống rượu, bia — không lái xe'."
    },
    {
      tag: "Chỉ thị 79/CT-BQP",
      title: "Nâng cao chất lượng quản lý, sử dụng phương tiện cá nhân trong Quân đội",
      body: "Quản lý chặt chẽ hồ sơ phương tiện, GPLX của quân nhân; tổ chức kiểm tra định kỳ kiến thức pháp luật và kỹ năng điều khiển phương tiện ít nhất 2 lần/năm."
    },
    {
      tag: "Kế hoạch 818/KH-BĐBP & 121/KH-BCĐ",
      title: "Triển khai công tác bảo đảm ATGT trong Bộ đội Biên phòng",
      body: "Tổ chức ôn luyện, thi thử bộ đề 600 câu, thực hành sa hình chuẩn hóa tại đơn vị; gắn trách nhiệm người chỉ huy với công tác phòng ngừa tai nạn giao thông khi cơ động và nghỉ phép."
    },
    {
      tag: "Văn hóa giao thông",
      title: "5 Tiêu chí Văn hóa giao thông của quân nhân BĐBP",
      body: "1. Tuyệt đối không có nồng độ cồn khi lái xe.\n2. Đội mũ bảo hiểm đạt chuẩn, cài quai đúng quy cách; thắt dây đai an toàn trên ô tô.\n3. Đi đúng phần đường, làn đường, đúng tốc độ quy định.\n4. Nhường đường, ứng xử văn minh, giúp đỡ người gặp nạn.\n5. Chủ động kiểm tra kỹ thuật xe trước mọi hành trình."
    },
    {
      tag: "Kỹ năng lái xe an toàn",
      title: "Xử lý đường trơn trượt, đèo dốc & nơi đông người",
      body: "• Đường trơn trượt: Giảm tốc từ xa, tăng khoảng cách an toàn, không phanh gấp/đánh lái gắt.\n• Đèo dốc quanh co: Về số thấp tận dụng phanh động cơ, tuyệt đối không về mo (N) thả trôi dốc.\n• Khu đông người & nút giao: Giảm tốc dưới mức quy định, quan sát điểm mù, bật xi-nhan sớm trước khi chuyển hướng."
    },
    {
      tag: "Các lỗi hay vi phạm",
      title: "Nhắc nhở phòng tránh lỗi phổ biến",
      body: "• Chạy quá tốc độ tại khu vực chuyển tiếp vào khu dân cư.\n• Chuyển làn/rẽ không bật tín hiệu báo trước hoặc không quan sát gương.\n• Dùng đèn chiếu xa (pha) khi gặp xe ngược chiều vào ban đêm.\n• Quên mang theo GPLX, đăng ký xe, bảo hiểm TNDS bắt buộc (hoặc chưa tích hợp VNeID)."
    }
  ];

  function esc(s) {
    return String(s == null ? "" : s).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;" }[c];
    });
  }

  function stripVietnamese(str) {
    return String(str || "")
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .replace(/đ/g, "d")
      .replace(/Đ/g, "D");
  }

  function generateTtkdUsername(fullName) {
    var clean = stripVietnamese(fullName)
      .toLowerCase()
      .replace(/[^a-z\s]/g, " ")
      .trim()
      .replace(/\s+/g, " ");
    if (!clean) return "";
    var parts = clean.split(" ");
    if (parts.length === 1) return parts[0] + ".ttkd";
    var firstName = parts[parts.length - 1];
    var initials = parts.slice(0, parts.length - 1).map(function (p) { return p.charAt(0); }).join("");
    return firstName + initials + ".ttkd";
  }

  function copyText(text, toastMsg) {
    if (!text) return;
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(function () {
        showToast(toastMsg || ("Đã sao chép: " + text));
      }).catch(function () { fallbackCopy(text, toastMsg); });
    } else {
      fallbackCopy(text, toastMsg);
    }
  }

  function fallbackCopy(text, toastMsg) {
    var ta = document.createElement("textarea");
    ta.value = text;
    ta.style.position = "fixed";
    ta.style.opacity = "0";
    document.body.appendChild(ta);
    ta.select();
    try { document.execCommand("copy"); } catch (_e) {}
    ta.remove();
    showToast(toastMsg || ("Đã sao chép: " + text));
  }

  function showToast(msg) {
    var el = document.getElementById("atgtToast");
    if (!el) return;
    el.textContent = msg;
    el.classList.add("show");
    clearTimeout(window._atgtToastTimer);
    window._atgtToastTimer = setTimeout(function () { el.classList.remove("show"); }, 2400);
  }

  function loadJsonLS(key, fallbackFn) {
    try {
      var raw = localStorage.getItem(key);
      if (raw) {
        var parsed = JSON.parse(raw);
        if (Array.isArray(parsed)) return parsed;
      }
    } catch (_e) {}
    var def = fallbackFn();
    try { localStorage.setItem(key, JSON.stringify(def)); } catch (_e2) {}
    return def;
  }

  function saveJsonLS(key, arr) {
    try { localStorage.setItem(key, JSON.stringify(arr)); } catch (_e) {}
  }

  // ==================== STATE ====================
  var state = {
    activeTab: "tab1",
    questions: [],
    soldiers: loadJsonLS(LS_SOLDIERS, function () { return []; }),
    records: loadJsonLS(LS_RECORDS, function () { return []; }),
    exam: null, // { mode: 'study'|'moto'|'oto', items: [], currentIdx: 0, answers: {}, submitted: false, remainingSec: 900, timerId: null, passMin: 21, soldierId: '', candidateName: '' }
    examCandidateId: "",
    activeDiagram: "a1_8",
    diagramZoom: 1,
    practiceSoldierId: "",
    practiceTimer: { sec: 300, running: false, timerId: null },
    filterMonth: new Date().getMonth() + 1,
    filterYear: new Date().getFullYear(),
    editingSoldierId: null,
    presIdx: 0
  };

  function getSoldierYearCount(soldierId, year) {
    return state.records.filter(function (r) {
      return r.soldierId === soldierId && Number(r.year) === Number(year);
    }).length;
  }

  function renderKpiStrip() {
    var el = document.getElementById("atgtKpiStrip");
    if (!el) return;
    var curYear = new Date().getFullYear();
    var curMonth = new Date().getMonth() + 1;
    var okCount = state.soldiers.filter(function (s) {
      return getSoldierYearCount(s.id, curYear) >= 2;
    }).length;
    var monthCount = state.records.filter(function (r) {
      return Number(r.month) === curMonth && Number(r.year) === curYear;
    }).length;

    el.innerHTML =
      '<div class="atgt-kpi"><span class="atgt-kpi-lbl">Quân nhân</span><span class="atgt-kpi-val">' + state.soldiers.length + '</span></div>' +
      '<div class="atgt-kpi"><span class="atgt-kpi-lbl">Đạt chỉ tiêu ' + curYear + '</span><span class="atgt-kpi-val">' + okCount + '/' + state.soldiers.length + '</span></div>' +
      '<div class="atgt-kpi"><span class="atgt-kpi-lbl">Lượt chấm T' + curMonth + '</span><span class="atgt-kpi-val" style="color:var(--gold);">' + monthCount + '</span></div>' +
      '<div class="atgt-kpi"><span class="atgt-kpi-lbl">Ngân hàng câu</span><span class="atgt-kpi-val" style="color:var(--blue);">' + state.questions.length + '</span></div>';
  }

  // ==================== SVG BIỂN BÁO ====================
  function renderSignSvg(signType) {
    if (!signType) return "";
    if (signType === "P.102") {
      return '<svg class="q-sign-svg" viewBox="0 0 100 100" aria-label="Biển P.102">' +
        '<circle cx="50" cy="50" r="44" fill="#D32F2F" stroke="#FFFFFF" stroke-width="3"/>' +
        '<rect x="18" y="42" width="64" height="16" rx="3" fill="#FFFFFF"/></svg>';
    }
    if (signType === "P.130") {
      return '<svg class="q-sign-svg" viewBox="0 0 100 100" aria-label="Biển P.130">' +
        '<circle cx="50" cy="50" r="44" fill="#1565C0" stroke="#D32F2F" stroke-width="10"/>' +
        '<line x1="22" y1="22" x2="78" y2="78" stroke="#D32F2F" stroke-width="9"/>' +
        '<line x1="78" y1="22" x2="22" y2="78" stroke="#D32F2F" stroke-width="9"/></svg>';
    }
    if (signType === "W.208") {
      return '<svg class="q-sign-svg" viewBox="0 0 100 100" aria-label="Biển W.208">' +
        '<polygon points="50,88 10,16 90,16" fill="#FBC02D" stroke="#D32F2F" stroke-width="9" stroke-linejoin="round"/></svg>';
    }
    if (signType === "P.127") {
      return '<svg class="q-sign-svg" viewBox="0 0 100 100" aria-label="Biển P.127">' +
        '<circle cx="50" cy="50" r="44" fill="#FFFFFF" stroke="#D32F2F" stroke-width="10"/>' +
        '<text x="50" y="61" text-anchor="middle" font-size="34" font-weight="900" fill="#111111" font-family="sans-serif">50</text></svg>';
    }
    if (signType === "R.301d") {
      return '<svg class="q-sign-svg" viewBox="0 0 100 100" aria-label="Biển R.301d">' +
        '<circle cx="50" cy="50" r="44" fill="#1565C0" stroke="#FFFFFF" stroke-width="3"/>' +
        '<path d="M26 52 H60 L48 38 L56 31 L78 55 L56 79 L48 72 L60 58 H26 Z" fill="#FFFFFF"/></svg>';
    }
    return "";
  }

  // ==================== SVG SA HÌNH SẮC NÉT ====================
  var DIAGRAMS = {
    a1_8: {
      title: "Xe mô tô — Hình số 8 hạng A1",
      specs: "R1 = 3,0 m • Ro = 2,3 m • OO' = 5,7 m • Tâm vòng tròn → cung uốn = 5,3 m • Lối vào a = 0,7 m • Lối ra b = 0,9 m",
      notes: "Vào cửa a → ôm nửa trên vòng O → vòng trọn vòng O' → quay lại nửa dưới vòng O → thoát ra cửa b, không chạm vạch, không chống chân.",
      svg: '<svg viewBox="0 0 760 440" class="sahinh-svg" role="img" aria-label="Sơ đồ sa hình số 8 hạng A1">' +
        '<defs><marker id="arrG" viewBox="0 0 10 10" refX="7" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse"><path d="M 0 1 L 10 5 L 0 9 z" fill="#34D399"/></marker></defs>' +
        '<rect x="10" y="10" width="740" height="420" rx="18" fill="#101E17" stroke="#2D4A3A" stroke-width="2"/>' +
        '<g stroke="rgba(255,255,255,0.06)" stroke-width="1"><path d="M10 110 H750 M10 220 H750 M10 330 H750 M190 10 V430 M380.5 10 V430 M570 10 V430"/></g>' +
        '<path d="M 46 178 H 129.9 A 132 132 0 0 1 326 108.7 A 101.2 101.2 0 0 0 435 108.7 A 132 132 0 1 1 435 331.3 A 101.2 101.2 0 0 0 326 331.3 A 132 132 0 0 1 133.2 271 H 46" fill="rgba(251,192,45,0.07)" stroke="#FBC02D" stroke-width="4" stroke-linejoin="round"/>' +
        '<path d="M 46 209 H 123.5 A 132 132 0 0 1 123.5 231 H 46" fill="#101E17" stroke="#FBC02D" stroke-width="3.5" stroke-linejoin="round"/>' +
        '<circle cx="255" cy="220" r="101.2" fill="#101E17" stroke="#10B981" stroke-width="3.5" stroke-dasharray="10 6"/>' +
        '<circle cx="506" cy="220" r="101.2" fill="#101E17" stroke="#10B981" stroke-width="3.5" stroke-dasharray="10 6"/>' +
        '<path d="M 66 193.5 H 141 A 116.6 116.6 0 0 1 361 171 L 400 269 A 116.6 116.6 0 1 0 400 171 L 361 269 A 116.6 116.6 0 0 1 142 251 H 64" fill="none" stroke="#34D399" stroke-width="2.5" stroke-dasharray="6 5" marker-end="url(#arrG)"/>' +
        '<rect x="26" y="142" width="96" height="26" rx="5" fill="#183628" stroke="#10B981" stroke-width="2"/>' +
        '<text x="74" y="159" fill="#F2F7F4" font-size="11.5" font-weight="800" text-anchor="middle">VÀO (a = 0,7m)</text>' +
        '<rect x="26" y="280" width="96" height="26" rx="5" fill="#2F2312" stroke="#FBC02D" stroke-width="2"/>' +
        '<text x="74" y="297" fill="#FBC02D" font-size="11.5" font-weight="800" text-anchor="middle">RA (b = 0,9m)</text>' +
        '<circle cx="255" cy="220" r="5" fill="#EF4444"/><text x="242" y="242" fill="#F87171" font-size="14" font-weight="900">O</text>' +
        '<circle cx="506" cy="220" r="5" fill="#EF4444"/><text x="513" y="242" fill="#F87171" font-size="14" font-weight="900">O\'</text>' +
        '<line x1="255" y1="220" x2="506" y2="220" stroke="#F87171" stroke-width="2" stroke-dasharray="6 4"/>' +
        '<rect x="330.5" y="209" width="100" height="22" rx="6" fill="#0B130F"/><text x="380.5" y="224" fill="#FCA5A5" font-size="12.5" font-weight="800" text-anchor="middle">OO\' = 5,7 m</text>' +
        '<line x1="255" y1="220" x2="255" y2="88" stroke="#FBC02D" stroke-width="2"/>' +
        '<text x="263" y="108" fill="#FBC02D" font-size="12.5" font-weight="800">R1 = 3,0 m</text>' +
        '<line x1="506" y1="220" x2="577" y2="149" stroke="#10B981" stroke-width="2"/>' +
        '<text x="536" y="142" fill="#34D399" font-size="12.5" font-weight="800">Ro = 2,3 m</text>' +
        '<circle cx="380.5" cy="23.5" r="4" fill="#60A5FA"/>' +
        '<line x1="255" y1="220" x2="380.5" y2="23.5" stroke="#60A5FA" stroke-width="1.8" stroke-dasharray="5 4"/>' +
        '<text x="392" y="34" fill="#93C5FD" font-size="12" font-weight="800">Tâm cung uốn: 5,3 m</text>' +
        '<g class="sim-vehicle-host"></g>' +
        '</svg>'
    },
    oto_zig: {
      title: "Xe ô tô — Bài 1: Tuyến hình chữ chi",
      specs: "Kích thước chuẩn: Rộng 1,5a × Dài 1,5b • Thời gian tối đa: 05 phút",
      notes: "Vào khoang 1 tăng số 2, đến khoang 3 giảm về số 1, dừng cân đối trong nhà xe rồi lùi về vị trí cũ, rẽ trái ra ngoài.",
      svg: '<svg viewBox="0 0 760 400" class="sahinh-svg" role="img" aria-label="Tuyến hình chữ chi">' +
        '<rect x="10" y="10" width="740" height="380" rx="18" fill="#101E17" stroke="#2D4A3A" stroke-width="2"/>' +
        '<polyline points="70,310 210,310 210,120 430,120 430,290 640,290 640,120" fill="none" stroke="#1A3225" stroke-width="76" stroke-linejoin="miter"/>' +
        '<polyline points="70,310 210,310 210,120 430,120 430,290 640,290 640,120" fill="none" stroke="#FBC02D" stroke-width="3.5" stroke-dasharray="12 8"/>' +
        '<rect x="594" y="74" width="92" height="72" rx="6" fill="rgba(16,185,129,0.22)" stroke="#10B981" stroke-width="3"/>' +
        '<text x="640" y="114" fill="#34D399" font-size="13.5" font-weight="800" text-anchor="middle">NHÀ XE</text>' +
        '<circle cx="172" cy="272" r="5" fill="#EF4444"/><circle cx="248" cy="158" r="5" fill="#EF4444"/>' +
        '<circle cx="392" cy="158" r="5" fill="#EF4444"/><circle cx="468" cy="252" r="5" fill="#EF4444"/>' +
        '<text x="120" y="362" fill="#FBC02D" font-size="13" font-weight="700">Khoang 1 (Tăng số 2)</text>' +
        '<text x="320" y="72" fill="#F2F7F4" font-size="13" font-weight="800" text-anchor="middle">Rộng 1,5a • Dài 1,5b • Cọc tiêu đỏ</text>' +
        '<text x="490" y="356" fill="#FCA5A5" font-size="13" font-weight="700">Khoang 3 (Về số 1) → Lùi về → Rẽ trái ra</text>' +
        '<g class="sim-vehicle-host"></g>' +
        '</svg>'
    },
    oto_doc: {
      title: "Xe ô tô — Bài 2: Ghép xe hàng dọc",
      specs: "Chuồng: Rộng 1,5a × Dài 1,5b • Tiến lần 2 đỗ cân đối • Tối đa: 05 phút",
      notes: "Tiến qua cửa chuồng, căn gương/vạch chuẩn rồi lùi thẳng vào chuồng; tiến lần 2 đỗ cân đối trong vạch giới hạn.",
      svg: '<svg viewBox="0 0 760 400" class="sahinh-svg" role="img" aria-label="Ghép xe hàng dọc">' +
        '<rect x="10" y="10" width="740" height="380" rx="18" fill="#101E17" stroke="#2D4A3A" stroke-width="2"/>' +
        '<rect x="60" y="70" width="640" height="90" fill="#1A3225" stroke="#2D4A3A" stroke-width="2"/>' +
        '<rect x="305" y="160" width="150" height="190" fill="#16291F" stroke="#FBC02D" stroke-width="4"/>' +
        '<rect x="335" y="188" width="90" height="135" rx="10" fill="rgba(16,185,129,0.3)" stroke="#10B981" stroke-width="2.5"/>' +
        '<text x="380" y="255" fill="#F2F7F4" font-size="14" font-weight="900" text-anchor="middle">XE ĐỖ</text>' +
        '<text x="380" y="274" fill="#34D399" font-size="12" font-weight="700" text-anchor="middle">Cân đối</text>' +
        '<path d="M120 115 H480 Q520 115 480 140 L380 205" fill="none" stroke="#60A5FA" stroke-width="3.5" stroke-dasharray="10 6"/>' +
        '<text x="220" y="103" fill="#93C5FD" font-size="13" font-weight="700">Tiến qua cửa chuồng → Lùi vào</text>' +
        '<text x="520" y="252" fill="#FBC02D" font-size="13.5" font-weight="800">Rộng 1,5a</text>' +
        '<text x="520" y="276" fill="#FBC02D" font-size="13.5" font-weight="800">Dài 1,5b</text>' +
        '<g class="sim-vehicle-host"></g>' +
        '</svg>'
    },
    oto_ngang: {
      title: "Xe ô tô — Bài 3: Ghép xe hàng ngang",
      specs: "Chuồng: Rộng 2,9 m × Dài 6,0 m • Khoảng trống: 7,0 m • Tối đa 2 tiến, 2 lùi • Tối đa: 05 phút",
      notes: "Chỉ được thực hiện tối đa 2 lần tiến và 2 lần lùi để đưa xe vào sát lề phải trong chuồng.",
      svg: '<svg viewBox="0 0 760 400" class="sahinh-svg" role="img" aria-label="Ghép xe hàng ngang">' +
        '<rect x="10" y="10" width="740" height="380" rx="18" fill="#101E17" stroke="#2D4A3A" stroke-width="2"/>' +
        '<rect x="60" y="80" width="640" height="145" fill="#1A3225" stroke="#2D4A3A" stroke-width="2"/>' +
        '<rect x="245" y="225" width="270" height="110" fill="#16291F" stroke="#FBC02D" stroke-width="4"/>' +
        '<rect x="275" y="245" width="210" height="72" rx="10" fill="rgba(16,185,129,0.3)" stroke="#10B981" stroke-width="2.5"/>' +
        '<text x="380" y="286" fill="#F2F7F4" font-size="14" font-weight="900" text-anchor="middle">ĐỖ SONG SONG (2,9 m × 6,0 m)</text>' +
        '<line x1="60" y1="150" x2="245" y2="150" stroke="#93C5FD" stroke-width="2.5" stroke-dasharray="6 4"/>' +
        '<text x="152" y="138" fill="#93C5FD" font-size="13" font-weight="800" text-anchor="middle">Khoảng trống 7,0 m</text>' +
        '<text x="380" y="55" fill="#FBC02D" font-size="13.5" font-weight="700" text-anchor="middle">Cho phép tối đa 2 lần tiến, 2 lần lùi • Tối đa 5 phút</text>' +
        '<g class="sim-vehicle-host"></g>' +
        '</svg>'
    },
    oto_vet: {
      title: "Xe ô tô — Bài 4: Qua vệt bánh xe",
      specs: "Chiều dài: 5,0 m • Chiều rộng hàng đinh: 0,48 m",
      notes: "Căn bánh xe bên phải đi lọt qua giữa hàng đinh (0,48 m), giữ tay lái thẳng, không đè vạch, không chạm đinh.",
      svg: '<svg viewBox="0 0 760 400" class="sahinh-svg" role="img" aria-label="Qua vệt bánh xe">' +
        '<rect x="10" y="10" width="740" height="380" rx="18" fill="#101E17" stroke="#2D4A3A" stroke-width="2"/>' +
        '<rect x="80" y="95" width="600" height="210" fill="#1A3225" stroke="#2D4A3A" stroke-width="2"/>' +
        '<rect x="210" y="205" width="340" height="62" fill="#14241B" stroke="#FBC02D" stroke-width="4"/>' +
        '<line x1="210" y1="236" x2="550" y2="236" stroke="#EF4444" stroke-width="3" stroke-dasharray="10 8"/>' +
        '<text x="380" y="185" fill="#FBC02D" font-size="14" font-weight="800" text-anchor="middle">Độ dài vệt: 5,0 m • Rộng hàng đinh: 0,48 m</text>' +
        '<text x="380" y="340" fill="#FCA5A5" font-size="13.5" font-weight="700" text-anchor="middle">Căn bánh phải đi lọt giữa hai mép hàng đinh — không đè vạch, không chạm đinh</text>' +
        '<g class="sim-vehicle-host"></g>' +
        '</svg>'
    }
  };

  // ==================== MÔ PHỎNG CHUYỂN ĐỘNG SA HÌNH ====================
  function buildMotoFigure8Points() {
    var pts = [
      { x: 64, y: 193.5, label: "Bước 1/4: Vào cửa a (0,7m)" },
      { x: 141, y: 193.5, label: "Bước 1/4: Tiến vào vòng số 8" }
    ];
    var r = 116.6;
    // Nửa trên vòng tròn trái O(255,220): từ 193° -> 335°
    for (var a = 193; a <= 335; a += 10) {
      var rad = a * Math.PI / 180;
      pts.push({ x: 255 + r * Math.cos(rad), y: 220 + r * Math.sin(rad), label: "Bước 2/4: Ôm cua vòng tròn O (không chạm vạch)" });
    }
    // Giao điểm giữa 2 vòng tròn tại (380.5, 220) để chuyển tiếp mượt
    pts.push({ x: 380.5, y: 220, label: "Bước 2/4: Chuyển hướng qua tâm giao nhau" });
    // Trọn vòng tròn phải O'(506,220) ngược chiều kim đồng hồ: 155° -> -155°
    for (var b = 155; b >= -155; b -= 10) {
      var rad2 = b * Math.PI / 180;
      pts.push({ x: 506 + r * Math.cos(rad2), y: 220 + r * Math.sin(rad2), label: "Bước 3/4: Vòng qua tâm O' tạo hình số 8" });
    }
    // Quay lại giao điểm (380.5, 220) sang nửa dưới vòng tròn trái O
    pts.push({ x: 380.5, y: 220, label: "Bước 3/4: Trở về vòng tròn O" });
    for (var c = 25; c <= 165; c += 10) {
      var rad3 = c * Math.PI / 180;
      pts.push({ x: 255 + r * Math.cos(rad3), y: 220 + r * Math.sin(rad3), label: "Bước 4/4: Hoàn thành vòng số 8, hướng về cửa ra" });
    }
    pts.push({ x: 142, y: 251, label: "Bước 4/4: Thoát ra cửa b (0,9m)" });
    pts.push({ x: 58, y: 251, label: "✓ Hoàn thành bài thi Hình số 8 — Đã dừng đúng vị trí!" });
    return pts;
  }

  var SIM_SCRIPTS = {
    a1_8: { type: "moto", durationMs: 11000, pts: buildMotoFigure8Points() },
    oto_zig: {
      type: "oto", durationMs: 12500,
      pts: [
        { x: 95, y: 310, label: "Bước 1/5: Vào Khoang 1 — Tăng lên số 2" },
        { x: 210, y: 310, label: "Bước 1/5: Vào Khoang 1 — Tăng lên số 2" },
        { x: 210, y: 120, label: "Bước 2/5: Qua Khoang 2 tiến lên Khoang 3" },
        { x: 430, y: 120, label: "Bước 3/5: Đến Khoang 3 — Giảm về số 1" },
        { x: 430, y: 290, label: "Bước 3/5: Vào cua tiến về cửa Nhà xe" },
        { x: 640, y: 290, label: "Bước 4/5: Tiến thẳng vào Nhà xe" },
        { x: 640, y: 110, label: "Bước 4/5: Dừng cân đối trong Nhà xe" },
        { x: 640, y: 110, angle: -90, dwell: 160, label: "Bước 4/5: Dừng cân đối trong Nhà xe (giữ phanh)" },
        { x: 640, y: 290, reverse: true, label: "Bước 5/5: Cài số lùi — Lùi về vị trí cũ" },
        { x: 460, y: 290, label: "✓ Hoàn thành: Rẽ trái ra ngoài — Đã dừng đúng vị trí!" }
      ]
    },
    oto_doc: {
      type: "oto", durationMs: 10500,
      pts: [
        { x: 100, y: 115, label: "Bước 1/4: Tiến thẳng qua cửa chuồng" },
        { x: 490, y: 115, label: "Bước 1/4: Dừng căn gương ngang vạch chuẩn" },
        { x: 440, y: 155, reverse: true, label: "Bước 2/4: Đánh hết lái lùi vào cửa chuồng" },
        { x: 380, y: 255, reverse: true, label: "Bước 2/4: Lùi thẳng vào chuồng" },
        { x: 380, y: 205, label: "Bước 3/4: Tiến nhẹ chỉnh thẳng xe (lần 2)" },
        { x: 380, y: 255, reverse: true, label: "✓ Hoàn thành: Đỗ cân đối giữa chuồng — Đã dừng đúng vị trí!" }
      ]
    },
    oto_ngang: {
      type: "oto", durationMs: 11000,
      pts: [
        { x: 100, y: 148, label: "Bước 1/4: Tiến song song ngang xe trước (khoảng trống 7m)" },
        { x: 530, y: 148, label: "Bước 1/4: Dừng ngang vị trí chuẩn bị lùi" },
        { x: 435, y: 281, reverse: true, label: "Bước 2/4: Lùi chéo 45° đưa đuôi vào chuồng (lần lùi 1)" },
        { x: 455, y: 281, label: "Bước 3/4: Tiến lên chỉnh thẳng thân xe (lần tiến 2)" },
        { x: 380, y: 281, reverse: true, label: "✓ Hoàn thành: Đỗ song song sát lề phải — Đã dừng đúng vị trí!" }
      ]
    },
    oto_vet: {
      type: "oto", durationMs: 7500,
      pts: [
        { x: 105, y: 222, label: "Bước 1/3: Căn thẳng lái hướng vào vệt bánh xe" },
        { x: 220, y: 222, label: "Bước 2/3: Căn bánh phải lọt giữa hàng đinh (0,48m)" },
        { x: 540, y: 222, label: "Bước 2/3: Giữ đều tay lái, không đè vạch/chạm đinh" },
        { x: 645, y: 222, label: "✓ Hoàn thành: Thoát khỏi vệt bánh xe — Đã dừng đúng vị trí!" }
      ]
    }
  };

  function getVehicleGraphic(vType, isReverse) {
    if (vType === "moto") {
      return '<g>' +
        '<rect x="-18" y="-7" width="36" height="14" rx="6" fill="#10B981" stroke="#FFFFFF" stroke-width="1.8"/>' +
        '<rect x="6" y="-11" width="5" height="22" rx="2" fill="#FBC02D"/>' +
        '<circle cx="15" cy="0" r="3.5" fill="#FEF08A"/>' +
        '<circle cx="0" cy="0" r="5" fill="#052014" stroke="#FFFFFF" stroke-width="1.5"/>' +
        '</g>';
    }
    var tailCol = isReverse ? "#FFFFFF" : "#EF4444";
    return '<g>' +
      '<rect x="-28" y="-15" width="56" height="30" rx="7" fill="#38BDF8" stroke="#FFFFFF" stroke-width="2"/>' +
      '<rect x="6" y="-11" width="12" height="22" rx="3" fill="#0F172A"/>' +
      '<rect x="-18" y="-11" width="14" height="22" rx="2" fill="#0284C7"/>' +
      '<circle cx="26" cy="-10" r="2.6" fill="#FEF08A"/><circle cx="26" cy="10" r="2.6" fill="#FEF08A"/>' +
      '<circle cx="-26" cy="-10" r="2.8" fill="' + tailCol + '"/><circle cx="-26" cy="10" r="2.8" fill="' + tailCol + '"/>' +
      '</g>';
  }

  var simRafId = null;
  var simState = { running: true, progress: 0, lastTs: 0 };

  function sampleScriptAt(script, t) {
    var pts = script.pts;
    var segs = [];
    var total = 0;
    for (var i = 0; i < pts.length - 1; i++) {
      var d = Math.hypot(pts[i + 1].x - pts[i].x, pts[i + 1].y - pts[i].y);
      var w = pts[i + 1].dwell ? pts[i + 1].dwell : Math.max(d, 1);
      segs.push(w);
      total += w;
    }
    var clampedT = Math.max(0, Math.min(1, t));
    var target = clampedT * total;
    var acc = 0;
    var lastAng = 0;
    for (var j = 0; j < segs.length; j++) {
      var p1 = pts[j], p2 = pts[j + 1];
      var dist = Math.hypot(p2.x - p1.x, p2.y - p1.y);
      var segAng = dist >= 0.01 ? (Math.atan2(p2.y - p1.y, p2.x - p1.x) * 180 / Math.PI + (p2.reverse ? 180 : 0)) : (p2.angle !== undefined ? p2.angle : lastAng);
      if (acc + segs[j] >= target || j === segs.length - 1) {
        var lt = segs[j] > 0 ? Math.min(1, (target - acc) / segs[j]) : 1;
        var x = p1.x + (p2.x - p1.x) * lt;
        var y = p1.y + (p2.y - p1.y) * lt;
        return { x: x, y: y, angle: segAng, reverse: Boolean(p2.reverse), label: p2.label || "" };
      }
      lastAng = segAng;
      acc += segs[j];
    }
    return { x: pts[0].x, y: pts[0].y, angle: 0, reverse: false, label: pts[0].label || "" };
  }

  function updateSimToggleBtnText() {
    var btn = document.getElementById("atgtSimToggleBtn");
    if (!btn) return;
    if (simState.running) btn.textContent = "⏸ Dừng mô phỏng";
    else if (simState.progress >= 1) btn.textContent = "▶ Chạy lại";
    else btn.textContent = "▶ Tiếp tục";
  }

  function stepSimulation(ts) {
    var script = SIM_SCRIPTS[state.activeDiagram];
    if (!script) return;
    if (simState.running) {
      if (!simState.lastTs) simState.lastTs = ts;
      var dt = Math.min(80, ts - simState.lastTs);
      simState.lastTs = ts;
      simState.progress = simState.progress + dt / script.durationMs;
      if (simState.progress >= 1) {
        simState.progress = 1;
        simState.running = false;
      }
    } else {
      simState.lastTs = ts;
    }

    var pose = sampleScriptAt(script, simState.progress);
    document.querySelectorAll(".sim-vehicle-host").forEach(function (host) {
      host.setAttribute("transform", "translate(" + pose.x.toFixed(1) + "," + pose.y.toFixed(1) + ") rotate(" + pose.angle.toFixed(1) + ")");
      host.innerHTML = getVehicleGraphic(script.type, pose.reverse);
    });
    var statusEl = document.getElementById("atgtSimStatus");
    if (statusEl) statusEl.textContent = pose.label;
    var statusModal = document.getElementById("atgtSimStatusModal");
    if (statusModal) statusModal.textContent = pose.label;
    updateSimToggleBtnText();

    if (simState.running) {
      simRafId = requestAnimationFrame(stepSimulation);
    }
  }

  function startSimulation(reset) {
    if (simRafId) cancelAnimationFrame(simRafId);
    if (reset) {
      simState.progress = 0;
      simState.running = true;
    }
    simState.lastTs = 0;
    simRafId = requestAnimationFrame(stepSimulation);
  }

  // ==================== TAB 1: ÔN TẬP & THI THỬ ====================
  function renderTab1() {
    var root = document.getElementById("atgtTab1");
    if (!root) return;

    var qCount = state.questions.length;
    var exam = state.exam;

    var html =
      '<div class="atgt-card">' +
        '<div class="atgt-card-head">' +
          '<div>' +
            '<div class="atgt-card-title">Ngân hàng câu hỏi &amp; Thi thử (Offline)</div>' +
            '<div class="atgt-card-sub">Hiện có <strong>' + qCount + ' câu hỏi</strong> theo Luật 36/2024/QH15 &amp; QCVN 41:2024/BGTVT</div>' +
          '</div>' +
          '<div class="atgt-btn-row">' +
            '<label class="atgt-btn atgt-btn-outline atgt-btn-sm" style="cursor:pointer;">📥 Nhập JSON 600 câu<input type="file" id="atgtJsonInput" accept=".json,application/json" style="display:none" /></label>' +
            '<button class="atgt-btn atgt-btn-ghost atgt-btn-sm" type="button" onclick="AtgtApp.toggleJsonGuide()">ℹ️ Cấu trúc JSON</button>' +
          '</div>' +
        '</div>' +
        '<div id="atgtJsonGuide" class="atgt-guide" style="display:none">' +
          '<div><strong>Cấu trúc mảng JSON để nạp 600 câu hỏi:</strong></div>' +
          '<pre class="atgt-pre">[{\n  "id": 1,\n  "category": "both", // "moto" | "oto" | "both"\n  "topic": "Quy tắc giao thông",\n  "question": "Nội dung câu hỏi...",\n  "options": ["Đáp án A", "Đáp án B", "Đáp án C", "Đáp án D"],\n  "answer": 1,\n  "explanation": "Giải thích đáp án..."\n}]</pre>' +
        '</div>' +
        '<div class="atgt-gen-box" style="margin-top:12px;">' +
          '<div style="font-weight:700;font-size:13px;margin-bottom:8px;">Người dự thi (dùng khi bấm Thi thử để lưu điểm vào Sổ):</div>' +
          '<div class="atgt-form-grid">' +
            '<select id="examSoldierSel" class="atgt-input" onchange="AtgtApp.onExamSoldierChange(this.value)">' +
              '<option value="">-- Nhập tên mới bên cạnh --</option>' +
              state.soldiers.map(function (s) {
                var sel = state.examCandidateId === s.id ? " selected" : "";
                return '<option value="' + esc(s.id) + '"' + sel + '>' + esc(s.fullName) + ' (' + esc(s.vehicleType) + ')</option>';
              }).join("") +
            '</select>' +
            '<input id="examQuickName" type="text" class="atgt-input" placeholder="Hoặc gõ nhanh Họ tên quân nhân..." ' + (state.examCandidateId ? 'disabled' : '') + ' />' +
          '</div>' +
        '</div>' +
        '<div class="atgt-mode-grid">' +
          '<button class="atgt-mode-btn study" type="button" onclick="AtgtApp.startExam(\'study\')">' +
            '<span class="atgt-mode-badge blue">Học từng câu</span>' +
            '<strong>Ôn tập có Giải thích ngay</strong>' +
            '<span>Xem từng câu, chọn là hiện đáp án &amp; giải thích</span>' +
          '</button>' +
          '<button class="atgt-mode-btn" type="button" onclick="AtgtApp.startExam(\'moto\')">' +
            '<span class="atgt-mode-badge">Hạng A1, A, B1</span>' +
            '<strong>Thi thử Xe Mô tô</strong>' +
            '<span>25 câu • 15 phút • Đạt ≥ 21/25</span>' +
          '</button>' +
          '<button class="atgt-mode-btn oto" type="button" onclick="AtgtApp.startExam(\'oto\')">' +
            '<span class="atgt-mode-badge gold">Hạng B/B2, C/C2</span>' +
            '<strong>Thi thử Xe Ô tô</strong>' +
            '<span>40 câu • 25 phút • Đạt ≥ 36/40</span>' +
          '</button>' +
        '</div>' +
      '</div>';

    if (exam) {
      var isStudy = exam.mode === "study";
      var curIdx = exam.currentIdx || 0;
      var q = exam.items[curIdx];
      var answeredCount = Object.keys(exam.answers).length;
      var mm = String(Math.floor(exam.remainingSec / 60)).padStart(2, "0");
      var ss = String(exam.remainingSec % 60).padStart(2, "0");
      var urgent = exam.remainingSec <= 60;

      var titleText = isStudy
        ? ("ÔN TẬP NGÂN HÀNG CÂU HỎI (" + exam.items.length + " CÂU)")
        : (exam.mode === "moto" ? "ĐỀ THI MÔ TÔ (25 CÂU)" : "ĐỀ THI Ô TÔ (40 CÂU)");

      html +=
        '<div class="atgt-card">' +
          '<div class="atgt-exam-bar">' +
            '<div>' +
              '<div class="atgt-card-title">' + titleText + '</div>' +
              '<div class="atgt-card-sub">Đã trả lời: ' + answeredCount + '/' + exam.items.length + (isStudy ? " • Chế độ học từng câu" : (" • Đạt ≥ " + exam.passMin + " điểm")) + '</div>' +
            '</div>' +
            '<div class="atgt-exam-actions">' +
              (!isStudy ? '<span id="atgtExamClock" class="atgt-timer-pill ' + (urgent ? "danger" : "") + '">⏱ ' + mm + ':' + ss + '</span>' : '') +
              (!isStudy && !exam.submitted
                ? '<button class="atgt-btn atgt-btn-primary atgt-btn-sm" type="button" onclick="AtgtApp.submitExam()">Nộp bài</button>'
                : '<button class="atgt-btn atgt-btn-outline atgt-btn-sm" type="button" onclick="AtgtApp.closeExam()">Đóng</button>') +
            '</div>' +
          '</div>';

      if (exam.submitted) {
        var score = 0;
        exam.items.forEach(function (it, i) { if (exam.answers[i] === it.answer) score++; });
        var passed = score >= exam.passMin;
        html +=
          '<div class="atgt-result-banner ' + (passed ? "pass" : "fail") + '">' +
            '<div style="font-size:17px;font-weight:900;">' + (passed ? "🎉 KẾT QUẢ: ĐẠT" : "⚠️ KẾT QUẢ: CHƯA ĐẠT") + '</div>' +
            '<div>Thí sinh: <strong>' + esc(exam.candidateName || "Chưa gắn tên") + '</strong> • Điểm số: <strong>' + score + '/' + exam.items.length + '</strong> (Chuẩn đạt: ≥ ' + exam.passMin + '/' + exam.items.length + ' điểm)</div>' +
            (exam.soldierId ? '<div style="margin-top:4px;font-size:12.5px;">✓ Đã tự động ghi điểm lý thuyết vào Sổ Quản lý (Tab 3).</div>' : '') +
          '</div>';
      }

      // Bảng chọn nhanh số câu hỏi
      html += '<div class="atgt-q-nav">';
      exam.items.forEach(function (it, idx) {
        var cls = "atgt-q-dot";
        if (idx === curIdx) cls += " current";
        else if (exam.submitted || (isStudy && exam.answers[idx] !== undefined)) {
          cls += exam.answers[idx] === it.answer ? " ok" : " bad";
        } else if (exam.answers[idx] !== undefined) {
          cls += " answered";
        }
        html += '<button type="button" class="' + cls + '" onclick="AtgtApp.jumpQuestion(' + idx + ')">' + (idx + 1) + '</button>';
      });
      html += '</div>';

      // Hiển thị câu hỏi hiện tại (gọn, không phải cuộn dài)
      if (q) {
        var chosen = exam.answers[curIdx];
        var reveal = exam.submitted || (isStudy && chosen !== undefined);
        html +=
          '<div class="atgt-q-item">' +
            '<div class="atgt-q-head">' +
              '<span class="atgt-q-num">Câu ' + (curIdx + 1) + ' / ' + exam.items.length + '</span>' +
              '<span class="atgt-q-topic">' + esc(q.topic || "Lý thuyết") + '</span>' +
            '</div>' +
            (q.signType ? '<div class="atgt-q-sign">' + renderSignSvg(q.signType) + '</div>' : '') +
            '<div class="atgt-q-text">' + esc(q.question) + '</div>' +
            '<div class="atgt-opt-list">' +
              (q.options || []).map(function (opt, oIdx) {
                var cls = "atgt-opt";
                if (reveal) {
                  if (oIdx === q.answer) cls += " correct";
                  else if (chosen === oIdx && chosen !== q.answer) cls += " wrong";
                } else if (chosen === oIdx) {
                  cls += " selected";
                }
                return '<button type="button" class="' + cls + '" ' + (exam.submitted ? "disabled" : "") + ' onclick="AtgtApp.pickAnswer(' + curIdx + ',' + oIdx + ')">' +
                  '<span class="atgt-opt-key">' + String.fromCharCode(65 + oIdx) + '</span>' +
                  '<span>' + esc(opt) + '</span>' +
                '</button>';
              }).join("") +
            '</div>' +
            (reveal && q.explanation
              ? '<div class="atgt-q-exp"><strong>Giải thích:</strong> ' + esc(q.explanation) + '</div>'
              : '') +
            '<div class="atgt-btn-row" style="justify-content:space-between;margin-top:12px;">' +
              '<button type="button" class="atgt-btn atgt-btn-outline atgt-btn-sm" ' + (curIdx <= 0 ? "disabled" : "") + ' onclick="AtgtApp.jumpQuestion(' + (curIdx - 1) + ')">◀ Câu trước</button>' +
              '<button type="button" class="atgt-btn atgt-btn-primary atgt-btn-sm" ' + (curIdx >= exam.items.length - 1 ? "disabled" : "") + ' onclick="AtgtApp.jumpQuestion(' + (curIdx + 1) + ')">Câu tiếp ▶</button>' +
            '</div>' +
          '</div>';
      }
      html += '</div>';
    }

    // Thẻ tiện ích thi chính thức trên Mạng quân sự
    html +=
      '<div class="atgt-card">' +
        '<div class="atgt-card-title">Tiện ích Thi chính thức trên Mạng quân sự</div>' +
        '<div class="atgt-card-sub">Trang thi mạng nội bộ quân sự: <code class="atgt-code">http://86.196.8.152:88/luatgiaothong</code></div>' +
        '<div class="atgt-btn-row" style="margin-top:10px;">' +
          '<button class="atgt-btn atgt-btn-outline atgt-btn-sm" type="button" onclick="AtgtApp.copyMilUrl()">📋 Copy link trang thi</button>' +
          '<a class="atgt-btn atgt-btn-ghost atgt-btn-sm" href="http://86.196.8.152:88/luatgiaothong" target="_blank" rel="noopener">🌐 Mở trang thi (Mạng QS)</a>' +
        '</div>' +
        '<div class="atgt-gen-box">' +
          '<div style="font-weight:700;font-size:13.5px;margin-bottom:8px;">Bộ tạo tên đăng nhập tự động (.ttkd)</div>' +
          '<input id="atgtGenName" type="text" class="atgt-input" placeholder="Nhập Họ và tên (vd: Trần Thanh Tuấn)..." />' +
          '<div class="atgt-gen-result">' +
            '<div>Tên đăng nhập: <strong id="atgtGenUser" class="atgt-mono">tuantt.ttkd</strong> • Mật khẩu: <strong class="atgt-mono">12345</strong></div>' +
            '<div class="atgt-btn-row">' +
              '<button class="atgt-btn atgt-btn-primary atgt-btn-sm" type="button" onclick="AtgtApp.copyGenUser()">Copy Tên ĐN</button>' +
              '<button class="atgt-btn atgt-btn-outline atgt-btn-sm" type="button" onclick="AtgtApp.copyDefaultPass()">Copy MK (12345)</button>' +
            '</div>' +
          '</div>' +
        '</div>' +
      '</div>';

    root.innerHTML = html;

    var fileInp = document.getElementById("atgtJsonInput");
    if (fileInp) {
      fileInp.addEventListener("change", function (e) {
        var f = e.target.files && e.target.files[0];
        if (!f) return;
        var reader = new FileReader();
        reader.onload = function () {
          try {
            var arr = JSON.parse(reader.result);
            if (!Array.isArray(arr) || !arr.length) throw new Error("JSON phải là mảng câu hỏi.");
            saveJsonLS(LS_CUSTOM_Q, arr);
            state.questions = arr;
            showToast("Đã nạp thành công " + arr.length + " câu hỏi!");
            renderKpiStrip();
            renderTab1();
          } catch (err) {
            showToast("Lỗi file JSON: " + err.message);
          }
        };
        reader.readAsText(f, "UTF-8");
      });
    }

    var genInp = document.getElementById("atgtGenName");
    if (genInp) {
      genInp.addEventListener("input", function () {
        var u = generateTtkdUsername(genInp.value) || "tuantt.ttkd";
        var out = document.getElementById("atgtGenUser");
        if (out) out.textContent = u;
      });
    }
  }

  // ==================== TAB 2: SA HÌNH & CHẤM SÂN ====================
  function renderTab2() {
    var root = document.getElementById("atgtTab2");
    if (!root) return;

    var d = DIAGRAMS[state.activeDiagram] || DIAGRAMS.a1_8;
    var tSec = state.practiceTimer.sec;
    var mm = String(Math.floor(tSec / 60)).padStart(2, "0");
    var ss = String(tSec % 60).padStart(2, "0");
    var warnClass = tSec <= 60 ? "danger" : "";

    var selectedSol = state.soldiers.find(function (s) { return s.id === state.practiceSoldierId; }) || state.soldiers[0] || null;
    if (selectedSol) state.practiceSoldierId = selectedSol.id;
    var activeVehicle = selectedSol ? selectedSol.vehicleType : "Xe mô tô";

    var soldierOptions = state.soldiers.map(function (s) {
      var sel = selectedSol && s.id === selectedSol.id ? " selected" : "";
      return '<option value="' + esc(s.id) + '"' + sel + '>' + esc(s.fullName) + ' (' + esc(s.vehicleType) + ')</option>';
    }).join("");

    var allExercises = [
      { v: "Xe mô tô", label: "Xe mô tô — Hình số 8 (A1)", val: "Xe mô tô|Hình số 8 hạng A1", diag: "a1_8" },
      { v: "Xe ô tô", label: "Xe ô tô — Tuyến hình chữ chi", val: "Xe ô tô|Tuyến hình chữ chi", diag: "oto_zig" },
      { v: "Xe ô tô", label: "Xe ô tô — Ghép xe hàng dọc", val: "Xe ô tô|Ghép xe hàng dọc", diag: "oto_doc" },
      { v: "Xe ô tô", label: "Xe ô tô — Ghép xe hàng ngang", val: "Xe ô tô|Ghép xe hàng ngang", diag: "oto_ngang" },
      { v: "Xe ô tô", label: "Xe ô tô — Qua vệt bánh xe", val: "Xe ô tô|Qua vệt bánh xe", diag: "oto_vet" }
    ];
    var filteredExercises = allExercises.filter(function (ex) { return ex.v === activeVehicle; });
    if (!filteredExercises.length) filteredExercises = allExercises;
    var exerciseOptions = filteredExercises.map(function (ex) {
      var sel = ex.diag === state.activeDiagram ? " selected" : "";
      return '<option value="' + esc(ex.val) + '" data-diag="' + ex.diag + '"' + sel + '>' + esc(ex.label) + '</option>';
    }).join("");

    root.innerHTML =
      '<div class="atgt-tab2-grid">' +
        '<div class="atgt-card">' +
          '<div class="atgt-card-title">Sơ đồ Sa hình chuẩn ngoài sân</div>' +
          '<div class="atgt-chip-row">' +
            '<button type="button" class="atgt-chip ' + (state.activeDiagram === "a1_8" ? "active" : "") + '" onclick="AtgtApp.selectDiagram(\'a1_8\')">Mô tô: Số 8</button>' +
            '<button type="button" class="atgt-chip ' + (state.activeDiagram === "oto_zig" ? "active" : "") + '" onclick="AtgtApp.selectDiagram(\'oto_zig\')">Ô tô 1: Chữ chi</button>' +
            '<button type="button" class="atgt-chip ' + (state.activeDiagram === "oto_doc" ? "active" : "") + '" onclick="AtgtApp.selectDiagram(\'oto_doc\')">Ô tô 2: Ghép dọc</button>' +
            '<button type="button" class="atgt-chip ' + (state.activeDiagram === "oto_ngang" ? "active" : "") + '" onclick="AtgtApp.selectDiagram(\'oto_ngang\')">Ô tô 3: Ghép ngang</button>' +
            '<button type="button" class="atgt-chip ' + (state.activeDiagram === "oto_vet" ? "active" : "") + '" onclick="AtgtApp.selectDiagram(\'oto_vet\')">Ô tô 4: Vệt bánh</button>' +
          '</div>' +
          '<div class="atgt-diagram-meta">' +
            '<div style="font-weight:800;font-size:14px;">' + esc(d.title) + '</div>' +
            '<div class="atgt-card-sub" style="color:var(--primary);font-weight:700;">' + esc(d.specs) + '</div>' +
            '<div class="atgt-card-sub">' + esc(d.notes) + '</div>' +
          '</div>' +
          '<div class="atgt-zoom-bar">' +
            '<div class="atgt-btn-row">' +
              '<button type="button" id="atgtSimToggleBtn" class="atgt-btn atgt-btn-primary atgt-btn-sm" onclick="AtgtApp.toggleSim()">⏸ Dừng mô phỏng</button>' +
              '<button type="button" class="atgt-btn atgt-btn-outline atgt-btn-sm" onclick="AtgtApp.replaySim()">↺ Chạy lại</button>' +
            '</div>' +
            '<button type="button" class="atgt-btn atgt-btn-outline atgt-btn-sm" onclick="AtgtApp.openDiagramFullscreen()">🔍 Toàn màn hình</button>' +
          '</div>' +
          '<div id="atgtSimStatus" class="atgt-card-sub" style="color:var(--gold);font-weight:700;margin-bottom:6px;min-height:18px;">Đang chạy mô phỏng chuyển động...</div>' +
          '<div class="atgt-diagram-wrap">' +
            '<div class="atgt-diagram-inner">' + d.svg + '</div>' +
          '</div>' +
        '</div>' +

        '<div class="atgt-card">' +
          '<div class="atgt-card-title">Bảng Chấm thi trực tiếp ngoài sân</div>' +
          '<div class="atgt-card-sub">Chọn quân nhân → Bấm giờ 5 phút → Tích lỗi → Chốt kết quả</div>' +
          '<div class="atgt-form-grid" style="margin-top:12px;">' +
            '<div>' +
              '<label class="atgt-label">Quân nhân kiểm tra</label>' +
              '<select id="pracSoldier" class="atgt-input" onchange="AtgtApp.onPracticeSoldierChange(this.value)">' + soldierOptions + '</select>' +
            '</div>' +
            '<div>' +
              '<label class="atgt-label">Bài kiểm tra (' + esc(activeVehicle) + ')</label>' +
              '<select id="pracExercise" class="atgt-input" onchange="AtgtApp.onPracticeExerciseChange(this)">' + exerciseOptions + '</select>' +
            '</div>' +
          '</div>' +

          '<div class="atgt-stopwatch-box">' +
            '<div>' +
              '<div class="atgt-card-sub">Đồng hồ bài thi (5:00)</div>' +
              '<div id="atgtPracClock" class="atgt-stopwatch ' + warnClass + '">' + mm + ':' + ss + '</div>' +
            '</div>' +
            '<div class="atgt-btn-row">' +
              '<button type="button" class="atgt-btn atgt-btn-primary atgt-btn-sm" onclick="AtgtApp.togglePracticeTimer()">' + (state.practiceTimer.running ? "⏸ Dừng" : "▶ Bắt đầu") + '</button>' +
              '<button type="button" class="atgt-btn atgt-btn-outline atgt-btn-sm" onclick="AtgtApp.resetPracticeTimer()">↺ Đặt lại</button>' +
            '</div>' +
          '</div>' +

          '<div style="margin-top:12px;">' +
            '<div class="atgt-label">Checklist lỗi vi phạm</div>' +
            '<div class="atgt-check-grid">' +
              '<label class="atgt-check"><input type="checkbox" class="prac-err" value="Chạm cọc" /> <span>Chạm cọc</span></label>' +
              '<label class="atgt-check"><input type="checkbox" class="prac-err" value="Đè vạch chuẩn" /> <span>Đè vạch chuẩn</span></label>' +
              '<label class="atgt-check"><input type="checkbox" class="prac-err" value="Quá số lần tiến/lùi" /> <span>Quá lần tiến/lùi</span></label>' +
              '<label class="atgt-check"><input type="checkbox" class="prac-err" value="Quá thời gian 5 phút" /> <span>Quá 5 phút</span></label>' +
            '</div>' +
          '</div>' +

          '<div class="atgt-form-grid" style="margin-top:12px;">' +
            '<div>' +
              '<label class="atgt-label">Điểm Lý thuyết (nếu có)</label>' +
              '<input id="pracTheory" type="text" class="atgt-input" placeholder="vd: 24/25" />' +
            '</div>' +
            '<div>' +
              '<label class="atgt-label">Ghi chú</label>' +
              '<input id="pracNote" type="text" class="atgt-input" placeholder="Nhận xét thêm..." />' +
            '</div>' +
          '</div>' +

          '<div class="atgt-btn-row" style="margin-top:14px;">' +
            '<button type="button" class="atgt-btn atgt-btn-primary" style="flex:1;min-height:46px;" onclick="AtgtApp.savePracticeResult(\'Đạt\')">✅ ĐẠT — LƯU SỔ</button>' +
            '<button type="button" class="atgt-btn atgt-btn-danger" style="flex:1;min-height:46px;" onclick="AtgtApp.savePracticeResult(\'Không đạt\')">❌ KHÔNG ĐẠT</button>' +
          '</div>' +
        '</div>' +
      '</div>';
  }

  // ==================== TAB 3: SỔ QUẢN LÝ & PHỤ LỤC V ====================
  function renderTab3() {
    var root = document.getElementById("atgtTab3");
    if (!root) return;

    var curYear = new Date().getFullYear();
    var m = state.filterMonth;
    var y = state.filterYear;

    var soldierCards = state.soldiers.map(function (s) {
      var cnt = getSoldierYearCount(s.id, curYear);
      var ok = cnt >= 2;
      return '<div class="atgt-sol-card">' +
        '<div class="atgt-sol-top">' +
          '<div>' +
            '<div class="atgt-sol-name">' + esc(s.fullName) + '</div>' +
            '<div class="atgt-sol-meta">' + esc(s.rankUnit) + '</div>' +
          '</div>' +
          '<span class="atgt-badge ' + (ok ? "ok" : "warn") + '">' + cnt + '/2 lần (' + (ok ? "Đủ chỉ tiêu" : "Thiếu") + ')</span>' +
        '</div>' +
        '<div class="atgt-sol-meta">🚗 ' + esc(s.vehicleType) + ' • GPLX: <strong>' + esc(s.licenseNo || "—") + '</strong></div>' +
        '<div class="atgt-sol-meta">🔑 TK: <span class="atgt-mono">' + esc(s.username) + '</span> • MK: <span class="atgt-mono">' + esc(s.password) + '</span></div>' +
        '<div class="atgt-sol-foot">' +
          '<button type="button" class="atgt-btn atgt-btn-primary atgt-btn-sm" onclick="AtgtApp.quickGradeSoldier(\'' + esc(s.id) + '\')">⏱️ Chấm sân ngay</button>' +
          '<div class="atgt-btn-row">' +
            '<button type="button" class="atgt-btn atgt-btn-outline atgt-btn-sm" onclick="AtgtApp.copyTextQuick(\'' + esc(s.username) + '\')">📋 Copy TK</button>' +
            '<button type="button" class="atgt-btn atgt-btn-ghost atgt-btn-sm" onclick="AtgtApp.editSoldier(\'' + esc(s.id) + '\')">✏️</button>' +
            '<button type="button" class="atgt-btn atgt-btn-danger atgt-btn-sm" onclick="AtgtApp.deleteSoldier(\'' + esc(s.id) + '\')">🗑️</button>' +
          '</div>' +
        '</div>' +
      '</div>';
    }).join("");

    var filtered = state.records.filter(function (r) {
      return Number(r.month) === Number(m) && Number(r.year) === Number(y);
    });
    var otoRows = filtered.filter(function (r) { return r.vehicleType === "Xe ô tô"; });
    var motoRows = filtered.filter(function (r) { return r.vehicleType !== "Xe ô tô"; });

    var buildGroupRows = function (rows) {
      if (!rows.length) {
        return '<tr><td colspan="12" style="text-align:center;color:var(--muted);">Chưa có dữ liệu kiểm tra trong tháng này</td></tr>';
      }
      return rows.map(function (r, idx) {
        var sol = state.soldiers.find(function (s) { return s.id === r.soldierId; }) || {};
        return '<tr>' +
          '<td style="text-align:center;">' + (idx + 1) + '</td>' +
          '<td>' + esc(sol.fullName || "—") + '</td>' +
          '<td>' + esc(sol.rankUnit || "—") + '</td>' +
          '<td>' + esc(sol.licenseNo || "—") + '</td>' +
          '<td>' + esc(r.testDate) + '</td>' +
          '<td>' + esc(r.method) + '</td>' +
          '<td class="atgt-mono">' + esc(sol.username || "—") + '</td>' +
          '<td class="atgt-mono">' + esc(sol.password || "12345") + '</td>' +
          '<td style="text-align:center;">' + esc(r.theoryScore || "—") + '</td>' +
          '<td style="text-align:center;"><strong>' + esc(r.practiceResult) + '</strong></td>' +
          '<td>' + esc(r.note || "") + '</td>' +
          '<td class="no-print" style="text-align:center;"><button type="button" class="atgt-btn atgt-btn-danger atgt-btn-sm" onclick="AtgtApp.deleteRecord(\'' + esc(r.id) + '\')">🗑️</button></td>' +
        '</tr>';
      }).join("");
    };

    var monthOpts = "";
    for (var mi = 1; mi <= 12; mi++) {
      monthOpts += '<option value="' + mi + '" ' + (mi === m ? "selected" : "") + '>Tháng ' + mi + '</option>';
    }

    root.innerHTML =
      '<div class="atgt-card no-print">' +
        '<div class="atgt-card-head">' +
          '<div>' +
            '<div class="atgt-card-title">Hồ sơ Quân nhân &amp; Chỉ tiêu năm ' + curYear + '</div>' +
            '<div class="atgt-card-sub">Theo dõi tối thiểu 2 lần kiểm tra/năm • Bấm "Chấm sân ngay" để mở nhanh đồng hồ thi</div>' +
          '</div>' +
          '<div class="atgt-btn-row">' +
            '<button type="button" class="atgt-btn atgt-btn-primary atgt-btn-sm" onclick="AtgtApp.openSoldierModal()">+ Thêm quân nhân</button>' +
            '<button type="button" class="atgt-btn atgt-btn-ghost atgt-btn-sm" onclick="AtgtApp.loadSampleData()">📋 Nạp 4 mẫu thử</button>' +
            '<button type="button" class="atgt-btn atgt-btn-outline atgt-btn-sm" onclick="AtgtApp.backupJson()">💾 Sao lưu (.json)</button>' +
            '<label class="atgt-btn atgt-btn-ghost atgt-btn-sm" style="cursor:pointer;">📂 Khôi phục<input type="file" id="atgtRestoreInput" accept=".json,application/json" style="display:none" /></label>' +
          '</div>' +
        '</div>' +
        '<div class="atgt-soldier-cards">' + (soldierCards || '<div class="atgt-card-sub" style="padding:12px 0;">Chưa có quân nhân nào. Bấm <strong>+ Thêm quân nhân</strong> hoặc <strong>Nạp 4 mẫu thử</strong> để xem nhanh.</div>') + '</div>' +
      '</div>' +

      '<div class="atgt-card" id="atgtPrintArea">' +
        '<div class="atgt-card-head no-print">' +
          '<div>' +
            '<div class="atgt-card-title">Bảng Kết quả Kiểm tra (Phụ lục V — 11 cột)</div>' +
            '<div class="atgt-card-sub">Tự động tách nhóm I. Xe ô tô và II. Xe mô tô</div>' +
          '</div>' +
          '<div class="atgt-btn-row">' +
            '<select id="atgtMonthSel" class="atgt-input" style="width:auto;" onchange="AtgtApp.changeFilter()">' + monthOpts + '</select>' +
            '<input id="atgtYearSel" type="number" class="atgt-input" style="width:88px;" value="' + y + '" onchange="AtgtApp.changeFilter()" />' +
            '<button type="button" class="atgt-btn atgt-btn-outline atgt-btn-sm" onclick="AtgtApp.exportCsv()">📊 Xuất CSV/Excel</button>' +
            '<button type="button" class="atgt-btn atgt-btn-primary atgt-btn-sm" onclick="AtgtApp.printReport()">🖨️ In / PDF A4 Ngang</button>' +
          '</div>' +
        '</div>' +

        '<div class="print-only print-header">' +
          '<div class="print-header-grid">' +
            '<div style="text-align:center;"><div>BỘ CHỈ HUY BĐBP TỈNH</div><strong>ĐỒN BIÊN PHÒNG CỒN CỎ</strong></div>' +
            '<div style="text-align:center;"><strong>CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM</strong><div>Độc lập - Tự do - Hạnh phúc</div></div>' +
          '</div>' +
          '<div style="text-align:center;margin:10px 0 8px;">' +
            '<strong style="font-size:15px;">KẾT QUẢ KIỂM TRA KIẾN THỨC PHÁP LUẬT VÀ KỸ NĂNG ĐIỀU KHIỂN PHƯƠNG TIỆN CÁ NHÂN (PHỤ LỤC V)</strong>' +
            '<div>Tháng ' + m + ' năm ' + y + ' • Trang thi mạng quân sự: http://86.196.8.152:88/luatgiaothong</div>' +
          '</div>' +
        '</div>' +

        '<div class="atgt-table-wrap">' +
          '<table class="atgt-table atgt-pl5-table">' +
            '<thead><tr>' +
              '<th>STT</th><th>Họ và tên</th><th>Cấp bậc, chức vụ, đơn vị</th><th>Số GPLX</th>' +
              '<th>Thời gian kiểm tra</th><th>Phương pháp kiểm tra</th><th>Tên đăng nhập</th><th>Mật khẩu</th>' +
              '<th>Lý thuyết (Điểm)</th><th>Thực hành (Đạt/Không đạt)</th><th>Ghi chú</th><th class="no-print">Xóa</th>' +
            '</tr></thead>' +
            '<tbody>' +
              '<tr class="atgt-group-row"><td colspan="12"><strong>I. XE Ô TÔ</strong></td></tr>' +
              buildGroupRows(otoRows) +
              '<tr class="atgt-group-row"><td colspan="12"><strong>II. XE MÔ TÔ</strong></td></tr>' +
              buildGroupRows(motoRows) +
            '</tbody>' +
          '</table>' +
        '</div>' +

        '<div class="print-only print-footer">' +
          '<div>Ghi chú: Thi lý thuyết chính thức tại http://86.196.8.152:88/luatgiaothong</div>' +
          '<div style="text-align:center;min-width:200px;"><strong>ĐỒN TRƯỞNG</strong><div style="margin-top:54px;">&nbsp;</div></div>' +
        '</div>' +
      '</div>';

    var resInp = document.getElementById("atgtRestoreInput");
    if (resInp) {
      resInp.addEventListener("change", function (e) {
        var f = e.target.files && e.target.files[0];
        if (!f) return;
        var rd = new FileReader();
        rd.onload = function () {
          try {
            var data = JSON.parse(rd.result);
            if (!Array.isArray(data.soldiers) || !Array.isArray(data.records)) {
              throw new Error("File sao lưu không đúng định dạng.");
            }
            state.soldiers = data.soldiers;
            state.records = data.records;
            saveJsonLS(LS_SOLDIERS, state.soldiers);
            saveJsonLS(LS_RECORDS, state.records);
            showToast("Khôi phục dữ liệu thành công!");
            renderKpiStrip();
            renderTab3();
            renderTab2();
          } catch (err) {
            showToast("Lỗi khôi phục: " + err.message);
          }
        };
        rd.readAsText(f, "UTF-8");
      });
    }
  }

  // ==================== TAB 4: THƯ VIỆN VĂN BẢN & TRÌNH CHIẾU ====================
  function renderPresenterSlide() {
    var box = document.getElementById("atgtPresenterContent");
    var counter = document.getElementById("atgtPresCounter");
    if (!box) return;
    var idx = Math.max(0, Math.min(DOCS_LIST.length - 1, state.presIdx));
    state.presIdx = idx;
    var d = DOCS_LIST[idx];
    box.innerHTML =
      '<div class="atgt-pres-slide">' +
        '<div class="atgt-doc-tag" style="font-size:14px;padding:4px 12px;">' + (idx + 1) + '. ' + esc(d.tag) + '</div>' +
        '<h2>' + esc(d.title) + '</h2>' +
        '<p>' + esc(d.body).replace(/\n/g, "<br/>") + '</p>' +
      '</div>';
    if (counter) counter.textContent = (idx + 1) + " / " + DOCS_LIST.length;
  }

  function renderTab4() {
    var root = document.getElementById("atgtTab4");
    if (!root) return;

    root.innerHTML =
      '<div class="atgt-card">' +
        '<div class="atgt-card-head">' +
          '<div>' +
            '<div class="atgt-card-title">Thư viện Văn bản &amp; Cẩm nang Tuyên truyền ATGT</div>' +
            '<div class="atgt-card-sub">Dùng cho giáo án lên lớp hội trường và quán triệt đơn vị</div>' +
          '</div>' +
          '<button type="button" class="atgt-btn atgt-btn-primary" onclick="AtgtApp.openPresenter(0)">🖥️ Trình chiếu Hội trường (Fullscreen)</button>' +
        '</div>' +
        '<div class="atgt-doc-grid">' +
          DOCS_LIST.map(function (d, idx) {
            return '<div class="atgt-doc-card">' +
              '<div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">' +
                '<span class="atgt-doc-tag">' + esc(d.tag) + '</span>' +
                '<button type="button" class="atgt-btn atgt-btn-ghost atgt-btn-sm" onclick="AtgtApp.openPresenter(' + idx + ')">Chiếu slide này</button>' +
              '</div>' +
              '<div class="atgt-doc-title">' + esc(d.title) + '</div>' +
              '<div class="atgt-doc-body">' + esc(d.body).replace(/\n/g, "<br/>") + '</div>' +
            '</div>';
          }).join("") +
        '</div>' +
      '</div>';
    renderPresenterSlide();
  }

  // ==================== PUBLIC ACTIONS ====================
  window.AtgtApp = {
    switchTab: function (tabId) {
      state.activeTab = tabId;
      document.querySelectorAll(".atgt-tab-btn").forEach(function (b) {
        b.classList.toggle("active", b.getAttribute("data-tab") === tabId);
      });
      document.querySelectorAll(".atgt-tab-pane").forEach(function (p) {
        p.classList.toggle("active", p.id === tabId);
      });
      if (tabId === "tab2") { renderTab2(); startSimulation(true); }
      if (tabId === "tab3") renderTab3();
      if (tabId === "tab4") renderTab4();
    },

    toggleJsonGuide: function () {
      var g = document.getElementById("atgtJsonGuide");
      if (g) g.style.display = g.style.display === "none" ? "block" : "none";
    },

    startExam: function (mode) {
      if (!state.questions.length) {
        showToast("Chưa có ngân hàng câu hỏi.");
        return;
      }
      if (state.exam && state.exam.timerId) clearInterval(state.exam.timerId);

      var items;
      var minutes = 0;
      var passMin = 0;

      if (mode === "study") {
        items = state.questions.slice();
      } else {
        var targetCount = mode === "moto" ? 25 : 40;
        minutes = mode === "moto" ? 15 : 25;
        passMin = mode === "moto" ? 21 : 36;
        var pool = state.questions.filter(function (q) {
          return !q.category || q.category === "both" || q.category === mode;
        });
        if (!pool.length) pool = state.questions.slice();
        var shuffled = pool.slice().sort(function () { return Math.random() - 0.5; });
        items = [];
        while (items.length < targetCount) {
          for (var i = 0; i < shuffled.length && items.length < targetCount; i++) {
            items.push(shuffled[i]);
          }
        }
      }

      var candId = state.examCandidateId || "";
      var candName = "";
      if (mode !== "study") {
        var quickInp = document.getElementById("examQuickName");
        var quickName = quickInp ? quickInp.value.trim() : "";
        if (!candId && quickName) {
          var vType = mode === "moto" ? "Xe mô tô" : "Xe ô tô";
          var newSol = {
            id: "s_" + Date.now(),
            fullName: quickName,
            rankUnit: "Đơn vị",
            vehicleType: vType,
            licenseNo: "",
            username: generateTtkdUsername(quickName),
            password: "12345"
          };
          state.soldiers.push(newSol);
          saveJsonLS(LS_SOLDIERS, state.soldiers);
          candId = newSol.id;
          state.examCandidateId = candId;
          candName = quickName;
          renderKpiStrip();
        } else if (candId) {
          var foundSol = state.soldiers.find(function (s) { return s.id === candId; });
          candName = foundSol ? foundSol.fullName : "";
        }
      }

      state.exam = {
        mode: mode,
        items: items,
        currentIdx: 0,
        answers: {},
        submitted: false,
        remainingSec: minutes * 60,
        passMin: passMin,
        soldierId: candId,
        candidateName: candName,
        timerId: null
      };

      if (mode !== "study") {
        state.exam.timerId = setInterval(function () {
          if (!state.exam || state.exam.submitted) return;
          state.exam.remainingSec--;
          var clockEl = document.getElementById("atgtExamClock");
          if (clockEl) {
            var m = String(Math.floor(Math.max(0, state.exam.remainingSec) / 60)).padStart(2, "0");
            var s = String(Math.max(0, state.exam.remainingSec) % 60).padStart(2, "0");
            clockEl.textContent = "⏱ " + m + ":" + s;
            if (state.exam.remainingSec <= 60) clockEl.classList.add("danger");
          }
          if (state.exam.remainingSec <= 0) {
            window.AtgtApp.submitExam();
          }
        }, 1000);
      }

      renderTab1();
    },

    jumpQuestion: function (idx) {
      if (!state.exam) return;
      if (idx < 0 || idx >= state.exam.items.length) return;
      state.exam.currentIdx = idx;
      renderTab1();
    },

    pickAnswer: function (qIdx, optIdx) {
      if (!state.exam || state.exam.submitted) return;
      state.exam.answers[qIdx] = optIdx;
      renderTab1();
    },

    onExamSoldierChange: function (solId) {
      state.examCandidateId = solId;
      var qInp = document.getElementById("examQuickName");
      if (qInp) {
        qInp.disabled = Boolean(solId);
        if (solId) qInp.value = "";
      }
    },

    submitExam: function () {
      if (!state.exam) return;
      state.exam.submitted = true;
      if (state.exam.timerId) clearInterval(state.exam.timerId);
      if (state.exam.mode !== "study" && state.exam.soldierId) {
        var sc = 0;
        state.exam.items.forEach(function (it, i) { if (state.exam.answers[i] === it.answer) sc++; });
        var passed = sc >= state.exam.passMin;
        var now = new Date();
        var dateStr = String(now.getDate()).padStart(2, "0") + "/" +
          String(now.getMonth() + 1).padStart(2, "0") + "/" + now.getFullYear();
        state.records.unshift({
          id: "rec_" + Date.now(),
          soldierId: state.exam.soldierId,
          vehicleType: state.exam.mode === "moto" ? "Xe mô tô" : "Xe ô tô",
          month: now.getMonth() + 1,
          year: now.getFullYear(),
          testDate: dateStr,
          method: "Thi thử Lý thuyết",
          theoryScore: sc + "/" + state.exam.items.length,
          practiceResult: passed ? "Đạt (LT)" : "Chưa đạt (LT)",
          note: "Thi thử trên phần mềm"
        });
        saveJsonLS(LS_RECORDS, state.records);
        renderKpiStrip();
      }
      renderTab1();
    },

    loadSampleData: function () {
      state.soldiers = DEFAULT_SOLDIERS.slice();
      state.records = buildDefaultRecords();
      saveJsonLS(LS_SOLDIERS, state.soldiers);
      saveJsonLS(LS_RECORDS, state.records);
      renderKpiStrip();
      renderTab3();
      renderTab2();
      renderTab1();
      showToast("Đã nạp 4 hồ sơ mẫu minh họa!");
    },

    closeExam: function () {
      if (state.exam && state.exam.timerId) clearInterval(state.exam.timerId);
      state.exam = null;
      renderTab1();
    },

    copyTextQuick: function (txt) { copyText(txt); },
    copyMilUrl: function () { copyText("http://86.196.8.152:88/luatgiaothong", "Đã sao chép địa chỉ trang thi Mạng quân sự!"); },
    copyGenUser: function () {
      var el = document.getElementById("atgtGenUser");
      copyText(el ? el.textContent : "tuantt.ttkd");
    },
    copyDefaultPass: function () { copyText("12345", "Đã sao chép mật khẩu mặc định: 12345"); },

    selectDiagram: function (key) {
      state.activeDiagram = key;
      state.diagramZoom = 1;
      renderTab2();
      startSimulation(true);
    },

    toggleSim: function () {
      if (!simState.running && simState.progress >= 1) {
        startSimulation(true);
        return;
      }
      simState.running = !simState.running;
      updateSimToggleBtnText();
      if (simState.running) {
        simState.lastTs = 0;
        simRafId = requestAnimationFrame(stepSimulation);
      }
    },

    replaySim: function () {
      startSimulation(true);
      var btn = document.getElementById("atgtSimToggleBtn");
      if (btn) btn.textContent = "⏸ Dừng mô phỏng";
    },

    onPracticeSoldierChange: function (soldierId) {
      state.practiceSoldierId = soldierId;
      var sol = state.soldiers.find(function (s) { return s.id === soldierId; });
      if (sol) {
        state.activeDiagram = sol.vehicleType === "Xe ô tô" ? "oto_zig" : "a1_8";
        state.diagramZoom = 1;
      }
      renderTab2();
      startSimulation(true);
    },

    onPracticeExerciseChange: function (selEl) {
      var opt = selEl.options[selEl.selectedIndex];
      var diag = opt ? opt.getAttribute("data-diag") : "";
      if (diag && DIAGRAMS[diag]) {
        state.activeDiagram = diag;
        state.diagramZoom = 1;
        renderTab2();
        startSimulation(true);
      }
    },

    quickGradeSoldier: function (soldierId) {
      state.practiceSoldierId = soldierId;
      var sol = state.soldiers.find(function (s) { return s.id === soldierId; });
      if (sol) {
        state.activeDiagram = sol.vehicleType === "Xe ô tô" ? "oto_zig" : "a1_8";
        state.diagramZoom = 1;
      }
      window.AtgtApp.switchTab("tab2");
    },

    openDiagramFullscreen: function () {
      var d = DIAGRAMS[state.activeDiagram] || DIAGRAMS.a1_8;
      var dlg = document.getElementById("atgtDiagramDialog");
      var title = document.getElementById("atgtDiagModalTitle");
      var body = document.getElementById("atgtDiagModalBody");
      if (title) title.textContent = d.title + " — " + d.specs;
      if (body) {
        body.innerHTML = '<div style="width:100%;max-width:1080px;">' +
          '<div id="atgtSimStatusModal" style="color:#FBC02D;font-weight:800;font-size:15px;margin-bottom:8px;text-align:center;"></div>' +
          d.svg +
        '</div>';
      }
      if (dlg) dlg.showModal();
      startSimulation(false);
    },

    zoomDiagram: function (delta) {
      state.diagramZoom = Math.max(0.8, Math.min(2.2, Math.round((state.diagramZoom + delta) * 10) / 10));
      renderTab2();
    },

    togglePracticeTimer: function () {
      var pt = state.practiceTimer;
      if (pt.running) {
        pt.running = false;
        clearInterval(pt.timerId);
        renderTab2();
        return;
      }
      pt.running = true;
      pt.timerId = setInterval(function () {
        if (pt.sec > 0) pt.sec--;
        var el = document.getElementById("atgtPracClock");
        if (el) {
          var m = String(Math.floor(pt.sec / 60)).padStart(2, "0");
          var s = String(pt.sec % 60).padStart(2, "0");
          el.textContent = m + ":" + s;
          el.classList.toggle("danger", pt.sec <= 60);
        }
        if (pt.sec <= 0) {
          pt.running = false;
          clearInterval(pt.timerId);
          showToast("Đã hết thời gian 5 phút!");
        }
      }, 1000);
      renderTab2();
    },

    resetPracticeTimer: function () {
      clearInterval(state.practiceTimer.timerId);
      state.practiceTimer.running = false;
      state.practiceTimer.sec = 300;
      renderTab2();
    },

    savePracticeResult: function (resultLabel) {
      var solId = document.getElementById("pracSoldier").value;
      var exVal = (document.getElementById("pracExercise").value || "").split("|");
      var vType = exVal[0] || "Xe mô tô";
      var exName = exVal[1] || "Sa hình";
      var theory = (document.getElementById("pracTheory").value || "").trim();
      var extraNote = (document.getElementById("pracNote").value || "").trim();

      var errs = [];
      document.querySelectorAll(".prac-err:checked").forEach(function (cb) { errs.push(cb.value); });

      var now = new Date();
      var dateStr = String(now.getDate()).padStart(2, "0") + "/" +
        String(now.getMonth() + 1).padStart(2, "0") + "/" + now.getFullYear();

      var noteParts = [];
      if (errs.length) noteParts.push("Lỗi: " + errs.join(", "));
      if (extraNote) noteParts.push(extraNote);

      state.records.unshift({
        id: "rec_" + Date.now(),
        soldierId: solId,
        vehicleType: vType,
        month: now.getMonth() + 1,
        year: now.getFullYear(),
        testDate: dateStr,
        method: exName,
        theoryScore: theory || "—",
        practiceResult: resultLabel,
        note: noteParts.join(" • ")
      });
      saveJsonLS(LS_RECORDS, state.records);
      renderKpiStrip();
      showToast("Đã lưu kết quả (" + resultLabel + ") vào Sổ Phụ lục V!");
      window.AtgtApp.switchTab("tab3");
    },

    deleteRecord: function (recId) {
      if (!confirm("Xóa dòng kết quả kiểm tra này?")) return;
      state.records = state.records.filter(function (r) { return r.id !== recId; });
      saveJsonLS(LS_RECORDS, state.records);
      renderKpiStrip();
      renderTab3();
      showToast("Đã xóa dòng kết quả.");
    },

    openSoldierModal: function (editId) {
      state.editingSoldierId = editId || null;
      var modal = document.getElementById("atgtSoldierModal");
      var s = editId ? state.soldiers.find(function (x) { return x.id === editId; }) : null;
      document.getElementById("solModalTitle").textContent = s ? "Cập nhật hồ sơ quân nhân" : "Thêm quân nhân mới";
      document.getElementById("solName").value = s ? s.fullName : "";
      document.getElementById("solRankUnit").value = s ? s.rankUnit : "";
      document.getElementById("solVehicle").value = s ? s.vehicleType : "Xe mô tô";
      document.getElementById("solLicense").value = s ? s.licenseNo : "";
      document.getElementById("solUser").value = s ? s.username : "";
      document.getElementById("solPass").value = s ? s.password : "12345";
      modal.showModal();
    },

    editSoldier: function (id) { window.AtgtApp.openSoldierModal(id); },

    deleteSoldier: function (id) {
      if (!confirm("Xóa hồ sơ quân nhân này khỏi danh sách?")) return;
      state.soldiers = state.soldiers.filter(function (s) { return s.id !== id; });
      saveJsonLS(LS_SOLDIERS, state.soldiers);
      renderKpiStrip();
      renderTab3();
      renderTab2();
      showToast("Đã xóa hồ sơ quân nhân.");
    },

    saveSoldierForm: function (e) {
      e.preventDefault();
      var fullName = document.getElementById("solName").value.trim();
      var rankUnit = document.getElementById("solRankUnit").value.trim();
      var vehicleType = document.getElementById("solVehicle").value;
      var licenseNo = document.getElementById("solLicense").value.trim();
      var username = document.getElementById("solUser").value.trim() || generateTtkdUsername(fullName);
      var password = document.getElementById("solPass").value.trim() || "12345";
      if (!fullName) return;

      if (state.editingSoldierId) {
        state.soldiers = state.soldiers.map(function (s) {
          return s.id === state.editingSoldierId
            ? { id: s.id, fullName: fullName, rankUnit: rankUnit, vehicleType: vehicleType, licenseNo: licenseNo, username: username, password: password }
            : s;
        });
      } else {
        state.soldiers.push({
          id: "s_" + Date.now(),
          fullName: fullName,
          rankUnit: rankUnit,
          vehicleType: vehicleType,
          licenseNo: licenseNo,
          username: username,
          password: password
        });
      }
      saveJsonLS(LS_SOLDIERS, state.soldiers);
      document.getElementById("atgtSoldierModal").close();
      renderKpiStrip();
      renderTab3();
      renderTab2();
      showToast("Đã lưu hồ sơ quân nhân!");
    },

    changeFilter: function () {
      state.filterMonth = Number(document.getElementById("atgtMonthSel").value);
      state.filterYear = Number(document.getElementById("atgtYearSel").value);
      renderTab3();
    },

    exportCsv: function () {
      var m = state.filterMonth;
      var y = state.filterYear;
      var rows = state.records.filter(function (r) {
        return Number(r.month) === Number(m) && Number(r.year) === Number(y);
      });
      var oto = rows.filter(function (r) { return r.vehicleType === "Xe ô tô"; });
      var moto = rows.filter(function (r) { return r.vehicleType !== "Xe ô tô"; });

      var csvCell = function (v) { return "\"" + String(v == null ? "" : v).replace(/"/g, "\"\"") + "\""; };
      var lines = [];
      lines.push(["STT", "Họ và tên", "Cấp bậc, chức vụ, đơn vị", "Số GPLX", "Thời gian kiểm tra", "Phương pháp kiểm tra", "Tên đăng nhập", "Mật khẩu", "Lý thuyết (Điểm)", "Thực hành (Đạt/Không đạt)", "Ghi chú"].map(csvCell).join(","));

      var appendGroup = function (label, list) {
        lines.push(csvCell(label));
        list.forEach(function (r, idx) {
          var sol = state.soldiers.find(function (s) { return s.id === r.soldierId; }) || {};
          lines.push([
            idx + 1, sol.fullName || "", sol.rankUnit || "", sol.licenseNo || "",
            r.testDate, r.method, sol.username || "", sol.password || "12345",
            r.theoryScore || "", r.practiceResult, r.note || ""
          ].map(csvCell).join(","));
        });
      };
      appendGroup("I. Xe ô tô", oto);
      appendGroup("II. Xe mô tô", moto);

      var blob = new Blob(["\uFEFF" + lines.join("\r\n")], { type: "text/csv;charset=utf-8;" });
      var a = document.createElement("a");
      a.href = URL.createObjectURL(blob);
      a.download = "BaoCao_ATGT_PhuLucV_T" + m + "_" + y + ".csv";
      a.click();
      showToast("Đã xuất file CSV Phụ lục V!");
    },

    printReport: function () { window.print(); },

    backupJson: function () {
      var payload = { exportedAt: new Date().toISOString(), soldiers: state.soldiers, records: state.records };
      var blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json;charset=utf-8" });
      var a = document.createElement("a");
      a.href = URL.createObjectURL(blob);
      a.download = "SaoLuu_ATGT_BDBP_" + new Date().toISOString().slice(0, 10) + ".json";
      a.click();
      showToast("Đã tải file sao lưu JSON!");
    },

    openPresenter: function (startIdx) {
      state.presIdx = typeof startIdx === "number" ? startIdx : 0;
      renderPresenterSlide();
      var dlg = document.getElementById("atgtPresenterDialog");
      if (dlg) dlg.showModal();
    },

    stepPresenter: function (delta) {
      state.presIdx = (state.presIdx + delta + DOCS_LIST.length) % DOCS_LIST.length;
      renderPresenterSlide();
    },

    closePresenter: function () {
      var dlg = document.getElementById("atgtPresenterDialog");
      if (dlg) dlg.close();
    }
  };

  // ==================== INIT ====================
  function init() {
    var solNameInp = document.getElementById("solName");
    if (solNameInp) {
      solNameInp.addEventListener("input", function () {
        if (!state.editingSoldierId) {
          document.getElementById("solUser").value = generateTtkdUsername(solNameInp.value);
        }
      });
    }

    var customQ = null;
    try {
      var raw = localStorage.getItem(LS_CUSTOM_Q);
      if (raw) {
        var parsed = JSON.parse(raw);
        if (Array.isArray(parsed) && parsed.length) customQ = parsed;
      }
    } catch (_e) {}

    if (customQ) {
      state.questions = customQ;
      renderKpiStrip();
      renderTab1();
    } else {
      fetch("./data/atgt_questions.json")
        .then(function (r) { return r.json(); })
        .then(function (arr) {
          state.questions = Array.isArray(arr) ? arr : [];
          renderKpiStrip();
          renderTab1();
        })
        .catch(function () {
          state.questions = [];
          renderKpiStrip();
          renderTab1();
        });
    }
    renderTab2();
    renderTab3();
    renderTab4();
  }

  document.addEventListener("DOMContentLoaded", init);
})();
