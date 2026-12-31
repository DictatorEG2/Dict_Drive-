(() => {
  const strings = {
    en: {
      eyebrow: "SECURE FILE SHARE",
      loadingTitle: "Opening your shared file",
      loadingBody: "Checking this share link…",
      openApp: "Open in Dict_Drive",
      installApp: "Install Dict_Drive",
      privacy: "Your file stays in Telegram. Dict_Drive stores only the share link details.",
      invalidTitle: "This share link is not valid",
      invalidBody: "Check that the link was copied completely.",
      expiredTitle: "This share link is no longer available",
      expiredBody: "The owner may have expired, disabled, or reached the use limit for this link.",
      configTitle: "Dict_Drive sharing is being set up",
      configBody: "This link service has not been connected to its Firebase project yet."
    },
    ar: {
      eyebrow: "مشاركة ملفات آمنة",
      loadingTitle: "جارٍ فتح الملف المُشارك",
      loadingBody: "نتحقق من صلاحية رابط المشاركة…",
      openApp: "فتح في Dict_Drive",
      installApp: "تثبيت Dict_Drive",
      privacy: "ملفك يظل محفوظًا في تيليجرام. يخزن Dict_Drive بيانات رابط المشاركة فقط.",
      invalidTitle: "رابط المشاركة غير صالح",
      invalidBody: "تأكد من نسخ الرابط كاملًا.",
      expiredTitle: "رابط المشاركة لم يعد متاحًا",
      expiredBody: "ربما انتهت صلاحيته أو عطّله المالك أو وصل إلى حد الاستخدام.",
      configTitle: "جارٍ إعداد مشاركة Dict_Drive",
      configBody: "لم يتم ربط خدمة الروابط بمشروع Firebase بعد."
    }
  };

  const lang = (navigator.language || "en").toLowerCase().startsWith("ar") ? "ar" : "en";
  const t = strings[lang];
  document.documentElement.lang = lang;
  document.documentElement.dir = lang === "ar" ? "rtl" : "ltr";
  document.querySelectorAll("[data-i18n]").forEach((node) => {
    const key = node.dataset.i18n;
    if (t[key]) node.textContent = t[key];
  });

  const status = document.getElementById("status");
  const details = document.getElementById("file-details");
  const actions = document.getElementById("actions");
  const token = window.location.pathname.match(/^\/s\/([A-Za-z0-9_-]{22,64})\/?$/)?.[1];

  const showError = (title, body) => {
    document.querySelector("h1").textContent = title;
    status.textContent = body;
  };

  const formatSize = (bytes) => {
    if (!Number.isFinite(bytes) || bytes <= 0) return "";
    const units = ["B", "KB", "MB", "GB", "TB"];
    let value = bytes;
    let unit = 0;
    while (value >= 1024 && unit < units.length - 1) { value /= 1024; unit++; }
    return `${value.toFixed(unit === 0 ? 0 : 1)} ${units[unit]}`;
  };

  const firestoreValue = (field) => {
    if (!field) return null;
    if ("stringValue" in field) return field.stringValue;
    if ("integerValue" in field) return Number(field.integerValue);
    if ("booleanValue" in field) return field.booleanValue;
    if ("timestampValue" in field) return Date.parse(field.timestampValue);
    return null;
  };

  async function loadShare() {
    if (!token) return showError(t.invalidTitle, t.invalidBody);

    const config = window.DICT_DRIVE_SHARE_CONFIG || {};
    if (!config.projectId || config.projectId.startsWith("REPLACE_") ||
        !config.apiKey || config.apiKey.startsWith("REPLACE_")) {
      return showError(t.configTitle, t.configBody);
    }

    try {
      const endpoint = `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(config.projectId)}/databases/(default)/documents/shares/${encodeURIComponent(token)}?key=${encodeURIComponent(config.apiKey)}`;
      const response = await fetch(endpoint, { headers: { Accept: "application/json" }, cache: "no-store" });
      if (!response.ok) throw new Error("share-unavailable");
      const shareDoc = await response.json();
      const fields = shareDoc.fields || {};
      const data = Object.fromEntries(Object.entries(fields).map(([key, value]) => [key, firestoreValue(value)]));
      const expired = data.expiresAt != null && data.expiresAt <= Date.now();
      const exhausted = data.maxUses > 0 && data.useCount >= data.maxUses;
      if (data.disabled !== false || expired || exhausted) throw new Error("share-unavailable");

      document.getElementById("file-name").textContent = data.name || "Shared file";
      const meta = [formatSize(data.sizeBytes), data.mimeType].filter(Boolean).join(" · ");
      document.getElementById("file-meta").textContent = meta;
      details.hidden = false;
      actions.hidden = false;
      status.textContent = lang === "ar" ? "تم التحقق من الرابط. افتح الملف باستخدام التطبيق." : "The link is valid. Open the file with the app.";
      document.querySelector("h1").textContent = data.name || (lang === "ar" ? "ملف تمت مشاركته معك" : "A file was shared with you");
      const username = typeof data.telegramUsername === "string"
        ? data.telegramUsername.trim().replace(/^@/, "")
        : "";
      const messageId = Number(data.messageId);
      if (!/^[A-Za-z][A-Za-z0-9_]{4,31}$/.test(username) ||
          !Number.isSafeInteger(messageId) || messageId <= 0) {
        throw new Error("share-target-invalid");
      }

      // The copied/shareable URL remains HTTPS. This launch URI is only
      // used by the landing-page button to hand the resolved target to the app.
      const appUri = new URL("dictdrive://share/public");
      appUri.searchParams.set("channel", username);
      appUri.searchParams.set("message", String(messageId));
      document.getElementById("open-app").href = appUri.toString();
      document.getElementById("install-app").href = config.installUrl || "https://github.com/DictatorEG2/Dict_Drive-/releases/latest";
    } catch {
      showError(t.expiredTitle, t.expiredBody);
    }
  }

  loadShare();
})();
