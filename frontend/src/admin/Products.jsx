import { useState } from 'react';
import { api, useApi } from '../api.js';
import Field from '../Field.jsx';
import { CATEGORIES, money, parseMoney } from '../format.js';
import Dialog from './Dialog.jsx';

const PACKAGING = { BOTTLE: 'Flacone', JAR: 'Barattolo', TUBE: 'Tubo', SPRAY: 'Spray' };

export default function Products() {
  const { data: products, error, reload } = useApi('/api/admin/products');
  const [editing, setEditing] = useState(null);
  if (error) return <p className="alert" role="alert">{error.message}</p>;
  if (!products) return null;

  return (
    <>
      <div className="toolbar">
        <h1>Prodotti</h1>
        <button type="button" className="primary" onClick={() => setEditing({ active: true, inStock: true })}>Nuovo prodotto</button>
      </div>
      {products.length === 0 ? <p className="empty">Nessun prodotto. Aggiungi il primo per mostrarlo ai clienti.</p> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Prodotto</th><th>Categoria</th><th className="num">Prezzo</th><th>Stato</th><th /></tr></thead>
            <tbody>
              {products.map((p) => (
                <tr key={p.id} className={p.active ? '' : 'muted'}>
                  <td><b>{p.name}</b> {p.sizeLabel}<br /><small>{p.description}</small></td>
                  <td>{CATEGORIES[p.category]}</td>
                  <td className="num">{money(p.priceCents)}</td>
                  <td>{!p.active ? 'Nascosto' : p.inStock ? 'Disponibile' : 'Esaurito'}</td>
                  <td><button type="button" className="quiet" aria-label={`Modifica ${p.name}`} onClick={() => setEditing(p)}>Modifica</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {editing && <ProductDialog product={editing} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); reload(); }} />}
    </>
  );
}

function ProductDialog({ product, onClose, onSaved }) {
  const [error, setError] = useState(null);

  async function submit(event) {
    event.preventDefault();
    const form = Object.fromEntries(new FormData(event.target));
    const priceCents = parseMoney(form.price);
    if (priceCents === null) {
      setError({ message: 'Controlla i campi evidenziati.', fields: { priceCents: 'Scrivi un prezzo, per esempio 18 o 18,50' } });
      return;
    }
    const body = {
      name: form.name, description: form.description, category: form.category, packaging: form.packaging,
      sizeLabel: form.sizeLabel, priceCents, inStock: form.inStock === 'on', active: form.active === 'on',
    };
    try {
      await (product.id ? api.put(`/api/admin/products/${product.id}`, body) : api.post('/api/admin/products', body));
      onSaved();
    } catch (e) {
      setError(e);
    }
  }

  const options = (labels) => Object.entries(labels).map(([value, label]) => <option key={value} value={value}>{label}</option>);

  return (
    <Dialog title={product.id ? product.name : 'Nuovo prodotto'} onClose={onClose}>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Nome" error={error?.fields?.name}><input name="name" maxLength="80" defaultValue={product.name} /></Field>
        <Field label="Formato" hint="Per esempio 250 ml" error={error?.fields?.sizeLabel}><input name="sizeLabel" maxLength="20" defaultValue={product.sizeLabel} /></Field>
        <div className="wide">
          <Field label="Descrizione" error={error?.fields?.description}><textarea name="description" rows="3" maxLength="300" defaultValue={product.description} /></Field>
        </div>
        <Field label="Categoria"><select name="category" defaultValue={product.category}>{options(CATEGORIES)}</select></Field>
        <Field label="Confezione" hint="Sceglie il disegno mostrato"><select name="packaging" defaultValue={product.packaging}>{options(PACKAGING)}</select></Field>
        <Field label="Prezzo in euro" error={error?.fields?.priceCents}>
          <input name="price" inputMode="decimal" defaultValue={product.id ? (product.priceCents / 100).toFixed(2).replace('.', ',') : ''} />
        </Field>
        <div className="wide">
          <label className="check"><input type="checkbox" name="inStock" defaultChecked={product.inStock} /> Disponibile in salone</label>
          <label className="check"><input type="checkbox" name="active" defaultChecked={product.active} /> Mostra ai clienti</label>
        </div>
        {error && <p className="alert" role="alert">{error.message}</p>}
        <div className="actions"><button className="primary">Salva prodotto</button></div>
      </form>
    </Dialog>
  );
}
