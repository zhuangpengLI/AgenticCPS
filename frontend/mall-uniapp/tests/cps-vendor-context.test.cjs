const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const read = (rel) => fs.readFileSync(path.join(__dirname, '..', rel), 'utf8');

test('mall-uniapp CPS entry points forward vendorCode to detail and link endpoints', () => {
  const goods = read('pages/cps/goods.vue');
  assert.match(goods, /generateLink\(\{[\s\S]*?vendorCode:\s*item\.vendorCode \|\| undefined/);
  assert.match(goods, /goDetail\(item\)\s*\{[\s\S]*?vendorCode:\s*encodeURIComponent\(item\.vendorCode \|\| ''\)/);
  assert.match(goods, /let searchSeq = 0/);
  assert.match(goods, /if \(seq !== searchSeq\) return/);
  assert.match(goods, /if \(!reset && state\.loadStatus === 'loading'\) return/);

  for (const page of ['pages/cps/favorites.vue', 'pages/cps/history.vue', 'pages/cps/deals.vue']) {
    const content = read(page);
    assert.match(content, /\/pages\/cps\/goods-detail[\s\S]*?vendorCode:\s*item\.vendorCode \|\| ''/, page);
  }

  const aiChat = read('pages/cps/ai-chat.vue');
  assert.match(aiChat, /OPEN_DETAIL[\s\S]*?vendorCode:\s*product\.vendorCode \|\| ''/);

  const detail = read('pages/cps/goods-detail.vue');
  assert.match(detail, /buildSnapshot\(goods\)[\s\S]*?vendorCode:\s*goods\.vendorCode \|\| state\.query\.vendorCode \|\| undefined/);

  const transfer = read('sheep/components/s-cps-rebate-transfer/s-cps-rebate-transfer.vue');
  assert.match(transfer, /CpsGoodsApi\.generateLink\(\{[\s\S]*?vendorCode:\s*parsed\.data\.vendorCode \|\| undefined/);
});
