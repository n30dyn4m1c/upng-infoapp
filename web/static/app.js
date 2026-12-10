// UPNG ICT Services web app. Pages work without this script; it adds offline support,
// search, saved guides, the checklist, campus filtering and review-date warnings.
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
  function online() { var o = $(".offline"); if (o) o.hidden = navigator.onLine; }
  window.addEventListener("online", online); window.addEventListener("offline", online); online();

  // Campus: show only the systems for your campus
  var campus = store.get("campus", "");
  var names = { "waigani": "Waigani", "taurama": "Taurama", "open-college": "Open College" };
  $$(".systems [data-campuses]").forEach(function (li) {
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
    fetch(root + "search-index.json").then(function (r) { return r.json(); }).then(cb).catch(function () { cb([]); });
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
    loadIndex(function (index) {
      function run() {
        var words = q.value.toLowerCase().split(/[^a-z0-9@.-]+/).filter(function (w) { return w.length > 1; });
        if (!words.length) { results.innerHTML = ""; return; }
        var hits = index.map(function (item) {
          var t = item.t.toLowerCase(), w = (item.w + " " + item.s).toLowerCase(), x = item.x.toLowerCase(), score = 0;
          for (var i = 0; i < words.length; i++) {
            var word = words[i], s = 0;
            if (t.indexOf(word) >= 0) s = 10; else if (w.indexOf(word) >= 0) s = 5; else if (x.indexOf(word) >= 0) s = 1;
            if (!s) return null;
            score += s;
          }
          if (item.k === "Guide") score += 2;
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
})();
