(function () {
  var SUPPORTED = ['fr', 'es', 'en'];
  function detectLang() {
    try {
      var param = new URLSearchParams(window.location.search).get('lang');
      if (param && SUPPORTED.indexOf(param) !== -1) return param;
      var saved = window.localStorage.getItem('nexora_lang');
      if (saved && SUPPORTED.indexOf(saved) !== -1) return saved;
    } catch (_) {}
    var nav = (navigator.language || 'fr').slice(0, 2).toLowerCase();
    return SUPPORTED.indexOf(nav) !== -1 ? nav : 'fr';
  }
  function applyLang(lang) {
    if (SUPPORTED.indexOf(lang) === -1) lang = 'fr';
    document.documentElement.setAttribute('data-lang', lang);
    document.documentElement.setAttribute('lang', lang);
    try {
      window.localStorage.setItem('nexora_lang', lang);
    } catch (_) {}
    var buttons = document.querySelectorAll('.lang-pill button[data-set-lang]');
    for (var i = 0; i < buttons.length; i++) {
      var active = buttons[i].getAttribute('data-set-lang') === lang;
      buttons[i].setAttribute('aria-pressed', active ? 'true' : 'false');
    }
  }
  applyLang(detectLang());
  document.addEventListener('DOMContentLoaded', function () {
    applyLang(document.documentElement.getAttribute('data-lang') || 'fr');
    var buttons = document.querySelectorAll('.lang-pill button[data-set-lang]');
    for (var i = 0; i < buttons.length; i++) {
      buttons[i].addEventListener('click', function () {
        applyLang(this.getAttribute('data-set-lang'));
      });
    }
  });
})();
