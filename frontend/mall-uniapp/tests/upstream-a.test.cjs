const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const root = path.resolve(__dirname, '..');
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8');
const tick = () => new Promise((resolve) => setImmediate(resolve));
const pointCard = 'sheep/components/s-point-card/s-point-card.vue';
const pointBlock = 'sheep/components/s-point-block/s-point-block.vue';
const posterRoot = 'sheep/components/s-share-modal/canvas-poster/';

// Execute the real SFC setup/module code with only framework and I/O boundaries mocked.
// Hooks are captured rather than run automatically, so each test controls its lifecycle.
function load(file, names, overrides = {}, props = {}) {
  const mounted = [];
  const loaded = [];
  const text = read(file);
  let script = file.endsWith('.vue') ? text.match(/<script\b[^>]*>([\s\S]*?)<\/script>/)[1] : text;
  script = script.replace(/^[ \t]*import\s[\s\S]*?;/gm, '')
    .replace(/export default /g, 'const exported = ')
    .replace(/export (?=(?:async )?function )/g, '');
  const platform = {
    device: { windowWidth: 414, statusBarHeight: 20, safeAreaInsets: { bottom: 12 }, safeArea: { height: 700 } },
    navbar: 44,
    share: { getShareInfo: () => ({}), updateShareInfo() {} },
  };
  const context = {
    console: { log() {}, error() {} },
    setTimeout: (fn) => fn(),
    reactive: (value) => value,
    ref: (value) => ({ value }),
    unref: (value) => value && Object.hasOwn(value, 'value') ? value.value : value,
    computed: (fn) => ({ get value() { return fn(); } }),
    watch() {},
    onMounted: (fn) => mounted.push(fn),
    onLoad: (fn) => loaded.push(fn),
    onReachBottom() {}, onPageScroll() {}, onShareAppMessage() {}, onShareTimeline() {},
    defineEmits: () => () => {}, defineExpose() {},
    defineProps: (schema) => Object.fromEntries(Object.entries(schema).map(([key, spec]) => [
      key, key in props ? props[key] : typeof spec.default === 'function' ? spec.default() : spec.default,
    ])),
    isEmpty: (value) => !value || Object.keys(value).length === 0,
    isNil: (value) => value == null,
    concat: (left, right) => left.concat(right),
    resetPagination: (value) => Object.assign(value, { list: [], pageNo: 1, total: 0 }),
    PromotionActivityTypeEnum: { POINT: { type: 4 } },
    uni: { showShareMenu() {}, setNavigationBarTitle() {}, showToast() {} },
    sheep: {
      $platform: platform,
      $router: { hasHistory: () => true, guardCurrentRoute() {}, redirect() {} },
      $store: () => ({}), $helper: { toast() {} },
      $url: { css: (value) => value, cdn: (value) => value },
    },
    ...overrides,
  };
  vm.createContext(context);
  const exposed = names.map((name) => `${name}: typeof ${name} === 'undefined' ? undefined : ${name}`).join(',');
  vm.runInContext(`${script}\n;globalThis.subject = {${exposed}};`, context, { filename: file });
  return { ...context.subject, mounted, loaded };
}

test('A01 video attributes cannot inject tags or events and object-fit is allowlisted', () => {
  const { exported } = load('sheep/ui/su-video/components/dom-video.vue', ['exported']);
  const component = { ...exported.data(), ...exported.methods, src: 'x"><img src=x onerror="evil()">&',
    poster: 'x" onload="evil()', objectFit: 'cover; background:url(evil)' };
  component.initVideoHtml();
  assert.equal((component.videoHtml.match(/<img/g) || []).length, 0);
  assert.ok(component.videoHtml.includes('src="x&quot;&gt;&lt;img src=x onerror=&quot;evil()&quot;&gt;&amp;"'));
  assert.ok(component.videoHtml.includes('poster="x&quot; onload=&quot;evil()"'));
  assert.ok(component.videoHtml.includes('object-fit: contain;'));
  component.src = '/safe.mp4?a=1&b=2';
  component.poster = ''; component.objectFit = 'cover';
  component.initVideoHtml();
  assert.ok(component.videoHtml.includes('object-fit: cover;'));
  assert.ok(component.videoHtml.includes('src="/safe.mp4?a=1&amp;b=2"'));
});

