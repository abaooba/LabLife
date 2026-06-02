package edu.uchicago.ucls.lablife.controllers.planner;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.web.WebView;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ResourceBundle;

public class FlashcardsController implements Initializable {

    private static final File WEB_STORAGE_DIR = Path.of(
            System.getProperty("user.home"), ".lablife", "web-storage").toFile();
    private static final Path FLASHCARDS_FILE = Path.of(
            System.getProperty("user.home"), ".lablife", "flashcards.html");

    @FXML private WebView flashcardView;

    private Runnable onBack;

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        loadFlashcards();
    }

    @FXML private void onBack() {
        if (onBack != null) onBack.run();
    }

    private void loadFlashcards() {
        if (flashcardView == null) return;
        flashcardView.setContextMenuEnabled(false);
        flashcardView.getEngine().setUserDataDirectory(WEB_STORAGE_DIR);

        String html = buildFlashcardsHtml();
        try {
            Files.createDirectories(FLASHCARDS_FILE.getParent());
            Files.createDirectories(WEB_STORAGE_DIR.toPath());
            Files.writeString(FLASHCARDS_FILE, html);
            flashcardView.getEngine().load(FLASHCARDS_FILE.toUri().toString());
        } catch (IOException ex) {
            flashcardView.getEngine().loadContent(html);
        }
    }

    private String buildFlashcardsHtml() {
        return """
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>LabLife Flashcards</title>
<style>
:root {
  color-scheme: light dark;
  --bg: #f5f5f5;
  --panel: #ffffff;
  --card: #ffffff;
  --text: #222222;
  --muted: #686868;
  --border: #e2d7d7;
  --field: #fafafa;
  --accent: #800000;
  --accent-soft: #f7e9e9;
  --accent-text: #ffffff;
  --danger: #b42318;
  --danger-border: #e9b8b2;
  --focus-ring: rgba(128, 0, 0, 0.25);
  --overlay: rgba(255, 255, 255, 0.94);
  --shadow: 0 10px 28px rgba(25, 20, 20, 0.10);
}
@media (prefers-color-scheme: dark) {
  :root {
    --bg: #101214;
    --panel: #171a1d;
    --card: #1e2226;
    --text: #edf0f2;
    --muted: #a4abb2;
    --border: #343a40;
    --field: #111417;
    --accent: #ff6b6b;
    --accent-soft: #332020;
    --accent-text: #111417;
    --danger: #ff8a80;
    --danger-border: #72423e;
    --focus-ring: rgba(255, 107, 107, 0.32);
    --overlay: rgba(23, 26, 29, 0.94);
    --shadow: 0 12px 34px rgba(0, 0, 0, 0.35);
  }
}
* { box-sizing: border-box; }
body {
  margin: 0;
  background: var(--bg);
  color: var(--text);
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  font-size: 14px;
}
main {
  display: grid;
  grid-template-columns: minmax(280px, 380px) minmax(360px, 1fr);
  gap: 24px;
  padding: 26px 32px 34px;
  min-height: 100vh;
}
.panel {
  background: var(--panel);
  border: 1px solid var(--border);
  border-radius: 8px;
  box-shadow: var(--shadow);
}
.editor {
  padding: 20px;
  align-self: start;
}
h1, h2, p { margin: 0; }
h1 {
  font-size: 24px;
  line-height: 1.15;
  margin-bottom: 6px;
}
.hint {
  color: var(--muted);
  line-height: 1.4;
  margin-bottom: 18px;
}
label {
  display: block;
  font-weight: 700;
  color: var(--text);
  margin: 14px 0 6px;
}
textarea {
  width: 100%;
  min-height: 96px;
  resize: vertical;
  border: 1px solid var(--border);
  border-radius: 7px;
  background: var(--field);
  color: var(--text);
  padding: 10px 11px;
  font: inherit;
  line-height: 1.4;
}
textarea:focus {
  outline: 2px solid var(--focus-ring);
  border-color: var(--accent);
}
.save {
  width: 100%;
  margin-top: 16px;
}
button {
  border: 1px solid var(--border);
  border-radius: 7px;
  background: var(--panel);
  color: var(--text);
  font: inherit;
  font-weight: 700;
  padding: 9px 14px;
  cursor: pointer;
}
button:hover:not(:disabled) { border-color: var(--accent); }
button:disabled {
  cursor: default;
  opacity: 0.48;
}
.primary {
  background: var(--accent);
  border-color: var(--accent);
  color: var(--accent-text);
}
.danger {
  color: var(--danger);
  border-color: var(--danger-border);
}
.study {
  min-width: 0;
  display: grid;
  grid-template-rows: auto minmax(280px, 1fr) auto;
  gap: 16px;
}
.study-head {
  padding: 18px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}
.head-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  justify-content: flex-end;
}
.count {
  color: var(--muted);
  font-weight: 700;
}
.stage {
  min-height: 320px;
}
.flashcard {
  position: relative;
  width: 100%;
  min-height: 320px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 36px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--card);
  box-shadow: var(--shadow);
  overflow: auto;
  cursor: pointer;
  transform: rotateY(0deg) scale(1);
  transition: transform 240ms ease, box-shadow 240ms ease;
}
.flashcard.turning {
  transform: rotateY(90deg) scale(0.98);
  box-shadow: 0 8px 18px rgba(25, 20, 20, 0.08);
}
.face-content {
  max-width: 760px;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  text-align: center;
  font-size: clamp(22px, 3vw, 34px);
  line-height: 1.25;
}
.eyebrow {
  position: absolute;
  top: 16px;
  left: 18px;
  color: var(--muted);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.04em;
  text-transform: uppercase;
}
.empty {
  min-height: 320px;
  display: grid;
  place-items: center;
  text-align: center;
  padding: 34px;
  color: var(--muted);
}
.empty strong {
  display: block;
  color: var(--text);
  font-size: 20px;
  margin-bottom: 6px;
}
.controls {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  padding-bottom: 6px;
}
.match-launch {
  display: flex;
  gap: 14px;
  align-items: center;
  justify-content: space-between;
  margin: 12px auto 8px;
  max-width: 760px;
  padding: 16px 18px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--panel);
  box-shadow: var(--shadow);
}
.match-launch-text strong {
  display: block;
  color: var(--text);
  font-size: 16px;
  margin-bottom: 3px;
}
.match-launch-text span {
  display: block;
  color: var(--muted);
  line-height: 1.35;
}
.match-launch button {
  min-width: 170px;
  padding: 13px 20px;
  font-size: 16px;
}
.side-note {
  color: var(--muted);
  text-align: center;
  font-size: 12px;
}
.match-game {
  display: none;
  min-height: 100vh;
  padding: 24px 30px 32px;
}
body.match-mode main {
  display: none;
}
body.match-mode .match-game {
  display: grid;
  grid-template-rows: auto 1fr;
  gap: 18px;
}
.match-top {
  display: flex;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
  padding: 18px 20px;
}
.match-title h1 {
  margin-bottom: 4px;
}
.match-title p {
  color: var(--muted);
  line-height: 1.35;
}
.match-stats {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  flex-wrap: wrap;
  min-width: 260px;
}
.timer {
  color: var(--accent);
  font-size: 22px;
  font-weight: 800;
}
.penalty {
  color: var(--danger);
  font-weight: 800;
}
.match-board {
  position: relative;
  min-height: 470px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--panel);
  box-shadow: var(--shadow);
  overflow: hidden;
}
.match-tile {
  position: absolute;
  width: 220px;
  max-width: 32%;
  min-height: 72px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 12px 14px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--card);
  color: var(--text);
  box-shadow: 0 7px 18px rgba(25, 20, 20, 0.08);
  cursor: pointer;
  text-align: center;
  line-height: 1.25;
  overflow-wrap: anywhere;
  transition: transform 150ms ease, border-color 150ms ease, opacity 180ms ease;
}
.match-tile.question {
  border-left: 5px solid var(--accent);
}
.match-tile.answer {
  border-left: 5px solid var(--muted);
}
.match-tile.selected {
  border-color: var(--accent);
  transform: scale(1.04);
  box-shadow: 0 10px 24px rgba(128, 0, 0, 0.18);
}
.match-tile.matched {
  opacity: 0;
  transform: scale(0.88);
  pointer-events: none;
}
.match-tile.wrong {
  border-color: var(--danger);
  transform: translateX(8px);
}
.match-complete {
  position: absolute;
  inset: 0;
  display: none;
  place-items: center;
  padding: 28px;
  background: var(--overlay);
  text-align: center;
}
.match-complete.show {
  display: grid;
}
.match-complete strong {
  display: block;
  margin-bottom: 8px;
  color: var(--accent);
  font-size: 28px;
}
body.review-mode main {
  grid-template-columns: 1fr;
}
body.review-mode .editor {
  display: none;
}
body.review-mode .flashcard {
  min-height: calc(100vh - 230px);
}
body.review-mode .face-content {
  max-width: 980px;
  font-size: clamp(34px, 5vw, 64px);
}
@media (max-width: 820px) {
  main {
    grid-template-columns: 1fr;
    padding: 18px;
  }
  .study { grid-template-rows: auto auto auto; }
}
</style>
</head>
<body>
<main>
  <section class="panel editor" aria-label="Create flashcard">
    <h1>Flashcard maker</h1>
    <p class="hint">Create quick study cards, then click the card to flip between question and answer.</p>
    <label for="question">Question</label>
    <textarea id="question" placeholder="What do you want to remember?"></textarea>
    <label for="answer">Answer</label>
    <textarea id="answer" placeholder="Write the answer here"></textarea>
    <button class="primary save" id="saveBtn">Create card</button>
  </section>

  <section class="study" aria-label="Study flashcards">
    <div class="panel study-head">
      <div>
        <h2>Study deck</h2>
        <p class="count" id="countText">0 cards</p>
      </div>
      <div class="head-actions">
        <button id="reviewBtn">Review size</button>
        <button class="danger" id="deleteBtn">Delete</button>
      </div>
    </div>

    <div id="cardArea" class="stage"></div>

    <div>
      <div class="controls">
        <button id="prevBtn">Previous</button>
        <button id="flipBtn" class="primary">Flip</button>
        <button id="nextBtn">Next</button>
      </div>
      <div class="match-launch">
        <div class="match-launch-text">
          <strong>Match game</strong>
          <span>Scatter every question and answer, then pair them as fast as you can. Wrong matches add time.</span>
        </div>
        <button id="matchBtn" class="primary">Play match</button>
      </div>
      <p class="side-note">Cards are saved locally in this device's browser storage.</p>
    </div>
  </section>
</main>

<section class="match-game" id="matchGame" aria-label="Flashcard matching game">
  <div class="panel match-top">
    <div class="match-title">
      <h1>Ready to play?</h1>
      <p>Match all the terms with their definitions as fast as you can. Avoid wrong matches, they add extra time!</p>
    </div>
    <div class="match-stats">
      <span class="timer" id="matchTimer">0.0s</span>
      <span class="penalty" id="matchPenalty"></span>
      <button id="restartMatchBtn">Restart</button>
      <button id="exitMatchBtn">Exit</button>
    </div>
  </div>
  <div class="match-board" id="matchBoard">
    <div class="match-complete" id="matchComplete"></div>
  </div>
</section>

<script>
const KEY = "csi_flashcards";
const questionInput = document.getElementById("question");
const answerInput = document.getElementById("answer");
const saveBtn = document.getElementById("saveBtn");
const cardArea = document.getElementById("cardArea");
const countText = document.getElementById("countText");
const deleteBtn = document.getElementById("deleteBtn");
const reviewBtn = document.getElementById("reviewBtn");
const prevBtn = document.getElementById("prevBtn");
const nextBtn = document.getElementById("nextBtn");
const flipBtn = document.getElementById("flipBtn");
const matchBtn = document.getElementById("matchBtn");
const matchGame = document.getElementById("matchGame");
const matchBoard = document.getElementById("matchBoard");
const matchTimer = document.getElementById("matchTimer");
const matchPenalty = document.getElementById("matchPenalty");
const matchComplete = document.getElementById("matchComplete");
const restartMatchBtn = document.getElementById("restartMatchBtn");
const exitMatchBtn = document.getElementById("exitMatchBtn");

let cards = loadCards();
let index = 0;
let flipped = false;
let deleteArmed = false;
let deleteTimer = null;
let reviewMode = false;
let matchItems = [];
let selectedTile = null;
let matchedPairs = 0;
let matchStart = 0;
let penaltySeconds = 0;
let matchTimerId = null;

function loadCards() {
  try {
    const parsed = JSON.parse(localStorage.getItem(KEY) || "[]");
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter(card => card && card.id && card.question && card.answer)
      .map(card => ({
        id: String(card.id),
        question: String(card.question),
        answer: String(card.answer)
      }));
  } catch {
    return [];
  }
}

function saveCards() {
  localStorage.setItem(KEY, JSON.stringify(cards));
}

function makeId() {
  return String(Date.now()) + "-" + Math.random().toString(36).slice(2, 9);
}

function currentCard() {
  return cards[index] || null;
}

function clampIndex() {
  if (cards.length === 0) {
    index = 0;
    return;
  }
  if (index < 0) index = cards.length - 1;
  if (index >= cards.length) index = 0;
}

function render() {
  clampIndex();
  const total = cards.length;
  const card = currentCard();
  countText.textContent = total === 1 ? "1 card" : total + " cards";
  deleteBtn.disabled = !card;
  reviewBtn.disabled = !card;
  matchBtn.disabled = !card;
  prevBtn.disabled = total < 2;
  nextBtn.disabled = total < 2;
  flipBtn.disabled = !card;
  if (!deleteArmed) deleteBtn.textContent = "Delete";
  reviewBtn.textContent = reviewMode ? "Exit review" : "Review size";

  if (!card) {
    reviewMode = false;
    document.body.classList.remove("review-mode");
    reviewBtn.disabled = true;
    matchBtn.disabled = true;
    reviewBtn.textContent = "Review size";
    clearDeleteConfirm();
    cardArea.className = "panel empty";
    cardArea.innerHTML = "<div><strong>No flashcards yet</strong><span>Create a question and answer to start studying.</span></div>";
    return;
  }

  cardArea.className = "stage";
  cardArea.innerHTML =
    "<article class=\\"flashcard\\" id=\\"studyCard\\" tabindex=\\"0\\" role=\\"button\\" aria-label=\\"Flip flashcard\\">" +
      "<span class=\\"eyebrow\\" id=\\"sideLabel\\"></span><div class=\\"face-content\\" id=\\"faceText\\"></div>" +
    "</article>";

  updateVisibleSide();

  const studyCard = document.getElementById("studyCard");
  studyCard.addEventListener("click", flip);
  studyCard.addEventListener("keydown", event => {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      flip();
    }
  });
}

function createCard() {
  const question = questionInput.value.trim();
  const answer = answerInput.value.trim();
  if (!question) {
    questionInput.focus();
    return;
  }
  if (!answer) {
    answerInput.focus();
    return;
  }

  cards.push({ id: makeId(), question, answer });
  index = cards.length - 1;
  flipped = false;
  clearDeleteConfirm();
  saveCards();
  questionInput.value = "";
  answerInput.value = "";
  questionInput.focus();
  render();
}

function flip() {
  if (!currentCard()) return;
  const studyCard = document.getElementById("studyCard");
  if (!studyCard) return;
  studyCard.classList.add("turning");
  window.setTimeout(() => {
    flipped = !flipped;
    updateVisibleSide();
    studyCard.classList.remove("turning");
  }, 120);
}

function updateVisibleSide() {
  const card = currentCard();
  const faceText = document.getElementById("faceText");
  const sideLabel = document.getElementById("sideLabel");
  if (!card || !faceText || !sideLabel) return;
  sideLabel.textContent = flipped ? "Answer" : "Question " + (index + 1) + " of " + cards.length;
  faceText.textContent = flipped ? card.answer : card.question;
}

function previous() {
  if (cards.length < 2) return;
  index -= 1;
  flipped = false;
  clearDeleteConfirm();
  render();
}

function next() {
  if (cards.length < 2) return;
  index += 1;
  flipped = false;
  clearDeleteConfirm();
  render();
}

function deleteCurrent() {
  const card = currentCard();
  if (!card) return;
  if (!deleteArmed) {
    deleteArmed = true;
    deleteBtn.textContent = "Confirm delete";
    window.clearTimeout(deleteTimer);
    deleteTimer = window.setTimeout(clearDeleteConfirm, 3500);
    return;
  }
  cards = cards.filter(item => item.id !== card.id);
  if (index >= cards.length) index = Math.max(0, cards.length - 1);
  flipped = false;
  clearDeleteConfirm();
  saveCards();
  render();
}

function clearDeleteConfirm() {
  deleteArmed = false;
  window.clearTimeout(deleteTimer);
  deleteTimer = null;
  deleteBtn.textContent = "Delete";
}

function toggleReviewMode() {
  reviewMode = !reviewMode;
  document.body.classList.toggle("review-mode", reviewMode);
  render();
}

function startMatchGame() {
  if (!cards.length) return;
  clearDeleteConfirm();
  reviewMode = false;
  document.body.classList.remove("review-mode");
  document.body.classList.add("match-mode");
  selectedTile = null;
  matchedPairs = 0;
  penaltySeconds = 0;
  matchStart = Date.now();
  matchPenalty.textContent = "";
  matchComplete.classList.remove("show");
  matchComplete.innerHTML = "";
  buildMatchBoard();
  window.clearInterval(matchTimerId);
  matchTimerId = window.setInterval(updateMatchTimer, 100);
  updateMatchTimer();
}

function exitMatchGame() {
  document.body.classList.remove("match-mode");
  selectedTile = null;
  window.clearInterval(matchTimerId);
  matchTimerId = null;
  removeMatchTiles();
  matchComplete.classList.remove("show");
}

function buildMatchBoard() {
  removeMatchTiles();
  const shuffledCards = shuffle(cards.slice());
  matchItems = [];
  for (let i = 0; i < shuffledCards.length; i++) {
    const card = shuffledCards[i];
    matchItems.push({ pairId: card.id, side: "question", text: card.question });
    matchItems.push({ pairId: card.id, side: "answer", text: card.answer });
  }
  matchItems = shuffle(matchItems);

  const boardHeight = Math.max(470, Math.ceil(matchItems.length / 3) * 118);
  matchBoard.style.minHeight = boardHeight + "px";
  const positions = scatteredPositions(matchItems.length);

  for (let itemIndex = 0; itemIndex < matchItems.length; itemIndex++) {
    const item = matchItems[itemIndex];
    const tile = document.createElement("button");
    tile.className = "match-tile " + item.side;
    tile.type = "button";
    tile.textContent = item.text;
    tile.setAttribute("data-pair-id", item.pairId);
    tile.setAttribute("data-side", item.side);
    tile.style.left = positions[itemIndex].left + "%";
    tile.style.top = positions[itemIndex].top + "%";
    tile.onclick = function() {
      chooseMatchTile(tile);
    };
    matchBoard.appendChild(tile);
  }
}

function removeMatchTiles() {
  const tiles = matchBoard.querySelectorAll(".match-tile");
  for (let i = 0; i < tiles.length; i++) {
    tiles[i].parentNode.removeChild(tiles[i]);
  }
}

function scatteredPositions(count) {
  const cols = count <= 8 ? 3 : 4;
  const rows = Math.ceil(count / cols);
  const positions = [];
  for (let row = 0; row < rows; row++) {
    for (let col = 0; col < cols; col++) {
      if (positions.length >= count) break;
      const leftBase = (col + 0.08) * (100 / cols);
      const topBase = (row + 0.12) * (100 / rows);
      positions.push({
        left: Math.min(82, leftBase + Math.random() * 7),
        top: Math.min(88, topBase + Math.random() * 6)
      });
    }
  }
  return shuffle(positions);
}

function chooseMatchTile(tile) {
  if (tile.classList.contains("matched")) return;
  if (!selectedTile) {
    selectedTile = tile;
    tile.classList.add("selected");
    return;
  }
  if (selectedTile === tile) {
    tile.classList.remove("selected");
    selectedTile = null;
    return;
  }

  const samePair = selectedTile.getAttribute("data-pair-id") === tile.getAttribute("data-pair-id");
  const oppositeSides = selectedTile.getAttribute("data-side") !== tile.getAttribute("data-side");
  if (samePair && oppositeSides) {
    selectedTile.classList.remove("selected");
    selectedTile.classList.add("matched");
    tile.classList.add("matched");
    selectedTile = null;
    matchedPairs += 1;
    if (matchedPairs === cards.length) finishMatchGame();
    return;
  }

  penaltySeconds += 5;
  matchPenalty.textContent = "+5s";
  selectedTile.classList.add("wrong");
  tile.classList.add("wrong");
  window.setTimeout(() => {
    if (selectedTile) selectedTile.classList.remove("selected", "wrong");
    tile.classList.remove("wrong");
    selectedTile = null;
    matchPenalty.textContent = "";
  }, 420);
  updateMatchTimer();
}

function finishMatchGame() {
  window.clearInterval(matchTimerId);
  matchTimerId = null;
  const finalTime = matchElapsedSeconds();
  matchComplete.innerHTML =
    "<div><strong>Matched!</strong><p>Final time: " + finalTime.toFixed(1) + "s</p></div>";
  matchComplete.classList.add("show");
}

function updateMatchTimer() {
  matchTimer.textContent = matchElapsedSeconds().toFixed(1) + "s";
}

function matchElapsedSeconds() {
  return ((Date.now() - matchStart) / 1000) + penaltySeconds;
}

function shuffle(items) {
  for (let i = items.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    const temp = items[i];
    items[i] = items[j];
    items[j] = temp;
  }
  return items;
}

saveBtn.addEventListener("click", createCard);
flipBtn.addEventListener("click", flip);
prevBtn.addEventListener("click", previous);
nextBtn.addEventListener("click", next);
deleteBtn.addEventListener("click", deleteCurrent);
reviewBtn.addEventListener("click", toggleReviewMode);
matchBtn.addEventListener("click", startMatchGame);
restartMatchBtn.addEventListener("click", startMatchGame);
exitMatchBtn.addEventListener("click", exitMatchGame);

document.addEventListener("keydown", event => {
  if (event.target && event.target.tagName === "TEXTAREA") return;
  if (document.body.classList.contains("match-mode")) {
    if (event.key === "Escape") exitMatchGame();
    return;
  }
  if (event.key === "ArrowLeft") previous();
  if (event.key === "ArrowRight") next();
  if (event.key === " " || event.key === "Enter") {
    event.preventDefault();
    flip();
  }
});

render();
</script>
</body>
</html>
""";
    }
}
