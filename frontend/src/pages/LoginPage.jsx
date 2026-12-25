import { useState } from 'react';
import { Link, Navigate } from '../router';
import { useNavigate } from '../routerUtils';
import { useAuth, useLanguage, useToast } from '../hooks/useApp';
import { AuthHeroShowcase } from '../components/AuthHeroShowcase';
import { ErrorAlert, FormField } from '../components/CommonUi';
import { EyeIcon, EyeOffIcon } from '../components/Icons';

export function LoginPage() {
  const { isAuthenticated, login } = useAuth();
  const { lang, toggleLang, t } = useLanguage();
  const toast = useToast();
  const navigate = useNavigate();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  if (isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(username.trim(), password);
      toast.success(`Welcome back, ${username.trim()}`);
      navigate('/', { replace: true });
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="auth-wrapper">
      <AuthHeroShowcase />

      <div className="auth-panel">
        <div className="auth-card">
          <div className="auth-card-header">
            <div className="auth-mobile-brand" aria-hidden="true">
              <div className="brand-mark auth-mobile-brand-mark">AF</div>
            </div>
            <div className="auth-card-title-group">
              <h2 className="auth-card-title">{t('loginTitle')}</h2>
              <p className="auth-card-subtitle">{t('appName')}</p>
            </div>
            <button type="button" className="pill-btn auth-lang-btn" onClick={toggleLang}>
              {lang === 'en' ? '🇪🇹 አማርኛ' : '🇬🇧 EN'}
            </button>
          </div>

          <ErrorAlert error={error} onDismiss={() => setError(null)} />

          <form onSubmit={handleSubmit} style={{ display: 'grid', gap: 14 }}>
            <FormField label={t('username')} error={error?.validationErrors?.username}>
              <input
                className="form-input"
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
                autoComplete="username"
              />
            </FormField>

            <FormField label={t('password')} error={error?.validationErrors?.password}>
              <div className="password-input-wrap">
                <input
                  className="form-input"
                  type={showPassword ? 'text' : 'password'}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                  autoComplete="current-password"
                />
                <button
                  type="button"
                  className="password-toggle-btn"
                  onClick={() => setShowPassword((prev) => !prev)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  title={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOffIcon size={17} /> : <EyeIcon size={17} />}
                </button>
              </div>
            </FormField>

            <button type="submit" className="btn btn-primary" disabled={submitting} style={{ marginTop: 6 }}>
              {submitting ? t('signingIn') : t('signIn')}
            </button>
          </form>

          <div style={{ marginTop: 20, paddingTop: 16, borderTop: '1px solid var(--border-color)', textAlign: 'center' }}>
            <Link to="/farmer-view" style={{ color: 'var(--brand-600)', fontWeight: 600, fontSize: 13.5 }}>
              {t('farmerPortalLink')} →
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
