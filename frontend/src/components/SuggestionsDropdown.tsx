import { Suggestion } from '../api/client';

interface Props {
  suggestions: Suggestion[];
  activeIndex: number;
  onSelect: (query: string) => void;
  visible: boolean;
}

export function SuggestionsDropdown({ suggestions, activeIndex, onSelect, visible }: Props) {
  if (!visible || suggestions.length === 0) {
    return null;
  }

  return (
    <ul className="dropdown" role="listbox">
      {suggestions.map((s, idx) => (
        <li
          key={s.query}
          role="option"
          aria-selected={idx === activeIndex}
          className={idx === activeIndex ? 'dropdown-item active' : 'dropdown-item'}
          onMouseDown={(e) => {
            e.preventDefault();
            onSelect(s.query);
          }}
        >
          <span>{s.query}</span>
          <span className="score">{Math.round(s.score)}</span>
        </li>
      ))}
    </ul>
  );
}
