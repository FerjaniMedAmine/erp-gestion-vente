import React, {useEffect, useState} from 'react';
import {formValues} from './api.js';

export default function Inventory({products, reload, request, save, busy}) {
  const [selected, setSelected] = useState(null);
  const [query, setQuery] = useState('');
  const [emptyOnly, setEmptyOnly] = useState(false);
  const [history, setHistory] = useState(null);
  const [error, setError] = useState('');
  const [revision, setRevision] = useState(0);
  const goods = products?.filter(p => p.kind === 'BIEN') || [];
  const product = goods.find(p => p.id === selected);
  const visible = goods.filter(p => (!emptyOnly || p.stock === 0)
    && (p.name + ' ' + p.sku).toLowerCase().includes(query.trim().toLowerCase()));

  useEffect(() => {
    let active = true;
    setError('');
    setHistory(null);
    reload().catch(e => {if (active) setError(e.message);});
    if (selected) request('admin/products/' + selected + '/movements')
      .then(list => {if (active) setHistory(list);})
      .catch(e => {if (active) setError(e.message);});
    return () => {active = false;};
  }, [selected, revision, request, reload]);

  function submit(event) {
    event.preventDefault();
    const {balance, reason} = formValues(event);
    save('admin/products/' + product.id + '/stock', 'PUT',
      {expected:product.stock, balance, reason}, () => setRevision(n => n+1));
  }

  return <>
    <div className="section-heading"><h2>Stocks</h2>
      <button className="quiet" disabled={busy} onClick={() => setRevision(n => n+1)}>Actualiser les stocks</button>
    </div>
    {error && <p role="alert">{error}</p>}
    {product ? <>
      <form key={product.id + '-' + product.stock + '-' + revision} className="card entry" onSubmit={submit}>
        <h3>{product.name} · {product.sku}</h3>
        <p>Stock disponible · <strong>{product.stock}</strong></p>
        <div className="fields">
          <label>Nouveau stock total<input type="number" name="balance" required min="0" max="999999999" defaultValue={product.stock}/></label>
          <label>Motif<input name="reason" placeholder="Réception, inventaire, casse…" maxLength="200" required/></label>
        </div>
        <div className="actions"><button disabled={busy}>Enregistrer le stock</button>
          <button type="button" className="quiet" disabled={busy} onClick={() => setSelected(null)}>Retour aux stocks</button></div>
      </form>
      <h3>Derniers mouvements</h3>
      {history?.length ? <div className="tablebox"><table>
        <thead><tr><th>Date</th><th>Motif</th><th>Variation</th><th>Solde</th></tr></thead>
        <tbody>{history.map(m => <tr key={m.id}><td>{new Date(m.createdAt).toLocaleString('fr-FR')}</td>
          <td>{m.reason}{m.orderId && ' n° ' + m.orderId}</td><td>{m.delta > 0 ? '+' : ''}{m.delta}</td><td>{m.balance}</td></tr>)}</tbody>
      </table></div> : !error && <p className="empty">{history ? 'Aucun mouvement.' : 'Chargement…'}</p>}
    </> : <>
      <div className="fields">
        <label>Rechercher<input type="search" placeholder="Nom ou référence" value={query} onChange={e => setQuery(e.target.value)}/></label>
        <label className="check"><input type="checkbox" checked={emptyOnly} onChange={e => setEmptyOnly(e.target.checked)}/>
          Ruptures uniquement ({goods.filter(p => p.stock === 0).length})</label>
      </div>
      {visible.length ? <div className="tablebox"><table>
        <thead><tr><th>Référence</th><th>Produit</th><th>Disponible</th><th>Action</th></tr></thead>
        <tbody>{visible.map(p => <tr key={p.id}><td>{p.sku}</td><td>{p.name}</td>
          <td>{p.stock || <span className="shortage">Rupture</span>}</td>
          <td><button className="quiet" onClick={() => setSelected(p.id)}>Gérer le stock</button></td></tr>)}</tbody>
      </table></div> : <p className="empty">{products ? 'Aucun produit à afficher.' : 'Chargement…'}</p>}
    </>}
  </>;
}
