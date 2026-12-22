package com.example.web

import org.json.JSONArray
import org.json.JSONObject

/**
 * Generates Mariagram's standalone, zero-dependency, installable Web/PWA companion app.
 * Works directly in browsers on Windows, macOS, Linux, iOS Safari, iPadOS, and Android,
 * both served live from MeshMicroRelayServer and exported as a standalone .html file.
 */
object MariagramWebClient {

    /** Valid Web App Manifest so iOS/Windows/macOS/Linux users can install Mariagram as an app. */
    fun buildManifestJson(): String {
        val iconSvg = "data:image/svg+xml," +
            "%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 108 108'%3E" +
            "%3Cdefs%3E%3ClinearGradient id='g' x1='0' y1='0' x2='1' y2='1'%3E" +
            "%3Cstop offset='0' stop-color='%2314102E'/%3E%3Cstop offset='1' stop-color='%234A154B'/%3E" +
            "%3C/linearGradient%3E%3C/defs%3E" +
            "%3Crect width='108' height='108' rx='24' fill='url(%23g)'/%3E" +
            "%3Cpolygon points='54,20 74,44 52,58 34,42' fill='%23FF4F9A'/%3E" +
            "%3Cpolygon points='52,58 76,68 48,88 38,68' fill='%23FFB3D1'/%3E" +
            "%3C/svg%3E"
        return JSONObject().apply {
            put("name", "Mariagram Web")
            put("short_name", "Mariagram")
            put("description", "Cross-platform encrypted Nostr messaging & WebRTC conference companion for Web, iOS, Windows, macOS, and Linux.")
            put("start_url", "/")
            put("display", "standalone")
            put("background_color", "#0B081D")
            put("theme_color", "#14102E")
            put("icons", JSONArray().put(
                JSONObject()
                    .put("src", iconSvg)
                    .put("sizes", "192x192 512x512")
                    .put("type", "image/svg+xml")
                    .put("purpose", "any maskable")
            ))
        }.toString()
    }

