import { useEffect, useState } from 'react';
import { fetchTrending, TrendingItem } from '../api/client';
import { useInterval } from '../hooks/useDebounce';

export function TrendingPanel() {
  const [items, setItems] = useState<TrendingItem[]>([]);
  const [error, setError] = useState<string | null>(null);

  const load = () => {
    fetchTrending()
      .then(setItems)
      .catch(() => setError('Trending unavailable'));
  };

  useEffect(() => {
    load();
  }, []);

  // refresh every minute
  useInterval(load, 60_000);

  return (
    <aside className="trending-panel">
      <h2>Trending Searches</h2>
      {error && <p className="error">{error}</p>}
      <ol>
        {items.map((item, idx) => (
          <li key={item.query}>
            <span className="rank">{idx + 1}</span>
            <span className="query">{item.query}</span>
            <span className="meta">{Math.round(item.recentCount)} recent</span>
          </li>
        ))}
      </ol>
    </aside>
  );
}
