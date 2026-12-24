import { createContext, useContext } from 'react';

export const RouterContext = createContext({
  pathname: '/',
  params: {},
  navigate: () => {},
});

export function useNavigate() {
  return useContext(RouterContext).navigate;
}

export function useLocation() {
  const { pathname } = useContext(RouterContext);
  return { pathname };
}

export function useParams() {
  return useContext(RouterContext).params;
}

export function matchPath(pattern, pathname) {
  if (pattern === '*') return {};
  const cleanPath = String(pathname || '/').split(/[?#]/)[0];
  const patParts = pattern.split('/').filter(Boolean);
  const pathParts = cleanPath.split('/').filter(Boolean);
  if (patParts.length !== pathParts.length) return null;
  const params = {};
  for (let i = 0; i < patParts.length; i += 1) {
    const p = patParts[i];
    if (p.startsWith(':')) {
      params[p.slice(1)] = decodeURIComponent(pathParts[i]);
    } else if (p !== pathParts[i]) {
      return null;
    }
  }
  return params;
}
