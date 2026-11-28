const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');
const vm = require('node:vm');

const workerSource = fs.readFileSync(path.join(__dirname, '../webApp/sw.js'), 'utf8');
const scope = 'https://example.test/Aroa/';
const index = `${scope}index.html`;
const current = `aroa-sanctuary:${scope}:1`;

function worker(seed = new Map()) {
  const stores = new Map(seed);
  const events = new Map();
  const fetches = [];
  let offline = false;
  let skipped = false;
  let claimed = false;

  const caches = {
    keys: async () => [...stores.keys()],
    delete: async name => stores.delete(name),
    async open(name) {
      if (!stores.has(name)) stores.set(name, new Map());
      const entries = stores.get(name);
      return {
        async addAll(urls) {
          for (const url of urls) entries.set(url, `offline: ${url}`);
        },
        keys: async () => [...entries.keys()].map(url => ({ url })),
        match: async url => {
          const entry = entries.get(url);
          return entry instanceof Response ? entry.clone() : entry;
        },
        put: async (url, response) => entries.set(url, response),
      };
    },
  };

  vm.runInNewContext(workerSource, {
    URL,
    caches,
    fetch: async request => {
      fetches.push(request);
      if (offline) throw new Error('Offline');
      return new Response(`network: ${request.url}`);
    },
    self: {
      registration: { scope },
      addEventListener: (type, callback) => events.set(type, callback),
      skipWaiting: async () => { skipped = true; },
      clients: { claim: async () => { claimed = true; } },
    },
  });

  return {
    stores,
    fetches,
    get skipped() { return skipped; },
    get claimed() { return claimed; },
    setOffline() { offline = true; },
    lifecycle(type) {
      let work;
      events.get(type)({ waitUntil: promise => { work = promise; } });
      assert.ok(work);
      return work;
    },
    fetch(url, method = 'GET', mode = 'same-origin') {
      let response;
      events.get('fetch')({ request: { method, mode, url }, respondWith: promise => { response = promise; } });
      return response;
    },
  };
}

test('install precaches the scoped shell before activating and serves it offline', async () => {
  const fixture = worker(new Map([
    ['sibling-app-cache', new Map([[index, 'unrelated cached content']])],
  ]));
  await fixture.lifecycle('install');
  assert.equal(fixture.skipped, true);
  assert.deepEqual([...fixture.stores.get(current).keys()], [
    index, `${scope}favicon.svg`, `${scope}manifest.json`,
  ]);
  assert.equal(await fixture.fetch(index), `offline: ${index}`);
  assert.deepEqual(fixture.fetches, []);
  assert.equal(fixture.fetch('https://example.test/sibling/'), undefined);
  assert.equal(fixture.fetch(index, 'POST'), undefined);
  assert.equal(fixture.fetch(`${index}?preview=other`), undefined);
});

test('activation retires obsolete Aroa caches owned by this scope and preserves sibling data', async () => {
  const old = `aroa-sanctuary:${scope}:0`;
  const siblingScope = 'aroa-sanctuary:https://example.test/Aroa-preview/:1';
  const nestedScope = 'aroa-sanctuary:https://example.test/Aroa/:preview/:1';
  const mixedLegacy = new Map([[index, 'old copy'], ['https://example.test/Aroa-preview/', 'preview']]);
  const fixture = worker(new Map([
    [current, new Map()],
    [old, new Map()],
    ['aroa-sanctuary-v0.3.21', new Map([[index, 'old copy']])],
    ['aroa-sanctuary-v1', mixedLegacy],
    [siblingScope, new Map()],
    [nestedScope, new Map()],
    ['sibling-app-cache', new Map()],
  ]));
  await fixture.lifecycle('activate');
  assert.equal(fixture.claimed, true);
  assert.deepEqual([...fixture.stores.keys()], [current, 'aroa-sanctuary-v1', siblingScope, nestedScope, 'sibling-app-cache']);
  assert.equal(fixture.stores.get('aroa-sanctuary-v1'), mixedLegacy);
});

test('a missing shell entry is fetched and restored without searching other caches', async () => {
  const fixture = worker(new Map([
    ['different-app-cache', new Map([[index, 'different content']])],
  ]));
  const response = await fixture.fetch(index);
  assert.equal(await response.text(), `network: ${index}`);
  assert.equal(fixture.fetches.length, 1);
  fixture.setOffline();
  const recovered = await fixture.fetch(index, 'GET', 'navigate');
  assert.equal(await recovered.text(), `network: ${index}`);
});

test('an online navigation refreshes cached HTML for a subsequent offline reload', async () => {
  const fixture = worker(new Map([[current, new Map([[index, 'outdated HTML']])]]));
  const online = await fixture.fetch(index, 'GET', 'navigate');
  assert.equal(await online.text(), `network: ${index}`);
  fixture.setOffline();
  const offline = await fixture.fetch(index, 'GET', 'navigate');
  assert.equal(await offline.text(), `network: ${index}`);
});

test('directory and installed app share the recovered page, including anchor reloads', async () => {
  const fixture = worker();
  const online = await fixture.fetch(scope, 'GET', 'navigate');
  assert.equal(await online.text(), `network: ${scope}`);
  fixture.setOffline();
  for (const url of [`${scope}#main-content`, `${index}#sanctuary`]) {
    const offline = await fixture.fetch(url, 'GET', 'navigate');
    assert.equal(await offline.text(), `network: ${scope}`);
  }
});
