(function () {
  var forms = document.querySelectorAll(".approve-form");
  var params = new URLSearchParams(window.location.search);
  var selectedUserId = params.get("userId");
  var selectedSupervisor = params.get("supervisor");

  function decrementChip(selector) {
    if (!selector) return;
    var chip = document.querySelector(selector);
    if (!chip) return;
    var countEl = chip.querySelector(".worker-chip-count");
    if (!countEl) return;
    var current = parseInt(countEl.textContent, 10);
    if (isNaN(current)) return;
    if (current <= 1) countEl.remove();
    else countEl.textContent = current - 1;
  }

  function decrementPending() {
    var countEl = document.getElementById("pending-count");
    var badgeEl = document.getElementById("pending-badge");
    var flashEl = document.getElementById("pending-flash");
    var current = countEl ? parseInt(countEl.textContent, 10) : NaN;
    if (!isNaN(current)) {
      var next = Math.max(0, current - 1);
      if (countEl) countEl.textContent = next;
      if (badgeEl) {
        badgeEl.textContent = next;
        if (next === 0) badgeEl.style.display = "none";
      }
      if (flashEl && next === 0) flashEl.style.display = "none";
    }
    if (selectedUserId) {
      decrementChip('.worker-chip[data-user-id="' + selectedUserId + '"]');
    }
    if (selectedSupervisor) {
      decrementChip('.worker-chip[data-supervisor="' + selectedSupervisor + '"]');
    }
  }

  function showEmptyRowIfNeeded() {
    var body = document.getElementById("applications-body");
    if (!body) return;
    if (body.querySelector(".application-row")) return;
    if (document.getElementById("applications-empty")) return;
    var tr = document.createElement("tr");
    tr.id = "applications-empty";
    var td = document.createElement("td");
    td.colSpan = selectedUserId ? 4 : 5;
    td.className = "empty";
    td.textContent = selectedUserId
      ? "この稼働者の承認待ちはありません。"
      : "この担当者の承認待ちはありません。";
    tr.appendChild(td);
    body.appendChild(tr);
  }

  forms.forEach(function (form) {
    form.addEventListener("submit", function (e) {
      e.preventDefault();
      var button = form.querySelector("button[type='submit']");
      if (button) button.disabled = true;

      fetch(form.action, {
        method: "POST",
        body: new FormData(form),
        headers: { "X-Requested-With": "XMLHttpRequest" },
        credentials: "same-origin"
      })
        .then(function (res) {
          if (!res.ok) throw new Error("approve failed: " + res.status);
          var row = form.closest("tr");
          if (row) row.remove();
          decrementPending();
          showEmptyRowIfNeeded();
        })
        .catch(function () {
          if (button) button.disabled = false;
          alert("承認に失敗しました。画面を再読み込みしてください。");
        });
    });
  });
})();
