// UPNG ICT Services web app. Pages work without this script; it adds offline support,
// search, saved guides, the checklist, campus filtering, review-date warnings, the step-by-step
// troubleshooters, "Did this solve your problem?" and the help request builder.
// Everything personal is kept in localStorage on this device and never sent anywhere.
(function () {
  "use strict";
  var root = document.body.getAttribute("data-root") || "./";
  var store = {
    get: function (k, d) { try { var v = localStorage.getItem("upng-ict:" + k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } },
    set: function (k, v) { try { localStorage.setItem("upng-ict:" + k, JSON.stringify(v)); } catch (e) { /* private mode */ } }
  };
  function $(s, el) { return (el || document).querySelector(s); }
  function $$(s, el) { return Array.prototype.slice.call((el || document).querySelectorAll(s)); }
  function esc(s) { return String(s).replace(/[&<>"]/g, function (c) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c]; }); }
  function today() { var d = new Date(); return new Date(d.getFullYear(), d.getMonth(), d.getDate()); }
  function parse(s) { var p = s.split("-"); return new Date(+p[0], +p[1] - 1, +p[2]); }
  var DAY = 86400000;

  // Offline support
  if ("serviceWorker" in navigator && location.protocol !== "file:") {
    navigator.serviceWorker.register(root + "sw.js").catch(function () {});
  }
  // Header search box. Search needs JavaScript, so pages without it don't carry the box.
  var top = $(".top");
  if (top && !$(".big-search")) {
    var sf = document.createElement("form");
    sf.className = "top-search"; sf.action = root + "search/"; sf.setAttribute("role", "search");
    sf.innerHTML = "<input type=\"search\" name=\"q\" placeholder=\"Search Wi-Fi, email, ID cards…\" aria-label=\"Search\">";
    top.appendChild(sf);
  }
  var banner = document.createElement("p"); // added here so pages without JavaScript stay small
  banner.className = "offline"; banner.setAttribute("role", "status");
  banner.textContent = "Offline · showing information saved on this device";
  var tabs = $(".tabs"); if (tabs) tabs.parentNode.insertBefore(banner, tabs.nextSibling);
  function online() {
    banner.hidden = navigator.onLine;
    $$(".status-fresh").forEach(function (p) {
      if (!p.getAttribute("data-text")) p.setAttribute("data-text", p.textContent);
      p.textContent = navigator.onLine ? p.getAttribute("data-text") : "Offline · showing the status saved on this device. It may be out of date.";
    });
  }
  window.addEventListener("online", online); window.addEventListener("offline", online); online();

  // Campus: show only the systems for your campus
  var campus = store.get("campus", "");
  var names = { "waigani": "Waigani", "taurama": "Taurama", "open-college": "Open College" };
  $$(".systems [data-campuses], .request-form [data-campuses]").forEach(function (li) {
    var c = li.getAttribute("data-campuses");
    if (campus && c && c.split(" ").indexOf(campus) < 0) li.hidden = true;
  });
  $$(".campus-label").forEach(function (p) {
    p.innerHTML = campus ? "Showing systems for " + names[campus] + ". <a href=\"" + root + "settings/\">Change campus</a>"
      : "<a href=\"" + root + "settings/\">Set your campus</a> to see only your Moodle site.";
  });
  var form = $(".campus-form");
  if (form) {
    $$("input", form).forEach(function (r) {
      r.checked = r.value === campus;
      r.addEventListener("change", function () { store.set("campus", r.value); });
    });
  }

  // Key dates: "Right now" on Home shows dates within 21 days
  var now = today();
  var shown = 0;
  $$(".right-now .date").forEach(function (li) {
    var start = parse(li.getAttribute("data-start")), end = parse(li.getAttribute("data-end"));
    if (end >= now && start - now <= 21 * DAY) { li.hidden = false; shown++; }
  });
  if (shown) $(".right-now").hidden = false;
  $$(".date-all").forEach(function (li) { if (parse(li.getAttribute("data-end")) < now) li.classList.add("muted"); });

  // Guide: out-of-date warning, save and share
  var guide = $(".guide");
  if (guide) {
    var due = guide.getAttribute("data-review-due");
    if (due && now - parse(due) > 30 * DAY) {
      var w = $(".stale", guide);
      w.textContent = "This page may be out of date. Check with " + guide.getAttribute("data-owner") + " or the latest official notice.";
      w.hidden = false;
    }
    var slug = guide.getAttribute("data-slug");
    var save = $(".save", guide);
    function paint() {
      var on = store.get("saved", []).indexOf(slug) >= 0;
      save.setAttribute("aria-pressed", on); save.textContent = on ? "Saved ✓" : "Save guide";
    }
    save.addEventListener("click", function () {
      var s = store.get("saved", []), i = s.indexOf(slug);
      if (i >= 0) s.splice(i, 1); else s.unshift(slug);
      store.set("saved", s); paint();
    });
    paint();
    $(".share", guide).addEventListener("click", function () {
      var data = { title: guide.getAttribute("data-title"), text: "From UPNG ICT Services. Check official UPNG notices for the latest information.", url: location.href };
      if (navigator.share) { navigator.share(data).catch(function () {}); }
      else if (navigator.clipboard) { navigator.clipboard.writeText(location.href); this.textContent = "Link copied"; }
    });
  }

  // Checklist
  var checks = $$(".checklist input");
  function progress() {
    var done = store.get("checklist", []);
    $$(".progress").forEach(function (p) {
      var total = +p.getAttribute("data-total"), n = done.length;
      p.textContent = n + " of " + total + " done";
    });
  }
  checks.forEach(function (box) {
    var id = box.getAttribute("data-id");
    box.checked = store.get("checklist", []).indexOf(id) >= 0;
    box.addEventListener("change", function () {
      var d = store.get("checklist", []).filter(function (x) { return x !== id; });
      if (box.checked) d.push(id);
      store.set("checklist", d); progress();
    });
  });
  var valid = checks.map(function (b) { return b.getAttribute("data-id"); });
  if (valid.length) store.set("checklist", store.get("checklist", []).filter(function (x) { return valid.indexOf(x) >= 0; }));
  progress();

  // FAQ filters
  $$(".chip").forEach(function (chip) {
    chip.addEventListener("click", function () {
      var f = chip.getAttribute("data-filter");
      $$(".chip").forEach(function (c) { c.setAttribute("aria-pressed", c === chip); });
      $$(".faqs .faq").forEach(function (d) { d.hidden = !!f && d.getAttribute("data-topic") !== f; });
    });
  });

  // Search index (loaded only on pages that need it)
  function loadIndex(cb) {
    fetch(root + "search-index.json").then(function (r) { return r.json(); }).then(function (index) {
      index.forEach(function (i) { i.w = i.w || ""; i.x = i.x || ""; i.s = i.s || (i.x.length > 160 ? i.x.slice(0, 157) + "…" : i.x); });
      cb(index);
    }).catch(function () { cb([]); });
  }
  function href(item) { return item.ext ? item.u : root + item.u; }

  var savedList = $(".saved-list");
  if (savedList) {
    loadIndex(function (index) {
      var saved = store.get("saved", []);
      var rows = saved.map(function (slug) { return index.filter(function (i) { return i.slug === slug; })[0]; }).filter(Boolean);
      savedList.innerHTML = rows.map(function (g) {
        return "<li class=\"row\"><a href=\"" + href(g) + "\"><strong>" + esc(g.t) + "</strong></a><span class=\"muted\">" + esc(g.s) + "</span></li>";
      }).join("");
      $(".saved-empty").hidden = rows.length > 0;
    });
  }

  var results = $(".results");
  if (results) {
    var q = $("#q");
    q.value = new URLSearchParams(location.search).get("q") || "";
    var groups = [];
    fetch(root + "synonyms.json").then(function (r) { return r.json(); }).then(function (g) { groups = g; if (q.value) q.dispatchEvent(new Event("input")); }).catch(function () {});
    // "paswod" finds password guides, "usis" finds UIS, "student portal" finds UIS...
    function terms(text) {
      var t = " " + text.toLowerCase().replace(/[^a-z0-9@.-]+/g, " ") + " ", out = [];
      groups.forEach(function (g) {
        g.slice().sort(function (a, b) { return b.length - a.length; }).some(function (term) {
          var at = t.indexOf(" " + term + " ");
          if (at < 0 && t.indexOf(" " + term + "s ") >= 0) at = t.indexOf(" " + term + "s ");
          if (at < 0) return false;
          out.push(g); t = t.replace(new RegExp(" " + term.replace(/[.*+?^${}()|[\]\\]/g, "\\$&") + "s? "), " "); return true;
        });
      });
      t.split(" ").forEach(function (w) { if (w.length > 1) out.push([w]); });
      return out;
    }
    loadIndex(function (index) {
      function run() {
        var words = terms(q.value);
        if (!words.length) { results.innerHTML = ""; return; }
        var hits = index.map(function (item) {
          var t = item.t.toLowerCase(), w = (item.w + " " + item.s).toLowerCase(), x = item.x.toLowerCase(), score = 0;
          for (var i = 0; i < words.length; i++) {
            var alts = words[i], s = 0;
            for (var j = 0; j < alts.length && s < 10; j++) {
              var word = alts[j];
              if (t.indexOf(word) >= 0) s = 10; else if (w.indexOf(word) >= 0) s = Math.max(s, 5); else if (x.indexOf(word) >= 0) s = Math.max(s, 1);
            }
            if (!s) return null;
            score += s;
          }
          if (item.k === "Guide" || item.k === "Step by step") score += 2;
          return { item: item, score: score };
        }).filter(Boolean).sort(function (a, b) { return b.score - a.score; }).slice(0, 30);
        results.innerHTML = hits.length ? "<ul class=\"list\">" + hits.map(function (h) {
          var i = h.item, ext = i.ext ? " target=\"_blank\" rel=\"noopener\"" : "";
          return "<li class=\"row\"><span class=\"result-kind\">" + esc(i.k) + "</span><a href=\"" + esc(href(i)) + "\"" + ext + "><strong>" + esc(i.t) + "</strong></a><span class=\"muted\">" + esc(i.s) + "</span></li>";
        }).join("") + "</ul>"
          : "<div class=\"card\"><h2>No matches</h2><p>Try fewer or shorter words, such as \"wifi\", \"password\" or \"repair\".</p></div>";
      }
      q.addEventListener("input", run);
      q.form.addEventListener("submit", function (e) { e.preventDefault(); history.replaceState(null, "", "?q=" + encodeURIComponent(q.value)); run(); });
      run();
    });
  }
  // "Did this solve your problem?" (KCS). Yes is counted on this device only; No links to the help request.
  var solved = $(".solved");
  if (solved && guide) {
    var yes = $(".solved-yes", solved), key = "helpful:" + guide.getAttribute("data-slug");
    yes.hidden = false;
    function thanked() { $(".solved-thanks", solved).hidden = !store.get(key, 0); }
    yes.addEventListener("click", function () { store.set(key, store.get(key, 0) + 1); thanked(); yes.disabled = true; });
    thanked();
  }

  // Troubleshooter: the page lists every step; with JavaScript it becomes one question at a time.
  var ts = $(".ts");
  if (ts) {
    var nodes = {};
    $$(".ts-node", ts).forEach(function (d) {
      nodes[d.getAttribute("data-node")] = {
        q: $(".q", d).textContent, detail: ($("p.muted", d) || {}).textContent || "",
        options: $$(".ts-options a", d).map(function (a) {
          return { label: a.textContent, next: a.getAttribute("data-next"), guide: a.hasAttribute("data-guide") && a.nextElementSibling.textContent.replace(/^\(read: |\)$/g, ""),
            escalate: a.getAttribute("data-escalate"), href: a.getAttribute("href") };
        })
      };
    });
    var longest = function (id, seen) { // steps left on the longest path, as on Android
      if (!nodes[id] || seen.indexOf(id) >= 0) return 0;
      return 1 + Math.max.apply(null, [0].concat(nodes[id].options.map(function (o) { return o.next ? longest(o.next, seen.concat(id)) : 0; })));
    };
    var wiz = $(".ts-wizard", ts), steps = $(".ts-steps", ts), tsId = ts.getAttribute("data-id");
    var stack, answers, ending;
    var request = function (cat) {
      return root + "help/request/?category=" + encodeURIComponent(cat || ts.getAttribute("data-category")) + "&ts=" + tsId +
        "&path=" + encodeURIComponent(answers.join("|"));
    };
    var restart = function () { stack = [ts.getAttribute("data-start")]; answers = []; ending = null; draw(); };
    var draw = function () {
      var done = answers.length, h = "";
      if (!ending) {
        var n = nodes[stack[stack.length - 1]], left = longest(stack[stack.length - 1], []);
        var pct = Math.round(100 * done / (done + left));
        h = "<div class=\"ts-bar\" role=\"progressbar\" aria-label=\"Progress\" aria-valuemin=\"0\" aria-valuemax=\"100\" aria-valuenow=\"" + pct +
          "\"><span style=\"width:" + pct + "%\"></span></div><p class=\"small muted\">Question " + (done + 1) + "</p>" +
          "<h2 tabindex=\"-1\">" + esc(n.q) + "</h2>" + (n.detail ? "<p class=\"muted\">" + esc(n.detail) + "</p>" : "") +
          "<div class=\"ts-choices\">" + n.options.map(function (o, i) { return "<button class=\"btn ghost\" type=\"button\" data-i=\"" + i + "\">" + esc(o.label) + "</button>"; }).join("") + "</div>";
      } else if (ending.guide) {
        h = "<div class=\"ts-bar\"><span style=\"width:100%\"></span></div><h2 tabindex=\"-1\">Try this</h2><p><a class=\"btn\" href=\"" + esc(ending.href) + "\">Read: " + esc(ending.guide) + "</a></p>" +
          "<p>Did that fix it?</p><div class=\"ts-choices\"><button class=\"btn ghost\" type=\"button\" data-end=\"fixed\">Yes, it's fixed</button>" +
          "<button class=\"btn ghost\" type=\"button\" data-end=\"stuck\">No, still stuck</button></div>";
      } else if (ending.fixed) {
        h = "<h2 tabindex=\"-1\">Great, you're sorted</h2><p>Glad that worked. If it happens again, come back to this page.</p>";
      } else {
        h = "<h2 tabindex=\"-1\">Still stuck? Let's get you help</h2><p>Your answers are added to a help request for the ICT Division, so you don't have to explain twice.</p>" +
          "<p><a class=\"btn\" href=\"" + esc(request(ending.escalate)) + "\">Prepare a help request</a> <a class=\"btn ghost\" href=\"" + root + "help/\">Get help now</a></p>";
      }
      h += "<p class=\"actions\">" + (done ? "<button class=\"btn ghost\" type=\"button\" data-back>Previous question</button>" : "") +
        (done || ending ? "<button class=\"btn ghost\" type=\"button\" data-restart>Start again</button>" : "") + "</p>";
      wiz.innerHTML = h;
      var head = $("h2", wiz); if (head && draw.moved) head.focus();
      draw.moved = true;
    };
    wiz.addEventListener("click", function (e) {
      var b = e.target.closest("button"); if (!b) return;
      if (b.hasAttribute("data-restart")) return restart();
      if (b.hasAttribute("data-back")) { if (!ending) stack.pop(); answers.pop(); ending = null; return draw(); }
      if (b.getAttribute("data-end") === "fixed") { ending = { fixed: true }; return draw(); }
      if (b.getAttribute("data-end") === "stuck") { ending = { escalate: null }; return draw(); }
      var n = nodes[stack[stack.length - 1]], o = n.options[+b.getAttribute("data-i")];
      answers.push(n.q + " → " + o.label);
      if (o.next && nodes[o.next]) stack.push(o.next);
      else ending = o.guide ? { guide: o.guide, href: o.href } : { escalate: o.escalate };
      draw();
    });
    steps.hidden = true; wiz.hidden = false; restart();
  }

  // Help request: built on this device, sent only when the student copies or emails it.
  var req = $(".request-form");
  if (req) {
    var params = new URLSearchParams(location.search), out = $(".request-preview"), copy = $(".req-copy"), mail = $(".req-email");
    var pick = function (name, value) { $$("input[name=" + name + "]", req).forEach(function (r) { if (r.value === value) r.checked = true; }); };
    pick("campus", campus); if (params.get("category")) pick("category", params.get("category"));
    var label = function (name) { var r = $("input[name=" + name + "]:checked", req); return r && r.value ? r.parentNode.textContent.trim() : ""; };
    var tried = [], tsTitle = "", path = (params.get("path") || "").split("|").filter(Boolean);
    var pad = function (n) { return (n < 10 ? "0" : "") + n; };
    var build = function () {
      var or = function (v) { return v || "Not given"; }, d = new Date(), desc = $("#req-desc").value.trim().slice(0, 1000);
      var L = ["UPNG ICT help request", "", "Campus: " + or(label("campus")), "Service: " + or(label("category")),
        "Affected system: " + or(label("system")), "Student: " + or(label("student")), "Problem: " + or(desc)];
      if (tried.length || path.length) {
        L.push("", "What I already tried:");
        tried.forEach(function (t) { L.push("- Guide: " + t); });
        if (path.length) { L.push("- Step-by-step fix: " + or(tsTitle)); path.forEach(function (p, i) { L.push("  " + (i + 1) + ". " + p); }); }
      }
      L.push("", "Device details (no personal information):", "- App: UPNG ICT Services " + req.getAttribute("data-version"),
        "- System: Web browser", "- Connection: " + (navigator.onLine ? "Online" : "Offline") + " when this was written",
        "- Written: " + d.getFullYear() + "-" + pad(d.getMonth() + 1) + "-" + pad(d.getDate()) + " " + pad(d.getHours()) + ":" + pad(d.getMinutes()),
        "", "Student ID number: (add it here)", "Never send your password to anyone, including the ICT Division.");
      var text = L.join("\n");
      $(".pw-warn").hidden = !/\b(password|passwd|paswod|pasword|pw|pin)\b\s*(is|:|=)\s*\S+/i.test(desc);
      out.textContent = desc ? text : "Describe the problem above to see your help request.";
      copy.hidden = !desc;
      if (mail) {
        mail.hidden = !desc;
        var subject = "ICT help request" + (label("category") ? ": " + label("category") : "") + (label("campus") ? " (" + label("campus") + ")" : "");
        mail.href = "mailto:" + mail.getAttribute("data-email") + "?subject=" + encodeURIComponent(subject) + "&body=" + encodeURIComponent(text);
      }
      return text;
    };
    req.addEventListener("input", build); req.addEventListener("change", build);
    copy.addEventListener("click", function () {
      var text = build(), done = function () { $(".req-copied").hidden = false; };
      if (navigator.clipboard) navigator.clipboard.writeText(text).then(done, function () { selectPreview(); });
      else selectPreview();
    });
    var selectPreview = function () { var r = document.createRange(); r.selectNodeContents(out); var s = getSelection(); s.removeAllRanges(); s.addRange(r); };
    loadIndex(function (index) {
      index.forEach(function (i) {
        if (params.get("guide") && i.slug === params.get("guide")) tried.push(i.t);
        if (params.get("ts") && i.u === "troubleshoot/" + params.get("ts") + "/") tsTitle = i.t;
      });
      build();
    });
    build();
  }
})();
