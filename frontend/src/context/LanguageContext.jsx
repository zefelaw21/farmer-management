import { useCallback, useMemo, useState } from 'react';
import { LanguageContext } from './contextObjects';
import { translations } from '../i18n/translations';

const LANG_KEY = 'agrifin_lang';

export function LanguageProvider({ children }) {
  const [lang, setLangState] = useState(() => {
    const saved = localStorage.getItem(LANG_KEY);
    return saved === 'am' ? 'am' : 'en';
  });

  const setLang = useCallback((nextLang) => {
    const valid = nextLang === 'am' ? 'am' : 'en';
    localStorage.setItem(LANG_KEY, valid);
    setLangState(valid);
  }, []);

  const toggleLang = useCallback(() => {
    setLang(lang === 'en' ? 'am' : 'en');
  }, [lang, setLang]);

  const t = useCallback((key) => {
    return translations[lang]?.[key] ?? translations.en[key] ?? key;
  }, [lang]);

  const value = useMemo(() => ({ lang, setLang, toggleLang, t }), [lang, setLang, toggleLang, t]);

  return <LanguageContext.Provider value={value}>{children}</LanguageContext.Provider>;
}
