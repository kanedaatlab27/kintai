(function () {
  var statusEl = document.getElementById("geo-status");
  var forms = document.querySelectorAll(".geo-form");

  function setStatus(text, isError) {
    if (!statusEl) return;
    statusEl.textContent = text;
    statusEl.classList.toggle("hint-error", !!isError);
  }

  setStatus("出勤・退勤・早退を押すと位置情報を確認します", false);

  forms.forEach(function (form) {
    form.addEventListener("submit", function (e) {
      // 位置情報セット済みならそのまま送信
      if (form.dataset.geoReady === "true") {
        return;
      }
      e.preventDefault();

      if (!navigator.geolocation) {
        setStatus("この端末では位置情報を使えないため打刻できません。別の端末で開いてください。", true);
        return;
      }

      var button = form.querySelector("button[type='submit']");
      if (button) button.disabled = true;
      setStatus("位置情報を取得中…", false);

      navigator.geolocation.getCurrentPosition(
        function (pos) {
          var lat = form.querySelector(".geo-lat");
          var lng = form.querySelector(".geo-lng");
          if (lat) lat.value = pos.coords.latitude;
          if (lng) lng.value = pos.coords.longitude;
          form.dataset.geoReady = "true";
          setStatus("位置情報OK", false);
          form.submit();
        },
        function () {
          if (button) button.disabled = false;
          setStatus("位置情報を許可しないと出勤・退勤・早退できません。ブラウザで許可して、もう一度ボタンを押してください。", true);
        },
        { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
      );
    });
  });
})();
