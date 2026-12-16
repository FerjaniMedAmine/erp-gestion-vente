import React, {useEffect, useState} from 'react';
import {formValues, money} from './api.js';
import {Orders} from './shop.jsx';
import Inventory from './inventory.jsx';
import Quotes from './quotes.jsx';

function PriceFields({product}) {
  return <>
    <label>Prix unitaire HT<input name="unitPrice" type="number" step="0.01" min="0" max="9999999999.99"
      defaultValue={product?.unitPrice} required/></label>
    <label>Devise<select name="currency" defaultValue={product?.currency || 'CDF'}>
      <option>CDF</option><option>EUR</option><option>USD</option>
    </select></label>
  </>;
}

function Products({products, save, reload, busy}) {
  const [edit, setEdit] = useState(null);
  const [kind, setKind] = useState('BIEN');
  async function submit(event) {
    event.preventDefault();
    const body = formValues(event);
    const update = edit !== 'new';
    await save(update ? `admin/products/${edit.id}/price` : 'products', update ? 'PUT' : 'POST', body, () => {
      setEdit(null);
      return reload();
    });
  }

  return <>
    <div className="section-heading"><h2>Produits et prix</h2>
      {!edit && <button onClick={() => {setKind('BIEN'); setEdit('new');}}>Ajouter un produit</button>}
    </div>
    {edit && <form className="card entry" onSubmit={submit} key={edit.id || edit}>
      <h3>{edit === 'new' ? 'Nouveau produit' : `Prix de ${edit.name}`}</h3>
      <div className="fields">
        {edit === 'new' && <>
          <label>Référence<input name="sku" maxLength={50} required/></label>
          <label>Désignation<input name="name" maxLength={150} required/></label>
          <label>Type<select name="kind" value={kind} onChange={e => setKind(e.target.value)}><option value="BIEN">Produit</option><option value="SERVICE">Service</option></select></label>
          {kind === 'BIEN' && <label>Stock initial<input type="number" min="0" max="999999999" name="stock" defaultValue="0" required/></label>}
        </>}
        <PriceFields product={edit === 'new' ? null : edit}/>
      </div>
      <div className="actions"><button disabled={busy}>Enregistrer</button>
        <button type="button" className="quiet" disabled={busy} onClick={() => setEdit(null)}>Annuler</button></div>
    </form>}
    {products?.length ? <div className="tablebox"><table>
      <thead><tr><th>Référence</th><th>Désignation</th><th>Type</th><th>Prix HT</th><th>Action</th></tr></thead>
      <tbody>{products.map(product => <tr key={product.id}>
        <td>{product.sku}</td><td>{product.name}</td><td>{product.kind === 'BIEN' ? 'Produit' : 'Service'}</td>
        <td>{money(product.unitPrice, product.currency)}</td>
        <td><button className="quiet" disabled={busy} onClick={() => setEdit(product)}>Modifier le prix</button></td>
      </tr>)}</tbody>
    </table></div> : <p className="empty">{products ? 'Aucun produit.' : 'Chargement des produits…'}</p>}
  </>;
}

function Customers({customers, save, addCustomer, busy}) {
  const [editing, setEditing] = useState(false);
  async function submit(event) {
    event.preventDefault();
    await save('customers', 'POST', formValues(event), customer => {
      addCustomer(customer);
      setEditing(false);
    });
  }
  return <>
    <div className="section-heading"><h2>Clients</h2>{!editing && <button onClick={() => setEditing(true)}>Ajouter un client</button>}</div>
    {editing && <form className="card entry" onSubmit={submit}>
      <div className="fields">
        <label>Nom<input name="name" maxLength={150} required/></label>
        <label>E-mail<input name="email" type="email" maxLength={254} required/></label>
        <label>Téléphone<input name="phone" type="tel" maxLength={40}/></label>
        <label>Adresse de facturation<input name="billingAddress" maxLength={300}/></label>
      </div>
      <div className="actions"><button disabled={busy}>Enregistrer</button>
        <button type="button" className="quiet" disabled={busy} onClick={() => setEditing(false)}>Annuler</button></div>
    </form>}
    {customers?.length ? <div className="tablebox"><table>
      <thead><tr><th>Nom</th><th>E-mail</th><th>Téléphone</th><th>Adresse de facturation</th></tr></thead>
      <tbody>{customers.map(customer => <tr key={customer.id}><td>{customer.name}</td><td>{customer.email}</td>
        <td>{customer.phone || '—'}</td><td>{customer.billingAddress || '—'}</td></tr>)}</tbody>
    </table></div> : <p className="empty">{customers ? 'Aucun client.' : 'Chargement des clients…'}</p>}
  </>;
}

