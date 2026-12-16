import React, {useCallback, useEffect, useState} from 'react';
import {createRoot} from 'react-dom/client';
import {api, formValues} from './api.js';
import {Catalog, Cart, OrderList} from './shop.jsx';
import Admin from './admin.jsx';
import Quotes from './quotes.jsx';
import './style.css';

function Login({admin, checkout, onSuccess, onCancel}) {
  const [register, setRegister] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const creatingAccount = register && !admin;

  async function submit(event) {
    event.preventDefault();
    const body = formValues(event);
    setBusy(true);
    setError('');
    try {
      const session = await api(creatingAccount ? 'auth/register' : 'auth/login', {method: 'POST', body});
      onSuccess(session);
    } catch (failure) {
      setError(failure.message);
    } finally {
      setBusy(false);
    }
  }

  return <main className="sign-in"><form className="card" onSubmit={submit}>
    <h1>{admin ? 'Connexion administrateur' : creatingAccount ? 'Créer un compte' : 'Se connecter'}</h1>
    {checkout && <p className="sign-in-context">Votre panier est conservé pendant la connexion.</p>}
    {creatingAccount && <label>Nom<input name="name" autoComplete="name" maxLength={150} required/></label>}
    <label>E-mail<input name="email" type="email" autoComplete="username" maxLength={254} required/></label>
    <label>Mot de passe<input name="password" type="password" maxLength={72} minLength={creatingAccount ? 8 : undefined}
      autoComplete={creatingAccount ? 'new-password' : 'current-password'} required/></label>
    {error && <p role="alert">{error}</p>}
    <div className="actions">
      <button disabled={busy}>{creatingAccount ? 'Créer mon compte' : 'Se connecter'}</button>
      <button type="button" className="quiet" disabled={busy} onClick={onCancel}>Retour</button>
    </div>
    {!admin && <button type="button" className="text-button" disabled={busy}
      onClick={() => {setRegister(!register); setError('');}}>
      {creatingAccount ? 'J’ai déjà un compte' : 'Créer un compte client'}
    </button>}
  </form></main>;
}

function currentPage() {
  return window.location.hash.slice(1) || 'catalogue';
}

