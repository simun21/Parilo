export default function BrandLogo({ size = 'md', showText = true, className = '' }) {
  return (
    <div className={`brand-logo brand-logo--${size} ${className}`.trim()}>
      <img src="/parilo-logo.png" alt="Parilo" className="brand-logo-img" />
      {showText && (
        <div className="brand-logo-text">
          <strong>Parilo</strong>
          <small>Admin Panel</small>
        </div>
      )}
    </div>
  );
}