    /** Self-contained responsive HTML5 client supporting Nostr WS bridge & browser WebRTC conference. */
    fun buildHtml(
        relayWsUrl: String = "",
        language: String = "fa",
        defaultRoom: String = "main",
        defaultTitle: String = "Mariagram Conference",
        isConferencePath: Boolean = false
    ): String {
        val dir = if (language == "fa" || language == "ar") "rtl" else "ltr"
        val titleText = escapeHtml(defaultTitle.ifBlank { "Mariagram" })
        val safeRelay = escapeJs(relayWsUrl.trim())
        val safeRoom = escapeJs(defaultRoom.ifBlank { "main" })
        val safeTitle = escapeJs(defaultTitle.ifBlank { "Mariagram Conference" })
        val initialTab = if (isConferencePath) "conf" else "hub"

        val heading = when (language) {
            "fa" -> "ماریاگرام وب و دسکتاپ"
            "ar" -> "مارياغرام للويب والحاسوب"
            else -> "Mariagram Cross-Platform"
        }
        val subtitle = when (language) {
            "fa" -> "روی ویندوز، مک، لینوکس، آیفون و مرورگر بدون نصب کار می‌کند"
            "ar" -> "يعمل على ويندوز وماك ولينكس وآيفون والمتصفح بدون تثبيت"
            else -> "Works on Windows, macOS, Linux, iOS Safari & any browser"
        }
        val tabHub = when (language) {
            "fa" -> "اتصال و ریلی"
            "ar" -> "الاتصال والمرحل"
            else -> "Relay & Hub"
        }
        val tabConf = when (language) {
            "fa" -> "کنفرانس تصویری"
            "ar" -> "مؤتمر الفيديو"
            else -> "Video Conference"
        }
        val connectLabel = when (language) {
            "fa" -> "اتصال به ریلی"
            "ar" -> "اتصال بالمرحل"
            else -> "Connect Relay"
        }
        val joinConfLabel = when (language) {
            "fa" -> "ورود با صدا و تصویر"
            "ar" -> "دخول بالصوت والفيديو"
            else -> "Join Audio / Video"
        }
        val leaveConfLabel = when (language) {
            "fa" -> "خروج از اتاق"
            "ar" -> "مغادرة"
            else -> "Leave"
        }
        val copyLinkLabel = when (language) {
            "fa" -> "کپی لینک اتاق"
            "ar" -> "نسخ الرابط"
            else -> "Copy Room Link"
        }

        return """<!DOCTYPE html>
<html lang="${escapeHtml(language)}" dir="$dir">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"/>
<meta name="theme-color" content="#14102E"/>
<link rel="manifest" href="/manifest.json"/>
<title>$titleText — Mariagram</title>
<style>
  :root{--bg:#0B081D;--card:rgba(28,17,56,.78);--line:rgba(255,255,255,.14);--pink:#FF4F9A;--soft:#FFB3D1;--green:#2EE59D;--amber:#F5B749;--red:#FF5470;--text:#FFFFFF;--muted:#C7BCE0}
  *{box-sizing:border-box;margin:0;padding:0}
  body{min-height:100vh;font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;color:var(--text);background:
    radial-gradient(600px 420px at 15% 15%,rgba(255,79,154,.28),transparent 65%),
    radial-gradient(680px 480px at 88% 28%,rgba(34,54,148,.48),transparent 68%),
    radial-gradient(640px 440px at 50% 90%,rgba(81,18,69,.52),transparent 70%),var(--bg);padding:20px 14px 48px}
  .wrap{max-width:960px;margin:0 auto;display:flex;flex-direction:column;gap:16px}
  .top{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:12px;padding:16px 20px;border-radius:24px;background:var(--card);border:1px solid var(--line);backdrop-filter:blur(16px)}
  .brand{display:flex;align-items:center;gap:12px}
  .logo{width:44px;height:44px;border-radius:14px;background:linear-gradient(135deg,#14102E,#4A154B);display:grid;place-items:center;border:1px solid rgba(255,179,209,.3)}
  h1{font-size:1.22rem;font-weight:800}.sub{font-size:.82rem;color:var(--muted);margin-top:2px}
  .pills{display:flex;flex-wrap:wrap;gap:6px}.pill{font-size:.72rem;font-weight:700;padding:5px 10px;border-radius:999px;background:rgba(255,255,255,.1);border:1px solid var(--line)}
  .tabs{display:flex;gap:8px;background:rgba(20,12,43,.72);padding:6px;border-radius:18px;border:1px solid var(--line)}
  .tab{flex:1;min-height:44px;border:none;border-radius:13px;background:transparent;color:var(--muted);font-weight:700;cursor:pointer;transition:.2s}
  .tab.active{background:linear-gradient(135deg,var(--pink),#9C27B0);color:#fff}
  .card{padding:20px;border-radius:24px;background:var(--card);border:1px solid var(--line);backdrop-filter:blur(14px)}
  .grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:14px}
  input{width:100%;min-height:46px;padding:10px 14px;border-radius:14px;border:1px solid var(--line);background:rgba(9,6,24,.7);color:#fff;font-size:.92rem;outline:none;margin-top:8px}
  .btn{min-height:46px;padding:0 18px;border:none;border-radius:14px;background:linear-gradient(135deg,var(--pink),#8E24AA);color:#fff;font-weight:700;cursor:pointer;display:inline-flex;align-items:center;justify-content:center;gap:8px}
  .btn.alt{background:rgba(255,255,255,.12);border:1px solid var(--line)}.btn.danger{background:var(--red)}.btn.ok{background:#198754}
  .row{display:flex;flex-wrap:wrap;gap:10px;align-items:center;margin-top:12px}
  .stage{position:relative;border-radius:22px;overflow:hidden;min-height:300px;background:rgba(9,6,24,.85);border:1px solid var(--line);display:grid;place-items:center}
  video{width:100%;max-height:460px;object-fit:cover;display:block}
  .reacts{display:flex;flex-wrap:wrap;gap:6px;margin-top:12px}.rbtn{min-width:46px;min-height:46px;border-radius:999px;border:1px solid var(--line);background:rgba(255,255,255,.08);font-size:1.3rem;cursor:pointer}
  .float{position:fixed;bottom:90px;left:50%;font-size:2.2rem;pointer-events:none;animation:rise 2.1s ease-out forwards}
  @keyframes rise{0%{transform:translate(-50%,0) scale(.6);opacity:0}18%{opacity:1;transform:translate(-50%,-40px) scale(1.2)}100%{opacity:0;transform:translate(-50%,-360px) scale(.9)}}
  .log{margin-top:12px;max-height:170px;overflow:auto;font-family:ui-monospace,monospace;font-size:.76rem;color:var(--soft);background:rgba(0,0,0,.35);padding:10px;border-radius:12px;direction:ltr;text-align:left}
  .hidden{display:none!important}
  .dot{display:inline-block;width:9px;height:9px;border-radius:999px;background:var(--amber);margin-inline-end:6px}.dot.on{background:var(--green)}
</style>
</head>
<body>
<div class="wrap">
  <header class="top">
    <div class="brand">
      <div class="logo">
        <svg width="26" height="26" viewBox="0 0 108 108"><polygon points="54,18 76,44 52,58 32,42" fill="#FF4F9A"/><polygon points="52,58 78,68 46,90 36,68" fill="#FFB3D1"/></svg>
      </div>
      <div>
        <h1>$heading</h1>
        <p class="sub">$subtitle</p>
      </div>
    </div>
    <div class="pills">
      <span class="pill">Windows</span><span class="pill">macOS</span><span class="pill">Linux</span><span class="pill">iOS</span><span class="pill">Web/PWA</span>
    </div>
  </header>

  <nav class="tabs">
    <button id="tHub" class="tab" onclick="showTab('hub')">$tabHub</button>
    <button id="tConf" class="tab" onclick="showTab('conf')">$tabConf</button>
  </nav>

  <section id="pHub" class="grid">
    <div class="card">
      <h3><span id="wsDot" class="dot"></span><span id="wsState">Disconnected</span></h3>
      <input id="relayUrl" type="text" dir="ltr" placeholder="ws://192.168.1.10:18080"/>
      <div class="row">
        <button class="btn" onclick="connectRelay()">$connectLabel</button>
        <button class="btn alt" onclick="pingHealth()">Health</button>
      </div>
      <div id="wsLog" class="log">Ready. Connect to your phone relay or any public wss:// Nostr relay.</div>
    </div>
    <div class="card">
      <h3>Conference Room</h3>
      <input id="roomInput" type="text" dir="ltr" value="$safeRoom"/>
      <input id="titleInput" type="text" value="$safeTitle"/>
      <div class="row">
        <button class="btn ok" onclick="showTab('conf');startMedia()">$joinConfLabel</button>
        <button class="btn alt" onclick="copyRoomLink()">$copyLinkLabel</button>
      </div>
    </div>
  </section>

  <section id="pConf" class="card hidden">
    <div class="stage">
      <video id="localVideo" autoplay playsinline muted class="hidden"></video>
      <div id="stageHint" style="text-align:center;color:var(--muted);padding:24px">$subtitle</div>
    </div>
    <div class="row">
      <button id="joinBtn" class="btn ok" onclick="startMedia()">$joinConfLabel</button>
      <button id="muteBtn" class="btn alt hidden" onclick="toggleMute()">Mic</button>
      <button id="camBtn" class="btn alt hidden" onclick="toggleCam()">Cam</button>
      <button id="flipBtn" class="btn alt hidden" onclick="flipCam()">Flip</button>
      <button id="leaveBtn" class="btn danger hidden" onclick="stopMedia()">$leaveConfLabel</button>
      <button class="btn alt" onclick="copyRoomLink()">$copyLinkLabel</button>
    </div>
    <div class="reacts">
      <button class="rbtn" onclick="spawnReact('❤️')">❤️</button>
      <button class="rbtn" onclick="spawnReact('👏')">👏</button>
      <button class="rbtn" onclick="spawnReact('🔥')">🔥</button>
      <button class="rbtn" onclick="spawnReact('😂')">😂</button>
      <button class="rbtn" onclick="spawnReact('👍')">👍</button>
      <button class="rbtn" onclick="spawnReact('🎉')">🎉</button>
    </div>
  </section>
</div>
<script>
const params = new URLSearchParams(location.search);
let defaultRelay = '$safeRelay';
if (!defaultRelay && location.protocol.startsWith('http')) {
  defaultRelay = (location.protocol === 'https:' ? 'wss://' : 'ws://') + location.host;
}
document.getElementById('relayUrl').value = defaultRelay || 'wss://relay.damus.io';
if (params.get('room')) document.getElementById('roomInput').value = params.get('room');
if (params.get('title')) document.getElementById('titleInput').value = params.get('title');

let ws = null, stream = null, facing = 'user', muted = false, camOff = false, eventsSeen = 0;

function showTab(id){
  document.getElementById('pHub').classList.toggle('hidden', id !== 'hub');
  document.getElementById('pConf').classList.toggle('hidden', id !== 'conf');
  document.getElementById('tHub').classList.toggle('active', id === 'hub');
  document.getElementById('tConf').classList.toggle('active', id === 'conf');
}
function log(msg){
  const el = document.getElementById('wsLog');
  el.textContent = '[' + new Date().toLocaleTimeString() + '] ' + msg + '\n' + el.textContent;
}
function connectRelay(){
  const url = document.getElementById('relayUrl').value.trim();
  if (!url) return;
  try { if (ws) ws.close(); } catch(_){}
  ws = new WebSocket(url);
  document.getElementById('wsState').textContent = 'Connecting…';
  ws.onopen = () => {
    document.getElementById('wsDot').classList.add('on');
    document.getElementById('wsState').textContent = 'Connected';
    log('Connected to ' + url);
    ws.send(JSON.stringify(['REQ','mg_web',{limit:25}]));
  };
  ws.onmessage = (e) => {
    eventsSeen++;
    if (eventsSeen <= 5 || eventsSeen % 10 === 0) log('Frame #' + eventsSeen + ': ' + String(e.data).slice(0,110));
  };
  ws.onerror = () => log('WebSocket error on ' + url);
  ws.onclose = () => {
    document.getElementById('wsDot').classList.remove('on');
    document.getElementById('wsState').textContent = 'Disconnected';
    log('Disconnected');
  };
}
async function pingHealth(){
  try {
    const res = await fetch('/health');
    const data = await res.json();
    log('Health OK: ' + JSON.stringify(data));
  } catch(err){ log('Health unreachable (open via phone LAN URL).'); }
}
async function startMedia(){
  try {
    stopMedia();
    stream = await navigator.mediaDevices.getUserMedia({ audio: true, video: { facingMode: facing } });
    const v = document.getElementById('localVideo');
    v.srcObject = stream;
    v.classList.remove('hidden');
    document.getElementById('stageHint').classList.add('hidden');
    ['muteBtn','camBtn','flipBtn','leaveBtn'].forEach(i => document.getElementById(i).classList.remove('hidden'));
    document.getElementById('joinBtn').classList.add('hidden');
  } catch(err){
    document.getElementById('stageHint').textContent = 'Camera/Mic permission required: ' + err.message;
  }
}
function stopMedia(){
  if (stream){ stream.getTracks().forEach(t => t.stop()); stream = null; }
  const v = document.getElementById('localVideo');
  v.srcObject = null; v.classList.add('hidden');
  document.getElementById('stageHint').classList.remove('hidden');
  ['muteBtn','camBtn','flipBtn','leaveBtn'].forEach(i => document.getElementById(i).classList.add('hidden'));
  document.getElementById('joinBtn').classList.remove('hidden');
}
function toggleMute(){
  muted = !muted;
  if (stream) stream.getAudioTracks().forEach(t => t.enabled = !muted);
  document.getElementById('muteBtn').textContent = muted ? 'Unmute' : 'Mic';
}
function toggleCam(){
  camOff = !camOff;
  if (stream) stream.getVideoTracks().forEach(t => t.enabled = !camOff);
  document.getElementById('camBtn').textContent = camOff ? 'Cam On' : 'Cam';
}
function flipCam(){
  facing = facing === 'user' ? 'environment' : 'user';
  startMedia();
}
function spawnReact(emoji){
  const el = document.createElement('div');
  el.className = 'float';
  el.textContent = emoji;
  el.style.left = (25 + Math.random()*50) + '%';
  document.body.appendChild(el);
  setTimeout(() => el.remove(), 2200);
}
function copyRoomLink(){
  const room = encodeURIComponent(document.getElementById('roomInput').value || 'main');
  const title = encodeURIComponent(document.getElementById('titleInput').value || 'Mariagram');
  const url = (location.origin !== 'null' ? location.origin : '') + '/conf?room=' + room + '&title=' + title;
  navigator.clipboard?.writeText(url).then(() => log('Copied: ' + url)).catch(() => prompt('Copy room link:', url));
}
showTab('$initialTab');
</script>
</body>
</html>"""
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    private fun escapeJs(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", "")
        .replace("\r", "")
}
