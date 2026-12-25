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

  // Crisp inline SVG icon library (zero emojis!)
  const ICONS = {
    bolt: c => `<svg width="38" height="38" viewBox="0 0 24 24" fill="none"><path d="M13 2L4 14h7l-1 8 9-12h-7l1-8z" stroke="${c}" stroke-width="2.2" stroke-linejoin="round" fill="${c}22"/></svg>`,
    check: c => `<svg width="32" height="32" viewBox="0 0 24 24" fill="none"><path d="M5 13l4 4L19 7" stroke="${c}" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
    spark: c => `<svg width="38" height="38" viewBox="0 0 24 24" fill="none"><path d="M12 2l2.6 7.4L22 12l-7.4 2.6L12 22l-2.6-7.4L2 12l7.4-2.6L12 2z" fill="${c}"/></svg>`,
    cloud: c => `<svg width="46" height="46" viewBox="0 0 24 24" fill="none"><path d="M6.5 19H18a4 4 0 0 0 .5-7.97A6 6 0 0 0 6.8 9.2 4.5 4.5 0 0 0 6.5 19Z" stroke="${c}" stroke-width="2.2" stroke-linejoin="round"/></svg>`,
    device: c => `<svg width="44" height="44" viewBox="0 0 24 24" fill="none"><rect x="3" y="4" width="18" height="12" rx="2" stroke="${c}" stroke-width="2.2"/><path d="M2 20H22" stroke="${c}" stroke-width="2.2" stroke-linecap="round"/></svg>`,
    chart: c => `<svg width="40" height="40" viewBox="0 0 24 24" fill="none"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2" stroke="${c}" stroke-width="2.4" stroke-linecap="round"/></svg>`,
    chat: c => `<svg width="38" height="38" viewBox="0 0 24 24" fill="none"><path d="M21 15a2 2 0 0 1-2 2H8l-5 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v10z" stroke="${c}" stroke-width="2.2" stroke-linejoin="round"/></svg>`,
    play: c => `<svg width="34" height="34" viewBox="0 0 24 24" fill="none"><path d="M5 3.5v17l14.5-8.5L5 3.5z" fill="${c}"/></svg>`,
    star: c => `<svg width="36" height="36" viewBox="0 0 24 24" fill="none"><path d="M12 3l2.9 5.9 6.5.9-4.7 4.6 1.1 6.5L12 17.8 6.2 20.9l1.1-6.5L2.6 9.8l6.5-.9L12 3z" stroke="${c}" stroke-width="2" fill="${c}33" stroke-linejoin="round"/></svg>`
  };

  function iconFor(idx, color) {
    const keys = ['spark', 'bolt', 'chart', 'cloud', 'device', 'chat', 'star'];
    return ICONS[keys[idx % keys.length]](color);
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

  let STATE = {
    payload: null,
    sceneNodes: [],
    overlayUrls: {},
    hasBgFrame: false
  };

  function resolveStyle(scene, idx, payload) {
    if (scene.v2Style && STYLE_ACCENTS[scene.v2Style]) return scene.v2Style;
    const base = STYLE_ACCENTS[payload.defaultStyle] ? payload.defaultStyle : 'PRODUCT_SAAS';
    if (!payload.autoMixStyles) return base;
    const startIdx = Math.max(0, STYLE_ORDER.indexOf(base));
    return STYLE_ORDER[(startIdx + idx) % STYLE_ORDER.length];
  }

  function resolveLayout(scene, idx, total) {
    if (scene.v2Layout && scene.v2Layout !== 'AUTO') return scene.v2Layout;
    if (idx === total - 1) return 'OUTRO_CTA';
    const tpl = String(scene.template || '').toUpperCase();
    if (tpl.includes('OUTRO') || tpl.includes('CTA') || tpl.includes('FOLLOW')) return 'OUTRO_CTA';
    if (tpl.includes('CHART') || tpl.includes('METRIC') || tpl.includes('STAT') || tpl.includes('KPI') || tpl.includes('DONUT') || tpl.includes('BAR') || tpl.includes('GROWTH')) return 'CHART_METRICS';
    if (tpl.includes('COMMENT') || tpl.includes('CHAT') || tpl.includes('TESTIMONIAL') || tpl.includes('QUESTION')) return 'COMMENT_QA';
    if (tpl.includes('CHECKLIST') || tpl.includes('PROS_CONS') || tpl.includes('FEATURE')) return 'CHECKLIST_NOTE';
    if (tpl.includes('TIMELINE') || tpl.includes('STEPS') || tpl.includes('PROCESS')) return 'TIMELINE_STEPS';
    if (tpl.includes('QUOTE') || tpl.includes('MYTH') || tpl.includes('WARNING')) return 'QUOTE_STAMP';
    if (tpl.includes('HUB') || tpl.includes('DUAL') || tpl.includes('PIPELINE') || tpl.includes('NEURAL') || tpl.includes('COMPARE') || tpl.includes('VS') || tpl.includes('BEFORE')) return 'NODE_CONNECTOR';
    if (tpl.includes('CODE') || tpl.includes('APP') || tpl.includes('MOCKUP') || tpl.includes('HUD')) return 'SPLIT_TABLET_DIFF';
    const cycle = ['HERO_HOOK', 'SPLIT_TABLET_DIFF', 'NODE_CONNECTOR', 'CHECKLIST_NOTE', 'CHART_METRICS', 'TIMELINE_STEPS', 'COMMENT_QA', 'QUOTE_STAMP'];
    return idx === 0 ? 'HERO_HOOK' : cycle[(idx - 1) % cycle.length];
  }

  function buildBgDecor(style, isAltAmber) {
    if (style === 'MINIMAL_BLUEPRINT') {
      return `<div class="bg-dots"></div>
        <div class="bp-orbit-ring" style="width:420px;height:420px;top:-110px;left:-110px;"></div>
        <div class="bp-orbit-ring" style="width:520px;height:520px;bottom:140px;right:-170px;"></div>`;
    }
    if (style === 'PRODUCT_SAAS') {
      if (isAltAmber) return `<div class="diag-stripes anim-stripes"></div>`;
      return `<div class="persp-wrap"><div class="persp-grid anim-pgrid"></div></div>`;
    }
    if (style === 'CREAM_GRID_EDU') return `<div class="bg-sq-grid anim-sqgrid"></div>`;
    if (style === 'PAPER_COLLAGE') return `<div class="bg-halftone anim-half"></div>`;
    if (style === 'NIGHT_TO_DAWN') {
      const stars = Array.from({ length: 42 }, (_, i) => {
        const x = ((i * 73) % 100);
        const y = ((i * 41) % 58);
        const r = 1.6 + (i % 3) * 1.1;
        return `<circle cx="${x}%" cy="${y}%" r="${r}" fill="#FFFFFF" opacity="${0.35 + (i % 4) * 0.16}"/>`;
      }).join('');
      return `<svg class="anim-stars" style="position:absolute;inset:0;width:100%;height:100%;pointer-events:none;">${stars}</svg>
        <div class="anim-sleep-scene">
          <svg width="720" height="132" viewBox="0 0 720 132" fill="none">
            <rect x="70" y="88" width="580" height="28" rx="10" fill="#334155"/>
            <rect x="92" y="68" width="120" height="32" rx="12" fill="#E2E8F0"/>
            <circle class="mascot-head" cx="152" cy="56" r="24" fill="#FDE68A"/>
            <rect x="190" y="56" width="380" height="44" rx="18" fill="#2563EB"/>
            <rect x="572" y="52" width="76" height="48" rx="12" fill="#0F172A" stroke="#F59E0B" stroke-width="3"/>
            <circle cx="610" cy="76" r="12" stroke="#F59E0B" stroke-width="2.5"/>
            <path d="M610 76v-7M610 76h6" stroke="#F59E0B" stroke-width="2.5" stroke-linecap="round"/>
          </svg>
        </div>`;
    }
    if (style === 'ROOM_MASCOT_QA') {
      return `<div class="room-stage">
        <svg viewBox="0 660 1080 610" preserveAspectRatio="xMidYMax meet" style="width:100%;height:100%;">
          <!-- Window showing day/night -->
          <rect x="90" y="780" width="230" height="270" rx="14" class="room-window" fill="#1E293B" stroke="#78350F" stroke-width="14"/>
          <circle class="room-celestial" cx="180" cy="865" r="28" fill="#FDE047"/>
          <line x1="205" y1="780" x2="205" y2="1050" stroke="#78350F" stroke-width="8"/>
          <line x1="90" y1="915" x2="320" y2="915" stroke="#78350F" stroke-width="8"/>
          <!-- Bookshelf -->
          <rect x="780" y="700" width="220" height="540" rx="10" fill="#78350F" stroke="#451A03" stroke-width="8"/>
          <rect x="802" y="735" width="38" height="100" rx="4" fill="#EF4444"/>
          <rect x="846" y="750" width="32" height="85" rx="4" fill="#3B82F6"/>
          <rect x="884" y="730" width="40" height="105" rx="4" fill="#10B981"/>
          <rect x="930" y="745" width="46" height="90" rx="4" fill="#F59E0B"/>
          <rect x="800" y="838" width="180" height="14" fill="#451A03"/>
          <rect x="806" y="895" width="44" height="100" rx="4" fill="#8B5CF6"/>
          <rect x="858" y="910" width="54" height="85" rx="4" fill="#EC4899"/>
          <rect x="800" y="998" width="180" height="14" fill="#451A03"/>
          <!-- Friendly Mascot behind desk -->
          <g class="room-mascot" transform="translate(540, 1140)">
            <rect x="-78" y="-110" width="156" height="180" rx="68" fill="#FFFFFF" stroke="#1E1B4B" stroke-width="8"/>
            <rect x="-78" y="-66" width="156" height="26" fill="#EF4444" stroke="#1E1B4B" stroke-width="4"/>
            <path d="M74 -58 L112 -74 L106 -44 Z" fill="#EF4444" stroke="#1E1B4B" stroke-width="4"/>
            <circle cx="-26" cy="-16" r="8" fill="#1E1B4B" class="mascot-eye"/>
            <circle cx="26" cy="-16" r="8" fill="#1E1B4B" class="mascot-eye"/>
            <path d="M-16 14 Q0 28 16 14" stroke="#1E1B4B" stroke-width="6" fill="none" stroke-linecap="round"/>
          </g>
          <!-- Desk -->
          <rect x="290" y="1210" width="500" height="28" rx="8" fill="#92400E" stroke="#451A03" stroke-width="6"/>
          <rect x="595" y="1142" width="132" height="68" rx="10" fill="#334155" stroke="#0F172A" stroke-width="6"/>
        </svg>
      </div>`;
    }
    if (style === 'VINTAGE_EDITORIAL') {
      return `<div style="position:absolute;inset:28px;border:3px solid rgba(28,25,23,0.22);pointer-events:none;"></div>
        <div style="position:absolute;inset:40px;border:1.5px solid rgba(28,25,23,0.12);pointer-events:none;"></div>`;
    }
    return '';
  }

  function buildBodyMarkup(scene, layout, style, idx, accent) {
    const cards = Array.isArray(scene.cards) ? scene.cards : [];
    const safeCard = (i, defTitle, defSub = '') => cards[i] || { title: defTitle, subtitle: defSub, badge: '' };
    const overlayImg = STATE.overlayUrls[idx]
      ? `<img class="overlay-photo anim-item" data-delay="0.55" src="${STATE.overlayUrls[idx]}" alt="" />`
      : '';

    const useOval = (style === 'MINIMAL_BLUEPRINT' || style === 'CREAM_GRID_EDU' || style === 'PAPER_COLLAGE');
    const hlHtml = highlightText(scene.headline || '', scene.highlightWord || '', useOval, accent);
    const subHtml = scene.subheadline ? `<div class="subheadline anim-item" data-delay="0.28">${esc(scene.subheadline)}</div>` : '';

    if (layout === 'HERO_HOOK') {
      const chips = [0, 1].filter(i => i < cards.length || i === 0).map(i => {
        const c = safeCard(i, i === 0 ? 'سریع و هوشمند' : 'کیفیت حرفه‌ای');
        return `<div class="clean-card anim-item" data-delay="${0.7 + i * 0.25}" style="padding:16px 32px;border-radius:999px;display:flex;align-items:center;gap:12px;font-size:30px;font-weight:900;">
          ${iconFor(i, accent)} <span>${esc(c.title)}</span>
        </div>`;
      }).join('');
      const heroGraphic = overlayImg || `
        <svg class="anim-hero-svg" width="440" height="400" viewBox="0 0 440 400" fill="none">
          <circle cx="220" cy="200" r="176" stroke="${accent}" stroke-width="3" stroke-dasharray="10 10" opacity="0.45"/>
          <circle class="anim-stroke" cx="220" cy="200" r="142" stroke="${accent}" stroke-width="5" stroke-linecap="round"/>
          <rect class="anim-stroke" x="115" y="72" width="210" height="256" rx="30" stroke="currentColor" stroke-width="6" fill="var(--card-bg)"/>
          <rect class="anim-stroke" x="148" y="128" width="144" height="76" rx="14" stroke="${accent}" stroke-width="4" fill="${accent}18"/>
          <line class="anim-stroke" x1="148" y1="234" x2="292" y2="234" stroke="currentColor" stroke-width="5" stroke-linecap="round" opacity="0.4"/>
          <line class="anim-stroke" x1="148" y1="264" x2="246" y2="264" stroke="currentColor" stroke-width="5" stroke-linecap="round" opacity="0.25"/>
          <circle class="anim-orbit-dot" cx="362" cy="200" r="12" fill="${accent}"/>
        </svg>`;
      return `<div class="kicker-pill anim-item" data-delay="0.05">${esc(scene.timeLabel || 'نکته کلیدی')}</div>
        <div class="headline anim-item" data-delay="0.12">${hlHtml}</div>
        ${heroGraphic}
        ${subHtml}
        <div style="display:flex;flex-wrap:wrap;justify-content:center;gap:18px;">${chips}</div>`;
    }

    if (layout === 'SPLIT_TABLET_DIFF') {
      const c0 = safeCard(0, 'تحلیل سناریو', 'ساخت ساختار صحنه‌ها');
      const c1 = safeCard(1, 'رندر مدرن', 'انیمیشن پیوسته و تمیز');
      const c2 = safeCard(2, 'تأیید نهایی', 'آماده انتشار');
      return `<div class="headline anim-item" data-delay="0.1">${hlHtml}</div>
        <div class="tablet-mock anim-item" data-delay="0.24">
          <div style="display:flex;justify-content:space-between;font-size:21px;color:#94A3B8;font-weight:700;padding:0 12px 10px;border-bottom:1px solid rgba(148,163,184,0.2);">
            <span>${esc(scene.subheadline || 'پیش‌نمایش هوشمند')}</span>
            <span style="color:#10B981;">● فعال</span>
          </div>
          <div class="tablet-grid">
            <div class="tab-pane">
              <div style="font-size:24px;font-weight:900;color:#FBBF24;">${esc(c0.title)}</div>
              <div style="font-size:22px;color:#CBD5E1;line-height:1.5;">${esc(c0.subtitle || 'پردازش سریع با هوش مصنوعی')}</div>
              <div class="prog-track"><div class="prog-fill anim-prog" style="width:0%;"></div></div>
            </div>
            <div class="tab-pane">
              <div style="font-size:24px;font-weight:900;color:#34D399;">${esc(c1.title)}</div>
              <div style="font-size:22px;color:#CBD5E1;line-height:1.5;">${esc(c1.subtitle || 'آماده بررسی و خروجی')}</div>
              <div style="margin-top:auto;padding:10px 18px;border-radius:14px;background:#10B981;color:#fff;font-size:22px;font-weight:900;text-align:center;" class="anim-item" data-delay="1.15">${esc(c2.title)} ✓</div>
            </div>
          </div>
        </div>`;
    }

    if (layout === 'NODE_CONNECTOR') {
      const c0 = safeCard(0, 'مرحله اول', 'ورودی و تحلیل');
      const c1 = safeCard(1, 'نتیجه نهایی', 'خروجی دقیق و سریع');
      return `<div class="headline anim-item" data-delay="0.1">${hlHtml}</div>
        <div class="nodes-row">
          <svg viewBox="0 0 920 220" style="position:absolute;inset:0;width:100%;height:100%;overflow:visible;pointer-events:none;z-index:2;">
            <path class="anim-stroke" d="M 390 120 C 440 40, 480 40, 530 120" stroke="${accent}" stroke-width="7" stroke-dasharray="14 10" fill="none" stroke-linecap="round"/>
            <circle class="anim-wire-dot" cx="460" cy="70" r="12" fill="${accent}"/>
          </svg>
          <div class="clean-card anim-item" data-delay="0.28" style="text-align:center;transform:rotate(1.5deg);">
            <div style="width:94px;height:94px;border-radius:26px;background:${accent}22;margin:0 auto 18px;display:flex;align-items:center;justify-content:center;">${ICONS.device(accent)}</div>
            <div style="font-size:34px;font-weight:900;margin-bottom:10px;">${esc(c0.title)}</div>
            <div style="font-size:25px;font-weight:700;color:var(--muted);line-height:1.45;">${esc(c0.subtitle)}</div>
          </div>
          <div class="clean-card anim-item" data-delay="0.52" style="text-align:center;transform:rotate(-1.5deg);">
            <div style="width:94px;height:94px;border-radius:26px;background:#10B98122;margin:0 auto 18px;display:flex;align-items:center;justify-content:center;">${ICONS.cloud('#10B981')}</div>
            <div style="font-size:34px;font-weight:900;margin-bottom:10px;">${esc(c1.title)}</div>
            <div style="font-size:25px;font-weight:700;color:var(--muted);line-height:1.45;">${esc(c1.subtitle)}</div>
          </div>
        </div>
        ${subHtml}`;
    }

    if (layout === 'CHECKLIST_NOTE' || layout === 'TIMELINE_STEPS') {
      const items = (cards.length ? cards : [
        { title: 'گام اول: طراحی دقیق' },
        { title: 'گام دوم: صوت و زیرنویس' },
        { title: 'گام سوم: خروجی حرفه‌ای' }
      ]).slice(0, 4);
      const isPaper = (style === 'PAPER_COLLAGE' || style === 'CREAM_GRID_EDU');
      const rows = items.map((c, i) => `
        <div class="list-row anim-item" data-delay="${0.4 + i * 0.34}">
          <div class="list-badge">${layout === 'TIMELINE_STEPS' ? toFaNum(i + 1) : ICONS.check('#FFFFFF')}</div>
          <div>
            <div>${esc(c.title)}</div>
            ${c.subtitle ? `<div style="font-size:24px;font-weight:400;color:var(--muted);">${esc(c.subtitle)}</div>` : ''}
          </div>
        </div>`).join('');
      const boxCls = isPaper ? 'torn-strip' : 'clean-card';
      const tapes = isPaper ? `<div class="tape-bar" style="right:64px;transform:rotate(-7deg);"></div><div class="tape-bar" style="left:64px;transform:rotate(6deg);"></div>` : '';
      return `<div class="headline anim-item" data-delay="0.1">${hlHtml}</div>
        <div class="${boxCls} stack-list anim-item" data-delay="0.25" style="${isPaper ? 'transform:rotate(-1deg);' : ''}">
          ${tapes}${rows}
        </div>`;
    }

    if (layout === 'CHART_METRICS') {
      const bars = (cards.length >= 2 ? cards : [
        { title: '۲۵٪', subtitle: 'شروع' },
        { title: '۵۵٪', subtitle: 'رشد' },
        { title: '۸۰٪', subtitle: 'شتاب' },
        { title: '۱۰۰٪', subtitle: 'نتیجه' }
      ]).slice(0, 4);
      const heights = [38, 62, 82, 100];
      const barHtml = bars.map((c, i) => {
        const h = heights[i % heights.length];
        return `<div class="bar-col">
          <div style="font-size:24px;font-weight:900;color:var(--accent);text-align:center;line-height:1.2;">${esc(c.title)}</div>
          <div class="bar-rect anim-bar" data-h="${h}" style="height:0%;"></div>
          <div style="font-size:20px;font-weight:700;color:var(--muted);text-align:center;line-height:1.2;">${esc(c.subtitle || toFaNum(i + 1))}</div>
        </div>`;
      }).join('');
      const waveBars = Array.from({ length: 18 }, (_, i) => `<rect class="anim-wave" data-i="${i}" x="${i * 22}" y="20" width="10" height="32" rx="5" fill="${accent}"/>`).join('');
      return `<div class="headline anim-item" data-delay="0.08">${hlHtml}</div>
        <div class="clean-card chart-wrap anim-item" data-delay="0.25">${barHtml}</div>
        <svg width="396" height="58" viewBox="0 0 396 72" style="margin-top:2px;">${waveBars}</svg>
        ${subHtml}`;
    }

    if (layout === 'COMMENT_QA') {
      const q = safeCard(0, 'سوال مخاطب', scene.subheadline || 'این ابزار چطور کار می‌کنه؟');
      const a = safeCard(1, 'پاسخ سریع', 'خیلی ساده؛ کافیه موضوع رو بنویسی تا خودش بسازه.');
      return `<div style="display:flex;flex-direction:column;gap:40px;width:100%;max-width:860px;">
        <div class="clean-card anim-item" data-delay="0.12" style="border-color:${accent};align-self:flex-start;width:92%;">
          <div style="font-size:22px;font-weight:700;color:${accent};margin-bottom:8px;">${esc(q.title)}</div>
          <div style="font-size:30px;font-weight:900;line-height:1.42;">${esc(q.subtitle || scene.headline)}</div>
        </div>
        <div class="torn-strip anim-item" data-delay="0.58" style="align-self:flex-end;width:94%;transform:rotate(-1deg);">
          <div class="tape-bar" style="right:48px;transform:rotate(-6deg);"></div>
          <div class="tape-bar" style="left:48px;transform:rotate(5deg);"></div>
          <div style="font-size:22px;font-weight:700;color:#DC2626;margin-bottom:8px;">${esc(a.title)}</div>
          <div style="font-size:32px;font-weight:900;line-height:1.42;">${esc(a.subtitle || scene.subheadline || scene.headline)}</div>
        </div>
      </div>`;
    }

    if (layout === 'QUOTE_STAMP') {
      return `${overlayImg}
        <div class="clean-card anim-item" data-delay="0.15" style="max-width:860px;text-align:center;position:relative;padding:56px 52px;">
          <div class="headline" style="font-size:58px;">${hlHtml}</div>
          ${subHtml ? `<div style="margin-top:20px;">${subHtml}</div>` : ''}
          <div class="red-stamp anim-stamp" style="position:absolute;left:-46px;bottom:-68px;transform:rotate(-12deg) scale(0);">تأیید<br>شد!</div>
        </div>`;
    }

    // OUTRO_CTA
    return `<div class="anim-item" data-delay="0.08" style="width:160px;height:160px;border-radius:42px;background:linear-gradient(135deg,${accent},#6366F1);display:flex;align-items:center;justify-content:center;box-shadow:0 24px 60px rgba(0,0,0,0.28);">
        <svg width="86" height="86" viewBox="0 0 64 64" fill="none"><path d="M32 8L56 50H42L32 31L22 50H8L32 8Z" fill="#FFFFFF"/><circle cx="32" cy="48" r="6" fill="#0F172A"/></svg>
      </div>
      <div class="headline anim-item" data-delay="0.18">${hlHtml}</div>
      ${subHtml}
      <div class="cta-pill anim-cta">${ICONS.play('#0F172A')}<span>${esc(cards[0]?.title || 'همین حالا امتحان کن')}</span></div>`;
  }

  function prepStrokes(root) {
    root.querySelectorAll('.anim-stroke, .anim-oval').forEach(el => {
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
      const isAltAmber = style === 'PRODUCT_SAAS' && idx % 2 === 1;
      const accent = isAltAmber ? '#0F172A' : (STYLE_ACCENTS[style] || '#FBBF24');

      const node = document.createElement('div');
      node.className = `scene-layer st-${style}${isAltAmber ? ' alt-amber' : ''}`;
      node.style.display = 'none';
      node.innerHTML = `${buildBgDecor(style, isAltAmber)}<div class="content-shell">${buildBodyMarkup(entry, layout, style, idx, accent)}</div>`;
      host.appendChild(node);
      prepStrokes(node);

      STATE.sceneNodes.push({
        el: node,
        entry,
        style,
        layout,
        isAltAmber,
        accent
      });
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
      img.src = dataUrl;
      img.style.display = 'block';
      dim.style.display = 'block';
      const alpha = clamp(STATE.payload?.rawVideoDim ?? 0.55, 0.15, 0.88);
      dim.style.background = `rgba(6, 10, 22, ${alpha})`;
      STATE.hasBgFrame = true;
    } else {
      img.style.display = 'none';
      dim.style.display = 'none';
      STATE.hasBgFrame = false;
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

  window.addEventListener('resize', () => {
    window.fitToViewport(window.innerWidth, window.innerHeight);
  });

  function updateCaption(activeNode, lt) {
    const wrap = document.getElementById('caption-wrap');
    const box = document.getElementById('caption-box');
    if (!STATE.payload?.showCaptions || !activeNode) {
      wrap.style.display = 'none';
      return;
    }
    const cues = activeNode.entry.cues || [];
    if (!cues.length) {
      wrap.style.display = 'none';
      return;
    }
    const cue = cues.find(c => lt >= c.startSec && lt < c.endSec) || (lt >= cues[0].startSec && lt <= cues[cues.length - 1].endSec ? cues[cues.length - 1] : null);
    if (!cue || !cue.words || !cue.words.length) {
      wrap.style.display = 'none';
      return;
    }
    wrap.style.display = 'flex';
    const local = lt - cue.startSec;
    const activeIdx = Math.max(0, cue.words.findIndex(w => lt >= w.startSec && lt < w.endSec));
    const resolvedIdx = activeIdx === -1 ? (lt >= cue.words[cue.words.length - 1].startSec ? cue.words.length - 1 : 0) : activeIdx;
    const accent = activeNode.isAltAmber ? '#FBBF24' : activeNode.accent;
    const enter = easeOutBack(prog(local, 0, 0.22));
    box.style.opacity = clamp(prog(local, 0, 0.1));
    box.style.transform = `translateY(${(1 - enter) * 16}px)`;
    box.style.borderColor = accent + 'AA';
    box.innerHTML = cue.words.map((w, i) => {
      if (i === resolvedIdx) {
        const lightBg = (accent === '#FBBF24' || accent === '#EAB308' || accent === '#F59E0B');
        return `<span class="cw" style="background:${accent};color:${lightBg ? '#0F172A' : '#FFFFFF'};">${esc(w.text)}</span>`;
      }
      return `<span class="cw" style="color:${i < resolvedIdx ? '#FFFFFF' : 'rgba(255,255,255,0.56)'};">${esc(w.text)}</span>`;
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

    // Show/hide scene layers with dynamic transitions
    STATE.sceneNodes.forEach((n, i) => {
      const start = n.entry.startSec;
      const end = n.entry.endSec;
      const visible = (time >= start - 0.32 && time <= end + 0.32) || i === activeIdx;
      n.el.style.display = visible ? 'block' : 'none';
      if (!visible) return;

      const lt = Math.max(0, time - start);
      const dur = Math.max(0.5, end - start);
      const isEntering = i > 0 && time < start + 0.36;

      // Transition styles varied nicely per scene style
      if (isEntering) {
        const p = easeInOutCubic(prog(time, start - 0.12, 0.45));
        if (n.style === 'PAPER_COLLAGE' || n.style === 'VINTAGE_EDITORIAL') {
          n.el.style.clipPath = `inset(0 0 ${(1 - p) * 100}% 0)`;
        } else if (n.style === 'PRODUCT_SAAS') {
          n.el.style.clipPath = `circle(${p * 140}% at 50% 50%)`;
        } else {
          n.el.style.clipPath = `inset(0 ${(1 - p) * 100}% 0 0)`;
        }
      } else {
        n.el.style.clipPath = 'none';
      }

      // Continuous subtle camera drift inside every shot!
      const camScale = 1 + (lt / dur) * 0.045;
      n.el.style.transform = `scale(${camScale})`;
      n.el.style.opacity = i === activeIdx ? 1 : 0.9;

      // Style-specific living backgrounds
      if (n.style === 'NIGHT_TO_DAWN') {
        const skyP = easeInOutCubic(clamp(time / total));
        const r1 = Math.round(lerp(8, 251, skyP));
        const g1 = Math.round(lerp(13, 146, skyP));
        const b1 = Math.round(lerp(36, 60, skyP));
        const r2 = Math.round(lerp(15, 30, skyP));
        const g2 = Math.round(lerp(23, 58, skyP));
        const b2 = Math.round(lerp(62, 138, skyP));
        n.el.style.background = `linear-gradient(180deg, rgb(${r2},${g2},${b2}) 0%, rgb(${r1},${g1},${b1}) 100%)`;
      }
      if (n.style === 'MINT_MINIMAL_TALKING') {
        n.el.classList.toggle('talking-dark', STATE.hasBgFrame);
      }
      if (n.style === 'ROOM_MASCOT_QA') {
        const isDay = (lt % dur) / dur > 0.52;
        const win = n.el.querySelector('.room-window');
        const cel = n.el.querySelector('.room-celestial');
        if (win) win.setAttribute('fill', isDay ? '#7DD3FC' : '#1E293B');
        if (cel) cel.setAttribute('fill', isDay ? '#FACC15' : '#FEF08A');
        const blink = (lt % 3.2) > 3.04;
        n.el.querySelectorAll('.mascot-eye').forEach(e => e.setAttribute('r', blink ? '1.5' : '8'));
      }

      n.el.querySelectorAll('.anim-pgrid').forEach(el => { el.style.backgroundPosition = `0 ${lt * 65}px`; });
      n.el.querySelectorAll('.anim-stripes').forEach(el => { el.style.transform = `translateX(${lt * 38}px)`; });
      n.el.querySelectorAll('.anim-sqgrid').forEach(el => { el.style.backgroundPosition = `${lt * 8}px ${-lt * 8}px`; });
      n.el.querySelectorAll('.anim-half').forEach(el => { el.style.transform = `rotate(${lt * 6}deg)`; });

      // Staggered item entrances
      n.el.querySelectorAll('.anim-item').forEach(el => {
        const d = parseFloat(el.dataset.delay || '0');
        const p = easeOutBack(prog(lt, d, 0.48));
        el.style.opacity = prog(lt, d, 0.2);
        el.style.transform = `translateY(${(1 - p) * 38}px)`;
      });

      // SVG live strokes & hand-drawn ovals
      n.el.querySelectorAll('.anim-stroke').forEach((el, si) => {
        const len = parseFloat(el.dataset.len || '0');
        if (len > 0) el.style.strokeDashoffset = `${len * (1 - easeInOutCubic(prog(lt, 0.15 + si * 0.14, 0.85)))}`;
      });
      n.el.querySelectorAll('.anim-oval').forEach(el => {
        const len = parseFloat(el.dataset.len || '0');
        if (len > 0) el.style.strokeDashoffset = `${len * (1 - easeInOutCubic(prog(lt, 0.85, 0.72)))}`;
      });
      n.el.querySelectorAll('.anim-marker').forEach(el => {
        el.style.width = `${easeOutCubic(prog(lt, 0.55, 0.6)) * 108}%`;
      });
      n.el.querySelectorAll('.anim-prog').forEach(el => {
        el.style.width = `${easeInOutCubic(prog(lt, 0.45, 1.5)) * 100}%`;
      });
      n.el.querySelectorAll('.anim-bar').forEach((el, bi) => {
        const target = parseFloat(el.dataset.h || '60');
        el.style.height = `${target * easeOutBack(prog(lt, 0.35 + bi * 0.16, 0.65))}%`;
      });
      n.el.querySelectorAll('.anim-wave').forEach(el => {
        const i = parseFloat(el.dataset.i || '0');
        const h = 14 + Math.abs(Math.sin(lt * 5.2 + i * 0.75)) * 46;
        el.setAttribute('height', h.toFixed(1));
        el.setAttribute('y', ((72 - h) / 2).toFixed(1));
      });
      n.el.querySelectorAll('.anim-stamp').forEach(el => {
        const sp = easeOutBack(prog(lt, 1.05, 0.42));
        el.style.transform = `rotate(-12deg) scale(${sp})`;
        el.style.opacity = prog(lt, 1.0, 0.15);
      });
      n.el.querySelectorAll('.anim-orbit-dot').forEach(el => {
        const a = lt * 1.6;
        el.setAttribute('cx', 220 + Math.cos(a) * 142);
        el.setAttribute('cy', 200 + Math.sin(a) * 142);
      });
      n.el.querySelectorAll('.anim-wire-dot').forEach(el => {
        const p = (lt * 0.72) % 1;
        el.setAttribute('cx', 390 + p * 140);
        el.setAttribute('cy', 120 - Math.sin(p * Math.PI) * 58);
      });
      n.el.querySelectorAll('.anim-cta').forEach(el => {
        const pulse = lt > 0.7 ? 1 + 0.04 * Math.sin((lt - 0.7) * 6.5) : 1;
        el.style.transform = `scale(${easeOutBack(prog(lt, 0.4, 0.45)) * pulse})`;
      });
    });

    // Update top HUD
    const hud = document.getElementById('hud');
    const pill = document.getElementById('hud-pill');
    const showPill = payload.showHeaderPill !== false;
    pill.style.visibility = showPill ? 'visible' : 'hidden';
    const isLight = (activeNode.style === 'MINIMAL_BLUEPRINT' || activeNode.style === 'CREAM_GRID_EDU' || activeNode.style === 'PAPER_COLLAGE' || activeNode.style === 'ROOM_MASCOT_QA' || activeNode.style === 'VINTAGE_EDITORIAL' || (activeNode.style === 'MINT_MINIMAL_TALKING' && !STATE.hasBgFrame) || activeNode.isAltAmber);
    pill.textContent = payload.headerLabel || `شات ${toFaNum(activeIdx + 1)} از ${toFaNum(STATE.sceneNodes.length)}`;
    pill.style.color = isLight ? '#0F172A' : '#F8FAFC';
    pill.style.background = isLight ? 'rgba(255,255,255,0.78)' : 'rgba(15,23,42,0.68)';
    pill.style.borderColor = isLight ? 'rgba(15,23,42,0.2)' : 'rgba(255,255,255,0.24)';

    const timeBadge = document.getElementById('time-badge');
    if (activeNode.entry.timeLabel) {
      timeBadge.style.display = 'inline-block';
      timeBadge.textContent = activeNode.entry.timeLabel;
      timeBadge.style.background = activeNode.accent;
      timeBadge.style.color = isLight ? '#FFFFFF' : '#0F172A';
    } else {
      timeBadge.style.display = 'none';
    }

    const dotTotal = Math.min(STATE.sceneNodes.length, 10);
    const activeDot = Math.floor((activeIdx / Math.max(1, STATE.sceneNodes.length)) * dotTotal);
    for (let i = 0; i < dotTotal; i++) {
      const d = document.getElementById(`hd-${i}`);
      if (!d) continue;
      d.style.width = i === activeDot ? '42px' : '11px';
      d.style.background = i === activeDot ? activeNode.accent : (i < activeDot ? (isLight ? '#0F172A' : '#FFFFFF') : (isLight ? 'rgba(15,23,42,0.2)' : 'rgba(255,255,255,0.28)'));
    }

    // Gentle cursor & tap cue on OUTRO_CTA or SPLIT_TABLET_DIFF
    const cursor = document.getElementById('cursor');
    const ring = document.getElementById('tap-ring');
    const lt = Math.max(0, time - activeNode.entry.startSec);
    if ((activeNode.layout === 'OUTRO_CTA' || activeNode.layout === 'SPLIT_TABLET_DIFF') && lt >= 0.9 && lt <= 2.3) {
      const mp = easeInOutCubic(prog(lt, 0.9, 0.65));
      const isLand = document.getElementById('stage').classList.contains('landscape');
      const cx = (isLand ? 1280 : 800) - mp * (isLand ? 320 : 270);
      const cy = (isLand ? 820 : 1420) - mp * (isLand ? 190 : 260);
      const tapP = lt >= 1.55 ? prog(lt, 1.55, 0.45) : 0;
      cursor.style.display = 'block';
      cursor.style.left = `${cx}px`;
      cursor.style.top = `${cy}px`;
      cursor.style.transform = `scale(${tapP > 0 && tapP < 0.35 ? 0.86 : 1})`;
      if (tapP > 0 && tapP < 1) {
        ring.style.display = 'block';
        ring.style.left = `${cx + 6}px`;
        ring.style.top = `${cy + 6}px`;
        ring.style.borderColor = activeNode.accent;
        ring.style.transform = `translate(-50%, -50%) scale(${0.25 + tapP * 1.4})`;
        ring.style.opacity = `${1 - tapP}`;
      } else {
        ring.style.display = 'none';
      }
    } else {
      cursor.style.display = 'none';
      ring.style.display = 'none';
    }

    updateCaption(activeNode, lt);
  };
})();
