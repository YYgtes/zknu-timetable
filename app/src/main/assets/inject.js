(function () {
  if (document.getElementById('zknuSyncFab')) return;
  var b = document.createElement('div');
  b.id = 'zknuSyncFab';
  b.textContent = '⟳ 同步课表到App';
  b.style.cssText = 'position:fixed;right:14px;bottom:88px;z-index:2147483647;background:#1f6feb;color:#fff;'
    + 'font:600 14px/1 -apple-system,"PingFang SC","Microsoft YaHei",sans-serif;padding:14px 18px;'
    + 'border-radius:26px;box-shadow:0 6px 18px rgba(0,0,0,.28);-webkit-tap-highlight-color:transparent;';
  b.onclick = function () {
    b.textContent = '同步中…';
    setTimeout(function () {
      var r;
      try { r = zknuSyncSchedule(); } catch (e) { r = { ok: false, msg: '同步出错：' + e }; }
      if (window.Android && Android.saveSchedule) {
        Android.saveSchedule(JSON.stringify(r));
      }
      b.textContent = r.ok ? ('已同步 ' + r.courses.length + ' 条') : (r.msg || '同步失败');
      setTimeout(function () { b.textContent = '⟳ 同步课表到App'; }, 2600);
    }, 60);
  };
  document.body.appendChild(b);
})();