function App() {
  const [page, setPage] = useState(currentPage);
  const [session, setSession] = useState(null);
  const [settings, setSettings] = useState(null);
  const [products, setProducts] = useState(null);
  const [cart, setCart] = useState({items: [], checkoutId: null});
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [checkoutBusy, setCheckoutBusy] = useState(false);
  const [login, setLogin] = useState(false);
  const isAdmin = session?.role === 'ADMIN';
  const isCustomer = session?.role === 'CUSTOMER';

  const refreshProducts = useCallback(() => api('products').then(setProducts), []);
  const protectedRequest = useCallback(async (path, options = {}) => {
    try {
      return await api(path, {...options, token: session?.token});
    } catch (failure) {
      if (failure.status === 401) setSession(null);
      throw failure;
    }
  }, [session]);

  useEffect(() => {
    const navigate = () => {setPage(currentPage()); setLogin(false); setError(''); setNotice('');};
    window.addEventListener('hashchange', navigate);
    return () => window.removeEventListener('hashchange', navigate);
  }, []);

  useEffect(() => {
    api('shop').then(setSettings).catch(failure => setError(failure.message));
  }, []);

  useEffect(() => {
    if (['catalogue','panier','administration'].includes(page))
      refreshProducts().catch(failure => setError(failure.message));
  }, [page, refreshProducts]);

  useEffect(() => {
    if (!session) return;
    const timeout = setTimeout(() => setSession(null), Math.max(0, new Date(session.expiresAt) - Date.now()));
    return () => clearTimeout(timeout);
  }, [session]);

  function setQuantity(product, quantity, message = '') {
    if (checkoutBusy || quantity < 0 || quantity > 999) return;
    if (quantity > 0 && cart.items.some(item => item.product.currency !== product.currency)) {
      setError('Le panier doit contenir des articles dans une seule devise.');
      return;
    }
    const items = cart.items.filter(item => item.product.id !== product.id);
    if (quantity) {
      if (items.length >= 50) {
        setError('Le panier peut contenir jusqu’à 50 articles différents.');
        return;
      }
      const position = cart.items.findIndex(item => item.product.id === product.id);
      items.splice(position === -1 ? items.length : position, 0, {product, quantity});
    }
    setCart({items, checkoutId: crypto.randomUUID()});
    setError('');
    setNotice(message);
  }

  async function checkout(quote) {
    if (!session) {setLogin(true); return;}
    if (!isCustomer) {setError('Utilisez un compte client pour commander.'); return;}
    setCheckoutBusy(true);
    setError('');
    try {
      const items = cart.items.map(({product, quantity}) => ({
        productId: product.id, quantity, expectedUnitPrice: product.unitPrice, expectedCurrency: product.currency,
      }));
      const order = await protectedRequest(quote ? 'quotes' : 'orders', {method: 'POST', body: {checkoutId: cart.checkoutId, items}});
      setCart({items: [], checkoutId: null});
      setNotice(quote ? <>Demande de devis n° {order.id} envoyée. <a href="#devis">Voir mes devis</a></>
        : <>Commande n° {order.id} envoyée. Elle est en attente de confirmation. <a href="#commandes">Voir mes commandes</a></>);
    } catch (failure) {
      setError(failure.message);
      if (failure.status === 409) {
        await Promise.allSettled([refreshProducts(), api('shop').then(setSettings)]);
      }
    } finally {
      setCheckoutBusy(false);
    }
  }

  const quantity = cart.items.reduce((sum, item) => sum + item.quantity, 0);
  const adminPage = page === 'administration';
  return <>
    <header className={adminPage ? 'admin-header' : 'shop-header'}><div className="bar">
      <a className="brand" href="#catalogue"><img src="/favicon.svg" alt=""/>{settings?.shopName || 'Gestion de vente'}</a>
      {!adminPage && <nav className="shop-nav" aria-label="Navigation principale">
        <a href="#catalogue" aria-current={page === 'catalogue' ? 'page' : undefined}>Catalogue</a>
        {isCustomer && <a href="#devis" aria-current={page === 'devis' ? 'page' : undefined}>Mes devis</a>}
        {isCustomer && <a href="#commandes" aria-current={page === 'commandes' ? 'page' : undefined}>Mes commandes</a>}
      </nav>}
      <div className="account-actions">
        {adminPage ? <a href="#catalogue">Voir le catalogue</a>
          : <a className="cart-link" href="#panier" aria-current={page === 'panier' ? 'page' : undefined}>
            Panier <span>{quantity}</span>
          </a>}
        {session ? <button className="quiet" onClick={() => {setSession(null); setError('');}}>Déconnexion</button>
          : !adminPage && <button className="quiet" onClick={() => {setError(''); setLogin(true);}}>Se connecter</button>}
      </div>
    </div></header>
    {login || (adminPage && !session) ? <Login key={page} admin={adminPage} checkout={page === 'panier'}
      onCancel={() => {setLogin(false); if (adminPage) window.location.hash = 'catalogue';}}
      onSuccess={next => {setSession(next); setLogin(false); setError('');}}/>
      : adminPage ? isAdmin ? <Admin request={protectedRequest} settings={settings}
        onSettings={setSettings} products={products} reloadProducts={refreshProducts}/>
        : <main><h1>Administration</h1><p>Cette page est réservée à l’administrateur.</p></main>
      : page === 'devis' ? <main><h1>Mes devis</h1>{isCustomer
        ? <Quotes request={protectedRequest} settings={settings} products={products} reload={refreshProducts}/>
        : <p>Connectez-vous avec un compte client pour voir vos devis.</p>}</main>
      : page === 'commandes' ? isCustomer ? <OrderList request={protectedRequest}/>
        : <main><h1>Mes commandes</h1><p>Connectez-vous avec un compte client pour voir vos commandes.</p></main>
      : <main className="storefront">
        {error && <p role="alert">{error}</p>}
        {page === 'panier' ? <Cart items={cart.items} products={products} reload={refreshProducts} settings={settings} busy={checkoutBusy}
          changeQuantity={setQuantity} checkout={checkout} signedIn={Boolean(session)} notice={notice}/>
          : <Catalog products={products} settings={settings} notice={notice} add={product => {
            const current = cart.items.find(item => item.product.id === product.id);
            setQuantity(product, (current?.quantity || 0) + 1, `${product.name} ajouté au panier.`);
          }}/>}
      </main>}
  </>;
}

createRoot(document.getElementById('root')).render(<App/>);