test('A02 JSSDK signs full subpath and query without hash; excluded transfer API stays absent', async () => {
  const signed = [];
  const { exported } = load('sheep/libs/sdk-h5-weixin.js', ['exported'], {
    location: { origin: 'https://shop.example', href: 'https://shop.example/h5/?tenant=2#/pages/goods?id=3' },
    AuthUtil: { createWeixinMpJsapiSignature: async (url) => { signed.push(url); return { code: 0, data: {} }; } },
    jweixin: { config() {}, error() {}, ready() {} },
  });
  exported.isWechat = () => true;
  await exported.init();
  assert.equal(signed[0], 'https://shop.example/h5/?tenant=2');
  assert.equal(exported.requestMerchantTransfer, undefined);
});

const activities = [
  { id: 1, spuId: 11, point: 20, price: 3, stock: 4, totalStock: 5 },
  { id: 2, spuId: 22, point: 30 },
  { id: 3, spuId: 33, point: 40 },
  { id: 4, spuId: 11, point: 50, price: 8, stock: 9, totalStock: 10 },
];
const spuApi = { getSpuDetail: async (id) => {
  if (id === 22) return { code: 0, data: null };
  if (id === 33) throw new Error('network');
  return { code: 0, data: { id } };
} };

test('A03 point card skips missing/failed SPUs and preserves distinct activity snapshots', async () => {
  const card = load(pointCard, ['state', 'concatActivity', 'getActivityCount'], { SpuApi: spuApi });
  await card.concatActivity(activities);
  assert.equal(card.getActivityCount(), 2);
  assert.deepEqual(Array.from(card.state.spuList, (spu) => [spu.activityId, spu.point, spu.pointPrice]), [[1, 20, 3], [4, 50, 8]]);
  assert.notEqual(card.state.spuList[0], card.state.spuList[1]);
});

test('A03 point decoration skips invalid goods and handles missing activity response', async () => {
  const component = load(pointBlock, ['state', 'getPointActivityDetailList'], {
    SpuApi: spuApi, PointApi: { getPointActivityListByIds: async () => ({ data: activities }) },
  }, { data: { activityIds: [1, 2, 3, 4], layoutType: 'oneColBigImg' } });
  await component.mounted[0]();
  assert.deepEqual(Array.from(component.state.spuList, (spu) => [spu.activityId, spu.point]), [[1, 20], [4, 50]]);
  const empty = load(pointBlock, ['state'], { PointApi: { getPointActivityListByIds: async () => undefined } },
    { data: { activityIds: [], layoutType: 'oneColBigImg' } });
  await empty.mounted[0]();
  assert.equal(empty.state.spuList.length, 0);
});

function pointPage(getPage, visible = () => true) {
  let count = 0;
  const page = load('pages/activity/point/list.vue', ['sPointCardRef', 'getActivityList', 'loadMore', 'activityPageParams', 'loadStatus'],
    { PointApi: { getPointActivityPage: getPage } });
  page.sPointCardRef.value = {
    concatActivity: async (list) => { count += list.filter(visible).length; },
    getActivityCount: () => count,
  };
  return page;
}

test('A03 point paging automatically skips invalid pages and stops by processed activities', async () => {
  const calls = [];
  const page = pointPage(async ({ pageNo }) => {
    calls.push(pageNo);
    return { code: 0, data: { list: [{ id: pageNo, valid: pageNo === 2 }], total: 2 } };
  }, (item) => item.valid);
  await page.getActivityList();
  assert.deepEqual(calls, [1, 2]);
  assert.equal(page.loadStatus.value, 'noMore');
  assert.equal(page.activityPageParams.pageNo, 3);
});

test('A03 failed point requests retry the same page without throwing or getting stuck', async () => {
  const calls = [];
  const page = pointPage(async ({ pageNo }) => {
    calls.push(pageNo);
    if (calls.length === 1) throw new Error('offline');
    if (calls.length === 2) return { code: 500 };
    return { code: 0, data: { list: [], total: 99 } };
  });
  await page.getActivityList();
  assert.equal(page.loadStatus.value, 'more');
  await page.getActivityList();
  assert.equal(page.activityPageParams.pageNo, 1);
  await page.getActivityList();
  assert.deepEqual(calls, [1, 1, 1]);
  assert.equal(page.loadStatus.value, 'noMore');
});

