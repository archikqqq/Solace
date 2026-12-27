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

const phone = document.querySelector('#phone');
const power = document.querySelector('#demo-power');
const status = document.querySelector('#demo-status');
const title = document.querySelector('#demo-title');
const hint = document.querySelector('#demo-hint');
const ping = document.querySelector('#demo-ping');
const speed = document.querySelector('#demo-speed');

const states = {
  disconnected: ['Отключено', 'Подключить VPN', 'Нажмите кнопку питания'],
  connecting: ['Подключение…', 'Подключаем VPN', 'Нажмите, чтобы отменить'],
  connected: ['Подключено', 'VPN подключён', 'Нажмите, чтобы отключить VPN'],
  stopping: ['Отключение…', 'Завершаем соединение', 'Это займёт немного времени'],
};

function renderState(state) {
  phone.dataset.state = state;
  [status.textContent, title.textContent, hint.textContent] = states[state];
  power.setAttribute('aria-disabled', String(state === 'stopping'));
  const action = {
    disconnected: 'Подключить VPN в демо',
    connecting: 'Отменить подключение',
    connected: 'Отключить VPN в демо',
    stopping: 'Отключение VPN',
  };
  power.setAttribute('aria-label', action[state]);
}

function updateTelemetry() {
  ping.textContent = `${Math.round(27 + Math.random() * 16)} мс`;
  speed.textContent = `${Math.round(72 + Math.random() * 25)} Мбит/с`;
}

let telemetryTimer;
let connectionTimer;
power.disabled = false;
power.addEventListener('click', () => {
  const state = phone.dataset.state;
  if (state === 'disconnected') {
    renderState('connecting');
    connectionTimer = window.setTimeout(() => {
      renderState('connected');
      updateTelemetry();
      telemetryTimer = window.setInterval(updateTelemetry, 1250);
    }, 1350);
  } else if (state === 'connecting') {
    window.clearTimeout(connectionTimer);
    renderState('disconnected');
  } else if (state === 'connected') {
    renderState('stopping');
    window.clearInterval(telemetryTimer);
    ping.textContent = 'Нет данных';
    speed.textContent = 'Нет данных';
    window.setTimeout(() => renderState('disconnected'), 650);
  }
});
