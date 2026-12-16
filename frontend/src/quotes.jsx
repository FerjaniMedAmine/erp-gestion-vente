import React, {useEffect, useState} from 'react';
import {money} from './api.js';

import {labels, date, validity, quotePdf} from './quotePdf.js';

function OfferForm({q, busy, send}) {
  const [lines, setLines] = useState(q.requested.map(({productId,quantity,unitPrice}) => ({productId,quantity,unitPrice})));
  const [discount, setDiscount] = useState('0');
  function change(index, key, value) {
    setLines(lines.map((line,i) => i === index ? {...line,[key]:value} : line));
  }
  // Match the server's half-up rounding per unit, using cents and basis points.
  const factor = 10000 - Math.round(Number(discount) * 100);
  const cents = lines.reduce((sum,l) => sum + Math.round(Math.round(l.unitPrice * 100) * factor / 10000) * l.quantity, 0);
  return <form className="quote-form" onSubmit={event => {
    event.preventDefault();
    send({validUntil:event.currentTarget.elements.validUntil.value, discount:Number(discount),
      lines:lines.map(l => ({...l, quantity:Number(l.quantity), unitPrice:Number(l.unitPrice)}))});
  }}>
    {lines.map((line,i) => <div key={line.productId} className="quote-fields">
      <strong>{q.requested[i].name} · {q.requested[i].sku}</strong>
      <label>Quantité<input required type="number" min="1" max="999" value={line.quantity}
        onChange={e => change(i,'quantity',e.target.value)}/></label>
      <label>Prix HT ({q.currency})<input required type="number" min="0" max="9999999999.99" step="0.01"
        value={line.unitPrice} onChange={e => change(i,'unitPrice',e.target.value)}/></label>
    </div>)}
    <div className="quote-fields">
      <label>Valable jusqu’au inclus<input name="validUntil" type="date" required/></label>
      <label>Remise (%)<input type="number" min="0" max="100" step="0.01" required value={discount}
        onChange={e => setDiscount(e.target.value)}/></label>
    </div>
    <div className="summary"><strong>Total proposé HT · {money(cents/100,q.currency)}</strong>
      <button disabled={busy}>Envoyer le devis</button></div>
  </form>;
}

function QuoteCard({q, admin, settings, update, stock}) {
  const [busy,setBusy] = useState(false);
  const [error,setError] = useState('');
  const pending = q.status === 'REQUESTED';
  const shortages = q.lines.filter(l => stock.get(l.productId) != null && stock.get(l.productId) < l.quantity);
  async function run(action) {
    setBusy(true);
    setError('');
    try { await action(); }
    catch (failure) { setError(failure.message); }
    finally { setBusy(false); }
  }
  function respond(accept) {
    const prompt = accept ? 'Accepter ce devis et créer une commande de ' + money(q.total,q.currency) + ' HT ?'
      : 'Refuser définitivement ce devis ?';
    if (window.confirm(prompt)) run(() => update(q.id, accept ? 'accept' : 'reject'));
  }
  return <article className="card quote">
    <div className="order-heading">
      <div><h2>Devis n° {q.id}</h2><p>Demandé le {date(q.createdAt)}
        {q.sentAt && ' · Envoyé le ' + date(q.sentAt)}
        {q.decidedAt && ' · ' + labels[q.status] + ' le ' + date(q.decidedAt)}</p>
        {admin && <p>{q.customerName} · {q.customerEmail}</p>}</div>
      <span className="status">{labels[q.status]}</span>
    </div>
    {!pending && <p>{validity(q)} · Remise de {q.discount} % sur le prix unitaire</p>}
    <ul className="order-lines">{q.lines.map(line => <li key={line.productId}>
      <span>{line.quantity} × {line.name} · {money(line.unitPrice,q.currency)} HT / unité</span>
      <strong>{money(line.subtotal,q.currency)}</strong>
    </li>)}</ul>
    <div className="summary"><strong>{pending ? 'Estimation' : 'Total'} HT · {money(q.total,q.currency)}</strong>
      {!pending && <button className="quiet" disabled={busy}
        onClick={() => run(() => quotePdf(q, settings?.shopName || 'Gestion de vente').then(pdf => pdf.download('devis-' + q.id + '.pdf')))}>Télécharger le PDF</button>}
    </div>
    {!pending && <details><summary>Demande initiale</summary>{q.requested.map(l =>
      <p key={l.productId}>{l.quantity} × {l.name} à {money(l.unitPrice,q.currency)} HT</p>)}</details>}
    {(pending || q.status === 'SENT') && shortages.length > 0 && <div className="shortage" role="status">
      {shortages.map(l => <p key={l.productId}>{l.name} · {stock.get(l.productId)} en stock pour {l.quantity} demandé(s)</p>)}
      <p>La commande sera possible après réapprovisionnement.</p>
    </div>}
    {pending && admin && <OfferForm q={q} busy={busy} send={body => run(() => update(q.id,'send',body))}/>}
    {!admin && q.status === 'SENT' && <>
      {!settings?.orderingEnabled && <p>Les commandes sont actuellement fermées.</p>}
      <div className="actions"><button disabled={busy || shortages.length > 0 || !settings?.orderingEnabled} onClick={() => respond(true)}>Accepter et commander</button>
        <button disabled={busy} className="quiet" onClick={() => respond(false)}>Refuser</button></div>
    </>}
    {q.orderId && <p className="notice">Commande n° {q.orderId} créée. {!admin && <a href="#commandes">Voir mes commandes</a>}</p>}
    {error && <p role="alert">{error}</p>}
  </article>;
}

export default function Quotes({admin=false, request, settings, products, reload}) {
  const stock = new Map(products?.map(p => [p.id, p.stock]));
  const [quotes,setQuotes] = useState(null);
  const [error,setError] = useState('');
  const [revision,refresh] = useState(0);
  const path = admin ? 'admin/quotes' : 'quotes';
  useEffect(() => {
    let active = true;
    setError('');
    reload().catch(e => {if (active) setError(e.message);});
    request(path).then(list => {if (active) setQuotes(list);})
      .catch(e => {if (active) setError(e.message);});
    return () => {active = false;};
  },[path,request,revision,reload]);
  async function update(id,action,body) {
    const result = await request(path + '/' + id + '/' + action,{method:'PUT',body});
    if (action === 'accept') reload().catch(e => setError(e.message));
    setQuotes(list => list.map(q => q.id === id ? result : q));
  }
  return <>
    <button className="text-button" onClick={() => {setQuotes(null); refresh(n => n+1);}}>Actualiser les devis</button>
    {error ? <p role="alert">{error}</p> : !quotes?.length
      ? <p className="empty">{quotes ? 'Aucun devis.' : 'Chargement des devis…'}</p>
      : <div className="order-list">{quotes.map(q => <QuoteCard key={q.id} q={q}
        admin={admin} settings={settings} update={update} stock={stock}/>)}</div>}
  </>;
}
