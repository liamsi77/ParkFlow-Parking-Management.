/* ==========================================================================
   ParkFlow — interactions (sidebar, modals, tri de table, cascade, toasts)
   Aucune dépendance externe.
   ========================================================================== */
(function () {
  'use strict';

  var ctx = document.body.dataset.ctx || '';

  /* ------------------------------ Sidebar -------------------------------- */
  var menuBtn = document.getElementById('menuBtn');
  var overlay = document.getElementById('sidebarOverlay');
  if (menuBtn) {
    menuBtn.addEventListener('click', function () {
      document.body.classList.toggle('sidebar-open');
    });
  }
  if (overlay) {
    overlay.addEventListener('click', function () {
      document.body.classList.remove('sidebar-open');
    });
  }

  /* ------------------------------ Toasts --------------------------------- */
  function dismissToast(el) {
    if (!el) return;
    el.style.transition = 'opacity .25s, transform .25s';
    el.style.opacity = '0';
    el.style.transform = 'translateX(40px)';
    setTimeout(function () { if (el.parentNode) el.parentNode.removeChild(el); }, 260);
  }
  document.querySelectorAll('.toast').forEach(function (t) {
    var close = t.querySelector('.toast-close');
    if (close) close.addEventListener('click', function () { dismissToast(t); });
    setTimeout(function () { dismissToast(t); }, 6500);
  });

  /* ------------------------------ Modals --------------------------------- */
  var lastTrigger = null;

  function modalOf(el) {
    return el.closest ? el.closest('.modal-overlay') : null;
  }

  function openModal(id, trigger) {
    var m = document.getElementById(id);
    if (!m) return;
    lastTrigger = trigger || null;
    m.hidden = false;
    document.documentElement.style.overflow = 'hidden';

    var form = m.querySelector('form');
    var actionField = m.querySelector('[data-action-field]');
    var isEdit = trigger && trigger.dataset.mode === 'edit';

    if (form && trigger) {
      if (isEdit) {
        if (actionField) actionField.value = 'update';
        var idField = m.querySelector('[data-id-field]');
        if (idField && trigger.dataset.id) idField.value = trigger.dataset.id;
        populate(m, trigger.dataset);
        setMode(m, 'edit');
      } else if (trigger.dataset.mode === 'new') {
        form.reset();
        if (actionField) actionField.value = 'create';
        var idFieldNew = m.querySelector('[data-id-field]');
        if (idFieldNew) idFieldNew.value = '';
        setMode(m, 'new');
        refreshCascade(form);
      }
    } else if (form && actionField) {
      // Réouverture après erreur de validation : on respecte la soumission d'origine
      setMode(m, actionField.value === 'update' ? 'edit' : 'new');
    }

    var first = m.querySelector('input:not([type=hidden]):not([readonly]), select, textarea, button[data-close]');
    if (first) setTimeout(function () { first.focus(); }, 60);
    if (trigger && trigger.tagName === 'BUTTON') trigger.blur();
  }

  function setMode(m, mode) {
    var tNew = m.querySelector('[data-title-new]');
    var tEdit = m.querySelector('[data-title-edit]');
    if (tNew) tNew.hidden = (mode === 'edit');
    if (tEdit) tEdit.hidden = (mode !== 'edit');
    var hint = m.querySelector('[data-pwd-hint]');
    var req = m.querySelector('[data-pwd-req]');
    if (hint) hint.hidden = (mode !== 'edit');
    if (req) req.hidden = (mode === 'edit');
    var submit = m.querySelector('[data-submit-label]');
    if (submit && mode === 'edit') submit.dataset.editLabel = submit.textContent;
    if (submit && mode === 'new' && submit.dataset.editLabel) submit.textContent = submit.dataset.editLabel;
  }

  /** Copie les data-* du bouton « Modifier » vers les champs du formulaire. */
  function populate(modal, data) {
    var form = modal.querySelector('form');
    if (!form) return;
    Object.keys(data).forEach(function (key) {
      if (key === 'id' || key === 'mode' || key === 'open') return;
      var value = data[key];
      var ctrl = findControl(form, key);
      if (!ctrl) return;
      if (ctrl.tagName === 'SELECT') {
        ctrl.value = value;
        if (ctrl.value !== value) {
          // option absente : on la crée pour ne pas perdre la donnée
          var opt = document.createElement('option');
          opt.value = value;
          opt.textContent = value;
          opt.selected = true;
          ctrl.appendChild(opt);
        }
      } else {
        ctrl.value = value;
      }
    });
    refreshCascade(form);
  }

  function snake(s) { return s.replace(/[A-Z]/g, function (c) { return '_' + c.toLowerCase(); }); }
  function camel(s) { return s.replace(/_([a-z])/g, function (m, c) { return c.toUpperCase(); }); }

  function findControl(form, key) {
    return form.elements.namedItem(key)
        || form.elements.namedItem(snake(key))
        || form.elements.namedItem(camel(key))
        || form.querySelector('[name="' + key + '"], [name="' + snake(key) + '"], [name="' + camel(key) + '"]');
  }

  function closeModal(m) {
    if (!m) return;
    m.hidden = true;
    if (!document.querySelector('.modal-overlay:not([hidden])')) {
      document.documentElement.style.overflow = '';
    }
    if (lastTrigger && document.contains(lastTrigger)) lastTrigger.focus();
    lastTrigger = null;
  }

  document.addEventListener('click', function (e) {
    var opener = e.target.closest('[data-open]');
    if (opener) {
      e.preventDefault();
      openModal(opener.dataset.open, opener);
      return;
    }
    var closer = e.target.closest('[data-close]');
    if (closer) {
      e.preventDefault();
      closeModal(modalOf(closer));
      return;
    }
    if (e.target.classList && e.target.classList.contains('modal-overlay')) {
      closeModal(e.target);
    }
  });

  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape') {
      var open = document.querySelector('.modal-overlay:not([hidden])');
      if (open) closeModal(open);
    }
  });

  // Ouverture automatique (erreur de validation ou ?action=new)
  var autoId = document.body.dataset.openModal;
  if (autoId) {
    setTimeout(function () { openModal(autoId, null); }, 80);
  }

  /* --------------------------- Confirmation ------------------------------ */
  document.querySelectorAll('form[data-confirm]').forEach(function (f) {
    f.addEventListener('submit', function (e) {
      if (!window.confirm(f.dataset.confirm)) {
        e.preventDefault();
      }
    });
  });

  /* ------------------------ Tri des tableaux ----------------------------- */
  document.querySelectorAll('table th.sortable').forEach(function (th, index) {
    th.addEventListener('click', function () {
      var table = th.closest('table');
      var tbody = table.tBodies[0];
      if (!tbody) return;
      var idx = Array.prototype.indexOf.call(th.parentNode.children, th);
      var type = th.dataset.type || 'text';
      var asc = !th.classList.contains('sort-asc');

      table.querySelectorAll('th.sortable').forEach(function (h) {
        h.classList.remove('sort-asc', 'sort-desc');
      });
      th.classList.add(asc ? 'sort-asc' : 'sort-desc');

      var rows = Array.prototype.slice.call(tbody.rows);
      rows.sort(function (a, b) {
        var ca = a.cells[idx], cb = b.cells[idx];
        if (!ca || !cb) return 0;
        var va = ca.textContent.trim(), vb = cb.textContent.trim();
        var r;
        if (type === 'num') {
          r = numValue(va) - numValue(vb);
        } else {
          r = va.localeCompare(vb, 'fr', { sensitivity: 'base' });
        }
        return asc ? r : -r;
      });
      rows.forEach(function (r) { tbody.appendChild(r); });
    });
  });

  function numValue(s) {
    var n = parseFloat(String(s).replace(/[^\d.,-]/g, '').replace(',', '.'));
    return isNaN(n) ? 0 : n;
  }

  /* --------------------- Cascade véhicule/place/tarif -------------------- */
  var FD = window.FORM_DATA || { vehicules: [], places: [], tarifs: [] };

  function fillSelect(sel, items, labelFn, selected) {
    if (!sel) return;
    var keep = selected != null && selected !== '' ? String(selected) : sel.value;
    sel.innerHTML = '';
    var placeholder = document.createElement('option');
    placeholder.value = '';
    placeholder.textContent = sel.dataset.placeholder || '— Choisir —';
    sel.appendChild(placeholder);
    items.forEach(function (it) {
      var o = document.createElement('option');
      o.value = it.value;
      o.textContent = it.label;
      sel.appendChild(o);
    });
    if (keep) sel.value = keep;
    if (sel.value !== keep && keep) {
      sel.value = '';
    }
  }

  function fillVehicules(selected) {
    var sel = document.getElementById('r-vehicule');
    if (!sel) return;
    var clientId = (document.getElementById('r-client') || {}).value;
    var items = (FD.vehicules || []).filter(function (v) {
      return !clientId || String(v.clientId) === String(clientId);
    }).map(function (v) {
      return { value: v.id, label: v.immat };
    });
    fillSelect(sel, items, null, selected);
  }

  function fillPlaces(selected) {
    var sel = document.getElementById('r-place');
    if (!sel) return;
    var parkingId = (document.getElementById('r-parking') || {}).value;
    var items = (FD.places || []).filter(function (p) {
      if (!parkingId) return false;
      if (String(p.parkingId) !== String(parkingId)) return false;
      return p.statut === 'LIBRE' || String(p.id) === String(selected || '');
    }).map(function (p) {
      return { value: p.id, label: p.numero + ' · ' + p.type };
    });
    fillSelect(sel, items, null, selected);
  }

  function fillTarifs(selected) {
    var sel = document.getElementById('r-tarif');
    if (!sel) return;
    var parkingId = (document.getElementById('r-parking') || {}).value;
    var items = (FD.tarifs || []).filter(function (t) {
      return parkingId && String(t.parkingId) === String(parkingId);
    }).map(function (t) {
      return { value: t.id, label: t.nom + ' — ' + t.prixHeure + ' DH/h' };
    });
    fillSelect(sel, items, null, selected);
  }

  function refreshCascade(form) {
    if (!form || !form.dataset.cascade) return;
    fillVehicules((form.elements['id_vehicule'] || {}).value);
    fillPlaces((form.elements['id_place'] || {}).value);
    fillTarifs((form.elements['id_tarif'] || {}).value);
  }

  function bindCascade() {
    var form = document.querySelector('form[data-cascade]');
    if (!form) return;
    var client = document.getElementById('r-client');
    var parking = document.getElementById('r-parking');
    if (client) client.addEventListener('change', function () { fillVehicules(); });
    if (parking) parking.addEventListener('change', function () {
      fillPlaces();
      fillTarifs();
    });
    refreshCascade(form);
  }

  /* ------------------------------ Init ----------------------------------- */
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', bindCascade);
  } else {
    bindCascade();
  }
})();