test('A03 concurrent point load triggers make only one request', async () => {
  let resolve;
  let calls = 0;
  const page = pointPage(() => { calls++; return new Promise((done) => { resolve = done; }); });
  const first = page.getActivityList();
  const second = page.getActivityList();
  assert.equal(calls, 1);
  resolve({ code: 0, data: { list: [], total: 0 } });
  await Promise.all([first, second]);
  const template = read('pages/activity/point/list.vue').split('<script')[0];
  assert.ok(template.includes('spuCount === 0 && loadStatus === \'noMore\''));
});

test('A04 QR geometry keeps original position and adds white quiet zone without clipping', () => {
  const geometry = load(posterRoot + 'poster/index.js', ['getQrcodeCss', 'getPosterHeight']);
  const css = geometry.getQrcodeCss(310.5, 579.6, 82.8);
  assert.equal(css.backgroundColor, '#ffffff');
  assert.equal(css.padding, 10);
  assert.equal(css.left + css.padding, 310.5);
  assert.equal(css.top + css.padding, 579.6);
  const height = geometry.getPosterHeight([{ css }]);
  assert.ok(height >= css.top + css.height + 2 * css.padding);
  assert.equal(geometry.getPosterHeight([{ css: { top: '0', height: 'auto' } }]), 600);
});

for (const kind of ['goods', 'groupon', 'user']) {
  test(`A04 ${kind} poster uses white QR quiet zone and keeps background above canvas`, async () => {
    const geometry = load(posterRoot + 'poster/index.js', ['getQrcodeCss']);
    const { exported } = load(posterRoot + `poster/${kind}.js`, ['exported'], {
      ...geometry, getWxaQrcode: async () => 'data:image/png;base64,qr', formatImageUrlProtocol: (url) => url,
      measureTextWidth: () => 30,
      sheep: { $store: (name) => name === 'user' ? { userInfo: { nickname: 'Member', avatar: 'avatar' } }
        : { platform: { share: { posterInfo: {} } } }, $url: { cdn: (url) => url } },
    });
    const views = await exported({ width: 414, shareInfo: { link: '/share', path: '/pages/index', poster: { image: 'goods', title: 'Goods' } } });
    assert.equal(views[0].css.zIndex, 0);
    const qr = views.find((view) => view.type === 'qrcode');
    assert.equal(qr.css.backgroundColor, '#ffffff');
    assert.ok(qr.css.padding > 0);
  });
}

test('A04 poster renderer passes white background and enough canvas height to painter', async () => {
  const geometry = load(posterRoot + 'poster/index.js', ['getPosterHeight']);
  let rendered;
  const component = load(posterRoot + 'index.vue', ['getPoster', 'painterRef'], {
    ...geometry, getPosterData: async () => [{ css: { top: 590, height: 100, padding: 10 } }],
  }, { shareInfo: {} });
  component.painterRef.value = { render: async (poster) => { rendered = poster; } };
  await component.getPoster();
  assert.equal(rendered.css.backgroundColor, '#ffffff');
  assert.equal(rendered.css.height, 710);
});

test('A05 selecting newest goods carries createTime sort to real API request', async () => {
  const requests = [];
  const page = load('pages/goods/list.vue', ['state', 'onTabsChange'], {
    SpuApi: { getSpuPage: async (params) => { requests.push(params); return { code: 0, data: { list: [], total: 0 } }; } },
    OrderApi: { getSettlementProduct: async () => ({ code: 0, data: [] }) }, appendSettlementProduct() {},
  });
  page.onTabsChange({ index: 2, ...page.state.tabList[2] });
  await tick();
  assert.equal(requests[0].sortField, 'createTime');
  assert.equal(requests[0].sortAsc, false);
});

