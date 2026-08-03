import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../api';
import { useLanguage } from '../i18n/LanguageContext';
import BrandLogo from '../components/BrandLogo';

export default function Login() {
  const { locale, setLocale, t } = useLanguage();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  async function handleSubmit(e) {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      await api.login(email, password);
      navigate('/');
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="login-page">
      <form className="login-card card" onSubmit={handleSubmit}>
        <BrandLogo className="brand-center" size="lg" />
        <div className="login-lang-switch">
          <button
            type="button"
            className={`lang-btn${locale === 'en' ? ' active' : ''}`}
            onClick={() => setLocale('en')}
          >
            EN
          </button>
          <button
            type="button"
            className={`lang-btn${locale === 'hr' ? ' active' : ''}`}
            onClick={() => setLocale('hr')}
          >
            HR
          </button>
        </div>
        <h1>{t.login.title}</h1>
        <p className="muted">{t.login.subtitle}</p>
        <label>
          {t.login.email}
          <input
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="admin@yourcompany.com"
            required
          />
        </label>
        <label>
          {t.login.password}
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="Password"
            required
          />
        </label>
        {error && <p className="error">{error}</p>}
        <button type="submit" className="btn-primary" disabled={loading}>
          {loading ? t.login.signingIn : t.login.signIn}
        </button>
      </form>
    </div>
  );
}
