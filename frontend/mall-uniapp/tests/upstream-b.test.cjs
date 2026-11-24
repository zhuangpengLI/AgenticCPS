const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const test = require('node:test');

const root = path.resolve(__dirname, '..');

// Execute production modules with only their platform dependencies replaced.
function loadModule(relativePath, globals, exportedName) {
  const source = readFileSync(path.join(root, relativePath), 'utf8')
    .replace(/^import .*;\r?\n/gm, '')
    .replace('export default class SheepPay', 'class SheepPay')
    .replace(/^export function /gm, 'function ')
    .replace('export default {', 'const share = {');
  return vm.runInNewContext(`${source}\n;${exportedName}`, globals, {
    filename: relativePath,
  });
}

function shareHarness({ loggedIn = true, bind } = {}) {
  const events = [];
  const storage = new Map();
  const share = loadModule(
    'sheep/platform/share.js',
    {
      $store: () => ({ isLogin: loggedIn }),
      $router: { go: (page, query) => events.push(['navigate', page, query.id]) },
      BrokerageApi: {
        bindBrokerageUser: (params) => {
          events.push(['bind', params.bindUserId]);
          return bind ? bind(params) : Promise.resolve({ data: true });
        },
      },
      SharePageEnum: {
        HOME: { value: '1', page: '/pages/index/index' },
        GOODS: { value: '2', page: '/pages/goods/index' },
        GROUPON: { value: '3', page: '/pages/goods/groupon' },
        SECKILL: { value: '4', page: '/pages/goods/seckill' },
        GROUPON_DETAIL: { value: '5', page: '/pages/activity/groupon/detail' },
        POINT: { value: '6', page: '/pages/goods/point' },
      },
      uni: {
        setStorageSync: (key, value) => storage.set(key, value),
        getStorageSync: (key) => storage.get(key),
        removeStorageSync: (key) => storage.delete(key),
      },
      console,
    },
    'share',
  );
  return { share, events, storage };
}

test('B01 waits for logged-in referral binding before navigating or resolving', async () => {
  let finishBinding;
  const { share, events, storage } = shareHarness({
    bind: () => new Promise((resolve) => { finishBinding = resolve; }),
  });
  let settled = false;
  const pending = Promise.resolve(share.decryptSpm('42.2.88.1.1')).then((result) => {
    settled = true;
    return result;
  });
  await Promise.resolve();
  assert.deepEqual(events, [['bind', '42']]);
  assert.equal(settled, false);
  assert.equal(storage.get('shareId'), '42');
  finishBinding({ data: true });
  const result = await pending;
  assert.equal(result.query.id, '88');
  assert.equal(storage.has('shareId'), false);
  assert.deepEqual(events, [['bind', '42'], ['navigate', '/pages/goods/index', '88']]);
});

test('B01 preserves anonymous referral for login and opens the shared product', async () => {
  const { share, events, storage } = shareHarness({ loggedIn: false });
  await share.decryptSpm('42.2.88.1.1');
  assert.equal(storage.get('shareId'), '42');
  assert.deepEqual(events, [['navigate', '/pages/goods/index', '88']]);
});

test('B01 keeps home shares on the home page', async () => {
  const { share, events } = shareHarness({ loggedIn: false });
  const result = await share.decryptSpm('42.1.0.1.1');
  assert.equal(result.page, '/pages/index/index');
  assert.deepEqual(events, []);
});

test('B01 home entry waits for referral binding before following options.page', async () => {
  let finishBinding;
  const { share, events } = shareHarness({
    bind: () => new Promise((resolve) => { finishBinding = resolve; }),
  });
  let handleLoad;
  const page = readFileSync(path.join(root, 'pages/index/index.vue'), 'utf8');
  const script = page.match(/<script setup>([\s\S]*?)<\/script>/)[1]
    .replace(/^\s*import .*;\r?\n/gm, '');
  vm.runInNewContext(script, {
    computed: (getter) => ({ get value() { return getter(); } }),
    onLoad: (handler) => { handleLoad = handler; },
    onShow: () => {},
    onPageScroll: () => {},
    onPullDownRefresh: () => {},
    uni: { hideTabBar: () => {} },
    sheep: { $router: { go: (url) => events.push(['target', url]) } },
    $share: share,
  }, { filename: 'pages/index/index.vue' });
  const pending = Promise.resolve(handleLoad({
    spm: '42.1.0.1.1',
    page: encodeURIComponent('/pages/cps/goods?id=88'),
  }));
  await Promise.resolve();
  assert.deepEqual(events, [['bind', '42']]);
  finishBinding({ data: true });
  await pending;
  assert.deepEqual(events, [['bind', '42'], ['target', '/pages/cps/goods?id=88']]);
});

