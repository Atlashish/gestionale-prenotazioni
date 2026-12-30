import { useState } from 'react';
import { useApi } from '../api.js';
import { CATEGORIES, money } from '../format.js';
import ProductArt from './ProductArt.jsx';
import Shell from './Shell.jsx';

export default function ProductsPage() {
  const { data: salon } = useApi('/api/public/salon');
  const { data: products, error } = useApi('/api/public/products');
  const [category, setCategory] = useState(null);
  const present = Object.keys(CATEGORIES).filter((c) => products?.some((p) => p.category === c));
  const shown = products?.filter((p) => !category || p.category === category);

  return (
    <Shell salon={salon} title="Prodotti">
      <div className="shelf-head">
        <div>
          <h1>I nostri prodotti</h1>
          <p>Li trovi in vendita in salone.</p>
        </div>
        {present.length > 1 && (
          <div className="segmented" role="group" aria-label="Categoria">
            <button type="button" aria-pressed={!category} onClick={() => setCategory(null)}>Tutti</button>
            {present.map((c) => (
              <button type="button" key={c} aria-pressed={category === c} onClick={() => setCategory(c)}>{CATEGORIES[c]}</button>
            ))}
          </div>
        )}
      </div>
      {error && <p className="alert" role="alert">{error.message}</p>}
      {products?.length === 0 && <p className="empty">Al momento non ci sono prodotti in vendita.</p>}
      <ul className="shelf">
        {shown?.map((p) => (
          <li className={`product ${p.inStock ? '' : 'sold-out'}`} key={p.id}>
            <ProductArt packaging={p.packaging} />
            <h2>{p.name}</h2>
            <p>{p.description}</p>
            <div className="product-foot">
              <b>{money(p.priceCents)}</b>
              <span>{p.inStock ? p.sizeLabel : 'Esaurito'}</span>
            </div>
          </li>
        ))}
      </ul>
    </Shell>
  );
}
