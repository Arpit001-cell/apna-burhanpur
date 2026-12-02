/* Apna Burhanpur - Firebase Phone OTP (asli SMS phone ke SIM par). Backend /api/auth/config se pata chalta hai ki Firebase ON hai ya nahi.
   OFF ho to purana OTP (Console) chalta hai. */
(function () {
  "use strict";
  var V = "10.12.2", ready = null, auth = null, conf = null, verifier = null;

  function load(src) {
    return new Promise(function (ok, no) {
      var s = document.createElement("script"); s.src = src; s.onload = ok;
      s.onerror = function () { no(new Error("Firebase load nahi hua (internet check karein)")); };
      document.head.appendChild(s);
    });
  }
  function init() {
    if (ready) return ready;
    ready = fetch("/api/auth/config").then(function (r) { return r.json(); }).then(function (c) {
      if (c.mode !== "firebase") return false;
      return load("https://www.gstatic.com/firebasejs/" + V + "/firebase-app-compat.js")
        .then(function () { return load("https://www.gstatic.com/firebasejs/" + V + "/firebase-auth-compat.js"); })
        .then(function () { firebase.initializeApp(c.firebase); auth = firebase.auth(); auth.languageCode = "hi"; return true; });
    }).catch(function (e) { ready = null; throw e; });
    return ready;
  }
  function nice(e) {
    var m = {
      "auth/invalid-phone-number": "Mobile number sahi nahi hai",
      "auth/too-many-requests": "Bahut zyada koshish. Thodi der baad try karein",
      "auth/invalid-verification-code": "Galat OTP",
      "auth/code-expired": "OTP expire ho gaya, naya OTP maangein",
      "auth/captcha-check-failed": "Captcha fail hua, page refresh karke try karein",
      "auth/quota-exceeded": "SMS ki daily limit poori ho gayi",
      "auth/operation-not-allowed": "Firebase mein Phone login ON nahi hai",
      "auth/billing-not-enabled": "Firebase mein SMS ke liye billing ON karni hogi (ya test number use karein)",
      "auth/unauthorized-domain": "Firebase mein is website ka domain authorized nahi hai"
    };
    if (e && /region/i.test(e.message || "")) return new Error("Firebase mein India (IN) ka SMS region allow karein: Authentication > Settings > SMS region policy");
    return new Error(m[e && e.code] || (e && e.message) || "OTP bhejne mein dikkat");
  }
  function newVerifier() {
    if (verifier) { try { verifier.clear(); } catch (e) {} verifier = null; }
    // Bahar ka box (wrapper) hamesha rehta hai; har baar andar ek NAYA div banta hai,
    // taaki "reCAPTCHA has already been rendered in this element" error na aaye.
    var wrap = document.getElementById("ab-recaptcha-wrap");
    if (!wrap) { wrap = document.createElement("div"); wrap.id = "ab-recaptcha-wrap"; document.body.appendChild(wrap); }
    wrap.innerHTML = "";
    var d = document.createElement("div");
    d.id = "ab-recaptcha-" + Date.now();
    wrap.appendChild(d);
    verifier = new firebase.auth.RecaptchaVerifier(d, { size: "invisible" });
  }
  window.ABPhone = {
    init: init,
    send: function (mobile) {
      return init().then(function () {
        newVerifier();
        return auth.signInWithPhoneNumber("+91" + mobile, verifier);
      }).then(function (c) { conf = c; }, function (e) {
        if (window.console) console.error("Firebase OTP error:", e);
        if (verifier) { try { verifier.clear(); } catch (x) {} verifier = null; }
        throw nice(e);
      });
    },
    confirm: function (otp) {
      if (!conf) return Promise.reject(new Error("Pehle OTP maangein"));
      return conf.confirm(otp).then(function (r) { return r.user.getIdToken(); }, function (e) { throw nice(e); });
    }
  };
})();