function payHarness(payConfig, prepayCode = 0) {
  const calls = [];
  const results = [];
  const toasts = [];
  const channels = [];
  const SheepPay = loadModule(
    'sheep/platform/pay.js',
    {
      sheep: { $helper: { toast: (message) => toasts.push(message) } },
      uni: { requestPayment: (options) => calls.push(options) },
    },
    'SheepPay',
  );
  // Avoid constructor dispatch so the real App method is tested in isolation.
  const pay = Object.create(SheepPay.prototype);
  pay.prepay = async (channel) => {
    channels.push(channel);
    return { code: prepayCode, data: { displayContent: JSON.stringify(payConfig) } };
  };
  pay.payResult = (status) => results.push(status);
  return { pay, calls, results, toasts, channels };
}

const expectedOrderInfo = {
  appid: 'wx-test',
  partnerid: 'merchant-test',
  prepayid: 'prepay-test',
  package: 'Sign=WXPay',
  noncestr: 'nonce-test',
  timestamp: 1730000000,
  sign: 'signature-test',
};

test('B02 sends V2 lowercase App parameters through orderInfo with numeric timestamp', async () => {
  const harness = payHarness({ ...expectedOrderInfo, timestamp: '1730000000' });
  await harness.pay.wechatAppPay();
  assert.deepEqual(harness.channels, ['wx_app']);
  assert.equal(harness.calls.length, 1);
  const options = harness.calls[0];
  assert.equal(options.provider, 'wxpay');
  assert.deepEqual(JSON.parse(JSON.stringify(options.orderInfo)), expectedOrderInfo);
  assert.equal(Object.hasOwn(options, 'timeStamp'), false);
  assert.equal(Object.hasOwn(options, 'paySign'), false);
});

test('B02 normalizes V3 camelCase App parameters and defaults the fixed package', async () => {
  const harness = payHarness({
    appId: 'wx-test', partnerId: 'merchant-test', prepayId: 'prepay-test',
    nonceStr: 'nonce-test', timeStamp: '1730000000', sign: 'signature-test',
  });
  await harness.pay.wechatAppPay();
  assert.deepEqual(JSON.parse(JSON.stringify(harness.calls[0].orderInfo)), expectedOrderInfo);
});

test('B02 accepts backend packageValue without changing the signature', async () => {
  const harness = payHarness({ ...expectedOrderInfo, package: undefined, packageValue: 'Sign=WXPay' });
  await harness.pay.wechatAppPay();
  assert.equal(harness.calls[0].orderInfo.package, 'Sign=WXPay');
  assert.equal(harness.calls[0].orderInfo.sign, 'signature-test');
});

test('B02 preserves success, cancellation and failure callbacks', async () => {
  const harness = payHarness(expectedOrderInfo);
  await harness.pay.wechatAppPay();
  const options = harness.calls[0];
  options.success({});
  assert.deepEqual(harness.results, ['success']);
  options.fail({ errMsg: 'requestPayment:fail cancel' });
  assert.deepEqual(harness.results, ['success']);
  assert.deepEqual(harness.toasts, ['支付已手动取消']);
  options.fail({ errMsg: 'requestPayment:fail invalid signature' });
  assert.deepEqual(harness.results, ['success', 'fail']);
  assert.equal(harness.toasts[1], '支付失败：requestPayment:fail invalid signature');
});

test('B02 does not invoke native payment after unsuccessful prepay', async () => {
  const harness = payHarness({}, 1);
  await harness.pay.wechatAppPay();
  assert.deepEqual(harness.calls, []);
  assert.deepEqual(harness.toasts, ['获取支付信息失败']);
});
