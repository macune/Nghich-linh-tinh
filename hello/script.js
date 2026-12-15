const greetingEl = document.getElementById("greeting");
const nameForm = document.getElementById("name-form");
const nameInput = document.getElementById("name-input");
const clockEl = document.getElementById("clock");
const dateEl = document.getElementById("date");
const counterEl = document.getElementById("counter");
const countBtn = document.getElementById("count-btn");
const resetBtn = document.getElementById("reset-btn");
const themeToggleBtn = document.getElementById("theme-toggle");

const WEEKDAYS_VI = [
  "Chủ Nhật",
  "Thứ Hai",
  "Thứ Ba",
  "Thứ Tư",
  "Thứ Năm",
  "Thứ Sáu",
  "Thứ Bảy",
];

let clickCount = 0;
let currentName = "";

function getTimeGreeting(hour) {
  if (hour >= 5 && hour < 12) {
    return { text: "Chào buổi sáng", emoji: "☀️" };
  }
  if (hour >= 12 && hour < 18) {
    return { text: "Chào buổi chiều", emoji: "🌤️" };
  }
  return { text: "Chào buổi tối", emoji: "🌙" };
}

function renderGreeting(now) {
  const { text, emoji } = getTimeGreeting(now.getHours());
  greetingEl.textContent = currentName
    ? `${text}, ${currentName}! ${emoji}`
    : `${text}! ${emoji}`;
}

function updateClock() {
  const now = new Date();

  clockEl.textContent = now.toLocaleTimeString("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
    hour12: false,
  });

  const weekday = WEEKDAYS_VI[now.getDay()];
  const day = String(now.getDate()).padStart(2, "0");
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const year = now.getFullYear();
  dateEl.textContent = `${weekday}, ngày ${day}/${month}/${year}`;

  renderGreeting(now);
}

function saveTheme(theme) {
  try {
    localStorage.setItem("hello-theme", theme);
  } catch {
    // Ignore storage errors in restricted environments
  }
}

function loadTheme() {
  try {
    return localStorage.getItem("hello-theme") || "light";
  } catch {
    return "light";
  }
}

function applyTheme(theme) {
  document.documentElement.setAttribute("data-theme", theme);
  themeToggleBtn.textContent = theme === "dark" ? "☀️ Sáng" : "🌙 Tối";
  saveTheme(theme);
}

applyTheme(loadTheme());

themeToggleBtn.addEventListener("click", () => {
  const current = document.documentElement.getAttribute("data-theme");
  applyTheme(current === "dark" ? "light" : "dark");
});

nameForm.addEventListener("submit", (event) => {
  event.preventDefault();
  currentName = nameInput.value.trim();
  renderGreeting(new Date());
  nameInput.value = "";
});

countBtn.addEventListener("click", () => {
  clickCount += 1;
  counterEl.textContent = String(clickCount);
});

resetBtn.addEventListener("click", () => {
  clickCount = 0;
  currentName = "";
  counterEl.textContent = "0";
  renderGreeting(new Date());
  nameInput.value = "";
});

updateClock();
setInterval(updateClock, 1000);
