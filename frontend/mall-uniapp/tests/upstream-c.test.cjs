const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const test = require('node:test');
const { pathToFileURL } = require('node:url');

const root = path.resolve(__dirname, '..');
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8');
const stripImports = (code) => code.replace(/^import\s[\s\S]*?\sfrom\s['"][^'"]+['"];?\r?\n/gm, '');

function preprocess(code, platform) {
  const enabled = [true];
  return code.split(/\r?\n/).filter((line) => {
    const directive = line.match(/^\s*\/\/\s*#(ifdef|ifndef|endif)\s*(.*)/);
    if (!directive) return enabled.at(-1);
    if (directive[1] === 'endif') enabled.pop();
    else {
      const matches = directive[2].split(/\s*\|\|\s*/).some((name) => name === platform);
      enabled.push(enabled.at(-1) && (directive[1] === 'ifdef' ? matches : !matches));
    }
    return false;
  }).join('\n');
}

function loadEnv(platform, getAccountInfoSync) {
  let code = preprocess(read('sheep/helper/env.js'), platform).replace(/export /g, '');
  const context = vm.createContext({ wx: { getAccountInfoSync }, console });
  vm.runInContext(`${code}\nthis.getWxEnvVersion = getWxEnvVersion;`, context);
  return context.getWxEnvVersion;
}

function loadConfig({ mode = 'production', env = {}, origin, wxEnv = 'release' } = {}) {
  const context = vm.createContext({
    packageInfo: { version: 'test' },
    process: { env: { NODE_ENV: mode } },
    env,
    getWxEnvVersion: () => wxEnv,
    console: { log() {}, error() {} },
    ...(origin ? { window: { location: { origin } } } : {}),
  });
  const code = stripImports(read('sheep/config/index.js'))
    .replace(/import\.meta\.env/g, 'env')
    .replace(/export default/, 'this.config =')
    .replace(/export /g, '');
  vm.runInContext(code, context);
  return context.config;
}

test('trial mini-program chooses its dedicated API while release keeps production', () => {
  const env = { SHOPRO_BASE_URL: 'https://api.example', SHOPRO_TRIAL_BASE_URL: 'https://trial.example' };
  assert.equal(loadConfig({ env, wxEnv: 'trial' }).baseUrl, 'https://trial.example');
  assert.equal(loadConfig({ env, wxEnv: 'release' }).baseUrl, 'https://api.example');
  assert.equal(loadConfig({ env: { SHOPRO_BASE_URL: env.SHOPRO_BASE_URL }, wxEnv: 'trial' }).baseUrl, 'https://api.example');
});

test('production H5 preserves same-origin API, /h5/ links and configured ASR', () => {
  const config = loadConfig({ origin: 'https://mall.example', env: { SHOPRO_ASR_URL: 'https://asr.example' } });
  assert.equal(config.baseUrl, 'https://mall.example');
  assert.equal(config.h5Url, 'https://mall.example/h5/');
  assert.equal(config.asrUrl, 'https://asr.example');
  assert.equal(loadConfig({ env: { SHOPRO_BASE_URL: 'https://api.example' } }).h5Url, '/h5/');
});

test('local development keeps development API and ASR proxy even in trial environment', () => {
  const config = loadConfig({ mode: 'development', origin: 'http://localhost:3000', wxEnv: 'trial', env: {
    SHOPRO_DEV_BASE_URL: 'http://localhost:48080', SHOPRO_TRIAL_BASE_URL: 'https://trial.example',
    SHOPRO_H5_URL: 'http://localhost:3000/h5/',
  } });
  assert.equal(config.baseUrl, 'http://localhost:48080');
  assert.equal(config.h5Url, 'http://localhost:3000/h5/');
  assert.equal(config.asrUrl, '/asr-proxy');
});

test('WeChat environment helper caches the environment and defaults safely on other platforms', () => {
  let calls = 0;
  const getEnv = loadEnv('MP-WEIXIN', () => { calls++; return { miniProgram: { envVersion: 'trial' } }; });
  assert.equal(getEnv(), 'trial');
  assert.equal(getEnv(), 'trial');
  assert.equal(calls, 1);
  assert.equal(loadEnv('H5', () => { throw new Error('must not access wx'); })(), 'release');
});

test('lodash helper resolves every named import used by mall and custom CPS code', async () => {
  const source = read('sheep/helper/lodash.js').replace(/from '([^']+)'/g, (_, specifier) =>
    `from '${pathToFileURL(require.resolve(specifier, { paths: [root] })).href}'`);
  const helper = await import(`data:text/javascript;base64,${Buffer.from(source).toString('base64')}`);
  function check(folder) {
    for (const entry of fs.readdirSync(folder, { withFileTypes: true })) {
      const file = path.join(folder, entry.name);
      if (entry.isDirectory()) check(file);
      else if (/\.(js|vue)$/.test(entry.name)) {
        const source = fs.readFileSync(file, 'utf8');
        const pattern = /import\s*\{([^}]+)\}\s*from\s*['"]@\/sheep\/helper\/lodash['"]/g;
        for (const match of source.matchAll(pattern)) {
          for (const item of match[1].split(',')) {
            const name = item.trim().split(/\s+as\s+/)[0];
            if (name) assert.equal(typeof helper[name], 'function', `${file}: missing ${name}`);
          }
        }
      }
    }
  }
  check(path.join(root, 'pages'));
  check(path.join(root, 'sheep'));
  assert.deepEqual(helper.concat([1], [2]), [1, 2]);
  assert.equal(helper.startsWith('/pages/cps/wallet', '/pages/cps'), true);
});

