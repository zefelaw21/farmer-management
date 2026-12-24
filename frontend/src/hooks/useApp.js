import { useContext } from 'react';
import { AuthContext, LanguageContext, OfflineContext, ToastContext } from '../context/contextObjects';

export function useLanguage() {
  return useContext(LanguageContext);
}

export function useToast() {
  return useContext(ToastContext);
}

export function useAuth() {
  return useContext(AuthContext);
}

export function useOffline() {
  return useContext(OfflineContext);
}
