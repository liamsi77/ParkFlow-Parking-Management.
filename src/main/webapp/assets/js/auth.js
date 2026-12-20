/* ==========================================================================
   ParkFlow — Auth page interactions (smooth tab switching & password hints)
   Progressive enhancement: works without JS via /login and /inscription links.
   ========================================================================== */
(function () {
  'use strict';

  var tabs = document.querySelector('.auth-tabs');
  var panelLogin = document.getElementById('panel-login');
  var panelRegister = document.getElementById('panel-register');
  var tabLogin = document.getElementById('tab-login');
  var tabRegister = document.getElementById('tab-register');

  function activate(mode, updateUrl) {
    if (!tabs || !panelLogin || !panelRegister) return;
    var isRegister = mode === 'register';
    tabs.setAttribute('data-active', isRegister ? 'register' : 'login');

    if (tabLogin) {
      tabLogin.classList.toggle('is-active', !isRegister);
      tabLogin.setAttribute('aria-selected', isRegister ? 'false' : 'true');
    }
    if (tabRegister) {
      tabRegister.classList.toggle('is-active', isRegister);
      tabRegister.setAttribute('aria-selected', isRegister ? 'true' : 'false');
    }

    panelLogin.hidden = isRegister;
    panelRegister.hidden = !isRegister;
    document.title = (isRegister ? 'Créer un compte' : 'Connexion') + ' · ParkFlow';

    if (updateUrl && window.history && window.history.replaceState) {
      var targetTab = isRegister ? tabRegister : tabLogin;
      if (targetTab && targetTab.getAttribute('href')) {
        window.history.replaceState(null, '', targetTab.getAttribute('href'));
      }
    }

    var focusEl = (isRegister ? panelRegister : panelLogin).querySelector('input:not([type=hidden])');
    if (focusEl) {
      setTimeout(function () { focusEl.focus(); }, 40);
    }
  }

  document.querySelectorAll('[data-auth-switch]').forEach(function (el) {
    el.addEventListener('click', function (e) {
      var mode = el.getAttribute('data-auth-switch');
      if (mode !== 'login' && mode !== 'register') return;
      e.preventDefault();
      activate(mode, true);
    });
  });

  // Indicateurs visuels en temps réel pour la politique de mot de passe
  var pwdInput = document.getElementById('reg-password');
  var rulesList = document.getElementById('pwdRules');
  if (pwdInput && rulesList) {
    var ruleLen = rulesList.querySelector('[data-rule="len"]');
    var ruleUpper = rulesList.querySelector('[data-rule="upper"]');
    var ruleDigit = rulesList.querySelector('[data-rule="digit"]');

    var updateRules = function () {
      var val = pwdInput.value || '';
      if (ruleLen) ruleLen.classList.toggle('is-ok', val.length >= 8);
      if (ruleUpper) ruleUpper.classList.toggle('is-ok', /[A-Z]/.test(val));
      if (ruleDigit) ruleDigit.classList.toggle('is-ok', /[0-9]/.test(val));
    };
    pwdInput.addEventListener('input', updateRules);
    updateRules();
  }
})();
