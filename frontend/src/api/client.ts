export interface Suggestion {
  query: string;
  score: number;
}

export interface TrendingItem {
  query: string;
  recentCount: number;
  totalCount: number;
}

const API_BASE = '';

export async function fetchSuggestions(prefix: string): Promise<Suggestion[]> {
  const res = await fetch(`${API_BASE}/suggest?q=${encodeURIComponent(prefix)}`);
  if (!res.ok) {
    throw new Error('Failed to load suggestions');
  }
  return res.json();
}

export async function submitSearch(query: string): Promise<{ message: string }> {
  const res = await fetch(`${API_BASE}/search`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ query }),
  });
  if (!res.ok) {
    throw new Error('Search failed');
  }
  return res.json();
}

export async function fetchTrending(): Promise<TrendingItem[]> {
  const res = await fetch(`${API_BASE}/trending`);
  if (!res.ok) {
    throw new Error('Failed to load trending');
  }
  return res.json();
}
