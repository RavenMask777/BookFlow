import { useEffect, useState } from 'react';
import { CapabilitiesSection } from './components/CapabilitiesSection';
import { Footer } from './components/Footer';
import { HeroSection } from './components/HeroSection';
import { ScreenshotGallery } from './components/ScreenshotGallery';
import { TopNav } from './components/TopNav';
import { UpgradeAndReleaseSection } from './components/UpgradeAndReleaseSection';

export default function App() {
  const [isDark, setIsDark] = useState<boolean>(() => {
    if (typeof document === 'undefined') return true;
    return document.documentElement.classList.contains('dark');
  });

  useEffect(() => {
    document.documentElement.classList.toggle('dark', isDark);
    try {
      localStorage.setItem('bf-theme', isDark ? 'dark' : 'light');
    } catch {
      // ignore storage errors in restricted contexts
    }
  }, [isDark]);

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-[#0B0C10] text-slate-900 dark:text-slate-100">
      <TopNav />
      <main>
        <HeroSection isDark={isDark} onToggleTheme={() => setIsDark((prev) => !prev)} />
        <ScreenshotGallery />
        <CapabilitiesSection />
        <UpgradeAndReleaseSection />
      </main>
      <Footer />
    </div>
  );
}
