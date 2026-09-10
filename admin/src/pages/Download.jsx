import { useLanguage } from '../i18n/LanguageContext';
import BrandLogo from '../components/BrandLogo';

const APK_PATH = '/parilo.apk';

export default function Download() {
  const { locale, setLocale, t } = useLanguage();
  const steps = [
    t.download.step1,
    t.download.step2,
    t.download.step3,
    t.download.step4,
    t.download.step5,
    t.download.step6,
  ];

  return (
    <div className="login-page">
      <div className="login-card card download-card">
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
        <h1>{t.download.title}</h1>
        <p className="muted">{t.download.subtitle}</p>
        <ol className="download-steps">
          {steps.map((step) => (
            <li key={step}>{step}</li>
          ))}
        </ol>
        <a className="btn-primary download-btn" href={APK_PATH} download="Parilo.apk">
          {t.download.button}
        </a>
      </div>
    </div>
  );
}
