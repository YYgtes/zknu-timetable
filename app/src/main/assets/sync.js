/* 周师课表 · 与教务系统同步课表（在已登录的 homes.action 页面内执行） */
function zknuSyncSchedule() {
  var DAY = { "一": 1, "二": 2, "三": 3, "四": 4, "五": 5, "六": 6, "日": 7, "天": 7 };
  var txt = document.body ? (document.body.innerText || "") : "";
  var mTerm = txt.match(/(\d{4}-\d{4}学年第[一二]学期)/);
  var term = mTerm ? mTerm[1] : "";
  var mXh = txt.match(/\[(\d{8,14})\]/);
  var xh = mXh ? mXh[1] : "";
  if (!term || !xh) return { ok: false, msg: "没有识别到学号或学期，请先登录教务系统" };

  var xn = term.slice(0, 4);
  var xq = /第一学期/.test(term) ? 0 : 1;

  function b64(s) { return btoa(unescape(encodeURIComponent(s))); }
  function get(url) {
    var x = new XMLHttpRequest();
    x.open("GET", url, false);
    x.overrideMimeType("text/plain; charset=gbk");
    x.send(null);
    return x.responseText || "";
  }

  function parse(html) {
    var doc = new DOMParser().parseFromString(html, "text/html");
    var rows = doc.querySelectorAll("tr"), out = [];
    for (var i = 0; i < rows.length; i++) {
      var tds = rows[i].querySelectorAll("td");
      if (tds.length < 11) continue;
      var c = [];
      for (var j = 0; j < tds.length; j++) c.push((tds[j].textContent || "").replace(/\s+/g, "").trim());
      var m = (c[2] || "").match(/^\[(\d+)\](.+)$/);
      if (!m) continue;
      var entries = [];
      (c[10] || "").split(/[；;]/).forEach(function (seg) {
        var t = seg.match(/^([\d,\-]+)周(?:\((单|双)\))?([一二三四五六日天])\[([^\]]+)\](.*)$/);
        if (!t) return;
        entries.push({
          weeks: t[1],
          parity: t[2] === "单" ? "odd" : (t[2] === "双" ? "even" : "all"),
          day: DAY[t[3]],
          periods: t[4],
          place: t[5] || ""
        });
      });
      out.push({
        code: m[1], name: m[2], credit: c[4] || "",
        teacher: (c[6] || "").replace(/^\[\d+\]/, ""), entries: entries
      });
    }
    return out;
  }

  var best = null;
  for (var k = 0; k < 2; k++) {
    var q = "xn=" + xn + "&xq=" + (xq === 0 ? k : 1 - k) + "&xh=" + xh;
    var html = get("/wsxk/xkjg.ckdgxsxdkchj_data10319.jsp?params=" + encodeURIComponent(b64(q)));
    var hm = html.match(/(\d{4}-\d{4}学年第[一二]学期)/);
    var list = parse(html);
    if (!list.length) continue;
    var same = hm && hm[1] === term;
    if (!best || same) best = { list: list, term: hm ? hm[1] : term };
    if (same) break;
  }
  if (!best) return { ok: false, msg: "教务系统里没查到课表记录" };

  return {
    ok: true,
    term: best.term,
    xh: xh,
    updated: new Date().toISOString().slice(0, 10),
    courses: best.list
  };
}
