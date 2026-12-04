'use strict';
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const project = path.resolve(process.argv[2] || '.');
const read = (name) => fs.readFileSync(path.join(project, name), 'utf8');
const html = read('app/src/main/assets/index.html');
const js = read('app/src/main/assets/app.js');
const main = read('app/src/main/java/id/agriattend/app/MainActivity.java');
const activity = read('app/src/main/java/id/agriattend/app/SimkopdesLoginActivity.java');

const actions = ['login', 'attendance', 'backdate'];
const sidebarStart = html.indexOf('<nav class="side-nav">');
const sidebarEnd = html.indexOf('</nav>', sidebarStart);
const sidebar = html.slice(sidebarStart, sidebarEnd);
const mobileStart = html.indexOf('<nav class="mobile-nav"');
const mobileEnd = html.indexOf('</nav>', mobileStart);
const mobile = html.slice(mobileStart, mobileEnd);

assert.ok(sidebarStart >= 0 && sidebarEnd > sidebarStart, 'Desktop sidebar must exist');
assert.ok(mobileStart >= 0 && mobileEnd > mobileStart, 'Mobile navigation must exist');
for (const action of actions) {
  assert.ok(sidebar.includes('data-simkopdes-action="' + action + '"'), 'Desktop menu missing ' + action);
  assert.ok(mobile.includes('data-simkopdes-action="' + action + '"'), 'Mobile menu missing ' + action);
  assert.ok(html.includes('data-simkopdes-action="' + action + '"'), 'Dashboard shortcut missing ' + action);
}
assert.equal([...js.matchAll(/(?<!\$)\$\('[^']+'\)\.forEach/g)].length, 0,
  'Do not call forEach on a single querySelector result');
assert.ok(js.includes("$$('[data-route]').forEach"), 'Route active-state selector must return a collection');
assert.ok(js.includes("$$('[data-simkopdes-action]').forEach"), 'SIMKOPDES active-state selector must return a collection');
assert.ok(js.includes("if(action==='login')openOfficialSimkopdesLogin()"), 'Login action must be wired');
assert.ok(js.includes("else if(action==='attendance')openOfficialSimkopdesAttendance()"), 'Attendance action must be wired');
assert.ok(js.includes("else if(action==='backdate')openSimkopdesBackdatePanel()"), 'Backdate action must be wired');
assert.ok(main.includes('public void openSimkopdesLogin()'), 'Native login bridge is missing');
assert.ok(main.includes('public void openSimkopdesAttendance()'), 'Native attendance bridge is missing');
assert.ok(activity.includes('https://simkopdes.go.id/masuk'), 'Official login URL is missing');
assert.ok(activity.includes('/pendamping/program-pendamping/absensi'), 'Official attendance URL is missing');
assert.ok(!activity.includes('addJavascriptInterface'), 'Remote SIMKOPDES WebView must remain isolated');
assert.ok(activity.includes('EXTRA_OPEN_BACKDATE'), 'Backdate return action is missing');
const sw = read('app/src/main/assets/sw.js');
assert.ok(sw.includes('agriattend-shell-v1.8.6'), 'Service worker cache must be versioned with this release');
assert.ok(sw.includes('self.skipWaiting()'), 'Updated service worker should activate immediately');
assert.ok(sw.includes('self.clients.claim()'), 'Updated service worker should claim current clients');
console.log('SIMKOPDES navigation wiring checks passed.');
