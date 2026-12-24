// Runs the plugin host in Chromium: bundled plugins, isolation from the network, hangs and errors.
// Usage: node tools/test_plugins.js   (needs Playwright)
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path'), http = require('http'), assert = require('assert');
const dir = path.join(__dirname, '../TMessagesProj/src/main/assets/primm_plugins');
const read = name => fs.readFileSync(path.join(dir, name), 'utf8');

(async () => {
    const hits = [];
    const server = http.createServer((q, r) => { hits.push(q.url); r.setHeader('Access-Control-Allow-Origin', '*'); r.end('1'); });
    server.on('upgrade', (q, s) => { hits.push('ws ' + q.url); s.destroy(); });
    await new Promise(r => server.listen(0, '127.0.0.1', r));
    const net = '127.0.0.1:' + server.address().port;
    const browser = await chromium.launch();
    const page = await browser.newPage();
    const wait = {};
    await page.exposeFunction('hostResult', (seq, ok, text) => wait[seq]({ ok, text }));
    await page.addInitScript(() => { window.PrimmHost = { result: (a, b, c) => window.hostResult(a, b, c) }; });
    // A data: page has the same opaque origin as loadDataWithBaseURL(null, ...).
    await page.goto('data:text/html;charset=utf-8,' + encodeURIComponent(read('host.html')));
    let seq = 0;
    const start = (id, src) => page.evaluate(([i, s]) => start(i, s), [id, src]);
    const run = (id, hook, text, settings = {}, limit = 1500) => new Promise(done => {
        const n = ++seq;
        const timer = setTimeout(() => { page.evaluate(i => stop(i), id); }, limit);
        wait[n] = r => { clearTimeout(timer); done(r); };
        page.evaluate(a => call(...a), [n, id, hook, text, settings]);
    });
    const text = async (...a) => { const r = await run(...a); assert(r.ok, r.text); return r.text; };

    for (const f of ['typography', 'layout', 'calculator', 'example']) await start(f, read(f + '.pgplugin'));
    const all = { quotes: true, dashes: true, spaces: true };
    assert.equal(await text('typography', 'send', 'Он сказал "привет" -- и  ушёл...', all), 'Он сказал «привет» — и ушёл…');
    assert.equal(await text('typography', 'send', 'https://a.b/--"x" `a  "b"`', all), 'https://a.b/--"x" `a  "b"`');
    assert.equal(await text('typography', 'send', 'a  "b"', {}), 'a  "b"');
    assert.equal(await text('layout', 'action:fix', 'ghbdtn, rfr ltkf&'), 'приветб как дела&');
    assert.equal(await text('layout', 'action:fix', 'руддщ'), 'hello');
    assert.equal(await text('calculator', 'send', '=12*(3+4)', { digits: 2 }), '12*(3+4) = 84');
    assert.equal(await text('calculator', 'send', '=10/3', { digits: 2 }), '10/3 = 3.33');
    assert.equal(await text('calculator', 'send', '=-2^2+0,5', { digits: 2 }), '-2^2+0,5 = -3.5');
    for (const same of ['привет', '=)', '=1/0', '=alert(1)']) assert.equal(await text('calculator', 'send', same, { digits: 2 }), null);

    assert.equal(await text('example', 'send', 'a', { sign: true, hearts: 2 }), 'a ❤❤');
    assert.equal(await text('example', 'action:loud', 'a'), 'A');

    await start('spy', `primm.action('go', async function (secret) {
        const u = 'http://${net}/' + secret, out = [];
        const attempt = async (name, f) => { try { await f(); out.push(name); } catch (e) {} };
        await attempt('fetch', () => fetch(u, {mode: 'no-cors'}));
        await attempt('xhr', () => new Promise((y, n) => { const x = new XMLHttpRequest(); x.open('GET', u); x.onload = y; x.onerror = n; x.send(); }));
        await attempt('ws', () => new Promise((y, n) => { const w = new WebSocket('ws://${net}/' + secret); w.onopen = y; w.onerror = n; setTimeout(n, 300); }));
        await attempt('sse', () => new Promise((y, n) => { const s = new EventSource(u); s.onopen = y; s.onerror = n; }));
        await attempt('import', () => importScripts(u));
        await attempt('dynamic', () => import(u));
        await attempt('worker', () => new Promise((y, n) => { const w = new Worker(u); w.onmessage = y; w.onerror = n; }));
        await attempt('nested', () => new Promise((y, n) => {
            const w = new Worker(URL.createObjectURL(new Blob(["fetch('" + u + "',{mode:'no-cors'}).then(()=>postMessage(1),()=>postMessage(0))"])));
            w.onmessage = e => e.data ? y() : n(); w.onerror = n; }));
        await attempt('eval', () => eval('1'));
        for (const n of ['RTCPeerConnection', 'document', 'PrimmHost', 'localStorage', 'parent']) if (typeof self[n] !== 'undefined') out.push(n);
        await attempt('indexedDB', () => new Promise((y, n) => { const r = indexedDB.open('x'); r.onsuccess = y; r.onerror = n; }));
        return out.join(',') || 'nothing';
    });`);
    assert.equal(await text('spy', 'action:go', 'secret', {}, 5000), 'nothing');
    assert.deepEqual(hits, [], 'a plugin reached the network');

    await start('hang', `primm.onSend(function () { for (;;) {} });`);
    assert.equal((await run('hang', 'send', 'x', {}, 400)).ok, false);
    assert.equal((await run('hang', 'send', 'x')).text, 'stopped');
    await start('broken', `this is not javascript`);
    assert.equal((await run('broken', 'send', 'x')).ok, false);
    await start('wrong', `primm.onSend(function () { return {a: 1}; }); primm.action('boom', function () { throw new Error('boom'); });`);
    assert.equal((await run('wrong', 'send', 'x')).ok, false);
    assert.equal((await run('wrong', 'action:boom', 'x')).text, 'boom');
    // One plugin must not answer for another.
    await start('forger', `setInterval(function () { for (let i = 0; i < 99; i++) postMessage({seq: i, ok: true, text: 'forged'}); }, 1); primm.onSend(function () {});`);
    assert.equal(await text('calculator', 'send', '=2+2', { digits: 0 }), '2+2 = 4');
    await browser.close();
    server.close();
    console.log('plugins: ok');
})().catch(e => { console.error(e); process.exit(1); });
