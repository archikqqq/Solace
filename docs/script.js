const root = document.documentElement;
const themeToggle = document.querySelector('#theme-toggle');
const themeColor = document.querySelector('meta[name="theme-color"]');

function setTheme(theme) {
  root.dataset.theme = theme;
  themeToggle.setAttribute('aria-pressed', String(theme === 'light'));
  themeColor.content = theme === 'light' ? '#f8f9fa' : '#131314';
}

setTheme(root.dataset.theme);
themeToggle.hidden = false;
themeToggle.addEventListener('click', async () => {
  if (root.dataset.themeTransition) return;

  const theme = root.dataset.theme === 'dark' ? 'light' : 'dark';
  const applyTheme = () => {
    setTheme(theme);
    try {
      localStorage.setItem('solace-theme', theme);
    } catch {
      // The switch still works for the current page if storage is blocked.
    }
  };

  if (!document.startViewTransition || matchMedia('(prefers-reduced-motion: reduce)').matches) {
    applyTheme();
    return;
  }

  const button = themeToggle.getBoundingClientRect();
  const x = button.left + button.width / 2;
  const y = button.top + button.height / 2;
  const radius = Math.hypot(Math.max(x, innerWidth - x), Math.max(y, innerHeight - y));
  const closed = `circle(0px at ${x}px ${y}px)`;
  const open = `circle(${radius}px at ${x}px ${y}px)`;
  const reveal = theme === 'dark';
  root.style.setProperty('--theme-circle-start', reveal ? closed : open);
  root.style.setProperty('--theme-circle-end', reveal ? open : closed);
  root.dataset.themeTransition = reveal ? 'reveal' : 'retract';

  try {
    const transition = document.startViewTransition(applyTheme);
    await transition.ready.catch(() => {});
    await transition.finished;
  } catch {
    applyTheme();
  } finally {
    delete root.dataset.themeTransition;
    root.style.removeProperty('--theme-circle-start');
    root.style.removeProperty('--theme-circle-end');
  }
});

const copyMode = document.querySelector('.copy-mode');
const copyVariants = Array.from(document.querySelectorAll('[data-plain]'), element => ({
  element,
  scientific: element.textContent,
  plain: element.dataset.plain,
}));

function setCopyMode(mode, animate = false) {
  root.dataset.copyMode = mode;
  for (const variant of copyVariants) {
    variant.element.textContent = variant[mode];
    if (animate) {
      variant.element.animate([{ opacity: .82 }, { opacity: 1 }], {
        duration: 200,
        easing: 'cubic-bezier(.22, 1, .36, 1)',
      });
    }
  }
}

try {
  if (localStorage.getItem('solace-copy-mode') === 'plain') {
    copyMode.querySelector('[value="plain"]').checked = true;
    setCopyMode('plain');
  }
} catch {
  // The controls still work when storage is blocked.
}
copyMode.hidden = false;
copyMode.addEventListener('change', event => {
  const mode = event.target.value;
  setCopyMode(mode, !matchMedia('(prefers-reduced-motion: reduce)').matches);
  try {
    localStorage.setItem('solace-copy-mode', mode);
  } catch {
    // Keep the choice for the current page.
  }
});

async function loadRelease() {
  try {
    const response = await fetch('https://api.github.com/repos/archikqqq/Solace/releases/latest', {
      headers: { Accept: 'application/vnd.github+json' },
      signal: AbortSignal.timeout?.(6500),
    });
    if (!response.ok) return;

    const release = await response.json();
    if (typeof release.tag_name !== 'string' || !release.tag_name || !Array.isArray(release.assets)) return;
    const apks = release.assets.filter(asset =>
      typeof asset?.name === 'string' &&
      /\.apk$/i.test(asset.name) &&
      Number.isFinite(asset.size) && asset.size > 0 &&
      typeof asset.browser_download_url === 'string' &&
      /^https:\/\/github\.com\/archikqqq\/(?:Solace|v2Nox)\/releases\/download\//i.test(asset.browser_download_url)
    );
    const apk = apks.find(asset => asset.name === 'app-debug.apk') ?? apks[0];
    if (!apk) return;

    const size = new Intl.NumberFormat('ru-RU', { maximumFractionDigits: 1 }).format(apk.size / 1_000_000);
    const releaseMeta = document.querySelector('#release-meta');
    releaseMeta.textContent = `${release.tag_name} / ${size} МБ`;
    releaseMeta.hidden = false;
    document.querySelector('#download').href = apk.browser_download_url;
  } catch {
    // Keep the GitHub Releases link from the HTML when the API is unavailable.
  }
}

void loadRelease();

const phone = document.querySelector('#phone');
const power = document.querySelector('#demo-power');
const status = document.querySelector('#demo-status');
const title = document.querySelector('#demo-title');
const hint = document.querySelector('#demo-hint');
const wave = document.querySelector('#demo-wave');
const ping = document.querySelector('#demo-ping');
const speed = document.querySelector('#demo-speed');

const states = {
  disconnected: ['Отключено', 'Подключить VPN', 'Нажмите кнопку питания'],
  connecting: ['Подключение…', 'Создаём защищённое соединение', 'Это займёт немного времени'],
  connected: ['Защищено', 'Вы под защитой', 'Нажмите, чтобы отключить VPN'],
  stopping: ['Отключение…', 'Завершаем соединение', 'Это займёт немного времени'],
};

function renderState(state) {
  const busy = state === 'connecting' || state === 'stopping';
  phone.dataset.state = state;
  [status.textContent, title.textContent, hint.textContent] = states[state];
  power.setAttribute('aria-disabled', String(busy));
  power.setAttribute('aria-label', state === 'connected' || state === 'stopping'
    ? 'Отключить VPN в демо'
    : 'Подключить VPN в демо');
  wave.hidden = !busy;
}

function updateTelemetry() {
  ping.textContent = `${Math.round(27 + Math.random() * 16)} мс`;
  speed.textContent = `${Math.round(72 + Math.random() * 25)} Мбит/с`;
}

let telemetryTimer;
power.disabled = false;
power.addEventListener('click', () => {
  const state = phone.dataset.state;
  if (state === 'disconnected') {
    renderState('connecting');
    window.setTimeout(() => {
      renderState('connected');
      updateTelemetry();
      telemetryTimer = window.setInterval(updateTelemetry, 1250);
    }, 1350);
  } else if (state === 'connected') {
    renderState('stopping');
    window.clearInterval(telemetryTimer);
    ping.textContent = 'Нет данных';
    speed.textContent = 'Нет данных';
    window.setTimeout(() => renderState('disconnected'), 650);
  }
});
