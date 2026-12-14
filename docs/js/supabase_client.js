(function () {
  "use strict";

  // Có thể điền sẵn URL & Anon Key mặc định hoặc truyền qua link ?u=...&k=... từ App Admin
  var DEFAULT_SB_URL = "https://sxwehlskiviuafkptaea.supabase.co";
  var DEFAULT_SB_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InN4d2VobHNraXZpdWFma3B0YWVhIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTY3MjA1NzgsImV4cCI6MjExMjI5NjU3OH0._BdzWpJkksLm4kVr7jlJ1Lr9n-FbBkFp6pFU_auNGZc";

  function getConfig() {
    var params = new URLSearchParams(window.location.search);
    var u = params.get("u");
    var k = params.get("k");
    var rawUnit = params.get("unit");
    if (u && k) {
      try {
        localStorage.setItem("bdbp_sb_url", u);
        localStorage.setItem("bdbp_sb_key", k);
      } catch (_e) {}
    }
    var unitId = "";
    if (rawUnit !== null) {
      unitId = rawUnit.trim().toLowerCase().replace(/[^a-z0-9_-]/g, "");
      try {
        if (unitId) sessionStorage.setItem("bdbp_unit_id", unitId);
        else sessionStorage.removeItem("bdbp_unit_id");
      } catch (_e) {}
    } else if (u && k) {
      // Link App Chủ không có ?unit= -> reset về phòng mặc định
      try { sessionStorage.removeItem("bdbp_unit_id"); } catch (_e) {}
    } else {
      try { unitId = sessionStorage.getItem("bdbp_unit_id") || ""; } catch (_e) {}
    }
    var url = "";
    var key = "";
    try {
      url = u || localStorage.getItem("bdbp_sb_url") || DEFAULT_SB_URL;
      key = k || localStorage.getItem("bdbp_sb_key") || DEFAULT_SB_KEY;
    } catch (_e) {
      url = u || DEFAULT_SB_URL;
      key = k || DEFAULT_SB_KEY;
    }
    var rowId = unitId ? ("unit_" + unitId) : "default";
    return {
      url: (url || "").replace(/\/+$/, ""),
      key: (key || "").trim(),
      unitId: unitId,
      rowId: rowId
    };
  }

  function sha256Hex(str) {
    if (window.crypto && window.crypto.subtle) {
      var enc = new TextEncoder().encode(str);
      return window.crypto.subtle.digest("SHA-256", enc).then(function (buf) {
        return Array.from(new Uint8Array(buf)).map(function (b) {
          return b.toString(16).padStart(2, "0");
        }).join("");
      });
    }
    // Fallback nhẹ nếu chạy trên HTTP không có crypto.subtle
    var h = 2166136261;
    for (var i = 0; i < str.length; i++) {
      h ^= str.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return Promise.resolve((h >>> 0).toString(16));
  }

  function mergeMasterWeapons(unitWeapons, masterWeapons) {
    if (!Array.isArray(masterWeapons) || !masterWeapons.length) return unitWeapons || [];
    if (!Array.isArray(unitWeapons) || !unitWeapons.length) return masterWeapons;
    var masterById = {};
    masterWeapons.forEach(function (mw) {
      if (mw && mw.id) masterById[mw.id] = mw;
    });
    return unitWeapons.map(function (uw) {
      if (!uw || !uw.id) return uw;
      var mw = masterById[uw.id];
      if ((!uw.linkedGlbUrl || !String(uw.linkedGlbUrl).trim()) && mw && mw.linkedGlbUrl) {
        return Object.assign({}, uw, {
          hasLinkedGlb: true,
          linkedGlbUrl: mw.linkedGlbUrl
        });
      }
      return uw;
    });
  }

  function fetchFreshSyncState(cfg) {
    var headers = {
      "apikey": cfg.key,
      "Authorization": "Bearer " + cfg.key
    };
    var endpoint = cfg.url + "/rest/v1/huanluyen_sync_state?id=eq." + encodeURIComponent(cfg.rowId) + "&select=*";
    var fetchUnit = fetch(endpoint, { headers: headers, cache: "no-store" }).then(function (res) {
      if (!res.ok) throw new Error("HTTP " + res.status);
      return res.json();
    });

    var resultPromise;
    if (cfg.rowId === "default") {
      resultPromise = fetchUnit.then(function (rows) {
        if (!rows || !rows.length) {
          return {
            access_code_hash: "",
            saban_json: { scenarios: [] },
            chambia_json: { soldiers: [], sessions: [] },
            weapons_3d_json: [],
            library_json: [],
            updated_at: null
          };
        }
        return rows[0];
      });
    } else {
      var masterEndpoint = cfg.url + "/rest/v1/huanluyen_sync_state?id=eq.default&select=weapons_3d_json";
      var fetchMaster = fetch(masterEndpoint, { headers: headers, cache: "no-store" })
        .then(function (res) { return res.ok ? res.json() : []; })
        .catch(function () { return []; });

      resultPromise = Promise.all([fetchUnit, fetchMaster]).then(function (results) {
        var rows = results[0];
        var masterRows = results[1];
        var masterWeapons = (masterRows && masterRows[0] && masterRows[0].weapons_3d_json) ? masterRows[0].weapons_3d_json : [];
        if (!rows || !rows.length) {
          return {
            access_code_hash: "",
            saban_json: { scenarios: [] },
            chambia_json: { soldiers: [], sessions: [] },
            weapons_3d_json: masterWeapons,
            library_json: [],
            updated_at: null
          };
        }
        var row = rows[0];
        row.weapons_3d_json = mergeMasterWeapons(row.weapons_3d_json, masterWeapons);
        return row;
      });
    }

    return resultPromise.then(function (state) {
      try {
        sessionStorage.setItem("bdbp_state_cache_" + cfg.rowId, JSON.stringify(state));
      } catch (_e) {}
      return state;
    });
  }

  function loadSyncState(forceRefresh) {
    var cfg = getConfig();
    if (!cfg.url || !cfg.key) {
      return Promise.reject(new Error("CHUA_CAU_HINH"));
    }
    var cacheKey = "bdbp_state_cache_" + cfg.rowId;
    if (!forceRefresh) {
      try {
        var raw = sessionStorage.getItem(cacheKey);
        if (raw) {
          var cached = JSON.parse(raw);
          // Làm mới ngầm trong nền để lần chuyển trang hoặc thao tác tiếp theo luôn có dữ liệu mới nhất
          setTimeout(function () {
            fetchFreshSyncState(cfg).then(function (fresh) {
              if (fresh && cached && fresh.updated_at !== cached.updated_at) {
                try {
                  window.dispatchEvent(new CustomEvent("bdbp:state-updated", { detail: fresh }));
                } catch (_e2) {}
              }
            }).catch(function () {});
          }, 80);
          return Promise.resolve(cached);
        }
      } catch (_e) {}
    }
    return fetchFreshSyncState(cfg);
  }

  // Prefetch các trang khi người dùng chạm vào nút điều hướng để chuyển trang tức thì
  (function initNavPrefetch() {
    var prefetched = {};
    function prefetchUrl(href) {
      if (!href || prefetched[href] || href.indexOf("http") === 0 && href.indexOf(location.origin) !== 0) return;
      prefetched[href] = true;
      var l = document.createElement("link");
      l.rel = "prefetch";
      l.href = href;
      document.head.appendChild(l);
    }
    document.addEventListener("pointerdown", function (e) {
      var a = e.target && e.target.closest ? e.target.closest("a[href]") : null;
      if (a) prefetchUrl(a.getAttribute("href"));
    }, { passive: true });
    window.addEventListener("load", function () {
      setTimeout(function () {
        ["./index.html", "./3d.html", "./saban.html", "./chambia.html", "./atgt.html"].forEach(prefetchUrl);
      }, 600);
    });
  })();

  function ensureUnlocked(state, onUnlocked) {
    var cfg = getConfig();
    var unlockKey = "bdbp_online_unlocked_" + cfg.rowId;
    var reqHash = (state && state.access_code_hash) ? String(state.access_code_hash).trim() : "";
    if (!reqHash) {
      onUnlocked(state);
      return;
    }
    try {
      if (sessionStorage.getItem(unlockKey) === reqHash) {
        onUnlocked(state);
        return;
      }
    } catch (_e) {}

    var overlay = document.createElement("div");
    overlay.id = "bdbpLockOverlay";
    overlay.style.cssText = "position:fixed;inset:0;z-index:9999;background:rgba(9,14,12,0.96);backdrop-filter:blur(12px);display:flex;align-items:center;justify-content:center;padding:20px;font-family:system-ui,-apple-system,sans-serif;";
    overlay.innerHTML =
      '<div style="width:100%;max-width:380px;background:#111916;border:1px solid rgba(255,255,255,0.14);border-radius:20px;padding:24px;text-align:center;color:#F2F7F4;box-shadow:0 20px 50px rgba(0,0,0,0.5);">' +
        '<img src="./assets/bdbp_logo.png" alt="Logo BĐBP" style="width:56px;height:56px;border-radius:50%;border:2px solid #FBC02D;margin-bottom:12px;object-fit:cover;" />' +
        '<div style="font-size:16px;font-weight:800;margin-bottom:4px;">HUẤN LUYỆN SỐ BĐBP (ONLINE)</div>' +
        '<div style="font-size:12.5px;color:#8FA398;margin-bottom:16px;">Nhập Mã lớp học do Cán bộ cung cấp để truy cập</div>' +
        '<input id="bdbpPassInput" type="password" inputmode="text" placeholder="Nhập mã lớp học..." style="width:100%;padding:12px 14px;border-radius:12px;border:1px solid rgba(255,255,255,0.18);background:#17231E;color:#F2F7F4;font-size:15px;text-align:center;outline:none;margin-bottom:10px;" />' +
        '<div id="bdbpPassErr" style="font-size:12px;color:#EF4444;min-height:18px;margin-bottom:10px;font-weight:600;"></div>' +
        '<button id="bdbpPassBtn" style="width:100%;padding:12px;border-radius:12px;border:none;background:#10B981;color:#052014;font-size:14px;font-weight:800;cursor:pointer;">Xác nhận vào lớp</button>' +
      '</div>';
    document.body.appendChild(overlay);

    var inp = document.getElementById("bdbpPassInput");
    var err = document.getElementById("bdbpPassErr");
    var btn = document.getElementById("bdbpPassBtn");

    function tryUnlock() {
      var val = (inp.value || "").trim();
      if (!val) {
        err.textContent = "Vui lòng nhập mã lớp học.";
        return;
      }
      sha256Hex(val).then(function (h) {
        if (h === reqHash) {
          try { sessionStorage.setItem(unlockKey, reqHash); } catch (_e) {}
          overlay.remove();
          onUnlocked(state);
        } else {
          err.textContent = "Mã lớp học chưa đúng. Vui lòng thử lại.";
          inp.focus();
        }
      });
    }

    btn.addEventListener("click", tryUnlock);
    inp.addEventListener("keydown", function (e) { if (e.key === "Enter") tryUnlock(); });
    setTimeout(function () { inp.focus(); }, 60);
  }

  window.BdbpOnline = {
    getConfig: getConfig,
    loadSyncState: loadSyncState,
    ensureUnlocked: ensureUnlocked
  };
})();
