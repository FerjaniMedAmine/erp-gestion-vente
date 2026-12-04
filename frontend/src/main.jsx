import React, {useEffect, useState} from 'react';
import {createRoot} from 'react-dom/client';
import './style.css';

async function api(path, options = {}) {
  const response = await fetch('/api/' + path, options);
  if (!response.ok) {
    const detail = await response.json().catch(() => ({}));
    throw new Error(detail.message || ({401:'Connexion requise ou identifiants incorrects.',403:'Action non autorisée.'}[response.status]) || 'La demande a échoué.');
  }
  return response.status === 204 ? null : response.json();
}
async function post(path, body) {
  const {header, token} = await api('csrf');
  const headers = {[header]: token};
  if (body && !(body instanceof URLSearchParams)) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(body);
  }
  return api(path, {method:'POST', headers, body});
}
const roles = {lecteur:'Lecteur', commercial:'Commercial', responsable:'Responsable commercial'};
const fmt = new Intl.NumberFormat('fr-FR', {minimumFractionDigits:2, maximumFractionDigits:2});
function Field({label, ...props}) {
  return <label>{label}<input {...props}/></label>;
}
function Login({onLogin}) {
  const [error, setError] = useState(''), [busy, setBusy] = useState(false);
  async function login(e) {
    e.preventDefault();
    const values = new URLSearchParams(new FormData(e.currentTarget));
    setBusy(true); setError('');
    try { await post('login', values); onLogin(await api('me')); }
    catch (err) { setError(err.message); } finally {setBusy(false);}
  }
  return <main className="login"><div className="loginIntro"><span className="eyebrow">ESPACE COMMERCIAL</span><h1>Gestion de vente</h1><p>Accédez à vos fiches clients et à votre catalogue de produits.</p></div>
    <form onSubmit={login} className="card"><h2>Connexion</h2>
      <label>Compte de démonstration<select name="username" defaultValue="responsable">{Object.entries(roles).map(([key,val]) => <option key={key} value={key}>{val}</option>)}</select></label>
      <Field label="Mot de passe" name="password" type="password" autoComplete="current-password" required/>
      <small>Mot de passe de la démo locale <code>VenteDemo123!</code></small>
      {error && <p role="alert">{error}</p>}<button disabled={busy}>Se connecter</button>
    </form></main>;
}
function CreateForm({products, busy, onSave, onCancel}) {
  return <form className="card entry" onSubmit={onSave}><h2>{products?'Nouveau produit':'Nouveau client'}</h2><div className="fields">
    {products ? <>
      <Field label="Référence" name="sku" maxLength={50} pattern="[a-zA-Z0-9][a-zA-Z0-9._\-]{0,49}" required/>
      <Field label="Désignation" name="name" maxLength={150} required/>
      <label>Type<select name="kind"><option value="BIEN">Bien</option><option value="SERVICE">Service</option></select></label>
      <Field label="Prix unitaire HT" name="unitPrice" type="number" step="0.01" min="0" max="9999999999.99" required/>
      <label>Devise<select name="currency"><option>CDF</option><option>USD</option><option>EUR</option></select></label>
    </> : <>
      <Field label="Nom ou raison sociale" name="name" maxLength={150} required/>
      <Field label="E-mail" name="email" type="email" maxLength={254} required/>
      <Field label="Téléphone (facultatif)" name="phone" type="tel" maxLength={40}/>
      <Field label="Adresse de facturation (facultatif)" name="billingAddress" maxLength={300}/>
    </>}
  </div><div className="actions"><button disabled={busy}>Enregistrer</button><button type="button" className="quiet" onClick={onCancel} disabled={busy}>Annuler</button></div></form>;
}
function Directory({user, section}) {
  const products = section === 'products', title = products?'Produits':'Clients';
  const [rows,setRows] = useState(null), [error,setError] = useState(''), [notice,setNotice] = useState('');
  const [editing,setEditing] = useState(false), [busy,setBusy] = useState(false);
  useEffect(() => {
    let alive = true;
    api(section).then(data => {if(alive) setRows(data);}).catch(err => {if(alive) setError(err.message);});
    return () => {alive = false;};
  }, [section]);
  async function save(e) {
    e.preventDefault(); setBusy(true); setError(''); setNotice('');
    const values = Object.fromEntries(new FormData(e.currentTarget));
    try {
      const saved = await post(section, values);
      setRows(previous => [...(previous || []), saved].sort((a,b) => a.name.localeCompare(b.name,'fr')));
      setEditing(false); setNotice(products?'Produit enregistré.':'Client enregistré.');
    } catch(err) {setError(err.message);} finally {setBusy(false);}
  }
  return <main><div className="heading"><div><span className="eyebrow">RÉFÉRENTIEL DE VENTE</span><h1>{title}</h1></div>
    {user.permissions.includes(section+':create') && !editing && <button onClick={() => {setEditing(true); setNotice('');setError('');}}>+ {products?'Nouveau produit':'Nouveau client'}</button>}</div>
    {error && <p role="alert">{error}</p>}{notice && <p role="status" className="notice">{notice}</p>}
    {editing && <CreateForm products={products} busy={busy} onSave={save} onCancel={() => {setEditing(false);setError('');}}/>}
    <div className="tablebox"><table><caption>{title} enregistrés{rows && ' · '+rows.length}</caption><thead><tr>{(products?['Référence','Désignation','Type','Prix unitaire HT']:['Nom','E-mail','Téléphone','Adresse de facturation']).map(x=><th key={x}>{x}</th>)}</tr></thead>
    <tbody>{rows?.map(r=><tr key={r.id}>{(products?[r.sku,r.name,r.kind==='BIEN'?'Bien':'Service',fmt.format(r.unitPrice)+' '+r.currency]:[r.name,r.email,r.phone||'—',r.billingAddress||'—']).map((value,i)=><td key={i}>{value}</td>)}</tr>)}</tbody></table>
    {!rows?.length && <p className="empty">{rows ? (products?'Aucun produit enregistré.':'Aucun client enregistré.') : error?'Liste indisponible.':'Chargement…'}</p>}</div>
  </main>;
}
function App() {
  const [user,setUser] = useState(null), [loading,setLoading] = useState(true), [section,setSection] = useState('customers'), [error,setError] = useState('');
  useEffect(()=>{api('me').then(setUser).catch(()=>{}).finally(()=>setLoading(false));},[]);
  async function logout() {
    try {await post('logout'); setUser(null); setSection('customers'); setError('');}
    catch(err) {setError(err.message);}
  }
  return <><header><div className="bar"><strong className="brand"><img src="/favicon.svg" alt=""/>Gestion de vente</strong>
    {user && <><nav aria-label="Référentiels">{[['customers','Clients'],['products','Produits']].map(([key,label])=><button key={key} aria-current={key===section?'page':undefined} onClick={()=>setSection(key)}>{label}</button>)}</nav>
    <div className="account"><span>{roles[user.username] || user.username}</span><button className="quiet" onClick={logout}>Déconnexion</button></div></>}</div></header>
    {error && <p role="alert">{error}</p>}{loading?<main>Chargement…</main>:user?<Directory key={section} user={user} section={section}/>:<Login onLogin={setUser}/>}</>;
}
createRoot(document.getElementById('root')).render(<App/>);
