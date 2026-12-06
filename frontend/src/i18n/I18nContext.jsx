/* eslint-disable react-refresh/only-export-components */
import React, { createContext, useContext, useMemo, useState } from "react";

const STORAGE_KEY = "devotedtex.locale";
const I18nContext = createContext(null);

const messages = {
  zh: {
    "app.subtitle": "海外潜客开发", "common.language": "语言",
    "nav.prospects": "潜客开发",
  },
  en: {
    "app.subtitle": "Overseas prospecting", "common.language": "Language",
    "nav.prospects": "Prospecting",
  },
};
export function I18nProvider({ children }) {
  const [locale, setLocaleState] = useState(() => localStorage.getItem(STORAGE_KEY) === "en" ? "en" : "zh");
  const setLocale = (value) => { const next = value === "en" ? "en" : "zh"; localStorage.setItem(STORAGE_KEY, next); setLocaleState(next); };
  const value = useMemo(() => ({ locale, setLocale, t: (key, vars) => {
    let value = messages[locale]?.[key] || messages.zh[key] || key;
    if (vars) Object.entries(vars).forEach(([name, replacement]) => { value = value.replaceAll(`{${name}}`, String(replacement)); });
    return value;
  } }), [locale]);
  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}

export function useI18n() { const value = useContext(I18nContext); if (!value) throw new Error("I18nProvider is missing"); return value; }