function loadUser({ info } = {}) {
  const storage = new Map();
  const events = [];
  const context = vm.createContext({
    defineStore(first, second) {
      const options = second || first;
      const store = options.state();
      for (const [name, getter] of Object.entries(options.getters || {})) {
        Object.defineProperty(store, name, { get: () => getter(store) });
      }
      for (const [name, action] of Object.entries(options.actions)) store[name] = action.bind(store);
      return () => store;
    },
    clone: (value) => ({ ...value }), cloneDeep: structuredClone,
    uni: { getStorageSync: (key) => storage.get(key), setStorageSync: (key, value) => storage.set(key, value),
      removeStorageSync: (key) => storage.delete(key), $emit: (event) => events.push(event) },
    window: { sessionStorage: { removeItem() {} } },
    cart: () => ({ emptyList() {}, getList() {} }),
    app: () => ({ platform: { bind_mobile: 0 } }),
    UserApi: { getUserInfo: async () => ({ code: 0, data: info }) },
    $share: { getShareInfo() {}, bindBrokerageUser() {} },
  });
  vm.runInContext(stripImports(read('sheep/store/user.js')).replace(/export default user;/, 'this.store = user();'), context);
  return { store: context.store, storage, events };
}

test('store refactor retains verified-session login and token-derived authentication', async () => {
  const { store, storage, events } = loadUser({ info: { id: 7, nickname: 'member' } });
  assert.equal(store.isLogin, false);
  await store.establishSession({ accessToken: ' token ', refreshToken: 'refresh' });
  assert.equal(store.isLogin, true);
  assert.equal(storage.get('token'), 'token');
  assert.equal(store.userInfo.id, 7);
  assert.deepEqual(events, ['auth:login']);
});

test('store refactor retains clearing failed sessions and member assets', async () => {
  const { store, storage, events } = loadUser({ info: null });
  store.userWallet.balance = 123;
  await assert.rejects(store.establishSession({ accessToken: 'bad-token' }));
  assert.equal(storage.has('token'), false);
  assert.equal(store.userWallet.balance, 0);
  assert.equal(store.isLogin, false);
  assert.equal(events.includes('auth:login'), false);
});

test('router keeps authenticated CPS routes guarded during direct entry and native navigation', () => {
  const interceptors = {};
  let login = false;
  let prompts = 0;
  const context = vm.createContext({
    $store: () => ({ get isLogin() { return login; } }), showAuthModal: () => prompts++,
    isString: (v) => typeof v === 'string', startsWith: (v, prefix) => v.startsWith(prefix),
    ROUTES_MAP: { '/pages/cps/wallet': { meta: { auth: true } }, '/pages/cps/goods': { meta: {} } },
    uni: { addInterceptor: (method, interceptor) => { interceptors[method] = interceptor; }, $on() {} },
    getCurrentPages: () => [{ route: 'pages/cps/wallet', options: {} }],
  });
  vm.runInContext(stripImports(read('sheep/router/index.js')).replace(/export default/, 'this.router ='), context);
  const router = context.router;
  assert.equal(router.guardCurrentRoute(), false);
  assert.equal(router.guardEntry({ path: 'pages/cps/goods' }), true);
  router.installAuthGuards();
  assert.deepEqual(Object.keys(interceptors).sort(), ['navigateTo', 'reLaunch', 'redirectTo', 'switchTab']);
  assert.equal(interceptors.navigateTo.invoke({ url: '/pages/cps/wallet' }), false);
  login = true;
  assert.equal(router.guardCurrentRoute(), true);
  assert.equal(prompts, 2);
});
