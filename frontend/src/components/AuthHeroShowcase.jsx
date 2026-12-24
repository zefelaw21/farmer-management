import { useEffect, useState } from 'react';
import { useLanguage } from '../hooks/useApp';
import farmerImg from '../assets/hero/farmer-hero.jpg';
import livestockImg from '../assets/hero/livestock-hero.jpg';
import landImg from '../assets/hero/land-hero.jpg';
import beekeepingImg from '../assets/hero/beekeeping-hero.jpg';
import financeImg from '../assets/hero/finance-hero.jpg';

const DOMAIN_SLIDES = [
  {
    id: 'farmers',
    image: farmerImg,
    alt: 'Ethiopian farmer inspecting coffee harvest in highland kebele farm',
  },
  {
    id: 'livestock',
    image: livestockImg,
    alt: 'Ethiopian livestock herd grazing across green highland pastures',
  },
  {
    id: 'land',
    image: landImg,
    alt: 'Ethiopian farmer ploughing green agricultural farmland with oxen',
  },
  {
    id: 'beekeeping',
    image: beekeepingImg,
    alt: 'Traditional and modern beehives under highland acacia trees in Ethiopia',
  },
  {
    id: 'loans',
    image: financeImg,
    alt: 'Ethiopian agricultural bank officer and farmer reviewing financing on a tablet',
  },
];

export function AuthHeroShowcase() {
  const { t } = useLanguage();
  const [activeIndex, setActiveIndex] = useState(0);
  const [paused, setPaused] = useState(false);
  const [pointer, setPointer] = useState({ x: 0, y: 0 });

  useEffect(() => {
    if (paused) return undefined;
    const timer = window.setInterval(() => {
      setActiveIndex((prev) => (prev + 1) % DOMAIN_SLIDES.length);
    }, 4500);
    return () => window.clearInterval(timer);
  }, [paused]);

  const active = DOMAIN_SLIDES[activeIndex];

  const handlePrev = () => {
    setActiveIndex((prev) => (prev - 1 + DOMAIN_SLIDES.length) % DOMAIN_SLIDES.length);
  };

  const handleNext = () => {
    setActiveIndex((prev) => (prev + 1) % DOMAIN_SLIDES.length);
  };

  const handleMouseMove = (e) => {
    const rect = e.currentTarget.getBoundingClientRect();
    const nx = ((e.clientX - rect.left) / rect.width - 0.5) * 2;
    const ny = ((e.clientY - rect.top) / rect.height - 0.5) * 2;
    setPointer({ x: nx, y: ny });
  };

  const resetPointer = () => {
    setPointer({ x: 0, y: 0 });
    setPaused(false);
  };

  return (
    <div
      className="auth-hero"
      onMouseMove={handleMouseMove}
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={resetPointer}
    >
      <div
        className="hero-orb hero-orb-one"
        style={{ transform: `translate3d(${pointer.x * -18}px, ${pointer.y * -14}px, 0)` }}
      />
      <div
        className="hero-orb hero-orb-two"
        style={{ transform: `translate3d(${pointer.x * 22}px, ${pointer.y * 18}px, 0)` }}
      />

      <div className="hero-top hero-top-compact">
        <div className="brand-mark hero-brand-pulse" style={{ width: 42, height: 42, fontSize: 16 }}>
          AF
        </div>
        <div style={{ minWidth: 0 }}>
          <h1 className="hero-heading-compact">{t('appName')}</h1>
          <p className="hero-sub-compact">{t('loginSubtitle')}</p>
        </div>
      </div>

      <div
        className="hero-scene-card"
        style={{
          transform: `perspective(1000px) rotateX(${(pointer.y * -1.4).toFixed(2)}deg) rotateY(${(pointer.x * 1.8).toFixed(2)}deg)`,
        }}
      >
        <div className="hero-photo-stage">
          {DOMAIN_SLIDES.map((slide, idx) => (
            <img
              key={slide.id}
              src={slide.image}
              alt={slide.alt}
              className={`hero-stage-img ${idx === activeIndex ? 'is-active' : ''}`}
            />
          ))}

          <button
            type="button"
            className="hero-nav-btn hero-nav-prev"
            aria-label="Previous slide"
            onClick={handlePrev}
          >
            &lt;
          </button>

          <button
            type="button"
            className="hero-nav-btn hero-nav-next"
            aria-label="Next slide"
            onClick={handleNext}
          >
            &gt;
          </button>

          <div className="hero-progress-track">
            <div
              key={`${active.id}-${paused ? 'paused' : 'run'}`}
              className={`hero-progress-bar ${paused ? 'is-paused' : ''}`}
            />
          </div>
        </div>
      </div>
    </div>
  );
}
