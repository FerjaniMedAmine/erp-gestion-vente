// Run only on a disposable local database. Creates accounts, a product and orders.
import assert from 'node:assert/strict';
import {randomUUID} from 'node:crypto';

const {SALES_PORT, SALES_ADMIN_EMAIL: email, SALES_ADMIN_PASSWORD: password} = process.env;
assert(SALES_PORT && email && password);
async function api(method, path, token, body, status = 200) {
  const headers = {'Content-Type': 'application/json'};
  if (token) headers.Authorization = 'Bearer ' + token;
  const response = await fetch('http://127.0.0.1:' + SALES_PORT + '/api/' + path,
    {method, headers, body: JSON.stringify(body)});
  assert.equal(response.status, status, method + ' ' + path + ' returned ' + response.status);
  return response.ok ? response.json() : null;
}
const admin = (await api('POST', 'auth/login', null, {email, password})).token;
const register = async () => (await api('POST', 'auth/register', null,
  {name:'Client', email:randomUUID() + '@example.test', password:randomUUID()}, 201)).token;
const buyer = await register();
const other = await register();
const shop = await api('GET', 'shop');
try {
  await api('PUT', 'admin/settings', admin, {...shop, orderingEnabled:true, quoteRequired:true});
  const product = await api('POST', 'products', admin, {sku:randomUUID(), name:'Thé', kind:'BIEN',
    unitPrice:12, currency:'EUR', stock:3}, 201);
  const cart = {checkoutId:randomUUID(), items:[{productId:product.id, quantity:2,
    expectedUnitPrice:12, expectedCurrency:'EUR'}]};
  await api('POST', 'orders', buyer, cart, 409);
  const request = () => api('POST', 'quotes', buyer, cart, 201);
  const q = await request();
  assert.equal((await request()).id, q.id);
  assert.equal((await api('GET','quotes',other)).length, 0);
  await api('GET','admin/quotes',buyer,undefined,403);
  assert((await api('GET','admin/quotes',admin)).some(item => item.id === q.id));
  const send = 'admin/quotes/' + q.id + '/send';
  const accept = 'quotes/' + q.id + '/accept';
  await api('PUT',accept,buyer,undefined,409);
  const offer = {validUntil:'2099-01-01',discount:10,lines:[{productId:product.id,quantity:3,unitPrice:10.05}]};
  await api('PUT',send,admin,{...offer,validUntil:'2000-01-01'},400);
  await api('PUT',send,admin,{...offer,discount:101},400);
  assert.equal((await api('PUT',send,admin,offer)).total,27.15);
  await api('PUT',send,admin,offer,409);
  await api('PUT',accept,other,undefined,404);
  await api('PUT','admin/products/' + product.id + '/price',admin,{unitPrice:90,currency:'USD'});
  const [a,b] = await Promise.all([api('PUT',accept,buyer),api('PUT',accept,buyer)]);
  assert.equal(a.orderId,b.orderId);
  const orders = await api('GET','orders',buyer);
  assert.equal(orders.length,1);
  assert.equal(orders[0].id,a.orderId);
  assert.equal(orders[0].currency,'EUR');
  assert.equal(orders[0].total,27.15);
  const history = await api('GET','admin/products/' + product.id + '/movements',admin);
  assert.deepEqual(history.map(m => m.delta),[-3,3]);
  assert.equal(history[0].orderId, a.orderId);
  await api('POST','quotes',buyer,{...cart,checkoutId:randomUUID()},409);
  cart.checkoutId = randomUUID();
  Object.assign(cart.items[0],{expectedUnitPrice:90,expectedCurrency:'USD'});
  const second = await request();
  await api('PUT','admin/quotes/' + second.id + '/send',admin,offer);
  assert.equal((await api('PUT','quotes/' + second.id + '/reject',buyer)).status,'REJECTED');
  await api('PUT','quotes/' + second.id + '/accept',buyer,undefined,409);
  assert.equal((await api('GET','orders',buyer)).length,1);
  const path = 'admin/products/' + product.id;
  const adjust = (expected,balance,status=200) => api('PUT',path + '/stock',admin,
    {expected,balance,reason:'Inventaire'},status);
  const third = await api('POST','quotes',buyer,{...cart,checkoutId:randomUUID()},201);
  await api('PUT','admin/quotes/' + third.id + '/send',admin,offer);
  await api('PUT','quotes/' + third.id + '/accept',buyer,undefined,409);
  await api('GET',path + '/movements',buyer,undefined,403);
  await api('PUT',path + '/stock',buyer,{expected:0,balance:2,reason:'test'},403);
  await adjust(0,-1,400);
  await adjust(0,1.5,400);
  await adjust(0,2);
  await adjust(0,3,409);
  await api('PUT','admin/settings',admin,{...shop,orderingEnabled:true,quoteRequired:false});
  const create = kind => api('POST','products',admin,{sku:randomUUID(),name:kind,kind,
    currency:'USD',unitPrice:90},201);
  const empty = await create('BIEN');
  const service = await create('SERVICE');
  assert.equal(empty.stock,0);
  await api('PUT','admin/products/' + service.id + '/stock',admin,{expected:0,balance:2,reason:'test'},400);
  const direct = (token,body,status=201) => api('POST','orders',token,body,status);
  await direct(buyer,{checkoutId:randomUUID(),items:[...cart.items,{...cart.items[0],productId:empty.id}]},409);
  assert.equal((await api('GET',path + '/movements',admin)).length,3);
  await direct(buyer,{checkoutId:randomUUID(),items:[{...cart.items[0],productId:service.id,quantity:999}]});
  const buyers = [buyer,other];
  const attempts = buyers.map(token => fetch('http://127.0.0.1:' + SALES_PORT + '/api/orders',{
    method:'POST',headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify(cart)}));
  const replies = await Promise.all(attempts);
  assert.deepEqual(replies.map(r => r.status).sort(),[201,409]);
  const winner = replies.findIndex(r => r.ok);
  const order = await replies[winner].json();
  assert.equal((await direct(buyers[winner],cart)).id,order.id);
  await api('PUT','admin/orders/' + order.id + '/confirm',admin);
  assert.deepEqual((await api('GET',path + '/movements',admin)).map(m => m.balance),[0,2,0,3]);
  await adjust(0,3);
  assert.equal((await api('PUT','quotes/' + third.id + '/accept',buyer)).status,'ACCEPTED');
  assert.equal((await api('GET',path + '/movements',admin))[0].balance,0);
  console.log('Quotation and inventory workflows passed');
} finally {
  await api('PUT','admin/settings',admin,shop);
}
