import { FormEvent, KeyboardEvent, useEffect, useState } from 'react';
import { fetchSuggestions, submitSearch, Suggestion } from '../api/client';
import { useDebounce } from '../hooks/useDebounce';
import { SuggestionsDropdown } from './SuggestionsDropdown';

interface Props {
  onSearched: (message: string) => void;
}

export function SearchBox({ onSearched }: Props) {
  const [input, setInput] = useState('');
  const [suggestions, setSuggestions] = useState<Suggestion[]>([]);
  const [activeIndex, setActiveIndex] = useState(-1);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [dropdownOpen, setDropdownOpen] = useState(false);

  const debouncedInput = useDebounce(input, 300);

  useEffect(() => {
    const prefix = debouncedInput.trim();
    if (!prefix) {
      setSuggestions([]);
      setDropdownOpen(false);
      return;
    }

    let cancelled = false;
    setLoading(true);
    setError(null);

    fetchSuggestions(prefix)
      .then((data) => {
        if (!cancelled) {
          setSuggestions(data);
          setDropdownOpen(true);
          setActiveIndex(data.length > 0 ? 0 : -1);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setError('Could not load suggestions');
          setSuggestions([]);
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [debouncedInput]);

  const runSearch = async (query: string) => {
    const trimmed = query.trim();
    if (!trimmed) return;

    setLoading(true);
    setError(null);
    setDropdownOpen(false);

    try {
      const res = await submitSearch(trimmed);
      onSearched(res.message);
    } catch {
      setError('Search request failed');
    } finally {
      setLoading(false);
    }
  };

  const handleKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
    if (!dropdownOpen || suggestions.length === 0) {
      if (e.key === 'Enter') {
        e.preventDefault();
        runSearch(input);
      }
      return;
    }

    if (e.key === 'ArrowDown') {
      e.preventDefault();
      setActiveIndex((i) => (i + 1) % suggestions.length);
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      setActiveIndex((i) => (i <= 0 ? suggestions.length - 1 : i - 1));
    } else if (e.key === 'Enter') {
      e.preventDefault();
      if (activeIndex >= 0) {
        const picked = suggestions[activeIndex].query;
        setInput(picked);
        runSearch(picked);
      } else {
        runSearch(input);
      }
    } else if (e.key === 'Escape') {
      setDropdownOpen(false);
    }
  };

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    runSearch(input);
  };

  return (
    <div className="search-box">
      <form onSubmit={handleSubmit} className="search-form">
        <input
          type="text"
          value={input}
          placeholder="Search products, books, gadgets..."
          onChange={(e) => setInput(e.target.value)}
          onKeyDown={handleKeyDown}
          onFocus={() => suggestions.length > 0 && setDropdownOpen(true)}
          aria-autocomplete="list"
          aria-expanded={dropdownOpen}
        />
        <button type="submit" disabled={loading}>
          {loading ? '...' : 'Search'}
        </button>
      </form>

      {error && <p className="error">{error}</p>}
      {loading && input.trim() && <p className="loading">Loading suggestions...</p>}

      <SuggestionsDropdown
        suggestions={suggestions}
        activeIndex={activeIndex}
        visible={dropdownOpen}
        onSelect={(q) => {
          setInput(q);
          setDropdownOpen(false);
        }}
      />
    </div>
  );
}
