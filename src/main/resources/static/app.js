/* Apna Burhanpur - frontend (pure HTML/CSS/JS, koi framework ya library nahi).
   Saara data Spring Boot ki API (/api/...) se aata hai. */
(function () {
  "use strict";

  var CITY = "burhanpur";
  var DEV_HINT = false; // Twilio Verify OTP is sent by SMS; never show a development OTP hint.
  var SITE = { phone: "+91 98765 43210", email: "info@apnaburhanpur.com" }; // <-- apni asli details yahan badlein
  var CATEGORIES = [], AREAS = [];
  var GRADS = [
    "linear-gradient(135deg,#f97316,#7c2d12)", "linear-gradient(135deg,#2563eb,#1e1b4b)",
    "linear-gradient(135deg,#ec4899,#831843)", "linear-gradient(135deg,#16a34a,#14532d)",
    "linear-gradient(135deg,#7c3aed,#2e1065)", "linear-gradient(135deg,#0891b2,#083344)",
    "linear-gradient(135deg,#f59e0b,#78350f)", "linear-gradient(135deg,#dc2626,#450a0a)"
  ];
  var TILE_COLORS = ["#fde7d3", "#dbeafe", "#fce7f3", "#dcfce7", "#ede9fe", "#cffafe", "#fef3c7", "#fee2e2"];

  /* ---------- LOGIN STORAGE ---------- */
  var Auth = {
    token: function () { try { return localStorage.getItem("ab_token") || ""; } catch (e) { return ""; } },
    user: function () { try { return JSON.parse(localStorage.getItem("ab_user") || "null"); } catch (e) { return null; } },
    set: function (t, u) { try { localStorage.setItem("ab_token", t); localStorage.setItem("ab_user", JSON.stringify(u)); } catch (e) {} },
    clear: function () { try { localStorage.removeItem("ab_token"); localStorage.removeItem("ab_user"); } catch (e) {} }
  };

  /* ---------- API ---------- */
  function api(method, url, body, isForm) {
    var headers = {}, opt = { method: method, headers: headers };
    var needsLogin = /^\/api\/(owner|user|admin)\//.test(url) || url === "/api/auth/me";
    var t = Auth.token();
    if (needsLogin && t) headers.Authorization = "Bearer " + t;
    if (body && !isForm) { headers["Content-Type"] = "application/json"; opt.body = JSON.stringify(body); }
    if (body && isForm) opt.body = body;
    return fetch(url, opt).catch(function () {
      var e = new Error("Server se connect nahi ho paya. Spring Boot chal raha hai? (http://localhost:8081) - /status.html kholkar check karein");
      e.status = 0; throw e;
    }).then(function (r) {
      if (r.status === 204) return {};
      return r.json().catch(function () { return {}; }).then(function (d) {
        if (r.status === 401 && needsLogin) { Auth.clear(); updateNav(); }
        if (!r.ok) {
          var msg = d.error || (r.status === 401 ? "Pehle login karein" : r.status === 403 ? "Is kaam ki ijazat nahi hai" : "Kuch gadbad ho gayi");
          var e = new Error(msg + " [" + r.status + " " + method + " " + url + "]"); e.status = r.status; throw e;
        }
        return d;
      });
    });
  }
  function qs(o) {
    return Object.keys(o).filter(function (k) { return o[k] !== "" && o[k] != null; })
      .map(function (k) { return encodeURIComponent(k) + "=" + encodeURIComponent(o[k]); }).join("&");
  }

  /* ---------- HELPERS ---------- */
  var $ = function (s, el) { return (el || document).querySelector(s); };
  var $$ = function (s, el) { return Array.prototype.slice.call((el || document).querySelectorAll(s)); };
  function esc(s) { return String(s == null ? "" : s).replace(/[&<>"']/g, function (c) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]; }); }
  function grad(id) { return GRADS[Math.abs(Number(id) || 0) % GRADS.length]; }
  function stars(r) { var f = Math.round(r); return "★★★★★".slice(0, f) + "☆☆☆☆☆".slice(0, 5 - f); }
  function toast(msg) { var t = $("#toast"); t.textContent = msg; t.classList.add("show"); clearTimeout(toast.t); toast.t = setTimeout(function () { t.classList.remove("show"); }, 3000); }
  function phone91(p) { var d = String(p || "").replace(/\D/g, ""); if (d.length === 10) d = "91" + d; return d; }
  function ago(iso) {
    var s = (Date.now() - new Date(iso).getTime()) / 1000;
    if (s < 60) return "Just now"; if (s < 3600) return Math.floor(s / 60) + " min ago"; if (s < 86400) return Math.floor(s / 3600) + " hours ago";
    if (s < 2592000) return Math.floor(s / 86400) + " days ago"; return new Date(iso).toLocaleDateString();
  }
  function loading(app) { app.innerHTML = '<div class="empty"><div class="big">⏳</div><p>Load ho raha hai...</p></div>'; }
  function errorBox(app, e) { app.innerHTML = '<div class="empty"><div class="big">⚠️</div><p>' + esc(e.message || "Server se connect nahi ho paya") + '</p><p><a class="link" href="" onclick="location.reload();return false">Dobara try karein</a></p></div>'; }
  function go(url) { location.hash = url; }
  function parseHash() {
    var h = location.hash.replace(/^#\/?/, "") || "home";
    var parts = h.split("?"), path = parts[0].split("/"), q = {};
    (parts[1] || "").split("&").forEach(function (kv) { if (!kv) return; var p = kv.split("="); q[decodeURIComponent(p[0])] = decodeURIComponent((p[1] || "").replace(/\+/g, " ")); });
    return { name: path[0] || "home", id: path[1] ? decodeURIComponent(path[1]) : "", q: q };
  }
  function mount3d(sel) { try { if (window.ABScene) window.ABScene.mount($(sel)); } catch (e) {} }
  var RT = 0; // har naye page par badhta hai, purane (der se aaye) jawab ignore karne ke liye

  /* ---------- COMPONENTS ---------- */
  function catById(id) { return CATEGORIES.filter(function (c) { return c.id === id; })[0]; }
  function catLabel(b) { return b.category || b.customCategory || "Business"; }
  function catIcon(b) { var c = catById(b.categoryId); return (c && c.icon) || "🏪"; }
  function catOptions(sel) {
    return '<option value="">All Categories</option>' + CATEGORIES.map(function (c) { return '<option value="' + esc(c.slug) + '"' + (sel === c.slug ? " selected" : "") + ">" + esc(c.name) + "</option>"; }).join("");
  }
  function areaOptions(sel, first) {
    return '<option value="">' + first + '</option>' + AREAS.map(function (a) { return '<option value="' + a.id + '"' + (String(sel) === String(a.id) ? " selected" : "") + ">" + esc(a.name) + "</option>"; }).join("");
  }
  function mainPhoto(b) { return b.photos && b.photos.length ? b.photos[0].url : ""; }
  function thumbHtml(b) {
    var p = mainPhoto(b);
    return p ? '<div class="thumb" style="background:#eef1f7"><img src="' + esc(p) + '" alt="' + esc(b.name) + '" loading="lazy"></div>'
      : '<div class="thumb" style="background:' + grad(b.id) + '">' + esc(catIcon(b)) + '</div>';
  }
  function waLink(b) { return "https://wa.me/" + phone91(b.whatsapp || b.phone) + "?text=" + encodeURIComponent("Hello, mujhe " + b.name + " ke baare mein jaankari chahiye (Apna Burhanpur se)."); }
  function dirLink(b) { return "https://www.google.com/maps/search/?api=1&query=" + encodeURIComponent(b.name + " " + (b.address || b.area || "") + " Burhanpur"); }
  function bizCard(b) {
    return '<article class="biz-card"><div class="biz-top" data-open="' + esc(b.slug) + '">' + thumbHtml(b) +
      '<div class="biz-info"><h3>' + esc(b.name) + (b.verified ? ' <span class="verified" title="Verified">✔</span>' : "") + '</h3>' +
      '<div class="sub">' + esc(catLabel(b)) + (b.featured ? ' <span class="tag t-feat">⭐ Featured</span>' : "") + '</div>' +
      '<div class="loc">📍 ' + esc(b.area || "") + '</div></div></div>' +
      '<div class="biz-actions"><a class="btn btn-green" href="tel:+' + phone91(b.phone) + '">📞 Call</a>' +
      '<a class="btn btn-green" style="background:#1fa855" href="' + waLink(b) + '" target="_blank" rel="noopener">💬 WhatsApp</a>' +
      '<a class="btn btn-blue" href="' + dirLink(b) + '" target="_blank" rel="noopener">➤ Direction</a></div></article>';
  }
  function bindCards(root) { $$("[data-open]", root).forEach(function (el) { el.addEventListener("click", function () { go("#/business/" + encodeURIComponent(el.getAttribute("data-open"))); }); }); }
  function footerHtml() {
    return '<section class="cta"><div class="shop">🏪</div><h2>Is your business<br>in Burhanpur?</h2>' +
      '<p>Get your business listed on Apna Burhanpur and reach more local customers. Listing bilkul free hai.</p>' +
      '<a class="btn btn-orange btn-block" href="#/add">Add Your Business →</a></section>' +
      '<footer class="footer"><a class="logo" href="#/home"><span class="pin"></span><span class="logo-text light"><b>Apna</b><b class="o">Burhanpur</b></span></a>' +
      '<div class="tag">Burhanpur Ka Har Business, Ek Jagah</div>' +
      '<div class="links"><a href="#/about">About</a><a href="#/contact">Contact</a><a href="#/add">Add Business</a></div>' +
      '<small>© ' + new Date().getFullYear() + ' Apna Burhanpur. All rights reserved.</small></footer>';
  }
  function bannersHtml(list) {
    if (!list || !list.length) return "";
    return '<div class="banners">' + list.map(function (b) {
      var img = '<img src="' + esc(b.imageUrl) + '" alt="' + esc(b.title) + '" loading="lazy">';
      return b.linkUrl ? '<a href="' + esc(b.linkUrl) + '" target="_blank" rel="noopener">' + img + '</a>' : '<div>' + img + '</div>';
    }).join("") + '</div>';
  }

  /* ---------- PAGES ---------- */
  function pageHome(app) {
    var my = RT; loading(app);
    api("GET", "/api/public/" + CITY + "/home").then(function (h) {
      if (my !== RT) return;
      var cats = CATEGORIES.slice(0, 8).map(function (c, i) {
        return '<a class="cat-tile" href="#/businesses?cat=' + encodeURIComponent(c.slug) + '"><span class="cat-ico" style="background:' + TILE_COLORS[i % TILE_COLORS.length] + '">' + esc(c.icon || "🏪") + '</span>' + esc(c.name) + '</a>';
      }).join("");
      var list = h.featured.length ? h.featured : h.latest;
      app.innerHTML =
        '<section class="hero"><canvas class="hero3d"></canvas><div class="hero-in"><h1>Burhanpur Ka Har<br>Business, Ek Jagah</h1><p>Find local businesses, shops &amp; services in Burhanpur.</p></div></section>' +
        '<form class="search-card" id="homeSearch"><div class="field">🔍<input id="hq" type="search" placeholder="Search businesses..." autocomplete="off"></div>' +
        '<div class="row" style="margin-top:8px"><div class="field">📍<select id="hl" style="border:0;height:40px;flex:1">' + areaOptions("", "Location") + '</select></div><button class="go" type="submit" aria-label="Search">🔍</button></div></form>' +
        bannersHtml(h.banners) +
        '<section class="section"><div class="section-head"><h2>Explore Categories</h2><a class="link" href="#/categories">View All →</a></div><div class="cat-grid">' + cats + '</div></section>' +
        '<section class="section"><div class="section-head"><h2>' + (h.featured.length ? "Featured Businesses" : "New Businesses") + '</h2><a class="link" href="#/businesses">View All →</a></div>' +
        (list.length ? '<div class="biz-list" style="padding:0">' + list.map(bizCard).join("") + '</div>' :
          '<div class="empty"><div class="big">🏪</div><p>Abhi koi business listed nahi hai.<br>Sabse pehle apni business add karein!</p><p style="margin-top:12px"><a class="btn btn-orange" href="#/add">Add Your Business</a></p></div>') + '</section>' +
        footerHtml();
      mount3d(".hero3d");
      $("#homeSearch").addEventListener("submit", function (e) {
        e.preventDefault(); go("#/businesses?" + qs({ q: $("#hq").value.trim(), area: $("#hl").value }));
      });
      bindCards(app);
    }).catch(function (e) { if (my === RT) errorBox(app, e); });
  }

  function pageCategories(app) {
    app.innerHTML = '<h1 class="page-title">All Categories</h1><div class="cat-list">' +
      CATEGORIES.map(function (c, i) {
        return '<a class="cat-item" href="#/businesses?cat=' + encodeURIComponent(c.slug) + '"><span class="cat-ico" style="background:' + TILE_COLORS[i % TILE_COLORS.length] + '">' + esc(c.icon || "🏪") + '</span>' +
          '<span class="t"><b>' + esc(c.name) + '</b></span><span class="arrow">›</span></a>';
      }).join("") + "</div>";
  }

  function pageBusinesses(app, q) {
    var my = RT, seq = 0;
    var st = { q: q.q || "", cat: q.cat || "", area: q.area || "", page: 0, pages: 0, total: 0, items: [], busy: false };
    app.innerHTML = '<h1 class="page-title">' + (st.q ? "Search Results" : "All Businesses") + '</h1>' +
      '<div class="filters"><div class="field">🔍<input id="fq" type="search" placeholder="Search businesses..." value="' + esc(st.q) + '" autocomplete="off"><button id="fclear" type="button" style="display:' + (st.q ? "block" : "none") + '" aria-label="Clear">✕</button></div>' +
      '<div class="row"><select id="fc">' + catOptions(st.cat) + '</select><select id="fl">' + areaOptions(st.area, "Location") + '</select></div></div>' +
      '<div class="result-count" id="rc"></div><div class="biz-list" id="bl"></div><button class="btn btn-ghost more" id="more" style="display:none">Aur dikhayein</button>';
    function draw() {
      $("#rc").innerHTML = st.q ? 'Showing <b>' + st.total + '</b> results for "<b>' + esc(st.q) + '</b>"' : 'Showing <b>' + st.total + '</b> businesses';
      $("#bl").innerHTML = st.items.length ? st.items.map(bizCard).join("") :
        '<div class="empty"><div class="big">🔎</div><p>Koi business nahi mila.<br>Dusra keyword ya category try karein.</p><p style="margin-top:12px"><a class="btn btn-orange" href="#/add">Apni business add karein</a></p></div>';
      bindCards($("#bl"));
      $("#fclear").style.display = st.q ? "block" : "none";
      $("#more").style.display = st.page + 1 < st.pages ? "block" : "none";
    }
    function fetchPage(reset) {
      if (reset) { st.page = 0; st.items = []; }
      var id = ++seq;
      api("GET", "/api/public/" + CITY + "/businesses?" + qs({ q: st.q, category: st.cat, areaId: st.area, page: st.page, size: 12 })).then(function (d) {
        if (id !== seq || my !== RT) return;
        st.items = st.items.concat(d.items); st.total = d.totalItems; st.pages = d.totalPages; draw();
      }).catch(function (e) { if (id === seq && my === RT) $("#bl").innerHTML = '<div class="empty"><p>' + esc(e.message) + '</p></div>'; });
    }
    var timer;
    $("#fq").addEventListener("input", function (e) { st.q = e.target.value.trim(); clearTimeout(timer); timer = setTimeout(function () { fetchPage(true); }, 250); });
    $("#fc").addEventListener("change", function (e) { st.cat = e.target.value; fetchPage(true); });
    $("#fl").addEventListener("change", function (e) { st.area = e.target.value; fetchPage(true); });
    $("#fclear").addEventListener("click", function () { $("#fq").value = ""; st.q = ""; fetchPage(true); $("#fq").focus(); });
    $("#more").addEventListener("click", function () { st.page++; fetchPage(false); });
    fetchPage(true);
    if (q.focus) $("#fq").focus();
  }

  function pageDetail(app, slug, q) {
    var my = RT; loading(app);
    api("GET", "/api/public/" + CITY + "/businesses/" + encodeURIComponent(slug)).then(function (b) {
      if (my !== RT) return;
      var photos = b.photos || [];
      var gStyle = photos.length ? "background:#0f2a5c url('" + esc(photos[0].url) + "') center/cover" : "background:" + grad(b.id);
      app.innerHTML =
        '<div class="gallery" id="gal" style="' + gStyle + '"><button class="back" id="back" aria-label="Back">←</button><button class="share" id="share" aria-label="Share">⤴</button>' + (photos.length ? "" : esc(catIcon(b))) + '</div>' +
        (photos.length > 1 ? '<div class="thumbs" id="thumbs">' + photos.map(function (p, i) { return '<img src="' + esc(p.url) + '" alt="" data-i="' + i + '"' + (i === 0 ? ' class="on"' : "") + '>'; }).join("") + '</div>' : "") +
        '<div class="detail-head"><h1>' + esc(b.name) + (b.verified ? ' <span class="verified">✔</span>' : "") + '</h1><span class="pill">' + esc(catLabel(b)) + '</span>' +
        (b.featured ? '<span class="tag t-feat">⭐ Featured</span>' : "") +
        '<div class="loc" style="padding:8px 0 10px">📍 ' + esc(b.area || "") + ', Burhanpur</div></div>' +
        '<div class="detail-actions"><a class="btn btn-green" href="tel:+' + phone91(b.phone) + '">📞 Call</a><a class="btn btn-green" style="background:#1fa855" href="' + waLink(b) + '" target="_blank" rel="noopener">💬 WhatsApp</a><a class="btn btn-blue" href="' + dirLink(b) + '" target="_blank" rel="noopener">➤ Direction</a></div>' +
        '<div class="tabs" id="tabs"><button data-t="about" class="active">About</button><button data-t="reviews">Reviews</button></div><div id="tabBody"></div>';
      document.title = b.name + " - Apna Burhanpur";

      var views = {
        about: function () {
          return '<div class="panel"><h3>About Us</h3><p style="white-space:pre-wrap">' + esc(b.description) + '</p></div>' +
            '<div class="panel"><h3>Business Hours</h3><p>🕒 ' + esc(b.timing || "Jaankari jald hi add hogi") + '</p></div>' +
            '<div class="panel"><h3>Contact</h3><p>📞 +' + esc(phone91(b.phone)) + '<br>📍 ' + esc(b.address || b.area || "") + ', Burhanpur</p></div>';
        },
        reviews: function () {
          var form;
          if (!Auth.token()) {
            form = '<p>Review likhne ke liye pehle login karein.</p><a class="btn btn-blue btn-block" href="#/login?next=' + encodeURIComponent("business/" + b.slug + "?tab=reviews") + '">Login karein</a>';
          } else {
            form = '<form id="rf"><div class="fg"><label>Rating</label><select id="rs"><option value="5">★★★★★ (5)</option><option value="4">★★★★ (4)</option><option value="3">★★★ (3)</option><option value="2">★★ (2)</option><option value="1">★ (1)</option></select></div>' +
              '<div class="fg"><label>Review</label><textarea id="rt" maxlength="500" placeholder="Apna experience likhein..."></textarea></div>' +
              '<button class="btn btn-blue btn-block" type="submit">Submit Review</button></form>';
          }
          return '<div class="panel"><h3>Write a Review</h3>' + form + '</div><div class="panel" id="revList"><h3>Reviews</h3><p>Load ho raha hai...</p></div>';
        }
      };
      function fillReviews() {
        api("GET", "/api/public/" + CITY + "/businesses/" + encodeURIComponent(b.slug) + "/reviews").then(function (r) {
          var l = $("#revList"); if (!l) return;
          l.innerHTML = '<h3>Reviews (' + r.count + ')' + (r.count ? ' · <span class="s" style="color:#f5a623">★</span> ' + r.average.toFixed(1) : "") + '</h3>' +
            (r.reviews.length ? r.reviews.map(function (x) { return '<div class="review"><b>' + esc(x.userName) + '</b><span class="s">' + stars(x.rating) + '</span><p>' + esc(x.comment || "") + '</p><small>' + ago(x.createdAt) + '</small></div>'; }).join("") : "<p>Abhi koi review nahi. Pehle aap likhein!</p>");
        }).catch(function () { var l = $("#revList"); if (l) l.innerHTML = "<p>Reviews load nahi ho paye.</p>"; });
      }
      function show(t) {
        $$("#tabs button").forEach(function (x) { x.classList.toggle("active", x.getAttribute("data-t") === t); });
        $("#tabBody").innerHTML = views[t]();
        if (t === "reviews") {
          fillReviews();
          var rf = $("#rf");
          if (rf) rf.addEventListener("submit", function (e) {
            e.preventDefault();
            var btn = e.target.querySelector("button"); btn.disabled = true;
            api("POST", "/api/user/" + CITY + "/businesses/" + encodeURIComponent(b.slug) + "/reviews", { rating: +$("#rs").value, comment: $("#rt").value.trim() })
              .then(function () { toast("Review submit ho gaya ✔"); $("#rt").value = ""; fillReviews(); })
              .catch(function (er) { toast(er.message); })
              .then(function () { btn.disabled = false; });
          });
        }
      }
      $("#tabs").addEventListener("click", function (e) { var t = e.target.getAttribute("data-t"); if (t) show(t); });
      var th = $("#thumbs");
      if (th) th.addEventListener("click", function (e) {
        var i = e.target.getAttribute("data-i"); if (i == null) return;
        $("#gal").style.background = "#0f2a5c url('" + photos[+i].url + "') center/cover";
        $$("#thumbs img").forEach(function (x) { x.classList.toggle("on", x === e.target); });
      });
      $("#back").addEventListener("click", function () { if (history.length > 1) history.back(); else go("#/businesses"); });
      $("#share").addEventListener("click", function () {
        var url = location.href;
        if (navigator.share) navigator.share({ title: b.name, text: b.name + " - Apna Burhanpur", url: url }).catch(function () {});
        else if (navigator.clipboard) navigator.clipboard.writeText(url).then(function () { toast("Link copy ho gaya"); });
        else toast(url);
      });
      show(q && q.tab === "reviews" ? "reviews" : "about");
    }).catch(function (e) {
      if (my !== RT) return;
      app.innerHTML = '<div class="empty"><div class="big">😕</div><p>Ye business nahi mila ya abhi review mein hai.</p><p><a class="link" href="#/businesses">← Sab businesses dekhein</a></p></div>';
    });
  }

  /* ---------- LOGIN (OTP) ---------- */
  function pageLogin(app, q) {
    var portal = q.role === "OWNER" ? "OWNER" : "CLIENT", next = q.next || (portal === "OWNER" ? "my" : "home"), mobile = "", timer = null, useFb = false, otpRequestId = "";
    // Pehle check (galat login page par SMS na jaye), phir Firebase (asli SMS) ya purana OTP
    function sendCode(m) {
      return api("POST", "/api/auth/check-login", { mobile: m, role: portal }).then(function () {
        return window.ABPhone ? ABPhone.init().catch(function () { return false; }) : false;
      }).then(function (fb) {
        useFb = !!fb;
        return fb ? ABPhone.send(m) : api("POST", "/api/auth/send-otp", { mobile: m, role: portal });
      });
    }
    var INFO = {
      CLIENT: { t: "Customer Login", s: "Review likhne ke liye apne mobile number se login karein." },
      OWNER: { t: "Owner Login", s: "Apni business add ya edit karne ke liye login karein." }
    };
    function tabs() {
      return '<div class="login-tabs">' +
        '<button type="button" data-p="CLIENT" class="' + (portal === "CLIENT" ? "on" : "") + '">👤 Customer</button>' +
        '<button type="button" data-p="OWNER" class="' + (portal === "OWNER" ? "on" : "") + '">🏪 Owner</button>' +
        '<a href="admin.html">🛡️ Admin</a></div>';
    }
    function bindTabs() {
      $$(".login-tabs button").forEach(function (b) {
        b.addEventListener("click", function () { portal = b.getAttribute("data-p"); next = q.next || (portal === "OWNER" ? "my" : "home"); stepMobile(); });
      });
    }
    function stepMobile() {
      clearInterval(timer);
      app.innerHTML = '<div class="login-wrap"><canvas class="login3d"></canvas><div class="login-card">' + tabs() +
        '<h1 class="page-title">' + INFO[portal].t + '</h1><p class="page-sub">' + INFO[portal].s + '</p>' +
        '<form class="form" id="lf" novalidate>' +
        '<div class="fg" data-k="m"><label>Mobile Number <i>*</i></label><input id="l_m" type="tel" inputmode="numeric" maxlength="10" placeholder="10 digit mobile number" value="' + esc(mobile) + '"><div class="err">Sahi 10 digit ka mobile number likhein</div></div>' +
        '<button class="btn btn-blue btn-block" type="submit">OTP Bhejein</button></form></div></div>';
      bindTabs(); mount3d(".login3d");
      $("#l_m").addEventListener("input", function (e) { e.target.value = e.target.value.replace(/\D/g, ""); });
      $("#lf").addEventListener("submit", function (e) {
        e.preventDefault();
        var m = $("#l_m").value.trim();
        var bad = !/^[6-9]\d{9}$/.test(m);
        $('[data-k="m"]').classList.toggle("bad", bad); if (bad) return;
        var btn = e.target.querySelector("button[type=submit]"); btn.disabled = true;
        sendCode(m).then(function (result) { mobile = m; otpRequestId = useFb ? "" : (result && result.requestId || ""); stepOtp(); })
          .catch(function (er) { toast(er.message); btn.disabled = false; });
      });
    }
    function stepOtp() {
      app.innerHTML = '<div class="login-wrap"><canvas class="login3d"></canvas><div class="login-card">' +
        '<h1 class="page-title">OTP daalein</h1><p class="page-sub">+91 ' + esc(mobile) + ' par 6 digit ka OTP bheja gaya hai.</p>' +
        (DEV_HINT && !useFb ? '<div class="devhint">🧪 Testing mode: SMS band ho to OTP STS ki <b>Console</b> mein dikhega.</div>' : "") +
        '<form class="form" id="of" novalidate>' +
        '<div class="fg" data-k="o"><label>OTP <i>*</i></label><input id="l_o" type="tel" inputmode="numeric" autocomplete="one-time-code" maxlength="6" placeholder="6 digit OTP"><div class="err">6 digit ka OTP likhein</div></div>' +
        '<div class="fg"><label>Aapka naam (optional)</label><input id="l_n" maxlength="60" placeholder="Naam"></div>' +
        '<button class="btn btn-blue btn-block" type="submit">Login</button>' +
        '<p style="text-align:center;margin-top:12px"><a class="link" href="" id="back1">← Number badlein</a> &nbsp;•&nbsp; <a class="link" href="" id="resend">OTP dobara bhejein</a> <small id="cd"></small></p></form></div></div>';
      mount3d(".login3d");
      var left = 30; $("#resend").style.pointerEvents = "none"; $("#resend").style.opacity = ".4";
      timer = setInterval(function () {
        left--; var cd = $("#cd"); if (!cd) { clearInterval(timer); return; }
        if (left <= 0) { clearInterval(timer); cd.textContent = ""; $("#resend").style.pointerEvents = ""; $("#resend").style.opacity = ""; } else cd.textContent = "(" + left + "s)";
      }, 1000);
      $("#resend").addEventListener("click", function (e) {
        e.preventDefault();
        sendCode(mobile).then(function (result) { if (!useFb) otpRequestId = result && result.requestId || ""; toast("Naya OTP bhej diya"); stepOtp(); }).catch(function (er) { toast(er.message); });
      });
      $("#l_o").addEventListener("input", function (e) { e.target.value = e.target.value.replace(/\D/g, ""); });
      $("#l_o").focus();
      $("#back1").addEventListener("click", function (e) { e.preventDefault(); stepMobile(); });
      $("#of").addEventListener("submit", function (e) {
        e.preventDefault();
        var otp = $("#l_o").value.trim(), bad = !/^\d{6}$/.test(otp);
        $('[data-k="o"]').classList.toggle("bad", bad); if (bad) return;
        var body = { mobile: mobile, otp: otp, role: portal, requestId: otpRequestId }, name = $("#l_n").value.trim();
        if (name) body.name = name;
        var btn = e.target.querySelector("button[type=submit]"); btn.disabled = true;
        var call = useFb
          ? ABPhone.confirm(otp).then(function (tok) { return api("POST", "/api/auth/firebase-login", { idToken: tok, role: portal, name: name || null }); })
          : api("POST", "/api/auth/verify-otp", body);
        call.then(function (d) {
          clearInterval(timer); Auth.set(d.token, d.user); updateNav(); toast("Login ho gaya ✔");
          go("#/" + next);
        }).catch(function (er) { toast(er.message); btn.disabled = false; });
      });
    }
    stepMobile();
  }

  /* ---------- OWNER: ADD / EDIT BUSINESS ---------- */
  function shrinkToBlob(file) {
    return new Promise(function (resolve, reject) {
      if (!/^image\/(jpeg|png|webp)$/.test(file.type)) return reject(new Error("Sirf JPG, PNG ya WEBP photo chunein"));
      var url = URL.createObjectURL(file), img = new Image();
      img.onerror = function () { URL.revokeObjectURL(url); reject(new Error("Ye photo khul nahi rahi")); };
      img.onload = function () {
        URL.revokeObjectURL(url);
        var max = 1400, k = Math.min(1, max / Math.max(img.width, img.height));
        var c = document.createElement("canvas"); c.width = Math.round(img.width * k); c.height = Math.round(img.height * k);
        c.getContext("2d").drawImage(img, 0, 0, c.width, c.height);
        c.toBlob(function (b) { b ? resolve(b) : reject(new Error("Photo chhoti nahi ho payi")); }, "image/jpeg", 0.85);
      };
      img.src = url;
    });
  }

  function pageForm(app, editId, q) {
    var my = RT;
    if (!Auth.token()) { go("#/login?role=OWNER&next=" + encodeURIComponent(editId ? "edit/" + editId : "add")); return; }
    var u = Auth.user() || {};
    if (u.role === "CLIENT") {
      app.innerHTML = '<h1 class="page-title">Owner Login chahiye</h1><p class="page-sub">Aap abhi customer ke roop mein login hain. Business add karne ke liye owner ke roop mein dobara login karein (wahi mobile number chalega).</p>' +
        '<div style="padding:0 16px"><a class="btn btn-orange btn-block" href="#/login?role=OWNER&next=' + encodeURIComponent(editId ? "edit/" + editId : "add") + '">Owner ke roop mein login karein</a></div>';
      return;
    }
    var cur = null;
    function field(k, label, req, input) { return '<div class="fg" data-k="' + k + '"><label>' + label + (req ? " <i>*</i>" : "") + '</label>' + input + '<div class="err"></div></div>'; }
    function photosBlock() {
      if (!cur) return "";
      var ps = cur.photos || [];
      return '<h3>Photos (max 5)</h3><div class="photo-grid" id="pg">' + ps.map(function (p) { return '<div class="ph"><img src="' + esc(p.url) + '" alt=""><button type="button" data-del="' + p.id + '" aria-label="Hatayein">✕</button></div>'; }).join("") + '</div>' +
        (ps.length < 5 ? '<input id="f_photo" type="file" accept="image/jpeg,image/png,image/webp" multiple>' : "<p>5 photos ho gayi hain.</p>");
    }
    function draw() {
      var d = cur || {};
      var catSel = d.categoryId ? String(d.categoryId) : (d.customCategory ? "other" : "");
      app.innerHTML = '<h1 class="page-title">' + (cur ? "Edit Business" : "Add Your Business") + '</h1>' +
        '<p class="page-sub">' + (cur ? "Business ki details badlein." : "List your business on Apna Burhanpur and reach more customers.") + '</p>' +
        '<form class="form" id="af" novalidate>' +
        (cur ? '<div class="note">⚠️ Edit karke save karne par listing dobara <b>review (PENDING)</b> mein chali jayegi, aur admin ke approve karne ke baad hi live hogi.<br>Abhi status: <b>' + esc(cur.status) + '</b></div>' :
          '<div class="note">📝 Listing bilkul free hai. Submit karne ke baad hum details check karenge aur approve hote hi aapki business website par live ho jayegi.</div>') +
        '<h3>Basic Information</h3>' +
        field("name", "Business Name", true, '<input id="f_name" maxlength="60" placeholder="Enter business name" value="' + esc(d.name) + '">') +
        field("cat", "Category", true, '<select id="f_cat"><option value="">Select category</option>' + CATEGORIES.map(function (c) { return '<option value="' + c.id + '"' + (catSel === String(c.id) ? " selected" : "") + ">" + esc(c.name) + "</option>"; }).join("") + '<option value="other"' + (catSel === "other" ? " selected" : "") + '>Other (apni category likhein)</option></select>') +
        '<div id="customWrap" style="display:' + (catSel === "other" ? "block" : "none") + '">' + field("custom", "Aapki category", true, '<input id="f_custom" maxlength="60" placeholder="e.g. Pet Shop" value="' + esc(d.customCategory) + '">') + '</div>' +
        field("desc", "Description", true, '<textarea id="f_desc" maxlength="500" placeholder="Enter business description...">' + esc(d.description) + '</textarea>') +
        '<h3>Contact Information</h3>' +
        field("phone", "Mobile Number", true, '<input id="f_phone" type="tel" inputmode="numeric" maxlength="10" placeholder="Enter mobile number" value="' + esc(d.phone) + '">') +
        field("wa", "WhatsApp Number", false, '<input id="f_wa" type="tel" inputmode="numeric" maxlength="10" placeholder="Khali chhodne par mobile wala hi use hoga" value="' + esc(d.whatsapp) + '">') +
        '<h3>Location &amp; Timings</h3>' +
        field("area", "Area / Location", true, '<select id="f_area">' + areaOptions(d.areaId, "Select area") + '</select>') +
        field("addr", "Address", true, '<input id="f_addr" maxlength="150" placeholder="e.g. Shanwara Chowk" value="' + esc(d.address) + '">') +
        field("time", "Business Hours", false, '<input id="f_time" maxlength="60" placeholder="e.g. 9:00 AM - 9:00 PM" value="' + esc(d.timing) + '">') +
        '<button class="btn btn-orange btn-block" type="submit" id="sbtn">' + (cur ? "Save Changes" : "Submit Business") + '</button>' +
        '</form><div class="form" id="photoBox" style="margin-top:12px">' + (cur ? photosBlock() : '<p style="color:#4a5570;font-size:13px">📷 Business save hone ke baad aap yahan photos add kar sakenge.</p>') + '</div>';
      bind();
    }
    function mark(k, msg) { var g = $('[data-k="' + k + '"]'); if (!g) return false; g.classList.toggle("bad", !!msg); if (msg) $(".err", g).textContent = msg; return !!msg; }
    function bind() {
      $("#f_cat").addEventListener("change", function () { $("#customWrap").style.display = $("#f_cat").value === "other" ? "block" : "none"; });
      $$("#f_phone,#f_wa").forEach(function (i) { i.addEventListener("input", function () { i.value = i.value.replace(/\D/g, ""); }); });
      $("#af").addEventListener("submit", onSubmit);
      bindPhotos();
    }
    function bindPhotos() {
      var pb = $("#photoBox"); if (!pb || !cur) return;
      $$("[data-del]", pb).forEach(function (b) {
        b.addEventListener("click", function () {
          api("DELETE", "/api/owner/businesses/" + cur.id + "/photos/" + b.getAttribute("data-del")).then(function (d) { cur = d; pb.innerHTML = photosBlock(); bindPhotos(); toast("Photo hat gayi"); })
            .catch(function (e) { toast(e.message); });
        });
      });
      var fp = $("#f_photo", pb);
      if (fp) fp.addEventListener("change", function () {
        var files = Array.prototype.slice.call(fp.files), room = 5 - (cur.photos || []).length;
        if (files.length > room) { toast("Sirf " + room + " photo aur jud sakti hain"); files = files.slice(0, room); }
        fp.disabled = true; var chain = Promise.resolve();
        files.forEach(function (f) {
          chain = chain.then(function () { return shrinkToBlob(f); }).then(function (blob) {
            var fd = new FormData(); fd.append("file", blob, "photo.jpg");
            return api("POST", "/api/owner/businesses/" + cur.id + "/photos", fd, true);
          }).then(function (d) { cur = d; });
        });
        chain.then(function () { toast("Photo jud gayi ✔"); }).catch(function (e) { toast(e.message); })
          .then(function () { pb.innerHTML = photosBlock(); bindPhotos(); });
      });
    }
    function onSubmit(e) {
      e.preventDefault();
      var v = function (id) { return $("#" + id).value.trim(); };
      var name = v("f_name"), cat = v("f_cat"), custom = v("f_custom"), desc = v("f_desc"), phone = v("f_phone"), wa = v("f_wa"), area = v("f_area"), addr = v("f_addr"), time = v("f_time");
      var bad = [
        mark("name", name.length < 2 ? "Business ka naam likhein" : ""),
        mark("cat", !cat ? "Category chunein" : ""),
        mark("custom", cat === "other" && custom.length < 2 ? "Apni category likhein" : ""),
        mark("desc", desc.length < 15 ? "Kam se kam 15 akshar ka description likhein" : ""),
        mark("phone", !/^[6-9]\d{9}$/.test(phone) ? "Sahi 10 digit ka mobile number likhein" : ""),
        mark("wa", wa && !/^[6-9]\d{9}$/.test(wa) ? "Sahi 10 digit number likhein" : ""),
        mark("area", !area ? "Area chunein" : ""),
        mark("addr", addr.length < 3 ? "Address likhein" : "")
      ].some(Boolean);
      if (bad) { toast("Kripya sabhi zaruri jaankari sahi bharein"); return; }
      var body = { areaId: +area, categoryId: cat === "other" ? null : +cat, customCategory: cat === "other" ? custom : null,
        name: name, description: desc, phone: phone, whatsapp: wa || phone, address: addr, timing: time || null };
      var btn = $("#sbtn"); btn.disabled = true; btn.textContent = "Bhej rahe hain...";
      var req = cur ? api("PUT", "/api/owner/businesses/" + cur.id, body) : api("POST", "/api/owner/businesses", body);
      req.then(function (d) {
        var wasNew = !cur; cur = d;
        toast(wasNew ? "Business save ho gayi ✔ Ab photos jodein" : "Changes save ho gaye ✔");
        if (wasNew) { go("#/edit/" + d.id); } else { draw(); window.scrollTo(0, 0); }
      }).catch(function (er) {
        toast(er.message); btn.disabled = false; btn.textContent = cur ? "Save Changes" : "Submit Business";
      });
    }
    if (editId) {
      loading(app);
      api("GET", "/api/owner/businesses/" + editId).then(function (b) { if (my !== RT) return; cur = b; draw(); })
        .catch(function (e) { if (my === RT) errorBox(app, e); });
    } else draw();
  }

  function pageMy(app) {
    var my = RT;
    if (!Auth.token()) { go("#/login?role=OWNER&next=my"); return; }
    loading(app);
    api("GET", "/api/owner/businesses").then(function (list) {
      if (my !== RT) return;
      var tag = { PENDING: "t-pending", LIVE: "t-live", REJECTED: "t-rejected" };
      var label = { PENDING: "Review mein", LIVE: "Live", REJECTED: "Reject" };
      app.innerHTML = '<h1 class="page-title">My Businesses</h1>' +
        (list.length ? list.map(function (b) {
          return '<div class="my-card"><h3>' + esc(b.name) + '<span class="tag ' + (tag[b.status] || "") + '">' + esc(label[b.status] || b.status) + '</span></h3>' +
            '<p>' + esc(catLabel(b)) + ' · 📍 ' + esc(b.area || "") + '</p>' +
            (b.status === "REJECTED" && b.rejectReason ? '<div class="why"><b>Reject ka karan:</b> ' + esc(b.rejectReason) + '<br>Sudhaar karke dobara save karein, wo phir review mein chali jayegi.</div>' : "") +
            (b.status === "PENDING" ? '<p>Admin ke approve karne ka intezaar hai.</p>' : "") +
            '<div class="act"><a class="btn btn-blue" href="#/edit/' + b.id + '">✏️ Edit</a>' + (b.status === "LIVE" ? '<a class="btn btn-green" href="#/business/' + encodeURIComponent(b.slug) + '">Dekhein</a>' : "") + '</div></div>';
        }).join("") : '<div class="empty"><div class="big">🏪</div><p>Aapne abhi koi business add nahi ki.</p><p style="margin-top:12px"><a class="btn btn-orange" href="#/add">Add Your Business</a></p></div>') +
        '<p style="text-align:center;margin:14px 16px"><a class="btn btn-orange" href="#/add">+ Ek aur business add karein</a></p>';
    }).catch(function (e) { if (my === RT) { if (e.status === 403) { app.innerHTML = '<div class="empty"><div class="big">🔒</div><p>Ye page owner ke liye hai.</p><p><a class="btn btn-orange" href="#/login?role=OWNER&next=my">Owner login</a></p></div>'; } else errorBox(app, e); } });
  }

  function pageAbout(app) {
    app.innerHTML = '<section class="about-hero">About Us</section><div class="about-body"><h2>Our Story</h2>' +
      '<p>Apna Burhanpur is a local business directory website, created to help people in Burhanpur find the best shops, services and businesses in their city. We aim to support local businesses and build a stronger community.</p>' +
      '<div class="feat"><span class="ic">🤝</span><div><b>Support Local Businesses</b><small>Help local businesses grow</small></div></div>' +
      '<div class="feat"><span class="ic">🔍</span><div><b>Easy Search</b><small>Find what you need, quickly</small></div></div>' +
      '<div class="feat"><span class="ic">🛡️</span><div><b>Trusted Information</b><small>Verified and updated listings</small></div></div>' +
      '<p style="margin-top:22px"><a class="btn btn-orange" href="#/add">Apni business add karein</a></p></div>';
  }

  function pageContact(app) {
    app.innerHTML = '<h1 class="page-title">Contact Us</h1><p class="page-sub">Have a question or suggestion? We\'d love to hear from you.</p>' +
      '<div class="contact-lines"><div><span class="i">📞</span><a href="tel:' + SITE.phone.replace(/\s/g, "") + '">' + esc(SITE.phone) + '</a></div>' +
      '<div><span class="i">✉️</span><a href="mailto:' + esc(SITE.email) + '">' + esc(SITE.email) + '</a></div>' +
      '<div><span class="i">📍</span>Burhanpur, Madhya Pradesh</div></div>' +
      '<form class="form" id="cf" novalidate>' +
      '<div class="fg" data-k="n"><label>Your Name</label><input id="c_n" maxlength="80" placeholder="Enter your name"><div class="err">Naam likhein (kam se kam 2 akshar)</div></div>' +
      '<div class="fg" data-k="e"><label>Your Email</label><input id="c_e" type="email" maxlength="120" placeholder="Enter your email"><div class="err">Sahi email likhein</div></div>' +
      '<div class="fg" data-k="m"><label>Message</label><textarea id="c_m" maxlength="1000" placeholder="Type your message..."></textarea><div class="err">Message likhein (kam se kam 5 akshar)</div></div>' +
      '<button class="btn btn-blue btn-block" type="submit">Send Message</button></form>';
    $("#cf").addEventListener("submit", function (e) {
      e.preventDefault();
      var n = $("#c_n").value.trim(), em = $("#c_e").value.trim(), m = $("#c_m").value.trim();
      var b1 = n.length < 2, b2 = !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(em), b3 = m.length < 5;
      $('[data-k="n"]').classList.toggle("bad", b1); $('[data-k="e"]').classList.toggle("bad", b2); $('[data-k="m"]').classList.toggle("bad", b3);
      if (b1 || b2 || b3) return;
      var btn = e.target.querySelector("button"); btn.disabled = true;
      api("POST", "/api/public/contact", { name: n, email: em, message: m })
        .then(function () { e.target.reset(); toast("Message bhej diya gaya. Shukriya! 🙏"); })
        .catch(function (er) { toast(er.message); })
        .then(function () { btn.disabled = false; });
    });
  }

  /* ---------- NAV / ROUTER / MENU ---------- */
  function updateNav() {
    var on = !!Auth.token();
    $("#navMy").style.display = on ? "" : "none"; $("#menuMy").style.display = on ? "" : "none";
    var nl = $("#navLogin"), ml = $("#menuLogin");
    nl.textContent = on ? "Logout" : "Login"; nl.setAttribute("href", on ? "#/logout" : "#/login");
    ml.textContent = on ? "🚪 Logout" : "🔑 Login"; ml.setAttribute("href", on ? "#/logout" : "#/login");
  }
  function setNav(name) {
    var map = { home: "home", businesses: "businesses", business: "businesses", categories: "categories", add: "add", edit: "my", my: "my", about: "about", contact: "contact", login: "login" };
    $$("#bottomNav a,.desk-nav a").forEach(function (a) { a.classList.toggle("active", a.getAttribute("data-nav") === map[name]); });
  }
  function route() {
    var r = parseHash(), app = $("#app");
    RT++; closeMenu(); setNav(r.name); document.title = "Apna Burhanpur - Burhanpur Ka Har Business, Ek Jagah";
    if (r.name === "logout") { Auth.clear(); updateNav(); toast("Logout ho gaya"); go("#/home"); return; }
    var pages = {
      home: pageHome, categories: pageCategories,
      businesses: function (a) { pageBusinesses(a, r.q); }, business: function (a) { pageDetail(a, r.id, r.q); },
      login: function (a) { pageLogin(a, r.q); },
      add: function (a) { pageForm(a, null, r.q); }, edit: function (a) { pageForm(a, r.id, r.q); }, my: pageMy,
      about: pageAbout, contact: pageContact
    };
    (pages[r.name] || pages.home)(app); window.scrollTo(0, 0);
  }
  function openMenu() { var m = $("#menu"); m.classList.add("open"); m.setAttribute("aria-hidden", "false"); }
  function closeMenu() { var m = $("#menu"); m.classList.remove("open"); m.setAttribute("aria-hidden", "true"); }
  $("#menuOpen").addEventListener("click", openMenu);
  $("#menuClose").addEventListener("click", closeMenu);
  document.addEventListener("keydown", function (e) { if (e.key === "Escape") closeMenu(); });

  /* ---------- START ---------- */
  updateNav();
  Promise.all([api("GET", "/api/categories"), api("GET", "/api/cities/" + CITY + "/areas")]).then(function (r) {
    CATEGORIES = r[0]; AREAS = r[1];
    window.addEventListener("hashchange", route); route();
  }).catch(function () { errorBox($("#app"), new Error("Server se connect nahi ho paya. Spring Boot app chalu hai?")); });
})();