import React, {useEffect, useState} from 'react';
import {money} from './api.js';

function orderingMessage(settings) {
  if (!settings || !settings.orderingEnabled) return 'Les commandes en ligne sont actuellement fermées.';
  if (settings.quoteRequired) return 'Un devis est requis avant de passer commande.';
  return '';
}

function searchable(text) {
  return text.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLocaleLowerCase('fr');
}

export function Catalog({products, settings, notice, add}) {
  const [search, setSearch] = useState('');
  const [kind, setKind] = useState('');
  const terms = searchable(search.trim());
  const filtering = Boolean(terms || kind);
  const visible = products?.filter(product => (!kind || product.kind === kind)
    && searchable(`${product.name} ${product.sku}`).includes(terms));
  const message = orderingMessage(settings);

  return <>
    <section className="catalog-heading" aria-labelledby="catalog-title">
      <h1 id="catalog-title">Catalogue</h1>
      <div className="catalog-filters">
        <label>Rechercher<input type="search" placeholder="Nom ou référence" value={search}
          onChange={event => setSearch(event.target.value)}/></label>
        <label>Type<select value={kind} onChange={event => setKind(event.target.value)}>
          <option value="">Tous les articles</option><option value="BIEN">Produits</option><option value="SERVICE">Services</option>
        </select></label>
      </div>
    </section>
    <div className="catalog-feedback" role="status">
      {notice && <><span>{notice}</span><a href="#panier">Voir le panier</a></>}
    </div>
    {settings && message && <p className="notice">{message}</p>}
    {visible && <div className="catalog-results">
      <p aria-live="polite">{visible.length} {visible.length === 1 ? 'article' : 'articles'}</p>
      {filtering && <button type="button" className="text-button" onClick={() => {setSearch(''); setKind('');}}>
        Effacer les filtres
      </button>}
    </div>}
    {visible?.length ? <div className="product-grid">
      {visible.map(product => <article className="card product" key={product.id}>
        <div className="product-meta">
          <span className="product-kind">{product.kind === 'BIEN' ? 'Produit' : 'Service'}</span>
          <span className="product-sku">{product.sku}</span>
        </div>
        <div><h2>{product.name}</h2>
          {product.kind === 'BIEN' && <p className={product.stock ? 'availability' : 'shortage'}>
            {product.stock ? product.stock + ' en stock' : 'Rupture de stock · Devis possible'}
          </p>}
        </div>
        <div className="product-footer"><strong>{money(product.unitPrice, product.currency)} <small>HT</small></strong>
          <button disabled={!settings?.orderingEnabled} aria-label={`Ajouter ${product.name} au panier`}
            onClick={() => add(product)}>{product.stock === 0 ? 'Ajouter pour devis' : 'Ajouter au panier'}</button></div>
      </article>)}
    </div> : <p className="card empty catalog-empty">
      {products ? (filtering ? 'Aucun article ne correspond aux filtres.' : 'Le catalogue est vide.') : 'Chargement du catalogue…'}
    </p>}
  </>;
}

