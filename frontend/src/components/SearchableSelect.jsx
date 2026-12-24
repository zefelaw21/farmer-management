import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useLanguage } from '../hooks/useApp';

export function SearchableSelect({
  id,
  value,
  onChange,
  options = [],
  placeholder = 'Select...',
  searchPlaceholder = 'Search...',
  ariaLabel,
  className = '',
  required = false,
  disabled = false,
  allowEmpty = true,
}) {
  const { t } = useLanguage();
  const rootRef = useRef(null);
  const triggerRef = useRef(null);
  const inputRef = useRef(null);

  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [menuStyle, setMenuStyle] = useState({});

  const updateMenuPosition = useCallback(() => {
    if (!triggerRef.current) return;
    const rect = triggerRef.current.getBoundingClientRect();
    const viewportW = window.innerWidth;
    const viewportH = window.innerHeight;
    const width = Math.min(Math.max(rect.width, 240), viewportW - 20);
    const left = Math.min(Math.max(10, rect.left), Math.max(10, viewportW - width - 10));
    const spaceBelow = viewportH - rect.bottom - 12;
    const spaceAbove = rect.top - 12;
    const openUpward = spaceBelow < 210 && spaceAbove > spaceBelow;
    const maxListHeight = Math.max(120, Math.min(240, (openUpward ? spaceAbove : spaceBelow) - 54));

    setMenuStyle(
      openUpward
        ? {
          position: 'fixed',
          bottom: viewportH - rect.top + 4,
          left,
          width,
          maxListHeight,
        }
        : {
          position: 'fixed',
          top: rect.bottom + 4,
          left,
          width,
          maxListHeight,
        },
    );
  }, []);

  useEffect(() => {
    if (!open) return undefined;
    updateMenuPosition();
    const handleOutside = (e) => {
      if (rootRef.current && !rootRef.current.contains(e.target)) {
        setOpen(false);
      }
    };
    const handleEsc = (e) => {
      if (e.key === 'Escape') setOpen(false);
    };
    const handleReposition = () => updateMenuPosition();

    document.addEventListener('mousedown', handleOutside);
    document.addEventListener('keydown', handleEsc);
    window.addEventListener('resize', handleReposition);
    window.addEventListener('scroll', handleReposition, true);
    return () => {
      document.removeEventListener('mousedown', handleOutside);
      document.removeEventListener('keydown', handleEsc);
      window.removeEventListener('resize', handleReposition);
      window.removeEventListener('scroll', handleReposition, true);
    };
  }, [open, updateMenuPosition]);

  const normalizedOptions = useMemo(
    () => options.map((opt) => (
      typeof opt === 'string'
        ? { value: opt, label: opt }
        : { ...opt, value: String(opt.value ?? ''), label: String(opt.label ?? opt.value ?? '') }
    )),
    [options],
  );

  const normalizedValue = value == null ? '' : String(value);

  const selectedOption = useMemo(
    () => normalizedOptions.find((opt) => opt.value === normalizedValue),
    [normalizedOptions, normalizedValue],
  );

  const filteredOptions = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return normalizedOptions;
    return normalizedOptions.filter((opt) => {
      const hay = `${opt.label || ''} ${opt.searchText || ''}`.toLowerCase();
      return hay.includes(q);
    });
  }, [normalizedOptions, query]);

  const toggleOpen = () => {
    if (disabled) return;
    setOpen((prev) => {
      const next = !prev;
      if (next) {
        setQuery('');
        window.setTimeout(() => {
          updateMenuPosition();
          inputRef.current?.focus();
        }, 0);
      }
      return next;
    });
  };

  return (
    <div ref={rootRef} className={`searchable-select ${className}`.trim()}>
      {required && (
        <input
          tabIndex={-1}
          aria-hidden="true"
          required
          value={normalizedValue}
          onChange={() => {}}
          style={{
            position: 'absolute',
            opacity: 0,
            width: 1,
            height: 1,
            bottom: 0,
            left: 0,
            pointerEvents: 'none',
          }}
        />
      )}
      <button
        ref={triggerRef}
        id={id}
        type="button"
        disabled={disabled}
        className="form-select searchable-select-trigger"
        aria-label={ariaLabel || placeholder}
        aria-expanded={open}
        onClick={toggleOpen}
      >
        <span className="searchable-select-value">
          {selectedOption ? selectedOption.label : placeholder}
        </span>
      </button>

      {open && (
        <div
          className="searchable-select-menu"
          role="listbox"
          style={{
            position: menuStyle.position || 'fixed',
            top: menuStyle.top,
            bottom: menuStyle.bottom,
            left: menuStyle.left,
            width: menuStyle.width,
          }}
        >
          <div className="searchable-select-search">
            <input
              ref={inputRef}
              type="search"
              className="form-input"
              placeholder={searchPlaceholder}
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              onClick={(e) => e.stopPropagation()}
            />
            <button
              type="button"
              className="btn btn-sm btn-primary"
              onClick={(e) => {
                e.stopPropagation();
                inputRef.current?.focus();
              }}
            >
              {t('search')}
            </button>
          </div>
          <div
            className="searchable-select-list"
            style={menuStyle.maxListHeight ? { maxHeight: menuStyle.maxListHeight } : undefined}
          >
            {allowEmpty && (
              <button
                type="button"
                className={`searchable-select-option ${!normalizedValue ? 'is-selected' : ''}`}
                onClick={() => {
                  onChange('');
                  setOpen(false);
                }}
              >
                {placeholder}
              </button>
            )}
            {filteredOptions.length === 0 ? (
              <div className="searchable-select-empty">{t('noData')}</div>
            ) : (
              filteredOptions.map((opt) => (
                <button
                  key={opt.value}
                  type="button"
                  role="option"
                  aria-selected={opt.value === normalizedValue}
                  className={`searchable-select-option ${opt.value === normalizedValue ? 'is-selected' : ''}`}
                  onClick={() => {
                    onChange(opt.value);
                    setOpen(false);
                  }}
                >
                  {opt.label}
                </button>
              ))
            )}
          </div>
        </div>
      )}
    </div>
  );
}