function Settings({settings, save, onSettings, busy}) {
  if (!settings) return <p>Chargement des paramètres…</p>;
  async function submit(event) {
    event.preventDefault();
    const values = formValues(event);
    await save('admin/settings', 'PUT', {
      shopName: values.shopName, orderingEnabled: Boolean(values.orderingEnabled), quoteRequired: Boolean(values.quoteRequired),
    }, onSettings);
  }
  return <form className="card settings-form" onSubmit={submit}>
    <h2>Paramètres de vente</h2>
    <label>Nom de la boutique<input name="shopName" maxLength={80} defaultValue={settings.shopName} required/></label>
    <label className="check"><input name="orderingEnabled" type="checkbox" defaultChecked={settings.orderingEnabled}/>
      Autoriser les commandes en ligne</label>
    <label className="check"><input name="quoteRequired" type="checkbox" defaultChecked={settings.quoteRequired}/>
      Exiger un devis avant toute commande</label>
    <p>Lorsque le devis est requis, le catalogue reste accessible et les commandes directes sont désactivées.</p>
    <div><button disabled={busy}>Enregistrer les paramètres</button></div>
  </form>;
}

const sections = [
  ['products', 'Produits et prix'], ['inventory', 'Stocks'], ['quotes', 'Devis'], ['orders', 'Commandes'], ['settings', 'Paramètres'],
  ['customers', 'Clients'], ['dashboards', 'Tableaux de bord'],
];

export default function Admin({request, settings, onSettings, products, reloadProducts}) {
  const [section, setSection] = useState('products');
  const [customers, setCustomers] = useState(null);
  const [orders, setOrders] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    if (section !== 'orders' && section !== 'customers') return;
    let active = true;
    const loadOrders = section === 'orders';
    request(loadOrders ? 'admin/orders' : 'customers')
      .then(result => {if (active) (loadOrders ? setOrders : setCustomers)(result);})
      .catch(failure => {if (active) setError(failure.message);});
    return () => {active = false;};
  }, [section, request]);

  async function save(path, method, body, update) {
    setBusy(true);
    setError('');
    setNotice('');
    try {
      const result = await request(path, {method, body});
      await update(result);
      setNotice('Modifications enregistrées.');
    } catch (failure) {
      setError(failure.message);
    } finally {
      setBusy(false);
    }
  }

  function confirm(id) {
    return save(`admin/orders/${id}/confirm`, 'PUT', undefined,
      result => setOrders(previous => previous.map(order => order.id === id ? result : order)));
  }

  return <main className="admin">
    <div className="page-heading"><h1>Administration</h1></div>
    <div className="admin-layout">
      <nav className="admin-nav" aria-label="Rubriques d’administration">
        {sections.map(([name, label]) => <button key={name} aria-current={name === section ? 'page' : undefined}
          disabled={busy} onClick={() => {setSection(name); setError(''); setNotice('');}}>{label}</button>)}
      </nav>
      <section className="admin-content">
        {error && <p role="alert">{error}</p>}{notice && <p role="status" className="notice">{notice}</p>}
        {section === 'products' && <Products products={products} save={save} reload={reloadProducts} busy={busy}/>}
        {section === 'inventory' && <Inventory products={products} reload={reloadProducts} request={request} save={save} busy={busy}/>}
        {section === 'quotes' && <><h2>Devis</h2><Quotes admin request={request} settings={settings} products={products} reload={reloadProducts}/></>}
        {section === 'orders' && <><h2>Commandes</h2><Orders orders={orders} confirm={confirm} busy={busy}/></>}
        {section === 'settings' && <Settings settings={settings} save={save} onSettings={onSettings} busy={busy}/>}
        {section === 'customers' && <Customers customers={customers} save={save} busy={busy}
          addCustomer={customer => setCustomers(previous => [...(previous || []), customer])}/>}
        {section === 'dashboards' && <div className="card"><h2>Tableaux de bord</h2><p>À venir.</p></div>}
      </section>
    </div>
  </main>;
}
