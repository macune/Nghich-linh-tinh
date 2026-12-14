const greetingEl = document.getElementById("greeting");
const nameForm = document.getElementById("name-form");
const nameInput = document.getElementById("name-input");
const clockEl = document.getElementById("clock");
const counterEl = document.getElementById("counter");
const countBtn = document.getElementById("count-btn");
const resetBtn = document.getElementById("reset-btn");
const themeToggleBtn = document.getElementById("theme-toggle");

let clickCount = 0;

function updateClock() {
  const now = new Date();
  clockEl.textContent = now.toLocaleTimeString("vi-VN", {
    hour12: false,
  });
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
  const name = nameInput.value.trim();
  greetingEl.textContent = name
    ? `Xin chào, ${name}! 🚀`
    : "Xin chào, thế giới! 👋";
  nameInput.value = "";
});

countBtn.addEventListener("click", () => {
  clickCount += 1;
  counterEl.textContent = String(clickCount);
});

resetBtn.addEventListener("click", () => {
  clickCount = 0;
  counterEl.textContent = "0";
  greetingEl.textContent = "Xin chào, thế giới! 👋";
  nameInput.value = "";
});

updateClock();
setInterval(updateClock, 1000);
