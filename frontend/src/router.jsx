import { Children, isValidElement, useCallback, useEffect, useMemo, useState } from 'react';
import { RouterContext, matchPath } from './routerUtils';
import { useLocation, useNavigate } from './routerUtils';

export function BrowserRouter({ children }) {
  const [pathname, setPathname] = useState(() => window.location.pathname || '/');

  useEffect(() => {
    const onPopState = () => setPathname(window.location.pathname || '/');
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  const navigate = useCallback((to, { replace = false } = {}) => {
    const current = `${window.location.pathname}${window.location.search}`;
    if (to === current) return;
    if (replace) {
      window.history.replaceState({}, '', to);
    } else {
      window.history.pushState({}, '', to);
    }
    setPathname(String(to || '/').split(/[?#]/)[0] || '/');
  }, []);

  const value = useMemo(() => ({ pathname, params: {}, navigate }), [pathname, navigate]);
  return <RouterContext.Provider value={value}>{children}</RouterContext.Provider>;
}

export function Routes({ children }) {
  const { pathname, navigate } = useContextOrDefault();
  const routeList = Children.toArray(children).filter(isValidElement);

  let matchedElement = null;
  let matchedParams = null;
  for (const route of routeList) {
    const path = route.props.path || '/';
    const matched = matchPath(path, pathname);
    if (matched) {
      matchedElement = route.props.element;
      matchedParams = matched;
      break;
    }
  }

  const contextValue = useMemo(
    () => (matchedParams ? { pathname, params: matchedParams, navigate } : null),
    [pathname, matchedParams, navigate],
  );

  if (!matchedElement || !contextValue) {
    return null;
  }

  return (
    <RouterContext.Provider value={contextValue}>
      {matchedElement}
    </RouterContext.Provider>
  );
}

function useContextOrDefault() {
  const loc = useLocation();
  const nav = useNavigate();
  return { pathname: loc.pathname, navigate: nav };
}

export function Route() {
  return null;
}

export function Navigate({ to, replace = false }) {
  const navigate = useNavigate();
  useEffect(() => {
    navigate(to, { replace });
  }, [navigate, to, replace]);
  return null;
}

export function Link({ to, className, children, onClick, ...rest }) {
  const navigate = useNavigate();
  const handleClick = (e) => {
    if (onClick) onClick(e);
    if (!e.defaultPrevented && !e.metaKey && !e.ctrlKey && !e.shiftKey && !e.altKey) {
      e.preventDefault();
      navigate(to);
    }
  };
  return (
    <a href={to} className={className} onClick={handleClick} {...rest}>
      {children}
    </a>
  );
}