test('A06 aftersale requires selected type, shows it checked, and submits the selected value', async () => {
  const requests = [];
  const page = load('pages/order/aftersale/apply.vue', ['state', 'formData', 'submit', 'onRefundChange'], {
    AfterSaleApi: { createAfterSale: async (data) => { requests.push(data); return { code: 1 }; } },
  });
  await page.submit();
  assert.equal(requests.length, 0);
  page.state.itemId = 4; page.state.item.payPrice = 123;
  page.onRefundChange({ detail: { value: '20' } });
  const expression = read('pages/order/aftersale/apply.vue').match(/:checked="([^"]+)"/)[1];
  assert.equal(vm.runInNewContext(expression, { formData: page.formData, item: { value: '20' } }), true);
  await page.submit();
  assert.equal(requests[0].way, '20');
  assert.equal(requests[0].orderItemId, 4);
  assert.equal(requests[0].refundPrice, 123);
});

test('A07 changing team level resets page and uses brokerage order count from response', async () => {
  const requests = [];
  const page = load('pages/commission/team.vue', ['state', 'setType'], {
    BrokerageApi: { getBrokerageUserChildSummaryPage: async (params) => { requests.push(params); return { code: 0, data: { list: [], total: 0 } }; } },
  });
  page.state.pagination.pageNo = 4;
  page.setType(2);
  await tick();
  assert.equal(requests[0].pageNo, 1);
  assert.equal(requests[0].level, '2');
  const template = read('pages/commission/team.vue').split('<script')[0];
  const expression = template.match(/<text class="num">\{\{\s*(.*?)\s*\}\}<\/text/)[1];
  assert.equal(vm.runInNewContext(expression, { item: { brokerageOrderCount: 9 } }), 9);
});

test('A08 promoter ranking loads subsequent page using ranking API', async () => {
  const requests = [];
  const page = load('pages/commission/promoter.vue', ['loadMore'], {
    BrokerageApi: { getBrokerageUserRankPageByUserCount: async (params) => { requests.push(params); return { code: 0, data: { list: [], total: 0 } }; } },
  });
  page.loadMore();
  await tick();
  assert.equal(requests[0].pageNo, 2);
});

test('A09 navbar supports explicit showType and legacy boolean/numeric/string values', () => {
  const file = 'sheep/components/s-custom-navbar/s-custom-navbar.vue';
  for (const [data, expected] of [
    [{ showType: 'always', alwaysShow: 0 }, true], [{ showType: 'scroll', alwaysShow: 1 }, false],
    ...[false, 0, '0', 'false', undefined, null].map((alwaysShow) => [{ alwaysShow }, false]),
    ...[true, 1, '1'].map((alwaysShow) => [{ alwaysShow }, true]),
  ]) {
    const component = load(file, ['isAlways'], {}, { data: { styleType: 'inner', ...data } });
    assert.equal(component.isAlways.value, expected, JSON.stringify(data));
  }
});

test('A09/A10 layout defaults support showType/color and keep local cold-start route guard', () => {
  let guards = 0;
  const overrides = { sheep: {
    $router: { guardCurrentRoute: () => guards++ }, $store: () => ({}),
    $platform: { share: { getShareInfo: () => ({}), updateShareInfo() {} } },
  } };
  const component = load('sheep/components/s-layout/s-layout.vue', ['props'], overrides);
  assert.equal(component.props.navbarStyle.showType, 'scroll');
  assert.equal(component.props.navbarBackgroundColor, '');
  component.mounted[0]();
  assert.equal(guards, 1);
  const custom = load('sheep/components/s-layout/s-layout.vue', ['props'], overrides, { navbarBackgroundColor: '#123456' });
  const expression = read('sheep/components/s-layout/s-layout.vue').match(/:backgroundColor="([^"]+)"/)[1];
  assert.equal(vm.runInNewContext(expression, custom.props), '#123456');
});

test('A11 message container uses chat viewport height and shrinks when keyboard opens', () => {
  const file = 'pages/chat/components/messageList.vue';
  const page = load(file, ['chatScrollHeight', 'setKeyboardHeight']);
  const container = read(file).match(/\.message-container\s*\{([^}]+)\}/)[1];
  const binding = container.match(/min-height:\s*v-bind\((\w+)\)/);
  assert.ok(binding, 'container must consume computed chat viewport height');
  assert.equal(binding[1], 'chatScrollHeight');
  assert.equal(page.chatScrollHeight.value, 'calc(100vh - 150px - 12px)');
  page.setKeyboardHeight(200);
  assert.equal(page.chatScrollHeight.value, 'calc(calc(100vh - 150px - 12px) - 200px)');
});
