(function () {
  const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v));
  const prog = (t, s, d) => clamp((t - s) / Math.max(0.001, d), 0, 1);
  const easeOutCubic = x => 1 - Math.pow(1 - x, 3);
  const easeInOutCubic = x => x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2;
  const easeOutBack = x => {
    const c1 = 1.70158, c3 = c1 + 1;
    return 1 + c3 * Math.pow(x - 1, 3) + c1 * Math.pow(x - 1, 2);
  };
  const lerp = (a, b, p) => a + (b - a) * clamp(p);
  const esc = s => String(s || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  const toFaNum = v => String(v).replace(/\d/g, d => '۰۱۲۳۴۵۶۷۸۹'[+d]);
  const toEnDigits = v => String(v).replace(/[۰-۹]/g, d => '۰۱۲۳۴۵۶۷۸۹'.indexOf(d));

  const STYLE_ACCENTS = {
    MINIMAL_BLUEPRINT: '#2563EB',
    PRODUCT_SAAS: '#FBBF24',
    CREAM_GRID_EDU: '#EAB308',
    PAPER_COLLAGE: '#DC2626',
    MINT_MINIMAL_TALKING: '#10B981',
    NIGHT_TO_DAWN: '#F59E0B',
    ROOM_MASCOT_QA: '#8B5CF6',
    VINTAGE_EDITORIAL: '#EA580C'
  };

  const STYLE_ORDER = [
    'MINIMAL_BLUEPRINT',
    'PRODUCT_SAAS',
    'CREAM_GRID_EDU',
    'PAPER_COLLAGE',
    'MINT_MINIMAL_TALKING',
    'NIGHT_TO_DAWN',
    'ROOM_MASCOT_QA',
    'VINTAGE_EDITORIAL'
  ];

  const ICONS = {
    check: (c = '#FFFFFF', sz = 26) => `<svg width="${sz}" height="${sz}" viewBox="0 0 24 24" fill="none"><path d="M5 13l4 4L19 7" stroke="${c}" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
    play: (c = '#0F172A', sz = 32) => `<svg width="${sz}" height="${sz}" viewBox="0 0 24 24" fill="none"><path d="M5 3.5v17l14.5-8.5L5 3.5z" fill="${c}"/></svg>`,
    bolt: (c = '#F59E0B', sz = 30) => `<svg width="${sz}" height="${sz}" viewBox="0 0 24 24" fill="none"><path d="M13 2L4 14h7l-1 8 9-12h-7l1-8z" fill="${c}"/></svg>`
  };

  let _gid = 0;
  const nextGid = p => `${p}_${++_gid}`;

  // ==================== 28 MULTI-COLOR SVG BRAND & TOPIC VISUALS ====================
  const TOPIC_VISUALS = [
    {
      id: 'antigravity', keys: ['آنتی‌گرویتی', 'آنتی گراویتی', 'antigravity'],
      bg: '#DBEAFE', color: '#1D4ED8', label: 'Antigravity',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><path d="M32 9L54 49H40L32 32L24 49H10L32 9Z" fill="#2563EB"/><circle cx="32" cy="48" r="6" fill="#0F172A"/></svg>`
    },
    {
      id: 'gemini', keys: ['جمینای', 'gemini', 'هلیوم', 'helium'],
      bg: '#EDE9FE', color: '#6D28D9', label: 'Gemini',
      svg: sz => { const id = nextGid('gm'); return `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><defs><linearGradient id="${id}" x1="0" y1="0" x2="64" y2="64" gradientUnits="userSpaceOnUse"><stop offset="0%" stop-color="#38BDF8"/><stop offset="50%" stop-color="#6366F1"/><stop offset="100%" stop-color="#EC4899"/></linearGradient></defs><path d="M32 6C34 22 42 30 58 32C42 34 34 42 32 58C30 42 22 34 6 32C22 30 30 22 32 6Z" fill="url(#${id})"/></svg>`; }
    },
    {
      id: 'claude', keys: ['کلاد', 'claude'],
      bg: '#FFEDD5', color: '#C2410C', label: 'Claude',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><path d="M32 6v52M6 32h52M13.6 13.6l36.8 36.8M50.4 13.6L13.6 50.4" stroke="#EA580C" stroke-width="5.5" stroke-linecap="round"/><circle cx="32" cy="32" r="9" fill="#FFEDD5"/></svg>`
    },
    {
      id: 'google', keys: ['گوگل', 'google'],
      bg: '#FFFFFF', color: '#4285F4', label: 'Google',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><path d="M56 32.8c0-1.9-.2-3.7-.5-5.4H32v10.3h13.5c-.6 3.1-2.4 5.8-5.1 7.5v6.2h8.2c4.8-4.4 7.4-10.9 7.4-18.6z" fill="#4285F4"/><path d="M32 57c6.8 0 12.6-2.2 16.8-6.1l-8.2-6.2c-2.3 1.5-5.2 2.4-8.6 2.4-6.6 0-12.2-4.4-14.2-10.4H9.3v6.5C13.5 51.5 22.1 57 32 57z" fill="#34A853"/><path d="M17.8 36.7c-.5-1.5-.8-3.1-.8-4.7s.3-3.2.8-4.7v-6.5H9.3C7.6 24.2 6.6 28 6.6 32s1 7.8 2.7 11.2l8.5-6.5z" fill="#FBBC05"/><path d="M32 16.9c3.7 0 7.1 1.3 9.7 3.8l7.3-7.3C44.5 9.2 38.8 7 32 7 22.1 7 13.5 12.5 9.3 20.8l8.5 6.5c2-6 7.6-10.4 14.2-10.4z" fill="#EA4335"/></svg>`
    },
    {
      id: 'android', keys: ['اندروید', 'android'],
      bg: '#DCFCE7', color: '#15803D', label: 'Android',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><path d="M19 20L14 12M45 20L50 12" stroke="#16A34A" stroke-width="4" stroke-linecap="round"/><path d="M14 40C14 27 22 19 32 19C42 19 50 27 50 40V46C50 48.2 48.2 50 46 50H18C15.8 50 14 48.2 14 46V40Z" fill="#22C55E"/><circle cx="24" cy="34" r="3.2" fill="#FFFFFF"/><circle cx="40" cy="34" r="3.2" fill="#FFFFFF"/><path d="M14 41H50" stroke="#15803D" stroke-width="2.5"/></svg>`
    },
    {
      id: 'github', keys: ['گیت‌هاب', 'گیت هاب', 'github', 'گیت'],
      bg: '#E2E8F0', color: '#0F172A', label: 'GitHub',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><circle cx="32" cy="32" r="26" fill="#0F172A"/><path d="M25 50c-6 1.5-6-3-8.5-3.5M39 50v-6c0-2-.7-3.4-1.5-4.1 5-.6 10.2-2.5 10.2-11.2 0-2.5-.9-4.5-2.3-6.1.2-.6 1-2.9-.2-6 0 0-1.9-.6-6.2 2.3a21.4 21.4 0 0 0-11.2 0c-4.3-2.9-6.2-2.3-6.2-2.3-1.2 3.1-.4 5.4-.2 6-1.4 1.6-2.3 3.6-2.3 6.1 0 8.7 5.2 10.6 10.2 11.2-.6.6-1.2 1.6-1.4 3.1-.1.5-.1 1-.1 1.6v5.4" stroke="#FFFFFF" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/></svg>`
    },
    {
      id: 'instagram', keys: ['اینستاگرام', 'اینستا', 'ریلز', 'instagram', 'reels'],
      bg: '#FCE7F3', color: '#DB2777', label: 'Instagram',
      svg: sz => { const id = nextGid('ig'); return `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><defs><linearGradient id="${id}" x1="8" y1="56" x2="56" y2="8" gradientUnits="userSpaceOnUse"><stop offset="0%" stop-color="#F59E0B"/><stop offset="48%" stop-color="#EC4899"/><stop offset="100%" stop-color="#7C3AED"/></linearGradient></defs><rect x="8" y="8" width="48" height="48" rx="14" fill="url(#${id})"/><rect x="17" y="17" width="30" height="30" rx="9" stroke="#FFFFFF" stroke-width="4"/><circle cx="32" cy="32" r="7.5" stroke="#FFFFFF" stroke-width="4"/><circle cx="42" cy="22" r="2.8" fill="#FFFFFF"/></svg>`; }
    },
    {
      id: 'telegram', keys: ['تلگرام', 'telegram', 'کانال'],
      bg: '#E0F2FE', color: '#0284C7', label: 'Telegram',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><circle cx="32" cy="32" r="26" fill="#0EA5E9"/><path d="M46 19L16 31.5L26.5 35.5L40 24.5L30.5 37.5L39.5 44.5L46 19Z" fill="#FFFFFF"/></svg>`
    },
    {
      id: 'youtube', keys: ['یوتیوب', 'youtube', 'شورتس'],
      bg: '#FEE2E2', color: '#DC2626', label: 'YouTube',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><rect x="6" y="14" width="52" height="36" rx="11" fill="#EF4444"/><path d="M27 23L43 32L27 41V23Z" fill="#FFFFFF"/></svg>`
    },
    {
      id: 'whatsapp', keys: ['واتساپ', 'whatsapp'],
      bg: '#DCFCE7', color: '#16A34A', label: 'WhatsApp',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><circle cx="32" cy="32" r="25" fill="#22C55E"/><path d="M22 44l2.5-8A16 16 0 1 1 32 48c-2.6 0-5-.6-7.2-1.7L22 44z" stroke="#FFFFFF" stroke-width="3.5" fill="none"/><path d="M27 27c1 5 6 10 11 11l3-3 4 2c-1 4-4 5-8 4-7-2-13-8-15-15-1-4 1-7 4-8l2 4-1 5z" fill="#FFFFFF"/></svg>`
    },
    {
      id: 'openai', keys: ['چت‌جی‌پی‌تی', 'openai', 'chatgpt', 'gpt'],
      bg: '#CCFBF1', color: '#0F766E', label: 'ChatGPT',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><circle cx="32" cy="32" r="25" fill="#0F766E"/><path d="M32 14L47 23V41L32 50L17 41V23L32 14Z" stroke="#FFFFFF" stroke-width="3.5" stroke-linejoin="round"/><circle cx="32" cy="32" r="7" fill="#5EEAD4"/></svg>`
    },
    {
      id: 'python', keys: ['پایتون', 'python'],
      bg: '#DBEAFE', color: '#1D4ED8', label: 'Python',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><path d="M32 10c-11 0-10 4.8-10 4.8l.1 5h10.2v1.6H18.1S11 20.6 11 32s6.2 10.6 6.2 10.6h3.7v-5.1s-.2-6.2 6.1-6.2h10.5s5.9.1 5.9-5.7V16S44.3 10 32 10z" fill="#2563EB"/><path d="M32 54c11 0 10-4.8 10-4.8l-.1-5H31.7v-1.6h14.2S53 43.4 53 32s-6.2-10.6-6.2-10.6h-3.7v5.1s.2 6.2-6.1 6.2H26.5s-5.9-.1-5.9 5.7V48S19.7 54 32 54z" fill="#FACC15"/></svg>`
    },
    {
      id: 'kotlin', keys: ['کوتلین', 'kotlin'],
      bg: '#F3E8FF', color: '#7E22CE', label: 'Kotlin',
      svg: sz => { const id = nextGid('kt'); return `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><defs><linearGradient id="${id}" x1="10" y1="54" x2="54" y2="10" gradientUnits="userSpaceOnUse"><stop offset="0%" stop-color="#7F52FF"/><stop offset="55%" stop-color="#C711E1"/><stop offset="100%" stop-color="#FF8900"/></linearGradient></defs><path d="M12 12H52L32 32L52 52H12V12Z" fill="url(#${id})"/></svg>`; }
    },
    {
      id: 'docker', keys: ['داکر', 'docker', 'کانتینر'],
      bg: '#DBEAFE', color: '#0369A1', label: 'Docker',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><rect x="14" y="28" width="9" height="8" rx="1.5" fill="#0284C7"/><rect x="25" y="28" width="9" height="8" rx="1.5" fill="#0284C7"/><rect x="36" y="28" width="9" height="8" rx="1.5" fill="#0284C7"/><rect x="25" y="18" width="9" height="8" rx="1.5" fill="#38BDF8"/><path d="M9 39h44c-1 11-9 16-22 16-14 0-21-5-22-16z" fill="#0369A1"/></svg>`
    },
    {
      id: 'apple', keys: ['آیفون', 'اپل', 'iphone', 'apple', 'ios'],
      bg: '#E2E8F0', color: '#0F172A', label: 'Apple',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><path d="M40 16c2.6-3 4.3-7 3.8-11-3.7.2-8.2 2.4-10.7 5.5-2.3 2.7-4.4 6.9-3.8 10.9 4.1.3 8.2-2 10.7-5.4z" fill="#0F172A"/><path d="M47 34c0-6.5 5.3-9.7 5.5-9.8-3-4.4-7.7-5-9.3-5.1-3.9-.4-7.8 2.3-9.8 2.3s-5.1-2.3-8.4-2.2c-4.3.1-8.3 2.5-10.5 6.4-4.5 7.9-1.2 19.6 3.2 26 2.1 3.1 4.7 6.5 8 6.4 3.2-.1 4.4-2.1 8.3-2.1s5 2.1 8.4 2c3.5-.1 5.7-3.1 7.8-6.2 2.5-3.6 3.5-7.1 3.5-7.3-.1-.1-6.7-2.6-6.7-10.4z" fill="#0F172A"/></svg>`
    },
    {
      id: 'xiaomi', keys: ['شیائومی', 'xiaomi', 'ردمی', 'پد'],
      bg: '#FFEDD5', color: '#EA580C', label: 'Xiaomi',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><rect x="8" y="8" width="48" height="48" rx="14" fill="#F97316"/><path d="M18 44V22h14c4.4 0 7 2.8 7 7.2V44h-6V30c0-1.6-.9-2.5-2.6-2.5H24V44h-6zm19-10h5v10h-5V34zm8-12h5v22h-5V22z" fill="#FFFFFF"/></svg>`
    },
    {
      id: 'cloud', keys: ['ابری', 'سرور', 'کلاد', 'cloud', 'server', 'هاست'],
      bg: '#D1FAE5', color: '#047857', label: 'Cloud',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><path d="M18 47h29a11 11 0 0 0 1.4-21.9A15 15 0 0 0 19 20a11 11 0 0 0-1 27z" fill="#10B981"/><path d="M24 38h16M28 31l4-4 4 4" stroke="#FFFFFF" stroke-width="3.6" stroke-linecap="round" stroke-linejoin="round"/></svg>`
    },
    {
      id: 'code', keys: ['کد', 'کدنویسی', 'برنامه‌نویسی', 'برنامه نویسی', 'ترمینال', 'دیف', 'فایل', 'code', 'api'],
      bg: '#DBEAFE', color: '#1D4ED8', label: 'Code',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><rect x="8" y="10" width="48" height="44" rx="12" fill="#0F172A"/><path d="M25 23L16 32l9 9M39 23l9 9-9 9M35 20l-6 24" stroke="#38BDF8" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/></svg>`
    },
    {
      id: 'ai', keys: ['هوش مصنوعی', 'ایجنت', 'ربات', 'agent', 'ai'],
      bg: '#E0E7FF', color: '#4338CA', label: 'AI',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><rect x="14" y="18" width="36" height="30" rx="12" fill="#4F46E5"/><circle cx="25" cy="33" r="4.5" fill="#FDE047"/><circle cx="39" cy="33" r="4.5" fill="#FDE047"/><path d="M32 10v8M26 42h12" stroke="#4F46E5" stroke-width="4" stroke-linecap="round"/><circle cx="32" cy="9" r="3.5" fill="#38BDF8"/></svg>`
    },
    {
      id: 'device', keys: ['تبلت', 'گوشی', 'موبایل', 'اپلیکیشن', 'mobile', 'tablet', 'app'],
      bg: '#DBEAFE', color: '#1E3A8A', label: 'App',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><rect x="14" y="7" width="36" height="50" rx="8" fill="#0F172A" stroke="#2563EB" stroke-width="3"/><rect x="19" y="13" width="26" height="34" rx="4" fill="#38BDF8" opacity="0.24"/><circle cx="32" cy="51.5" r="2.5" fill="#F8FAFC"/></svg>`
    },
    {
      id: 'security', keys: ['امنیت', 'رمز', 'قفل', 'حفاظت', 'تأیید', 'تایید', 'security'],
      bg: '#DCFCE7', color: '#15803D', label: 'Safe',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><path d="M32 7L51 15v16c0 12.5-8.2 21.5-19 26-10.8-4.5-19-13.5-19-26V15L32 7z" fill="#10B981"/><path d="M23 32l6 6 12-13" stroke="#FFFFFF" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round"/></svg>`
    },
    {
      id: 'speed', keys: ['سرعت', 'سریع', 'فوری', 'لحظه', 'ثانیه', 'speed', 'fast'],
      bg: '#FEF3C7', color: '#B45309', label: 'Fast',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><path d="M35 6L12 36h18l-4 22 26-30H34L35 6z" fill="#F59E0B" stroke="#B45309" stroke-width="2.5" stroke-linejoin="round"/></svg>`
    },
    {
      id: 'audio', keys: ['صدا', 'صوت', 'گوینده', 'نریشن', 'میکروفون', 'دوبله', 'tts', 'audio', 'voice'],
      bg: '#FFE4E6', color: '#BE123C', label: 'Audio',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><rect x="24" y="10" width="16" height="28" rx="8" fill="#E11D48"/><path d="M16 32a16 16 0 0 0 32 0M32 48v8M23 56h18" stroke="#0F172A" stroke-width="4" stroke-linecap="round"/></svg>`
    },
    {
      id: 'video', keys: ['ویدیو', 'موشن', 'ادیت', 'تدوین', 'سکانس', 'کلیپ', 'video', 'motion', 'mp4'],
      bg: '#E0E7FF', color: '#3730A3', label: 'Motion',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><rect x="8" y="14" width="48" height="36" rx="10" fill="#4338CA"/><path d="M27 23l15 9-15 9V23z" fill="#FBBF24"/></svg>`
    },
    {
      id: 'growth', keys: ['رشد', 'آمار', 'فروش', 'تحلیل', 'نمودار', 'نتیجه', 'growth', 'chart'],
      bg: '#D1FAE5', color: '#047857', label: 'Growth',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><rect x="10" y="36" width="10" height="18" rx="3" fill="#38BDF8"/><rect x="27" y="25" width="10" height="29" rx="3" fill="#10B981"/><rect x="44" y="12" width="10" height="42" rx="3" fill="#F59E0B"/><path d="M12 29L29 18L47 9" stroke="#0F172A" stroke-width="3.5" stroke-linecap="round"/></svg>`
    },
    {
      id: 'money', keys: ['پول', 'درآمد', 'هزینه', 'ریال', 'تومان', 'دلار', 'قیمت', 'رایگان', 'money'],
      bg: '#FEF3C7', color: '#B45309', label: 'Finance',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><circle cx="32" cy="32" r="24" fill="#F59E0B" stroke="#B45309" stroke-width="3"/><path d="M32 20v24M25 27c0-3 3.5-5 7-5s7 2 7 5-3.5 4.5-7 5-7 2.5-7 5 3.5 5 7 5 7-2 7-5" stroke="#0F172A" stroke-width="3.5" stroke-linecap="round"/></svg>`
    },
    {
      id: 'time', keys: ['شب', 'صبح', 'ساعت', 'زمان', 'خواب', 'دقیقه', 'time'],
      bg: '#E0F2FE', color: '#0369A1', label: 'Time',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><circle cx="32" cy="32" r="24" fill="#0F172A" stroke="#FBBF24" stroke-width="4"/><path d="M32 18v15l10 7" stroke="#FBBF24" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round"/></svg>`
    },
    {
      id: 'database', keys: ['دیتابیس', 'ذخیره', 'بکاپ', 'داده', 'database'],
      bg: '#EDE9FE', color: '#6D28D9', label: 'Data',
      svg: sz => `<svg width="${sz}" height="${sz}" viewBox="0 0 64 64" fill="none"><ellipse cx="32" cy="18" rx="20" ry="8" fill="#8B5CF6"/><path d="M12 18v28c0 4.4 9 8 20 8s20-3.6 20-8V18" fill="#7C3AED"/><ellipse cx="32" cy="18" rx="20" ry="8" fill="#A78BFA"/></svg>`
    }
  ];

  function resolveTopicVisual(text) {
    const low = String(text || '').toLowerCase();
    for (const v of TOPIC_VISUALS) {
      if (v.keys.some(k => low.includes(k))) return v;
    }
    return null;
  }

  function matchCardVisual(text, fallbackIdx) {
    const hit = resolveTopicVisual(text);
    if (hit) return hit;
    const defaults = ['ai', 'speed', 'video', 'growth', 'device', 'security'];
    return TOPIC_VISUALS.find(v => v.id === defaults[fallbackIdx % defaults.length]) || TOPIC_VISUALS[0];
  }

  function resolveSceneVisual(scene) {
    const combined = [scene.headline, scene.subheadline, scene.narration, ...(scene.cards || []).map(c => `${c.title || ''} ${c.subtitle || ''}`)].join(' ');
    return resolveTopicVisual(combined) || TOPIC_VISUALS.find(v => v.id === 'ai');
  }

  function isCodingTopic(scene) {
    const txt = `${scene.headline || ''} ${scene.subheadline || ''} ${scene.narration || ''}`.toLowerCase();
    return ['کد', 'کدنویسی', 'برنامه‌نویسی', 'برنامه نویسی', 'پایتون', 'کوتلین', 'داکر', 'گیت‌هاب', 'api', 'code', 'git', 'android', 'bug', 'دیف'].some(k => txt.includes(k));
  }

  // Pull exact spoken phrases straight from cues[] or narrationText so EVERY visual matches what the speaker says!
  function getSpokenPhrases(scene, fallbackMin = 3) {
    const cueTexts = (scene.cues || []).map(c => String(c.text || '').trim()).filter(s => s.length >= 4);
    if (cueTexts.length >= 2) return cueTexts;
    const split = String(scene.narration || scene.subheadline || scene.headline || '')
      .replace(/[.!؟،؛]+/g, '|').split('|').map(s => s.trim()).filter(s => s.length >= 4);
    if (split.length >= fallbackMin) return split;
    const words = String(scene.narration || scene.headline || '').trim().split(/\s+/).filter(Boolean);
    const out = [];
    const step = Math.max(2, Math.ceil(words.length / Math.max(1, fallbackMin)));
    for (let i = 0; i < words.length; i += step) {
      out.push(words.slice(i, i + step).join(' '));
    }
    return out.length ? out : [scene.headline || 'نکته مهم'];
  }

  // Ensure every shot has 4 clean sequential visual beats aligned with the actual speaker text
  function getBeatItems(scene) {
    const cards = (Array.isArray(scene.cards) ? scene.cards : []).filter(c => (c.title || '').trim().length > 0);
    const spoken = getSpokenPhrases(scene, 4);
    const out = [];
    for (let i = 0; i < 4; i++) {
      if (cards[i]) {
        out.push({
          title: cards[i].title.trim(),
          subtitle: (cards[i].subtitle || '').trim(),
          badge: (cards[i].badge || toFaNum(i + 1)).trim()
        });
      } else if (spoken[i]) {
        const short = spoken[i].split(/\s+/).slice(0, 4).join(' ');
        out.push({ title: short, subtitle: spoken[i].length > short.length + 2 ? spoken[i] : '', badge: toFaNum(i + 1) });
      }
    }
    return out.length ? out : [{ title: scene.headline || 'شروع سریع', subtitle: scene.subheadline || '', badge: '۱' }];
  }

  function highlightText(text, target, useOval, color) {
    const raw = String(text || '').trim();
    if (!raw) return '';
    const kw = String(target || '').trim();
    let before = '', mid = '', after = '';
    if (kw && raw.includes(kw)) {
      const i = raw.indexOf(kw);
      before = raw.slice(0, i);
      mid = raw.slice(i, i + kw.length);
      after = raw.slice(i + kw.length);
    } else {
      const parts = raw.split(/\s+/).filter(Boolean);
      if (parts.length >= 2) {
        const idx = parts.length === 2 ? 1 : Math.floor(parts.length / 2);
        before = parts.slice(0, idx).join(' ') + ' ';
        mid = parts[idx];
        after = idx + 1 < parts.length ? ' ' + parts.slice(idx + 1).join(' ') : '';
      } else {
        return esc(raw);
      }
    }
    if (useOval) {
      return `${esc(before)}<span class="hl-word" style="color:${color};">${esc(mid)}<svg class="hl-oval-svg" viewBox="0 0 260 110" fill="none"><path class="anim-oval" d="M236 22 C196 4, 52 2, 18 30 C-10 54, 14 96, 86 102 C164 108, 246 92, 252 54 C256 30, 238 18, 212 16" stroke="${color}" stroke-width="7.5" stroke-linecap="round" fill="none"/></svg></span>${esc(after)}`;
    }
    return `${esc(before)}<span class="hl-word"><span class="hl-bg anim-marker" style="width:0%;"></span>${esc(mid)}</span>${esc(after)}`;
  }

  function parseNumericMetric(str) {
    const en = toEnDigits(str);
    const m = en.match(/(\d+(?:\.\d+)?)/);
    if (!m) return null;
    const num = parseFloat(m[1]);
    const idx = en.indexOf(m[1]);
    const prefix = en.slice(0, idx);
    const suffix = en.slice(idx + m[1].length);
    const isFloat = m[1].includes('.');
    return { num, prefix, suffix, isFloat };
  }

  let STATE = { payload: null, sceneNodes: [], overlayUrls: {}, hasBgFrame: false };

  function resolveStyle(scene, idx, payload) {
    if (scene.v2Style && STYLE_ACCENTS[scene.v2Style]) return scene.v2Style;
    const base = STYLE_ACCENTS[payload.defaultStyle] ? payload.defaultStyle : 'PRODUCT_SAAS';
    if (!payload.autoMixStyles) return base;
    return STYLE_ORDER[(Math.max(0, STYLE_ORDER.indexOf(base)) + idx) % STYLE_ORDER.length];
  }

  function resolveLayout(scene, idx, total) {
    if (scene.v2Layout && scene.v2Layout !== 'AUTO') return scene.v2Layout;
    if (idx === total - 1) return 'OUTRO_CTA';
    const tpl = String(scene.template || '').toUpperCase();
    if (tpl.includes('OUTRO') || tpl.includes('CTA') || tpl.includes('FOLLOW')) return 'OUTRO_CTA';
    if (tpl.includes('CHART') || tpl.includes('METRIC') || tpl.includes('STAT') || tpl.includes('KPI') || tpl.includes('BAR')) return 'CHART_METRICS';
    if (tpl.includes('COMMENT') || tpl.includes('CHAT') || tpl.includes('QUESTION')) return 'COMMENT_QA';
    if (tpl.includes('CHECKLIST') || tpl.includes('PROS_CONS') || tpl.includes('TIMELINE') || tpl.includes('STEPS')) return 'TIMELINE_STEPS';
    if (tpl.includes('QUOTE') || tpl.includes('MYTH') || tpl.includes('WARNING')) return 'QUOTE_STAMP';
    if (tpl.includes('HUB') || tpl.includes('DUAL') || tpl.includes('COMPARE') || tpl.includes('VS')) return 'NODE_CONNECTOR';
    if (tpl.includes('CODE') || tpl.includes('APP') || tpl.includes('MOCKUP')) return 'SPLIT_TABLET_DIFF';
    const cycle = ['HERO_HOOK', 'NODE_CONNECTOR', 'SPLIT_TABLET_DIFF', 'TIMELINE_STEPS', 'CHART_METRICS', 'COMMENT_QA', 'QUOTE_STAMP'];
    return idx === 0 ? 'HERO_HOOK' : cycle[(idx - 1) % cycle.length];
  }

  function styleBgColor(style, isAltAmber) {
    if (isAltAmber) return '#FBBF24';
    return {
      MINIMAL_BLUEPRINT: '#F7F7F2',
      PRODUCT_SAAS: '#0A1024',
      CREAM_GRID_EDU: '#FAF6ED',
      PAPER_COLLAGE: '#B68C5D',
      MINT_MINIMAL_TALKING: '#F0FDF4',
      NIGHT_TO_DAWN: '#0F172A',
      ROOM_MASCOT_QA: '#F5EFE6',
      VINTAGE_EDITORIAL: '#F2E7D0'
    }[style] || '#0A1024';
  }

  function buildBgDecor(style, isAltAmber) {
    if (style === 'MINIMAL_BLUEPRINT') {
      return `<div class="bg-dots"></div>
        <div class="bp-orbit-ring anim-rot-slow" style="width:460px;height:460px;top:-130px;left:-130px;border-style:dashed;"></div>
        <div class="bp-orbit-ring anim-rot-rev" style="width:540px;height:540px;bottom:110px;right:-180px;border-style:dashed;"></div>`;
    }
    if (style === 'PRODUCT_SAAS') {
      if (isAltAmber) return `<div class="diag-stripes anim-stripes"></div>`;
      return `<div class="persp-wrap"><div class="persp-grid anim-pgrid"></div></div>`;
    }
    if (style === 'CREAM_GRID_EDU') return `<div class="bg-sq-grid"></div>`;
    if (style === 'PAPER_COLLAGE') return `<div class="bg-halftone"></div>`;
    if (style === 'NIGHT_TO_DAWN') {
      const stars = Array.from({ length: 44 }, (_, i) => `<circle class="anim-twinkle" data-i="${i}" cx="${(i * 73) % 100}%" cy="${(i * 41) % 58}%" r="${1.6 + (i % 3) * 1.1}" fill="#FFFFFF" opacity="0.5"/>`).join('');
      return `<svg style="position:absolute;inset:0;width:100%;height:100%;pointer-events:none;">${stars}</svg>
        <div class="anim-sleep-scene">
          <svg width="740" height="150" viewBox="0 0 740 150" fill="none">
            <rect x="70" y="102" width="600" height="28" rx="10" fill="#334155"/>
            <rect x="92" y="82" width="120" height="32" rx="12" fill="#E2E8F0"/>
            <circle cx="152" cy="70" r="24" fill="#FDE68A"/>
            <rect x="190" y="70" width="380" height="44" rx="18" fill="#2563EB"/>
            <rect class="anim-night-bar" x="206" y="88" width="140" height="8" rx="4" fill="#38BDF8"/>
            <rect x="576" y="64" width="84" height="52" rx="12" fill="#0F172A" stroke="#F59E0B" stroke-width="3"/>
            <circle cx="618" cy="90" r="14" stroke="#F59E0B" stroke-width="2.5"/>
            <line class="anim-clock-hand" x1="618" y1="90" x2="618" y2="80" stroke="#FBBF24" stroke-width="2.5" stroke-linecap="round"/>
            <text class="anim-zzz" data-i="0" x="128" y="42" fill="#FDE68A" font-size="22" font-weight="900">Z</text>
            <text class="anim-zzz" data-i="1" x="150" y="28" fill="#93C5FD" font-size="18" font-weight="900">z</text>
          </svg>
        </div>`;
    }
    if (style === 'ROOM_MASCOT_QA') {
      return `<div class="room-stage">
        <svg viewBox="0 660 1080 610" preserveAspectRatio="xMidYMax meet" style="width:100%;height:100%;">
          <rect x="90" y="780" width="230" height="270" rx="14" class="room-window" fill="#1E293B" stroke="#78350F" stroke-width="14"/>
          <circle class="room-celestial" cx="180" cy="865" r="28" fill="#FDE047"/>
          <g class="room-cloud" opacity="0.65"><rect x="120" y="960" width="84" height="22" rx="11" fill="#FFFFFF"/><circle cx="148" cy="956" r="16" fill="#FFFFFF"/></g>
          <line x1="205" y1="780" x2="205" y2="1050" stroke="#78350F" stroke-width="8"/>
          <line x1="90" y1="915" x2="320" y2="915" stroke="#78350F" stroke-width="8"/>
          <rect x="780" y="700" width="220" height="540" rx="10" fill="#78350F" stroke="#451A03" stroke-width="8"/>
          <rect x="802" y="735" width="38" height="100" rx="4" fill="#EF4444"/>
          <rect x="846" y="750" width="32" height="85" rx="4" fill="#3B82F6"/>
          <rect x="884" y="730" width="40" height="105" rx="4" fill="#10B981"/>
          <rect x="930" y="745" width="46" height="90" rx="4" fill="#F59E0B"/>
          <rect x="800" y="838" width="180" height="14" fill="#451A03"/>
          <rect x="806" y="895" width="44" height="100" rx="4" fill="#8B5CF6"/>
          <rect x="858" y="910" width="54" height="85" rx="4" fill="#EC4899"/>
          <rect x="800" y="998" width="180" height="14" fill="#451A03"/>
          <g transform="translate(540, 1140)">
            <rect x="-78" y="-110" width="156" height="180" rx="68" fill="#FFFFFF" stroke="#1E1B4B" stroke-width="8"/>
            <rect x="-78" y="-66" width="156" height="26" fill="#EF4444" stroke="#1E1B4B" stroke-width="4"/>
            <path d="M74 -58 L112 -74 L106 -44 Z" fill="#EF4444" stroke="#1E1B4B" stroke-width="4"/>
            <circle cx="-26" cy="-16" r="8" fill="#1E1B4B" class="mascot-eye"/>
            <circle cx="26" cy="-16" r="8" fill="#1E1B4B" class="mascot-eye"/>
            <path d="M-16 14 Q0 28 16 14" stroke="#1E1B4B" stroke-width="6" fill="none" stroke-linecap="round"/>
          </g>
          <rect x="290" y="1210" width="500" height="28" rx="8" fill="#92400E" stroke="#451A03" stroke-width="6"/>
          <rect x="595" y="1142" width="132" height="68" rx="10" fill="#334155" stroke="#0F172A" stroke-width="6"/>
          <rect x="615" y="1160" width="92" height="8" rx="4" fill="#38BDF8" opacity="0.8"/>
        </svg>
      </div>`;
    }
    if (style === 'VINTAGE_EDITORIAL') {
      return `<div style="position:absolute;inset:28px;border:3px solid rgba(28,25,23,0.22);pointer-events:none;"></div>
        <div style="position:absolute;inset:40px;border:1.5px solid rgba(28,25,23,0.12);pointer-events:none;"></div>`;
    }
    return '';
  }

  // ==================== BUILD 8 KINETIC MULTI-BEAT SCENES ====================
  function buildBodyMarkup(scene, layout, style, idx, accent, dur, isAltAmber) {
    const vis = resolveSceneVisual(scene);
    const beats = getBeatItems(scene);
    const hasOverlay = Boolean(STATE.overlayUrls[idx]);
    const useOval = (style === 'MINIMAL_BLUEPRINT' || style === 'CREAM_GRID_EDU' || style === 'PAPER_COLLAGE');
    const hlHtml = highlightText(scene.headline || '', scene.highlightWord || '', useOval, accent);
    const isLight = (style === 'MINIMAL_BLUEPRINT' || style === 'CREAM_GRID_EDU' || style === 'PAPER_COLLAGE' || style === 'ROOM_MASCOT_QA' || style === 'VINTAGE_EDITORIAL' || style === 'MINT_MINIMAL_TALKING') && !hasOverlay;
    const subBg = styleBgColor(style, isAltAmber);
    const stickerColors = ['amber', 'rose', 'ink', 'emerald', 'blue'];

    // ==================== 1. HERO_HOOK -> ORBITAL_APP_HUB (s1_grid.jpg!) ====================
    if (layout === 'HERO_HOOK') {
      const darkBase = style === 'PRODUCT_SAAS' && !isAltAmber;
      const orbTags = beats.slice(0, 4);
      const tagPos = [
        'top:30px;right:40px;',
        'top:30px;left:40px;',
        'bottom:36px;right:34px;',
        'bottom:36px;left:34px;'
      ];
      const badgeWord = /رایگان|مجانی|free/i.test(`${scene.headline} ${scene.narration}`) ? 'رایگان' : 'جدید';
      return `
        <!-- BEAT 0 & 1: Hero Orb + Floating Tags + Kinetic Headline -->
        <div class="kb-full-layer orb-phase-a" style="z-index:2;">
          <div class="kicker-pill anim-b" data-at="0.0">${esc(scene.timeLabel || vis.label || 'معرفی ویژه')}</div>
          <div class="orb-stage" style="height:560px;">
            <div class="orb-ring anim-rot-slow" style="width:360px;height:360px;border-style:dashed;"></div>
            <div class="orb-ring anim-rot-rev" style="width:500px;height:500px;"></div>
            <svg viewBox="0 0 880 560" style="position:absolute;inset:0;width:100%;height:100%;pointer-events:none;z-index:3;">
              <path class="anim-b-stroke" data-at="0.28" d="M440 280 Q580 140 710 92" stroke="${accent}" stroke-width="4" stroke-dasharray="10 8" fill="none"/>
              <path class="anim-b-stroke" data-at="0.34" d="M440 280 Q300 140 170 92" stroke="#38BDF8" stroke-width="4" stroke-dasharray="10 8" fill="none"/>
              <path class="anim-b-stroke" data-at="0.40" d="M440 280 Q590 410 720 468" stroke="#10B981" stroke-width="4" stroke-dasharray="10 8" fill="none"/>
              <path class="anim-b-stroke" data-at="0.46" d="M440 280 Q290 410 160 468" stroke="#F43F5E" stroke-width="4" stroke-dasharray="10 8" fill="none"/>
            </svg>
            <div class="orb-core anim-b" data-at="0.03">
              ${hasOverlay
                ? `<img src="${STATE.overlayUrls[idx]}" alt="" style="width:214px;height:214px;object-fit:cover;border-radius:52px;border:4px solid #FFFFFF;" />`
                : `<div style="width:186px;height:186px;border-radius:46px;background:#FFFFFF;display:flex;align-items:center;justify-content:center;">${vis.svg(122)}</div>`}
            </div>
            <div class="orb-sticker-free anim-b" data-at="0.52" style="top:208px;left:22px;transform:rotate(-10deg);">
              <span style="font-size:20px;letter-spacing:0.5px;">HOT</span>
              <span>${badgeWord}</span>
            </div>
            ${orbTags.map((bt, bi) => {
              const bv = matchCardVisual(`${bt.title} ${bt.subtitle}`, bi);
              return `<div class="orb-callout anim-b" data-at="${(0.16 + bi * 0.11).toFixed(2)}" style="${tagPos[bi]};border-color:${accent};">
                <span style="width:42px;height:42px;border-radius:12px;background:${bv.bg};display:inline-flex;align-items:center;justify-content:center;flex-shrink:0;">${bv.svg(26)}</span>
                <span>${esc(bt.title)}</span>
              </div>`;
            }).join('')}
          </div>
          <div class="headline anim-b" data-at="0.10" style="font-size:74px;">${hlHtml}</div>
          ${scene.subheadline ? `<div class="subheadline anim-b" data-at="0.22">${esc(scene.subheadline)}</div>` : ''}
        </div>
        <!-- BEAT 2 & 3: Sequential Glowing Progress Meter Reveal (s1_grid.jpg frame 5!) -->
        <div class="kb-full-layer orb-phase-b" data-split="${dur >= 6.5 ? '0.60' : '0.99'}" style="background:${darkBase ? '#090E1E' : subBg};z-index:8;clip-path:inset(100% 0 0 0);">
          <div style="display:flex;flex-direction:column;align-items:center;gap:18px;">
            <div style="width:96px;height:96px;border-radius:28px;background:${vis.bg};border:3px solid var(--card-border);display:flex;align-items:center;justify-content:center;box-shadow:0 14px 32px rgba(0,0,0,0.22);">${vis.svg(60)}</div>
            <div class="headline" style="font-size:60px;">${esc(scene.subheadline || scene.headline)}</div>
          </div>
          ${orbTags.slice(0, 3).map((bt, bi) => {
            const colors = ['#38BDF8', '#A78BFA', '#FBBF24'];
            const pcts = [92, 84, 98];
            const bv = matchCardVisual(bt.title, bi);
            return `<div class="orb-meter-row anim-orb-meter" data-bi="${bi}" data-pct="${pcts[bi]}" style="${isLight ? 'background:#FFFFFF;border-color:#0F172A;color:#0F172A;' : ''}">
              <div class="orb-meter-top" style="color:${isLight ? '#0F172A' : '#F8FAFC'};">
                <span style="display:inline-flex;align-items:center;gap:12px;">
                  <span style="width:46px;height:46px;border-radius:14px;background:${bv.bg};display:inline-flex;align-items:center;justify-content:center;">${bv.svg(30)}</span>
                  ${esc(bt.title)}
                </span>
                <span style="color:${colors[bi]};">${toFaNum(pcts[bi])}٪</span>
              </div>
              <div class="orb-meter-track" style="${isLight ? 'background:rgba(15,23,42,0.12);' : ''}">
                <div class="orb-meter-fill" style="width:0%;background:${colors[bi]};"></div>
              </div>
            </div>`;
          }).join('')}
        </div>`;
    }

    // ==================== 2. NODE_CONNECTOR -> KINETIC_FLOW_BOARD (s2_grid.jpg!) ====================
    if (layout === 'NODE_CONNECTOR') {
      const b0 = beats[0] || { title: 'نقطه شروع', subtitle: '' };
      const b1 = beats[1] || { title: 'تبدیل هوشمند', subtitle: '' };
      const v0 = matchCardVisual(`${b0.title} ${b0.subtitle}`, 0);
      const v1 = matchCardVisual(`${b1.title} ${b1.subtitle}`, 2);
      const stickers = beats.slice(0, 4);
      const hasPushUp = dur >= 5.5;
      return `
        <div class="kb-board-wrap kb-push-group" data-push="${hasPushUp ? '0.62' : '1.5'}">
          <!-- Beat 0: Clean Floating Top Pill -->
          <div class="kb-top-pill anim-b" data-at="0.02">
            <span style="width:44px;height:44px;border-radius:12px;background:${vis.bg};display:inline-flex;align-items:center;justify-content:center;">${vis.svg(30)}</span>
            <span>${esc(scene.headline || vis.label)}</span>
          </div>
          <!-- Beat 1 & 2: Source Card -> Dashed Arrow -> Target Card -->
          <div class="kb-pair">
            <svg viewBox="0 0 940 240" style="position:absolute;inset:0;width:100%;height:100%;overflow:visible;pointer-events:none;z-index:3;">
              <path class="anim-b-stroke" data-at="0.22" d="M 550 120 Q 470 50 390 120" stroke="#10B981" stroke-width="8" stroke-dasharray="14 10" fill="none" stroke-linecap="round"/>
              <path class="anim-b-stroke" data-at="0.30" d="M 408 100 L 386 122 L 414 134" stroke="#10B981" stroke-width="8" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
              <circle class="anim-wire-dot" cx="470" cy="84" r="13" fill="#F59E0B"/>
            </svg>
            <div class="kb-node-card anim-b" data-at="0.10" style="transform:rotate(-1.8deg);">
              <div class="node-icon-box" style="background:${v0.bg};margin:0 auto;">${v0.svg(66)}</div>
              <div style="font-size:34px;font-weight:900;">${esc(b0.title)}</div>
              ${b0.subtitle ? `<div style="font-size:23px;font-weight:700;color:#475569;">${esc(b0.subtitle)}</div>` : ''}
            </div>
            <div class="kb-node-card anim-b" data-at="0.28" style="transform:rotate(1.6deg);">
              <div class="node-icon-box" style="background:${v1.bg};margin:0 auto;">${v1.svg(66)}</div>
              <div style="font-size:34px;font-weight:900;">${esc(b1.title)}</div>
              ${b1.subtitle ? `<div style="font-size:23px;font-weight:700;color:#475569;">${esc(b1.subtitle)}</div>` : ''}
            </div>
          </div>
          <!-- Beat 3: Colorful Tilted Sticker Pills + Red Hand-Drawn Oval -->
          <div class="kb-sticker-row">
            ${stickers.map((st, si) => `
              <div class="kb-sticker ${stickerColors[si % stickerColors.length]} anim-b" data-at="${(0.40 + si * 0.06).toFixed(2)}" style="transform:rotate(${si % 2 === 0 ? -2.2 : 2.0}deg);">
                <span>${esc(st.title)}</span>
                ${si === 1 ? `<svg class="hl-oval-svg" viewBox="0 0 260 110" fill="none"><path class="anim-b-oval" data-at="0.52" d="M236 22 C196 4, 52 2, 18 30 C-10 54, 14 96, 86 102 C164 108, 246 92, 252 54 C256 30, 238 18, 212 16" stroke="#DC2626" stroke-width="8" stroke-linecap="round" fill="none"/></svg>` : ''}
              </div>`).join('')}
          </div>
        </div>
        <!-- Beat 4: PUSH-UP Browser/App Mockup rises from below! (s2_grid.jpg frame 6!) -->
        ${hasPushUp ? `
        <div class="kb-browser kb-push-panel" data-push="0.62" style="position:absolute;bottom:44px;left:50%;transform:translateX(-50%) translateY(130%);z-index:7;">
          <div class="kb-b-bar">
            <span>${esc(vis.label)} • ${esc(scene.subheadline || beats[2]?.title || 'اجرای زنده')}</span>
            <div class="kb-b-dots"><span style="background:#EF4444;"></span><span style="background:#F59E0B;"></span><span style="background:#10B981;"></span></div>
          </div>
          <div class="kb-b-body">
            ${hasOverlay
              ? `<img src="${STATE.overlayUrls[idx]}" alt="" style="width:100%;max-height:290px;object-fit:cover;border-radius:18px;border:3px solid #0F172A;" />`
              : `<div style="display:flex;align-items:center;gap:22px;width:100%;">
                   <div style="width:116px;height:116px;border-radius:30px;background:${vis.bg};border:3.5px solid #0F172A;display:flex;align-items:center;justify-content:center;flex-shrink:0;">${vis.svg(76)}</div>
                   <div style="flex:1;text-align:right;">
                     <div style="font-size:34px;font-weight:900;margin-bottom:8px;">${esc(beats[3]?.title || beats[2]?.title || scene.headline)}</div>
                     <div style="font-size:24px;color:#475569;font-weight:700;">${esc(beats[3]?.subtitle || scene.subheadline || scene.narration?.slice(0, 62) || '')}</div>
                     <div class="prog-track" style="height:14px;background:#E2E8F0;margin-top:14px;"><div class="prog-fill anim-push-prog" style="width:0%;background:linear-gradient(90deg,#10B981,#2563EB);"></div></div>
                   </div>
                 </div>`}
          </div>
        </div>` : ''}`;
    }

    // ==================== 3. TIMELINE_STEPS / CHECKLIST_NOTE -> LIVE_TYPING_BLUEPRINT (s3_grid.jpg!) ====================
    if (layout === 'TIMELINE_STEPS' || layout === 'CHECKLIST_NOTE') {
      const stepNum = toFaNum((scene.orderIndex || idx) + 1);
      const typingText = (scene.narration || scene.subheadline || scene.headline || '').trim().slice(0, 72);
      const tags = beats.slice(0, 4);
      const hasPhaseB = dur >= 5.2;
      return `
        <!-- BEAT 0: Giant Circled Step Counter + Rotating Dashed Orbit (s3_grid.jpg frame 2!) -->
        <div class="kb-full-layer bp-phase-a" data-split="${hasPhaseB ? '0.32' : '1.5'}" style="z-index:2;">
          <div class="kicker-pill anim-b" data-at="0.0">${esc(scene.timeLabel || `مرحله ${stepNum}`)}</div>
          <div class="headline anim-b" data-at="0.03" style="font-size:70px;">${hlHtml}</div>
          <div class="bp-num-ring anim-b" data-at="0.08">
            <svg viewBox="0 0 260 260" style="position:absolute;inset:0;width:100%;height:100%;overflow:visible;">
              <circle cx="130" cy="130" r="122" stroke="${accent}" stroke-width="3" stroke-dasharray="10 10" fill="none" class="anim-rot-slow" style="transform-origin:130px 130px;" opacity="0.55"/>
              <circle class="anim-b-stroke" data-at="0.10" cx="130" cy="130" r="102" stroke="${accent}" stroke-width="7" fill="var(--card-bg)"/>
              <circle class="anim-bp-dot" cx="232" cy="130" r="11" fill="${accent}"/>
            </svg>
            <span style="position:relative;z-index:2;color:currentColor;">${stepNum}</span>
          </div>
          <div class="subheadline anim-b" data-at="0.16">${esc(scene.subheadline || beats[0]?.title || '')}</div>
        </div>
        <!-- BEAT 1-3: Wireframe Browser Click -> Live Character Typing Box -> Tag Pills! (s3_grid.jpg frames 4-6!) -->
        ${hasPhaseB ? `
        <div class="kb-full-layer bp-phase-b" data-split="0.32" style="background:${subBg};z-index:8;clip-path:inset(0 100% 0 0);">
          <div class="headline" style="font-size:58px;">${esc(beats[1]?.title || scene.headline)}</div>
          <div class="kb-browser ${isLight ? '' : 'dark'}" style="max-width:860px;">
            <div class="kb-b-bar">
              <span>${esc(vis.label)}</span>
              <div class="kb-b-dots"><span style="background:#EF4444;"></span><span style="background:#F59E0B;"></span><span style="background:#10B981;"></span></div>
            </div>
            <div class="kb-b-body" style="min-height:240px;">
              ${hasOverlay
                ? `<img src="${STATE.overlayUrls[idx]}" alt="" style="width:100%;max-height:260px;object-fit:cover;border-radius:16px;" />`
                : `<div class="bp-input-box" style="box-shadow:none;border-width:3px;">
                     <div class="bp-input-label">${esc(beats[0]?.title || 'موضوع')}</div>
                     <div><span class="anim-typewriter" data-text="${esc(typingText)}"></span><span class="typing-caret"></span></div>
                   </div>`}
            </div>
          </div>
          <div class="kb-sticker-row">
            ${tags.map((tg, ti) => `
              <div class="kb-sticker ${stickerColors[ti % stickerColors.length]} anim-bp-tag" data-ti="${ti}">
                <span style="width:30px;height:30px;border-radius:99px;background:#FFFFFF;display:inline-flex;align-items:center;justify-content:center;">${ICONS.check('#0F172A', 20)}</span>
                <span>${esc(tg.title)}</span>
              </div>`).join('')}
          </div>
          <svg width="280" height="36" viewBox="0 0 280 36" fill="none">
            <path class="anim-b-stroke" data-at="0.78" d="M10 18 Q 50 2, 90 18 T 170 18 T 270 18" stroke="${accent}" stroke-width="6" stroke-linecap="round" fill="none"/>
          </svg>
        </div>` : ''}`;
    }

    // ==================== 4. SPLIT_TABLET_DIFF (Topic-Aware: Code Diff OR Real Before/After Comparison!) ====================
    if (layout === 'SPLIT_TABLET_DIFF') {
      const coding = isCodingTopic(scene);
      const b0 = beats[0] || { title: 'شروع کار', subtitle: scene.narration?.slice(0, 50) || '' };
      const b1 = beats[1] || { title: 'در حال پردازش', subtitle: 'همگام‌سازی لحظه‌ای...' };
      const b2 = beats[2] || { title: 'آماده بررسی ✓', subtitle: '' };
      const b3 = beats[3] || { title: 'نتیجه نهایی', subtitle: 'تأیید و اجرای مرحله بعد' };
      const rightPane = hasOverlay
        ? `<div class="pane-hdr"><span>تصویر صحنه</span><span style="color:#38BDF8;font-size:19px;">${esc(vis.label)}</span></div>
           <img src="${STATE.overlayUrls[idx]}" alt="" style="width:100%;height:100%;max-height:290px;object-fit:cover;border-radius:18px;border:2px solid rgba(148,163,184,0.28);" />`
        : coding
          ? `<div class="pane-hdr"><span>بررسی تغییرات کد</span><span style="color:#FBBF24;font-size:19px;">+${toFaNum(3)} تغییر</span></div>
             <div class="diff-line anim-diff-line" data-di="0">fun ${esc((vis.label || 'App').replace(/[^a-zA-Z0-9]/g, ''))}() {</div>
             <div class="diff-line del anim-diff-line" data-di="1">- oldStaticStep()</div>
             <div class="diff-line add anim-diff-line" data-di="2">+ apply("${esc(b0.title.slice(0, 18))}")</div>
             <div class="diff-line add anim-diff-line" data-di="3">+ sync("${esc(b1.title.slice(0, 18))}")</div>
             <div class="diff-line add anim-diff-line" data-di="4">+ done("${esc(b2.title.slice(0, 18))}")</div>
             <div class="diff-line anim-diff-line" data-di="5">}</div>`
          : `<div class="pane-hdr"><span>مقایسه قبل و بعد</span><span style="color:#10B981;font-size:19px;">بهبود</span></div>
             <div class="cmp-line bad anim-diff-line" data-di="0">قبل: روش کند و قدیمی</div>
             <div class="cmp-line good anim-diff-line" data-di="1">✓ ${esc(b0.title)}</div>
             <div class="cmp-line good anim-diff-line" data-di="2">✓ ${esc(b1.title)}</div>
             <div class="cmp-line good anim-diff-line" data-di="3">✓ ${esc(b2.title)}</div>`;
      return `<div class="headline anim-b" data-at="0.02" style="font-size:66px;">${hlHtml}</div>
        <div class="tablet-frame anim-b" data-at="0.08">
          <div class="tablet-topbar">
            <span style="display:inline-flex;align-items:center;gap:10px;"><span style="width:32px;height:32px;border-radius:8px;background:${vis.bg};display:inline-flex;align-items:center;justify-content:center;">${vis.svg(22)}</span>${esc(vis.label)}</span>
            <span style="color:#10B981;">● زنده</span>
          </div>
          <div class="tablet-panes">
            <div class="t-pane">
              <div class="pane-hdr"><span>مراحل اجرا</span><span style="width:12px;height:12px;border-radius:99px;background:#10B981;box-shadow:0 0 12px #10B981;"></span></div>
              <div class="chat-b user anim-chat-b" data-ci="0">${esc(b0.subtitle || b0.title)}</div>
              <div class="chat-b ai anim-chat-b" data-ci="1">${esc(b1.subtitle || b1.title)}<div class="prog-track"><div class="prog-fill anim-prog" style="width:0%;"></div></div></div>
              <div class="chat-b done anim-chat-b" data-ci="2">${esc(b2.title)}</div>
            </div>
            <div class="t-pane">${rightPane}</div>
          </div>
        </div>
        <div class="approval-bar anim-approval-bar">
          <div>
            <div class="anim-ap-title" style="font-size:30px;font-weight:900;color:#FFFFFF;">منتظر تأیید شما</div>
            <div style="font-size:22px;color:#94A3B8;margin-top:4px;">${esc(b3.subtitle || b3.title)}</div>
          </div>
          <div class="approval-btn anim-ap-btn">تأیید و اجرا</div>
        </div>`;
    }

    // ==================== 5. CHART_METRICS (Count-Up Numbers + RTL Rising Bars + Peak Badge!) ====================
    if (layout === 'CHART_METRICS') {
      const bars = (scene.cards && scene.cards.length >= 2 ? scene.cards : [
        { title: '۲۵٪', subtitle: 'شروع' },
        { title: '۵۸٪', subtitle: 'پیشرفت' },
        { title: '۸۴٪', subtitle: 'شتاب' },
        { title: '۱۰۰٪', subtitle: 'نتیجه' }
      ]).slice(0, 4);
      const heights = [36, 58, 78, 96];
      const barHtml = bars.map((c, i) => `
        <div class="bar-col">
          <div class="anim-bar-num" data-raw="${esc(c.title)}" data-bi="${i}" style="font-size:28px;font-weight:900;color:var(--accent);text-align:center;">${esc(c.title)}</div>
          <div class="bar-rect anim-bar" data-h="${heights[i % heights.length]}" data-bi="${i}" style="height:0%;"></div>
          <div class="bar-label-sub">${esc(c.subtitle || toFaNum(i + 1))}</div>
        </div>`).join('');
      const waveBars = Array.from({ length: 18 }, (_, i) => `<rect class="anim-wave" data-i="${i}" x="${i * 22}" y="20" width="10" height="32" rx="5" fill="${accent}"/>`).join('');
      return `<div style="display:flex;align-items:center;gap:14px;" class="anim-b" data-at="0.02">
          <div style="width:74px;height:74px;border-radius:20px;background:${vis.bg};border:3px solid var(--card-border);display:flex;align-items:center;justify-content:center;">${vis.svg(46)}</div>
          <div class="kicker-pill">${esc(scene.timeLabel || 'آمار و نتیجه')}</div>
        </div>
        <div class="headline anim-b" data-at="0.05" style="font-size:68px;">${hlHtml}</div>
        <div style="position:relative;width:100%;max-width:900px;">
          <div class="clean-card chart-wrap anim-b" data-at="0.10">
            <svg viewBox="0 0 800 320" preserveAspectRatio="none" style="position:absolute;inset:24px 32px 64px;width:calc(100% - 64px);height:calc(100% - 88px);pointer-events:none;z-index:1;">
              <path class="anim-b-stroke" data-at="0.30" d="M 740 270 Q 540 220 380 140 T 60 36" stroke="${accent}" stroke-width="6" stroke-dasharray="12 10" fill="none" opacity="0.65" stroke-linecap="round"/>
            </svg>
            ${barHtml}
          </div>
          <div class="kb-sticker emerald anim-b" data-at="0.70" style="position:absolute;top:-28px;left:-14px;transform:rotate(-8deg);z-index:5;">${ICONS.bolt('#FFFFFF', 24)}<span>${esc(bars[bars.length - 1]?.subtitle || 'اوج رشد!')}</span></div>
        </div>
        <svg width="396" height="54" viewBox="0 0 396 72">${waveBars}</svg>
        ${scene.subheadline ? `<div class="subheadline anim-b" data-at="0.18">${esc(scene.subheadline)}</div>` : ''}`;
    }

    // ==================== 6. COMMENT_QA (Social Q&A + Typing + Torn Answer + Reaction Pills!) ====================
    if (layout === 'COMMENT_QA') {
      const q = beats[0] || { title: 'سوال مخاطب', subtitle: scene.headline };
      const a = beats[1] || { title: 'پاسخ سریع', subtitle: scene.subheadline || scene.narration?.slice(0, 88) || '' };
      const extra = beats.slice(2, 4);
      return `<div style="display:flex;flex-direction:column;gap:24px;width:100%;max-width:860px;">
        <div class="clean-card anim-b" data-at="0.03" style="border-color:${accent};align-self:flex-start;width:92%;display:flex;align-items:flex-start;gap:18px;">
          <div style="width:68px;height:68px;border-radius:20px;background:${vis.bg};display:flex;align-items:center;justify-content:center;flex-shrink:0;">${vis.svg(44)}</div>
          <div style="flex:1;">
            <div style="font-size:22px;font-weight:700;color:${accent};margin-bottom:6px;">${esc(q.title)}</div>
            <div style="font-size:31px;font-weight:900;line-height:1.42;">${esc(q.subtitle || scene.headline)}</div>
          </div>
        </div>
        <div class="typing-dots anim-typing" style="align-self:flex-end;"><span></span><span></span><span></span></div>
        <div class="torn-strip anim-reply-card" style="align-self:flex-end;width:94%;transform:rotate(-0.8deg);opacity:0;">
          <div class="tape-bar" style="right:48px;transform:rotate(-6deg);"></div>
          <div class="tape-bar" style="left:48px;transform:rotate(5deg);"></div>
          <div style="font-size:22px;font-weight:700;color:#DC2626;margin-bottom:6px;">${esc(a.title)}</div>
          <div style="font-size:31px;font-weight:900;line-height:1.42;color:#1C1917;">${esc(a.subtitle || scene.subheadline || scene.headline)}</div>
          ${hasOverlay ? `<img src="${STATE.overlayUrls[idx]}" alt="" style="margin-top:14px;width:100%;max-height:210px;object-fit:cover;border-radius:16px;" />` : ''}
        </div>
        ${extra.length ? `<div class="kb-sticker-row">${extra.map((ex, ei) => `<div class="kb-sticker ${stickerColors[ei]} anim-b" style="font-size:25px;" data-at="${(0.62 + ei * 0.14).toFixed(2)}">${esc(ex.title)}</div>`).join('')}</div>` : ''}
      </div>`;
    }

    // ==================== 7. QUOTE_STAMP (Zero Shake + Stamp + Takeaway Pill!) ====================
    if (layout === 'QUOTE_STAMP') {
      return `${hasOverlay ? `<img class="overlay-photo anim-b" data-at="0.06" style="max-height:380px;" src="${STATE.overlayUrls[idx]}" alt="" />` : ''}
        <div class="clean-card anim-b" data-at="0.04" style="max-width:860px;text-align:center;position:relative;padding:54px 48px;">
          <div style="width:94px;height:94px;border-radius:26px;background:${vis.bg};border:3px solid var(--card-border);display:flex;align-items:center;justify-content:center;margin:0 auto 20px;">${vis.svg(58)}</div>
          <div class="headline" style="font-size:58px;">${hlHtml}</div>
          ${scene.subheadline ? `<div class="subheadline" style="margin-top:16px;">${esc(scene.subheadline)}</div>` : ''}
          <svg class="stamp-burst anim-burst" viewBox="0 0 200 200" fill="none">
            <path d="M100 6V28M100 172V194M6 100H28M172 100H194M33 33L49 49M151 151L167 167M167 33L151 49M49 151L33 167" stroke="#B91C1C" stroke-width="6" stroke-linecap="round"/>
          </svg>
          <div class="red-stamp anim-stamp" style="position:absolute;left:-46px;bottom:-62px;transform:rotate(-12deg) scale(0);">تأیید<br>شد!</div>
        </div>
        <div class="kb-sticker-row">
          ${beats.slice(0, 3).map((bt, bi) => `<div class="kb-sticker ${stickerColors[bi]} anim-b" data-at="${(0.52 + bi * 0.14).toFixed(2)}">${esc(bt.title)}</div>`).join('')}
        </div>`;
    }

    // ==================== 8. OUTRO_CTA (Full-bleed Kinetic Poster -> Dark Logo Finale!) ====================
    const hasAmberSummary = dur >= 4.4;
    const posterWords = (scene.headline || 'همین حالا شروع کن').split(/\s+/).slice(0, 3);
    const darkLayer = `
      <div class="sub-stage anim-outro-dark" data-has-summary="${hasAmberSummary ? '1' : '0'}" style="inset:-2px;background:radial-gradient(circle at 50% 35%, #162447 0%, #090E1E 65%, #04060E 100%);color:#FFFFFF;z-index:9;padding:110px 64px 190px;${hasAmberSummary ? 'clip-path:inset(100% 0 0 0);' : ''}">
        <div style="width:190px;height:190px;border-radius:52px;background:linear-gradient(135deg,#38BDF8 0%,#6366F1 55%,#FBBF24 100%);display:flex;align-items:center;justify-content:center;box-shadow:0 24px 70px rgba(99,102,241,0.45);margin-bottom:10px;">
          <div style="width:158px;height:158px;border-radius:42px;background:#FFFFFF;display:flex;align-items:center;justify-content:center;">${vis.svg(102)}</div>
        </div>
        <div class="headline" style="color:#FFFFFF;font-size:74px;">${esc(scene.headline || 'همین حالا شروع کن')}</div>
        ${scene.subheadline ? `<div class="subheadline" style="color:#CBD5E1;">${esc(scene.subheadline)}</div>` : ''}
        <div class="cta-pill anim-cta" style="background:#FBBF24;color:#0F172A;box-shadow:0 0 0 12px rgba(251,191,36,0.22), 0 22px 55px rgba(251,191,36,0.38);">
          ${ICONS.play('#0F172A', 34)}<span>${esc(scene.cards?.[0]?.title || 'همین حالا امتحان کن')}</span>
        </div>
      </div>`;
    if (!hasAmberSummary) return darkLayer;

    return `<div style="position:absolute;inset:0;background:#FBBF24;color:#0F172A;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:22px;padding:110px 64px 200px;text-align:center;">
        <div class="diag-stripes anim-stripes"></div>
        <div style="position:relative;z-index:2;display:flex;flex-direction:column;align-items:center;gap:10px;">
          ${posterWords.map((w, wi) => `<div class="poster-word anim-poster-w" data-wi="${wi}">${esc(w)}</div>`).join('')}
        </div>
        <div class="stack-list" style="position:relative;z-index:2;max-width:820px;margin-top:16px;">
          ${beats.slice(0, 3).map((it, si) => {
            const iv = matchCardVisual(it.title, si);
            return `<div class="summary-pill-row anim-amber-row" data-si="${si}" style="background:#FFFFFF;border:4px solid #0F172A;color:#0F172A;box-shadow:0 12px 0 rgba(15,23,42,0.14);">
              <div style="width:54px;height:54px;border-radius:16px;background:${iv.bg};display:flex;align-items:center;justify-content:center;flex-shrink:0;">${iv.svg(34)}</div>
              <div style="flex:1;text-align:right;">${esc(it.title)}</div>
              <div class="list-badge" style="width:44px;height:44px;">${ICONS.check('#FFFFFF', 22)}</div>
            </div>`;
          }).join('')}
        </div>
      </div>
      ${darkLayer}`;
  }

  function prepStrokes(root) {
    root.querySelectorAll('.anim-stroke, .anim-oval, .anim-b-stroke, .anim-b-oval').forEach(el => {
      try {
        const len = el.getTotalLength();
        el.style.strokeDasharray = `${len}`;
        el.dataset.len = String(len);
        el.style.strokeDashoffset = `${len}`;
      } catch (_) {}
    });
  }

  window.loadPayload = function (jsonInput) {
    const payload = typeof jsonInput === 'string' ? JSON.parse(jsonInput) : jsonInput;
    STATE.payload = payload;
    STATE.sceneNodes = [];

    const stage = document.getElementById('stage');
    const isLand = !!payload.isLandscape;
    stage.classList.toggle('landscape', isLand);
    stage.style.width = isLand ? '1920px' : '1080px';
    stage.style.height = isLand ? '1080px' : '1920px';

    const host = document.getElementById('scene-host');
    host.innerHTML = '';

    const entries = Array.isArray(payload.entries) ? payload.entries : [];
    entries.forEach((entry, idx) => {
      const style = resolveStyle(entry, idx, payload);
      const layout = resolveLayout(entry, idx, entries.length);
      const isAltAmber = style === 'PRODUCT_SAAS' && idx % 2 === 1 && layout !== 'SPLIT_TABLET_DIFF' && layout !== 'OUTRO_CTA' && layout !== 'HERO_HOOK';
      const accent = isAltAmber ? '#0F172A' : (STYLE_ACCENTS[style] || '#FBBF24');
      const dur = Math.max(0.5, (entry.endSec || 0) - (entry.startSec || 0));

      const node = document.createElement('div');
      node.className = `scene-layer st-${style}${isAltAmber ? ' alt-amber' : ''}`;
      node.style.display = 'none';
      const bodyMarkup = buildBodyMarkup(entry, layout, style, idx, accent, dur, isAltAmber);
      node.innerHTML = (layout === 'OUTRO_CTA' || layout === 'HERO_HOOK' || layout === 'TIMELINE_STEPS' || layout === 'CHECKLIST_NOTE')
        ? `${buildBgDecor(style, isAltAmber)}${bodyMarkup}`
        : `${buildBgDecor(style, isAltAmber)}<div class="content-shell">${bodyMarkup}</div>`;
      host.appendChild(node);
      prepStrokes(node);

      STATE.sceneNodes.push({ el: node, entry, style, layout, isAltAmber, accent, dur });
    });

    const dotsHost = document.getElementById('hud-dots');
    const dotCount = Math.min(entries.length, 10);
    dotsHost.innerHTML = Array.from({ length: dotCount }, (_, i) => `<div class="hud-dot" id="hd-${i}"></div>`).join('');

    window.fitToViewport(window.innerWidth, window.innerHeight);
    window.setTime(0);
    return true;
  };

  window.setBgDataUrl = function (dataUrl) {
    const img = document.getElementById('raw-bg-img');
    const dim = document.getElementById('raw-bg-dim');
    if (dataUrl) {
      img.src = dataUrl; img.style.display = 'block'; dim.style.display = 'block';
      dim.style.background = `rgba(6, 10, 22, ${clamp(STATE.payload?.rawVideoDim ?? 0.55, 0.15, 0.88)})`;
      STATE.hasBgFrame = true;
    } else {
      img.style.display = 'none'; dim.style.display = 'none'; STATE.hasBgFrame = false;
    }
  };

  window.setOverlayDataUrl = function (idx, dataUrl) {
    if (dataUrl) STATE.overlayUrls[idx] = dataUrl;
  };

  window.fitToViewport = function (viewW, viewH) {
    const stage = document.getElementById('stage');
    if (!stage) return;
    const baseW = stage.classList.contains('landscape') ? 1920 : 1080;
    const baseH = stage.classList.contains('landscape') ? 1080 : 1920;
    const vw = (viewW && viewW > 0) ? viewW : (document.documentElement.clientWidth || window.innerWidth || baseW);
    const vh = (viewH && viewH > 0) ? viewH : (document.documentElement.clientHeight || window.innerHeight || baseH);
    const s = Math.min(vw / baseW, vh / baseH);
    const tx = (vw - baseW * s) * 0.5;
    const ty = (vh - baseH * s) * 0.5;
    stage.style.transform = `translate(${tx.toFixed(3)}px, ${ty.toFixed(3)}px) scale(${s.toFixed(6)})`;
  };
  window.addEventListener('resize', () => window.fitToViewport(window.innerWidth, window.innerHeight));

  function resolveActiveCue(activeNode, lt) {
    const cues = activeNode?.entry?.cues || [];
    if (!cues.length) return { cue: null, idx: -1, cueProg: 0 };
    let idx = cues.findIndex(c => lt >= c.startSec && lt < c.endSec);
    if (idx === -1) {
      if (lt >= cues[0].startSec && lt <= cues[cues.length - 1].endSec) idx = cues.length - 1;
      else return { cue: null, idx: -1, cueProg: 0 };
    }
    const cue = cues[idx];
    return { cue, idx, cueProg: prog(lt, cue.startSec, Math.max(0.25, cue.endSec - cue.startSec)) };
  }

  function updateCaption(activeNode, lt, cueInfo) {
    const wrap = document.getElementById('caption-wrap');
    const box = document.getElementById('caption-box');
    if (!STATE.payload?.showCaptions || !activeNode || !cueInfo.cue || !cueInfo.cue.words?.length) {
      wrap.style.display = 'none';
      return;
    }
    const cue = cueInfo.cue;
    wrap.style.display = 'flex';
    const local = lt - cue.startSec;
    const activeIdx = Math.max(0, cue.words.findIndex(w => lt >= w.startSec && lt < w.endSec));
    const resolvedIdx = activeIdx === -1 ? (lt >= cue.words[cue.words.length - 1].startSec ? cue.words.length - 1 : 0) : activeIdx;
    const accent = activeNode.isAltAmber ? '#FBBF24' : activeNode.accent;
    box.style.opacity = (0.86 + 0.14 * prog(local, 0, 0.08)).toFixed(2);
    box.style.transform = `translateY(${((1 - easeOutCubic(prog(local, 0, 0.14))) * 8).toFixed(1)}px)`;
    box.style.borderColor = accent + 'CC';
    box.innerHTML = cue.words.map((w, i) => {
      if (i === resolvedIdx) {
        const lightBg = (accent === '#FBBF24' || accent === '#EAB308' || accent === '#F59E0B');
        return `<span class="cw" style="background:${accent};color:${lightBg ? '#0F172A' : '#FFFFFF'};">${esc(w.text)}</span>`;
      }
      return `<span class="cw" style="color:${i < resolvedIdx ? '#FFFFFF' : 'rgba(255,255,255,0.62)'};">${esc(w.text)}</span>`;
    }).join('');
  }

  window.setTime = function (t) {
    const payload = STATE.payload;
    if (!payload || !STATE.sceneNodes.length) return;
    const total = Math.max(1, payload.totalDurationSec || 1);
    const time = clamp(t, 0, total);

    let activeIdx = STATE.sceneNodes.findIndex(n => time >= n.entry.startSec && time < n.entry.endSec);
    if (activeIdx === -1) activeIdx = STATE.sceneNodes.length - 1;
    const activeNode = STATE.sceneNodes[activeIdx];
    const activeLt = Math.max(0, time - activeNode.entry.startSec);
    const activeDur = activeNode.dur;
    const cueInfo = resolveActiveCue(activeNode, activeLt);

    const topFill = document.getElementById('top-progress-fill');
    if (topFill) {
      topFill.style.width = `${(time / total * 100).toFixed(2)}%`;
      topFill.style.background = `linear-gradient(90deg, ${activeNode.isAltAmber ? '#0F172A' : activeNode.accent}, #38BDF8)`;
    }

    const isLand = document.getElementById('stage').classList.contains('landscape');

    STATE.sceneNodes.forEach((n, i) => {
      const start = n.entry.startSec;
      const end = n.entry.endSec;
      const visible = (time >= start - 0.30 && time <= end + 0.30) || i === activeIdx;
      n.el.style.display = visible ? 'block' : 'none';
      if (!visible) return;

      const lt = Math.max(0, time - start);
      const dur = n.dur;
      const phase = clamp(lt / dur);
      const isEntering = i > 0 && time < start + 0.36;

      if (isEntering) {
        const p = easeInOutCubic(prog(time, start - 0.10, 0.42));
        if (n.style === 'PAPER_COLLAGE' || n.style === 'VINTAGE_EDITORIAL') n.el.style.clipPath = `inset(0 0 ${(1 - p) * 100}% 0)`;
        else if (n.style === 'PRODUCT_SAAS') n.el.style.clipPath = `circle(${p * 140}% at 50% 50%)`;
        else n.el.style.clipPath = `inset(0 ${(1 - p) * 100}% 0 0)`;
      } else {
        n.el.style.clipPath = 'none';
      }

      // 100% Rock-steady stage (zero wobble, zero camera shake!)
      n.el.style.transform = 'none';
      n.el.style.opacity = i === activeIdx ? 1 : 0.92;

      // Living style backgrounds
      if (n.style === 'NIGHT_TO_DAWN') {
        const skyP = easeInOutCubic(clamp(time / total));
        n.el.style.background = `linear-gradient(180deg, rgb(${Math.round(lerp(15,30,skyP))},${Math.round(lerp(23,58,skyP))},${Math.round(lerp(62,138,skyP))}) 0%, rgb(${Math.round(lerp(8,251,skyP))},${Math.round(lerp(13,146,skyP))},${Math.round(lerp(36,60,skyP))}) 100%)`;
        n.el.querySelectorAll('.anim-twinkle').forEach(s => { s.setAttribute('opacity', (0.28 + 0.68 * Math.abs(Math.sin(lt * 1.9 + parseFloat(s.dataset.i || '0') * 0.8))).toFixed(2)); });
        n.el.querySelectorAll('.anim-zzz').forEach(z => {
          const zp = (lt * 0.40 + parseFloat(z.dataset.i || '0') * 0.45) % 1;
          z.setAttribute('transform', `translate(${(Math.sin(zp * Math.PI * 2) * 7).toFixed(1)}, ${(-zp * 26).toFixed(1)})`);
          z.setAttribute('opacity', Math.sin(zp * Math.PI).toFixed(2));
        });
        const nb = n.el.querySelector('.anim-night-bar');
        if (nb) nb.setAttribute('width', (40 + ((lt * 0.28) % 1) * 300).toFixed(1));
        const clk = n.el.querySelector('.anim-clock-hand');
        if (clk) clk.setAttribute('transform', `rotate(${(lt * 90) % 360} 618 90)`);
      }
      if (n.style === 'ROOM_MASCOT_QA') {
        const isDay = phase > 0.46;
        const win = n.el.querySelector('.room-window');
        const cel = n.el.querySelector('.room-celestial');
        const cloud = n.el.querySelector('.room-cloud');
        if (win) win.setAttribute('fill', isDay ? '#7DD3FC' : '#1E293B');
        if (cel) { cel.setAttribute('fill', isDay ? '#FACC15' : '#FEF08A'); cel.setAttribute('cy', (885 - Math.sin(phase * Math.PI) * 50).toFixed(1)); }
        if (cloud) cloud.setAttribute('transform', `translate(${(Math.sin(lt * 0.35) * 28).toFixed(1)}, 0)`);
        const blink = (lt % 3.1) > 2.94;
        n.el.querySelectorAll('.mascot-eye').forEach(e => e.setAttribute('r', blink ? '1.5' : '8'));
      }

      n.el.querySelectorAll('.anim-pgrid').forEach(el => { el.style.backgroundPosition = `0 ${(lt * 76).toFixed(1)}px`; });
      n.el.querySelectorAll('.anim-stripes').forEach(el => { el.style.transform = `translateX(${(lt * 44).toFixed(1)}px)`; });
      n.el.querySelectorAll('.anim-rot-slow').forEach(el => { el.style.transform = `rotate(${(lt * 10).toFixed(1)}deg)`; });
      n.el.querySelectorAll('.anim-rot-rev').forEach(el => { el.style.transform = `rotate(${(-lt * 8).toFixed(1)}deg)`; });

      // Universal Beat-Synced Element Entrances (`data-at` = normalized 0..1 phase across the FULL shot!)
      n.el.querySelectorAll('.anim-b').forEach(el => {
        const at = parseFloat(el.dataset.at || '0');
        const p = easeOutBack(prog(phase, at, 0.085));
        const op = prog(phase, at, 0.045);
        el.style.opacity = op.toFixed(2);
        const baseRot = el.style.transform.match(/rotate\([^)]+\)/)?.[0] || '';
        el.style.transform = `${baseRot} translateY(${((1 - p) * 26).toFixed(1)}px) scale(${(0.88 + 0.12 * clamp(p, 0, 1.15)).toFixed(3)})`.trim();
      });

      // Beat-synced SVG strokes & ovals
      n.el.querySelectorAll('.anim-b-stroke, .anim-b-oval').forEach(el => {
        const len = parseFloat(el.dataset.len || '0');
        const at = parseFloat(el.dataset.at || '0.1');
        if (len > 0) el.style.strokeDashoffset = `${(len * (1 - easeInOutCubic(prog(phase, at, 0.14)))).toFixed(1)}`;
      });
      n.el.querySelectorAll('.anim-oval').forEach(el => {
        const len = parseFloat(el.dataset.len || '0');
        if (len > 0) el.style.strokeDashoffset = `${(len * (1 - easeInOutCubic(prog(phase, 0.16, 0.18)))).toFixed(1)}`;
      });
      n.el.querySelectorAll('.anim-marker').forEach(el => {
        el.style.width = `${(easeOutCubic(prog(phase, 0.12, 0.16)) * 108).toFixed(1)}%`;
      });

      // HERO_HOOK / ORBITAL_APP_HUB Phase B Progress Meter Wipe
      n.el.querySelectorAll('.orb-phase-b').forEach(pb => {
        const split = parseFloat(pb.dataset.split || '0.60');
        const wp = easeInOutCubic(prog(phase, split, 0.09));
        pb.style.clipPath = `inset(${(1 - wp) * 100}% 0 0 0)`;
        pb.style.display = phase >= split - 0.01 ? 'flex' : 'none';
        pb.querySelectorAll('.anim-orb-meter').forEach((m, mi) => {
          const pct = parseFloat(m.dataset.pct || '85');
          const mp = easeOutBack(prog(phase, split + 0.06 + mi * 0.08, 0.08));
          m.style.opacity = prog(phase, split + 0.05 + mi * 0.08, 0.04);
          m.style.transform = `translateY(${((1 - mp) * 20).toFixed(1)}px)`;
          const fill = m.querySelector('.orb-meter-fill');
          if (fill) fill.style.width = `${(easeOutCubic(prog(phase, split + 0.09 + mi * 0.08, 0.14)) * pct).toFixed(1)}%`;
        });
      });

      // NODE_CONNECTOR / KINETIC_FLOW_BOARD Push-Up Mockup!
      n.el.querySelectorAll('.anim-wire-dot').forEach(el => {
        const p = (lt * 0.72) % 1;
        el.setAttribute('cx', (550 - p * 160).toFixed(1));
        el.setAttribute('cy', (120 - Math.sin(p * Math.PI) * 58).toFixed(1));
      });
      n.el.querySelectorAll('.kb-push-group').forEach(grp => {
        const pushAt = parseFloat(grp.dataset.push || '0.62');
        const pp = easeInOutCubic(prog(phase, pushAt, 0.10));
        const shift = isLand ? -160 : -230;
        const sc = 1 - 0.24 * pp;
        grp.style.transform = `translateY(${(pp * shift).toFixed(1)}px) scale(${sc.toFixed(3)})`;
      });
      n.el.querySelectorAll('.kb-push-panel').forEach(panel => {
        const pushAt = parseFloat(panel.dataset.push || '0.62');
        const pp = easeOutBack(prog(phase, pushAt + 0.02, 0.12));
        panel.style.opacity = prog(phase, pushAt, 0.06);
        panel.style.transform = `translateX(-50%) translateY(${((1 - pp) * 110).toFixed(1)}%)`;
        const pf = panel.querySelector('.anim-push-prog');
        if (pf) pf.style.width = `${(easeOutCubic(prog(phase, pushAt + 0.10, 0.22)) * 100).toFixed(1)}%`;
      });

      // TIMELINE_STEPS / CHECKLIST_NOTE -> LIVE_TYPING_BLUEPRINT
      n.el.querySelectorAll('.anim-bp-dot').forEach(d => {
        const a = lt * 1.8;
        d.setAttribute('cx', (130 + Math.cos(a) * 102).toFixed(1));
        d.setAttribute('cy', (130 + Math.sin(a) * 102).toFixed(1));
      });
      n.el.querySelectorAll('.bp-phase-b').forEach(pb => {
        const split = parseFloat(pb.dataset.split || '0.32');
        const wp = easeInOutCubic(prog(phase, split, 0.09));
        pb.style.clipPath = `inset(0 ${(1 - wp) * 100}% 0 0)`;
        pb.style.display = phase >= split - 0.01 ? 'flex' : 'none';
        const tw = pb.querySelector('.anim-typewriter');
        if (tw) {
          const full = tw.dataset.text || '';
          const tp = clamp((phase - (split + 0.06)) / 0.34, 0, 1);
          const count = Math.floor(full.length * tp);
          tw.textContent = full.slice(0, count);
        }
        pb.querySelectorAll('.anim-bp-tag').forEach((tg, ti) => {
          const ta = split + 0.16 + ti * 0.09;
          const tp = easeOutBack(prog(phase, ta, 0.07));
          tg.style.opacity = prog(phase, ta, 0.04);
          tg.style.transform = `translateY(${((1 - tp) * 18).toFixed(1)}px)`;
        });
      });

      // SPLIT_TABLET_DIFF bubbles, diff/comparison lines & approval flip
      const clickTime = Math.min(Math.max(2.4, dur * 0.64), dur - 0.85);
      n.el.querySelectorAll('.anim-chat-b').forEach((cb, ci) => {
        const bp = easeOutBack(prog(phase, 0.10 + ci * 0.14, 0.09));
        cb.style.opacity = prog(phase, 0.10 + ci * 0.14, 0.05);
        cb.style.transform = `translateY(${((1 - bp) * 16).toFixed(1)}px)`;
      });
      n.el.querySelectorAll('.anim-prog').forEach(pf => {
        pf.style.width = `${(easeInOutCubic(prog(lt, 0.7, Math.max(1.0, clickTime - 0.9))) * 100).toFixed(1)}%`;
      });
      n.el.querySelectorAll('.anim-diff-line').forEach((dl, di) => {
        const dp = easeOutCubic(prog(phase, 0.12 + di * 0.08, 0.07));
        dl.style.opacity = dp;
        dl.style.transform = `translateX(${((1 - dp) * 18).toFixed(1)}px)`;
      });
      const approved = lt >= clickTime + 0.08;
      n.el.querySelectorAll('.anim-approval-bar').forEach(bar => {
        const bp = easeOutBack(prog(phase, 0.18, 0.10));
        bar.style.opacity = prog(phase, 0.18, 0.06);
        bar.style.transform = `translateY(${((1 - bp) * 20).toFixed(1)}px)`;
        bar.style.borderColor = approved ? '#10B981' : '#FBBF24';
      });
      n.el.querySelectorAll('.anim-ap-title').forEach(tEl => {
        tEl.textContent = approved ? 'تأیید و اجرا شد!' : 'منتظر تأیید شما';
        tEl.style.color = approved ? '#6EE7B7' : '#FFFFFF';
      });
      n.el.querySelectorAll('.anim-ap-btn').forEach(btn => {
        btn.textContent = approved ? 'تأیید شد ✓' : 'تأیید و اجرا';
        btn.style.background = approved ? '#10B981' : '#FBBF24';
        btn.style.color = approved ? '#FFFFFF' : '#0F172A';
        btn.style.boxShadow = approved ? '0 0 0 8px rgba(16,185,129,0.28)' : '0 10px 26px rgba(251,191,36,0.35)';
        btn.style.transform = `scale(${(lt >= clickTime - 0.04 && lt < clickTime + 0.14) ? 0.92 : 1})`;
      });

      // CHART_METRICS count-up numbers + bars + equalizer
      n.el.querySelectorAll('.anim-bar').forEach((el, bi) => {
        const target = parseFloat(el.dataset.h || '60');
        const surge = easeOutBack(prog(phase, 0.12 + bi * 0.12, 0.16));
        el.style.height = `${clamp(target * surge, 0, 100).toFixed(1)}%`;
      });
      n.el.querySelectorAll('.anim-bar-num').forEach((el, bi) => {
        const raw = el.dataset.raw || '';
        const parsed = parseNumericMetric(raw);
        if (parsed) {
          const np = easeOutCubic(prog(phase, 0.12 + bi * 0.12, 0.18));
          const val = parsed.isFloat ? (parsed.num * np).toFixed(1) : String(Math.round(parsed.num * np));
          el.textContent = toFaNum(`${parsed.prefix}${val}${parsed.suffix}`);
        }
      });
      n.el.querySelectorAll('.anim-wave').forEach(el => {
        const wi = parseFloat(el.dataset.i || '0');
        const h = 14 + Math.abs(Math.sin(lt * 5.2 + wi * 0.75)) * 42;
        el.setAttribute('height', h.toFixed(1));
        el.setAttribute('y', ((72 - h) / 2).toFixed(1));
      });

      // COMMENT_QA typing dots -> reply snap
      const replyAt = Math.min(2.0, dur * 0.30);
      n.el.querySelectorAll('.anim-typing').forEach(tbox => {
        const showTyping = lt >= 0.40 && lt < replyAt;
        tbox.style.display = showTyping ? 'inline-flex' : 'none';
        if (showTyping) tbox.querySelectorAll('span').forEach((dot, di) => { dot.style.transform = `translateY(${(Math.sin(lt * 9.5 - di * 1.1) * 6).toFixed(1)}px)`; });
      });
      n.el.querySelectorAll('.anim-reply-card').forEach(rc => {
        const rp = easeOutBack(prog(lt, replyAt, 0.40));
        rc.style.opacity = prog(lt, replyAt, 0.16);
        rc.style.transform = `rotate(-0.8deg) translateY(${((1 - rp) * 26).toFixed(1)}px)`;
      });

      // QUOTE_STAMP bounce (zero shake!)
      const stampAt = Math.min(1.9, dur * 0.34);
      n.el.querySelectorAll('.anim-stamp').forEach(el => {
        const sp = easeOutBack(prog(lt, stampAt, 0.34));
        el.style.transform = `rotate(-12deg) scale(${sp.toFixed(3)})`;
        el.style.opacity = prog(lt, stampAt, 0.12);
      });
      n.el.querySelectorAll('.anim-burst').forEach(el => {
        const bp = prog(lt, stampAt + 0.05, 0.48);
        el.style.opacity = (bp > 0 && bp < 1 ? (1 - bp) * 0.9 : 0).toFixed(2);
        el.style.transform = `scale(${(0.65 + bp * 0.55).toFixed(3)})`;
      });

      // OUTRO_CTA kinetic poster words + summary pills -> dark curtain finale
      n.el.querySelectorAll('.anim-poster-w').forEach((pw, wi) => {
        const pp = easeOutBack(prog(phase, 0.03 + wi * 0.06, 0.08));
        pw.style.opacity = prog(phase, 0.03 + wi * 0.06, 0.04);
        pw.style.transform = `translateY(${((1 - pp) * 32).toFixed(1)}px) scale(${(0.84 + 0.16 * clamp(pp, 0, 1.1)).toFixed(3)})`;
      });
      n.el.querySelectorAll('.anim-amber-row').forEach((row, si) => {
        const sp = easeOutBack(prog(phase, 0.18 + si * 0.07, 0.08));
        row.style.opacity = prog(phase, 0.18 + si * 0.07, 0.04);
        row.style.transform = `translateY(${((1 - sp) * 20).toFixed(1)}px)`;
      });
      n.el.querySelectorAll('.anim-outro-dark').forEach(dk => {
        const hasSum = dk.dataset.hasSummary === '1';
        if (hasSum) {
          const wp = easeInOutCubic(prog(phase, 0.46, 0.10));
          dk.style.clipPath = `inset(${(1 - wp) * 100}% 0 0 0)`;
        }
        const cta = dk.querySelector('.anim-cta');
        if (cta) {
          const cs = hasSum ? dur * 0.56 : 0.30;
          const pulse = lt > cs + 0.55 ? 1 + 0.04 * Math.sin((lt - cs - 0.55) * 5.5) : 1;
          cta.style.transform = `scale(${(easeOutBack(prog(lt, cs, 0.42)) * pulse).toFixed(3)})`;
        }
      });
    });

    // Top HUD
    const pill = document.getElementById('hud-pill');
    const showPill = payload.showHeaderPill !== false && Boolean(payload.headerLabel);
    pill.style.display = showPill ? 'inline-block' : 'none';
    const isLightHud = (activeNode.style === 'MINIMAL_BLUEPRINT' || activeNode.style === 'CREAM_GRID_EDU' || activeNode.style === 'PAPER_COLLAGE' || activeNode.style === 'ROOM_MASCOT_QA' || activeNode.style === 'VINTAGE_EDITORIAL' || (activeNode.style === 'MINT_MINIMAL_TALKING' && !STATE.hasBgFrame) || activeNode.isAltAmber)
      && !(activeNode.layout === 'OUTRO_CTA' && (activeDur < 4.4 || activeLt / activeDur >= 0.46));
    if (showPill) {
      pill.textContent = payload.headerLabel;
      pill.style.color = isLightHud ? '#0F172A' : '#F8FAFC';
      pill.style.background = isLightHud ? 'rgba(255,255,255,0.85)' : 'rgba(15,23,42,0.75)';
      pill.style.borderColor = isLightHud ? 'rgba(15,23,42,0.2)' : 'rgba(255,255,255,0.24)';
    }

    const timeBadge = document.getElementById('time-badge');
    if (activeNode.entry.timeLabel) {
      timeBadge.style.display = 'inline-block';
      timeBadge.textContent = activeNode.entry.timeLabel;
      timeBadge.style.background = activeNode.accent;
      timeBadge.style.color = isLightHud ? '#FFFFFF' : '#0F172A';
    } else {
      timeBadge.style.display = 'none';
    }

    const dotTotal = Math.min(STATE.sceneNodes.length, 10);
    const activeDot = Math.floor((activeIdx / Math.max(1, STATE.sceneNodes.length)) * dotTotal);
    for (let i = 0; i < dotTotal; i++) {
      const d = document.getElementById(`hd-${i}`);
      if (!d) continue;
      d.style.width = i === activeDot ? '48px' : '14px';
      d.style.background = i === activeDot ? activeNode.accent : (i < activeDot ? (isLightHud ? '#0F172A' : '#FFFFFF') : (isLightHud ? 'rgba(15,23,42,0.22)' : 'rgba(255,255,255,0.28)'));
    }

    // Crisp single cursor swoop + click + ripple
    const cursor = document.getElementById('cursor');
    const ring = document.getElementById('tap-ring');
    if (activeNode.layout === 'SPLIT_TABLET_DIFF') {
      const clickT = Math.min(Math.max(2.4, activeDur * 0.64), activeDur - 0.85);
      const startMove = clickT - 0.72;
      if (activeLt >= startMove && activeLt <= clickT + 0.95) {
        const mp = easeInOutCubic(prog(activeLt, startMove, 0.70));
        const endX = isLand ? 435 : 205;
        const endY = isLand ? 868 : 1295;
        const tapP = activeLt >= clickT ? prog(activeLt, clickT, 0.55) : 0;
        cursor.style.display = 'block';
        cursor.style.left = `${(endX + 260 * (1 - mp)).toFixed(1)}px`;
        cursor.style.top = `${(endY + 180 * (1 - mp)).toFixed(1)}px`;
        cursor.style.transform = `scale(${tapP > 0 && tapP < 0.35 ? 0.84 : 1})`;
        if (tapP > 0 && tapP < 1) {
          ring.style.display = 'block'; ring.style.left = `${endX + 6}px`; ring.style.top = `${endY + 6}px`; ring.style.borderColor = '#10B981';
          ring.style.transform = `translate(-50%, -50%) scale(${(0.25 + tapP * 1.45).toFixed(2)})`; ring.style.opacity = (1 - tapP).toFixed(2);
        } else ring.style.display = 'none';
      } else { cursor.style.display = 'none'; ring.style.display = 'none'; }
    } else if (activeNode.layout === 'OUTRO_CTA') {
      const hasSum = activeDur >= 4.4;
      const clickT = Math.min(activeDur - 0.75, hasSum ? activeDur * 0.78 : Math.max(1.3, activeDur * 0.60));
      const startMove = clickT - 0.70;
      if (activeLt >= startMove && activeLt <= activeDur) {
        const mp = easeInOutCubic(prog(activeLt, startMove, 0.68));
        const endX = isLand ? 960 : 540;
        const endY = isLand ? 680 : 1140;
        const tapP = activeLt >= clickT ? prog(activeLt, clickT, 0.55) : 0;
        cursor.style.display = 'block';
        cursor.style.left = `${(endX + 240 * (1 - mp)).toFixed(1)}px`;
        cursor.style.top = `${(endY + 210 * (1 - mp)).toFixed(1)}px`;
        cursor.style.transform = `scale(${tapP > 0 && tapP < 0.35 ? 0.84 : 1})`;
        if (tapP > 0 && tapP < 1) {
          ring.style.display = 'block'; ring.style.left = `${endX + 6}px`; ring.style.top = `${endY + 6}px`; ring.style.borderColor = '#FBBF24';
          ring.style.transform = `translate(-50%, -50%) scale(${(0.25 + tapP * 1.45).toFixed(2)})`; ring.style.opacity = (1 - tapP).toFixed(2);
        } else ring.style.display = 'none';
      } else { cursor.style.display = 'none'; ring.style.display = 'none'; }
    } else {
      cursor.style.display = 'none'; ring.style.display = 'none';
    }

    updateCaption(activeNode, activeLt, cueInfo);
  };
})();
