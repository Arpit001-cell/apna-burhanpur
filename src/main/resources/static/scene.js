/* Apna Burhanpur - 3D animation (Three.js). Agar WebGL na ho ya user "reduce motion" rakhe to chupchap band ho jata hai. */
(function () {
  "use strict";
  var active = null; // purana scene band karne ke liye

  function stop() {
    if (!active) return;
    cancelAnimationFrame(active.raf);
    window.removeEventListener("resize", active.onResize);
    window.removeEventListener("pointermove", active.onMove);
    try { active.renderer.dispose(); } catch (e) {}
    active = null;
  }


  /* Fallback: Three.js load na ho (internet nahi) to 2D canvas animation: tairte particles + ghoomta pin */
  function fallback(canvas) {
    var ctx = canvas.getContext("2d"), P = [], w = 0, h = 0, mx = 0, t0 = performance.now(), st = { raf: 0, renderer: { dispose: function () {} } };
    function onResize() { w = canvas.width = canvas.clientWidth || 300; h = canvas.height = canvas.clientHeight || 200; }
    function onMove(e) { mx = (e.clientX / window.innerWidth - 0.5) * 2; }
    onResize(); window.addEventListener("resize", onResize); window.addEventListener("pointermove", onMove);
    st.onResize = onResize; st.onMove = onMove;
    for (var i = 0; i < 50; i++) P.push({ x: Math.random(), y: Math.random(), s: 0.02 + Math.random() * 0.05, r: 1 + Math.random() * 2.5, c: ["#f47b20", "#ffffff", "#5b9bff", "#4ade80"][i % 4] });
    function pin(cx, cy, k, sc) {
      ctx.save(); ctx.translate(cx, cy); ctx.scale(Math.cos(k) * sc, sc);
      ctx.beginPath(); ctx.moveTo(0, 70); ctx.bezierCurveTo(-60, 10, -52, -62, 0, -62); ctx.bezierCurveTo(52, -62, 60, 10, 0, 70);
      var g = ctx.createLinearGradient(-50, -60, 50, 70); g.addColorStop(0, "#ffb066"); g.addColorStop(1, "#e2620c");
      ctx.fillStyle = g; ctx.shadowColor = "rgba(244,123,32,.6)"; ctx.shadowBlur = 30; ctx.fill(); ctx.shadowBlur = 0;
      ctx.beginPath(); ctx.arc(0, -14, 20, 0, 6.3); ctx.fillStyle = "#fff"; ctx.fill(); ctx.restore();
    }
    function tick(now) {
      if (!document.body.contains(canvas)) { stop(); return; }
      var t = (now - t0) / 1000; ctx.clearRect(0, 0, w, h);
      P.forEach(function (p) { p.y -= p.s * 0.004; if (p.y < -0.05) p.y = 1.05; ctx.globalAlpha = 0.75; ctx.fillStyle = p.c; ctx.beginPath(); ctx.arc(p.x * w + Math.sin(t + p.x * 9) * 10, p.y * h, p.r, 0, 6.3); ctx.fill(); });
      ctx.globalAlpha = 1;
      var cx = w < 700 ? w * 0.78 : w * 0.72, cy = h * 0.45 + Math.sin(t * 1.6) * 12, sc = w < 700 ? 0.7 : 1.2;
      ctx.strokeStyle = "rgba(255,255,255," + (0.25 + 0.2 * Math.cos(t * 2)) + ")"; ctx.lineWidth = 2; ctx.beginPath();
      ctx.ellipse(cx, h * 0.45 + 90 * sc, 70 * sc * (1 + 0.12 * Math.sin(t * 2)), 16 * sc, 0, 0, 6.3); ctx.stroke();
      pin(cx + mx * 12, cy, t * 1.1, sc);
      st.raf = requestAnimationFrame(tick);
    }
    active = st; st.raf = requestAnimationFrame(tick);
  }

  function mount(canvas) {
    stop();
    if (!canvas) return;
    if (window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    var T = window.THREE, renderer;
    if (T) { try { renderer = new T.WebGLRenderer({ canvas: canvas, alpha: true, antialias: true }); } catch (e) { renderer = null; } }
    if (!renderer) { fallback(canvas); return; }
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));

    var scene = new T.Scene();
    var camera = new T.PerspectiveCamera(50, 1, 0.1, 100);
    camera.position.set(0, 0, 9);
    scene.add(new T.AmbientLight(0xffffff, 0.7));
    var dl = new T.DirectionalLight(0xffffff, 0.9); dl.position.set(4, 6, 8); scene.add(dl);
    var pl = new T.PointLight(0xf47b20, 1.2, 30); pl.position.set(-5, -2, 5); scene.add(pl);

    /* Bada 3D location pin: golden sphere + cone */
    var pin = new T.Group();
    var orange = new T.MeshStandardMaterial({ color: 0xf47b20, metalness: 0.35, roughness: 0.35 });
    var head = new T.Mesh(new T.SphereGeometry(1, 40, 40), orange);
    var tip = new T.Mesh(new T.ConeGeometry(0.78, 1.7, 40), orange); tip.rotation.x = Math.PI; tip.position.y = -1.25;
    var hole = new T.Mesh(new T.SphereGeometry(0.42, 24, 24), new T.MeshStandardMaterial({ color: 0xffffff, roughness: 0.4 }));
    hole.position.z = 0.62;
    pin.add(head, tip, hole);
    pin.position.set(3.4, 0.2, 0); pin.scale.setScalar(1.05);
    scene.add(pin);

    /* Pin ke neeche ghoomta ring (map ka "pulse") */
    var ring = new T.Mesh(new T.TorusGeometry(1.7, 0.035, 12, 80), new T.MeshBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0.55 }));
    ring.rotation.x = Math.PI / 2.4; ring.position.copy(pin.position); ring.position.y = -2.2;
    scene.add(ring);

    /* Tairte hue chhote "shops" (cubes) aur taare */
    var cubes = [], mats = [0x1257c9, 0xf47b20, 0x17a34a, 0xffffff];
    for (var i = 0; i < 16; i++) {
      var m = new T.Mesh(new T.BoxGeometry(0.4, 0.4, 0.4), new T.MeshStandardMaterial({ color: mats[i % 4], metalness: 0.2, roughness: 0.45, transparent: true, opacity: 0.9 }));
      m.position.set((Math.random() - 0.5) * 16, (Math.random() - 0.5) * 8, (Math.random() - 0.5) * 6 - 1);
      m.userData = { s: 0.3 + Math.random() * 0.9, p: Math.random() * 6.28 };
      m.scale.setScalar(0.5 + Math.random());
      cubes.push(m); scene.add(m);
    }
    var N = 160, pos = new Float32Array(N * 3);
    for (var j = 0; j < N; j++) { pos[j * 3] = (Math.random() - 0.5) * 22; pos[j * 3 + 1] = (Math.random() - 0.5) * 12; pos[j * 3 + 2] = (Math.random() - 0.5) * 10 - 2; }
    var g = new T.BufferGeometry(); g.setAttribute("position", new T.BufferAttribute(pos, 3));
    var stars = new T.Points(g, new T.PointsMaterial({ color: 0xffffff, size: 0.05, transparent: true, opacity: 0.8 }));
    scene.add(stars);

    var mx = 0, my = 0;
    function onMove(e) { mx = (e.clientX / window.innerWidth - 0.5) * 2; my = (e.clientY / window.innerHeight - 0.5) * 2; }
    function onResize() {
      var w = canvas.clientWidth || 300, h = canvas.clientHeight || 200;
      renderer.setSize(w, h, false); camera.aspect = w / h;
      // chhoti screen par pin ko beech-right mein rakho
      pin.position.x = w < 700 ? 1.8 : 3.4; pin.scale.setScalar(w < 700 ? 0.7 : 1.05);
      ring.position.x = pin.position.x;
      camera.updateProjectionMatrix();
    }
    window.addEventListener("pointermove", onMove); window.addEventListener("resize", onResize); onResize();

    var t0 = performance.now();
    var st = { raf: 0, renderer: renderer, onResize: onResize, onMove: onMove };
    function tick(now) {
      if (!document.body.contains(canvas)) { stop(); return; }
      var t = (now - t0) / 1000;
      pin.rotation.y = t * 0.9 + mx * 0.4;
      pin.position.y = 0.2 + Math.sin(t * 1.6) * 0.35;
      pin.rotation.x = my * 0.15;
      ring.scale.setScalar(1 + (Math.sin(t * 2) + 1) * 0.12);
      ring.material.opacity = 0.25 + (Math.cos(t * 2) + 1) * 0.2;
      cubes.forEach(function (c) {
        c.rotation.x += 0.004 * c.userData.s; c.rotation.y += 0.006 * c.userData.s;
        c.position.y += Math.sin(t * c.userData.s + c.userData.p) * 0.002;
      });
      stars.rotation.y = t * 0.02;
      camera.position.x += (mx * 0.6 - camera.position.x) * 0.05;
      camera.position.y += (-my * 0.4 - camera.position.y) * 0.05;
      camera.lookAt(0, 0, 0);
      renderer.render(scene, camera);
      st.raf = requestAnimationFrame(tick);
    }
    active = st; st.raf = requestAnimationFrame(tick);
  }

  window.ABScene = { mount: mount, stop: stop };
})();
