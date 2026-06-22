import { useState } from 'react';
import { SearchBox } from './components/SearchBox';
import { TrendingPanel } from './components/TrendingPanel';
import './App.css';

function App() {
  const [searchMessage, setSearchMessage] = useState<string | null>(null);

  return (
    <div className="app">
      <header>
        <h1>Search Typeahead</h1>
        <p className="subtitle">HLD Assignment — prefix suggestions with cached ranking</p>
      </header>

      <main className="layout">
        <section className="search-section">
          <SearchBox onSearched={(msg) => setSearchMessage(msg)} />
          {searchMessage && (
            <p className="search-result" role="status">
              {searchMessage}
            </p>
          )}
        </section>

        <TrendingPanel />
      </main>
    </div>
  );
}

export default App;