export function Cart({items, products, reload, settings, busy, changeQuantity, checkout, signedIn, notice}) {
  const [refreshError, setRefreshError] = useState('');
  const stock = new Map(products?.map(p => [p.id, p.stock]));
  const short = items.filter(({product, quantity}) => product.kind === 'BIEN'
    && quantity > (stock.get(product.id) ?? 0));
  const total = items.reduce((sum, {product, quantity}) => sum + product.unitPrice * quantity, 0);
  const message = orderingMessage(settings);
  const currency = items[0]?.product.currency;
  return <>
    <div className="page-heading cart-heading"><h1>Panier</h1><a href="#catalogue">Retour au catalogue</a></div>
    {notice && <div className="notice checkout-notice" role="status">
      {notice}
    </div>}
    {items.length ? <div className="cart-layout">
      <section className="card cart-items" aria-label="Articles du panier">
        {items.map(({product, quantity}) => <div className="cart-row" key={product.id}>
          <div className="cart-item-name"><strong>{product.name}</strong><p>{money(product.unitPrice, currency)} HT / unité</p></div>
          <div className="quantity-control">
            <button className="quiet" disabled={busy || quantity === 1} onClick={() => changeQuantity(product, quantity - 1)}
              aria-label={`Diminuer la quantité de ${product.name}`}>−</button>
            <span>{quantity}</span>
            <button className="quiet" disabled={busy || quantity >= 999} onClick={() => changeQuantity(product, quantity + 1)}
              aria-label={`Augmenter la quantité de ${product.name}`}>+</button>
          </div>
          <div className="cart-item-total">
            <strong>{money(product.unitPrice * quantity, currency)}</strong>
            <button className="text-button" disabled={busy} aria-label={`Retirer ${product.name} du panier`}
              onClick={() => changeQuantity(product, 0)}>Retirer</button>
          </div>
        </div>)}
      </section>
      <aside className="card cart-summary" aria-labelledby="summary-title">
        <h2 id="summary-title">Récapitulatif</h2>
        <div className="summary">
          <span>Total HT</span><strong>{money(total, currency)}</strong>
        </div>
        {short.length > 0 && <div role="alert">
          {short.map(({product}) => <p key={product.id}>{product.name} · Stock disponible {stock.get(product.id) ?? 0}</p>)}
          <p>Réduisez la quantité ou demandez un devis.</p>
        </div>}
        {items.some(item => item.product.kind === 'BIEN') && <button className="text-button" disabled={busy}
          onClick={() => {setRefreshError(''); reload().catch(e => setRefreshError(e.message));}}>Actualiser les stocks</button>}
        {refreshError && <p role="alert">{refreshError}</p>}
        {!settings?.quoteRequired && <button disabled={busy || Boolean(message) || short.length > 0} onClick={() => checkout(false)}>
          {busy ? 'Envoi…' : signedIn ? 'Passer la commande' : 'Se connecter pour commander'}
        </button>}
        <button className={settings?.quoteRequired ? '' : 'quiet'} disabled={busy || !settings?.orderingEnabled}
          onClick={() => checkout(true)}>
          {signedIn ? 'Demander un devis' : 'Se connecter pour demander un devis'}
        </button>
        {message && <p className="notice">{message}</p>}
      </aside>
    </div> : !notice && <p className="card empty">Votre panier est vide.</p>}
  </>;
}

export function Orders({orders, confirm, busy}) {
  if (!orders?.length) return <p className="empty">{orders ? 'Aucune commande.' : 'Chargement des commandes…'}</p>;
  return <div className="order-list">{orders.map(order => <article className="card" key={order.id}>
    <div className="order-heading">
      <div><h2>Commande n° {order.id}</h2>
        <p>{new Date(order.createdAt).toLocaleString('fr-FR', {dateStyle: 'medium', timeStyle: 'short'})}</p>
        {confirm && <p>{order.customerName} · {order.customerEmail}</p>}
      </div>
      <span className="status">{order.status === 'CONFIRMED' ? 'Confirmée' : 'En attente'}</span>
    </div>
    <ul className="order-lines">{order.lines.map(line => <li key={line.productId}>
      {line.quantity} × {line.name}<span>{money(line.subtotal, order.currency)}</span>
    </li>)}</ul>
    <div className="summary"><strong>Total HT · {money(order.total, order.currency)}</strong>
      {confirm && order.status === 'PENDING' && <button disabled={busy} onClick={() => confirm(order.id)}>Confirmer</button>}
    </div>
  </article>)}</div>;
}

export function OrderList({request}) {
  const [orders, setOrders] = useState(null);
  const [error, setError] = useState('');
  useEffect(() => {
    let active = true;
    request('orders').then(result => {if (active) setOrders(result);})
      .catch(failure => {if (active) setError(failure.message);});
    return () => {active = false;};
  }, [request]);
  return <main><div className="page-heading"><h1>Mes commandes</h1></div>
    {error ? <p role="alert">{error}</p> : <Orders orders={orders}/>}</main>;
}
