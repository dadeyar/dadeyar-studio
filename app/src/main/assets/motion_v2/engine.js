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
    bolt: c => `<svg width="34" height="34" viewBox="0 0 24 24" fill="none"><path d="M13 2L4 14h7l-1 8 9-12h-7l1-8z" stroke="${c}" stroke-width="2.2" stroke-linejoin="round" fill="${c}22"/></svg>`,
    check: c => `<svg width="30" height="30" viewBox="0 0 24 24" fill="none"><path d="M5 13l4 4L19 7" stroke="${c}" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
    spark: c => `<svg width="34" height="34" viewBox="0 0 24 24" fill="none"><path d="M12 2l2.6 7.4L22 12l-7.4 2.6L12 22l-2.6-7.4L2 12l7.4-2.6L12 2z" fill="${c}"/></svg>`,
    cloud: c => `<svg width="44" height="44" viewBox="0 0 24 24" fill="none"><path d="M6.5 19H18a4 4 0 0 0 .5-7.97A6 6 0 0 0 6.8 9.2 4.5 4.5 0 0 0 6.5 19Z" stroke="${c}" stroke-width="2.2" stroke-linejoin="round"/></svg>`,
    device: c => `<svg width="42" height="42" viewBox="0 0 24 24" fill="none"><rect x="3" y="4" width="18" height="12" rx="2" stroke="${c}" stroke-width="2.2"/><path d="M2 20H22" stroke="${c}" stroke-width="2.2" stroke-linecap="round"/></svg>`,
    chart: c => `<svg width="34" height="34" viewBox="0 0 24 24" fill="none"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2" stroke="${c}" stroke-width="2.4" stroke-linecap="round"/></svg>`,
    chat: c => `<svg width="34" height="34" viewBox="0 0 24 24" fill="none"><path d="M21 15a2 2 0 0 1-2 2H8l-5 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v10z" stroke="${c}" stroke-width="2.2" stroke-linejoin="round"/></svg>`,
    play: c => `<svg width="32" height="32" viewBox="0 0 24 24" fill="none"><path d="M5 3.5v17l14.5-8.5L5 3.5z" fill="${c}"/></svg>`,
    star: c => `<svg width="34" height="34" viewBox="0 0 24 24" fill="none"><path d="M12 3l2.9 5.9 6.5.9-4.7 4.6 1.1 6.5L12 17.8 6.2 20.9l1.1-6.5L2.6 9.8l6.5-.9L12 3z" stroke="${c}" stroke-width="2" fill="${c}33" stroke-linejoin="round"/></svg>`
  };
  const ICON_KEYS = ['spark', 'bolt', 'chart', 'cloud', 'device', 'chat', 'star'];

  function iconFor(idx, color) {
    return ICONS[ICON_KEYS[idx % ICON_KEYS.length]](color);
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

  function buildAmbientLayer() {
    const layer = document.getElementById('ambient-layer');
    if (!layer) return;
    const shapes = [
      { kind: 'ring', x: 8, y: 18, sz: 62 },
      { kind: 'dot', x: 90, y: 24, sz: 18 },
      { kind: 'plus', x: 14, y: 74, sz: 34 },
      { kind: 'ring', x: 86, y: 68, sz: 48 },
      { kind: 'diamond', x: 78, y: 12, sz: 24 },
      { kind: 'dot', x: 20, y: 46, sz: 14 },
      { kind: 'plus', x: 88, y: 48, sz: 28 },
      { kind: 'diamond', x: 10, y: 58, sz: 20 }
    ];
    layer.innerHTML = shapes.map((s, i) => {
      if (s.kind === 'ring') {
        return `<div class="amb-item" data-i="${i}" data-x="${s.x}" data-y="${s.y}" style="width:${s.sz}px;height:${s.sz}px;border-radius:999px;border:3px solid currentColor;opacity:0.14;"></div>`;
      }
      if (s.kind === 'plus') {
        return `<svg class="amb-item" data-i="${i}" data-x="${s.x}" data-y="${s.y}" width="${s.sz}" height="${s.sz}" viewBox="0 0 24 24" style="opacity:0.18;"><path d="M12 3v18M3 12h18" stroke="currentColor" stroke-width="3" stroke-linecap="round"/></svg>`;
      }
      if (s.kind === 'diamond') {
        return `<div class="amb-item" data-i="${i}" data-x="${s.x}" data-y="${s.y}" style="width:${s.sz}px;height:${s.sz}px;border:3px solid currentColor;border-radius:6px;opacity:0.15;"></div>`;
      }
      return `<div class="amb-item" data-i="${i}" data-x="${s.x}" data-y="${s.y}" style="width:${s.sz}px;height:${s.sz}px;border-radius:999px;background:currentColor;opacity:0.20;"></div>`;
    }).join('');
  }

  function buildBgDecor(style, isAltAmber) {
    if (style === 'MINIMAL_BLUEPRINT') {
      return `<div class="bg-dots"></div>
        <div class="bp-orbit-ring anim-rot-slow" style="width:480px;height:480px;top:-140px;left:-140px;border-style:dashed;"></div>
        <div class="bp-orbit-ring anim-rot-rev" style="width:560px;height:560px;bottom:110px;right:-190px;border-style:dashed;"></div>`;
    }
    if (style === 'PRODUCT_SAAS') {
      if (isAltAmber) return `<div class="diag-stripes anim-stripes"></div>`;
      return `<div class="persp-wrap"><div class="persp-grid anim-pgrid"></div></div>`;
    }
    if (style === 'CREAM_GRID_EDU') return `<div class="bg-sq-grid anim-sqgrid"></div>`;
    if (style === 'PAPER_COLLAGE') return `<div class="bg-halftone anim-half"></div>`;
    if (style === 'NIGHT_TO_DAWN') {
      const stars = Array.from({ length: 48 }, (_, i) => {
        const x = ((i * 73) % 100);
        const y = ((i * 41) % 60);
        const r = 1.6 + (i % 3) * 1.1;
        return `<circle class="anim-twinkle" data-i="${i}" cx="${x}%" cy="${y}%" r="${r}" fill="#FFFFFF" opacity="${0.35 + (i % 4) * 0.16}"/>`;
      }).join('');
      return `<svg class="anim-stars" style="position:absolute;inset:0;width:100%;height:100%;pointer-events:none;">${stars}</svg>
        <div class="anim-sleep-scene">
          <svg width="740" height="150" viewBox="0 0 740 150" fill="none">
            <rect x="70" y="102" width="600" height="28" rx="10" fill="#334155"/>
            <rect x="92" y="82" width="120" height="32" rx="12" fill="#E2E8F0"/>
            <circle class="mascot-head" cx="152" cy="70" r="24" fill="#FDE68A"/>
            <rect x="190" y="70" width="380" height="44" rx="18" fill="#2563EB"/>
            <rect class="anim-night-bar" x="206" y="88" width="140" height="8" rx="4" fill="#38BDF8"/>
            <rect x="576" y="64" width="84" height="52" rx="12" fill="#0F172A" stroke="#F59E0B" stroke-width="3"/>
            <circle cx="618" cy="90" r="14" stroke="#F59E0B" stroke-width="2.5"/>
            <line class="anim-clock-hand" x1="618" y1="90" x2="618" y2="80" stroke="#FBBF24" stroke-width="2.5" stroke-linecap="round"/>
            <text class="anim-zzz" data-i="0" x="128" y="42" fill="#FDE68A" font-size="22" font-weight="900">Z</text>
            <text class="anim-zzz" data-i="1" x="150" y="28" fill="#93C5FD" font-size="18" font-weight="900">z</text>
            <text class="anim-zzz" data-i="2" x="170" y="16" fill="#FFFFFF" font-size="14" font-weight="900">z</text>
          </svg>
        </div>`;
    }
    if (style === 'ROOM_MASCOT_QA') {
      return `<div class="room-stage">
        <svg viewBox="0 660 1080 610" preserveAspectRatio="xMidYMax meet" style="width:100%;height:100%;">
          <rect x="90" y="780" width="230" height="270" rx="14" class="room-window" fill="#1E293B" stroke="#78350F" stroke-width="14"/>
          <circle class="room-celestial" cx="180" cy="865" r="28" fill="#FDE047"/>
          <g class="room-cloud" opacity="0.6">
            <rect x="120" y="960" width="84" height="22" rx="11" fill="#FFFFFF"/>
            <circle cx="148" cy="956" r="16" fill="#FFFFFF"/>
          </g>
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
          <g class="room-mascot" transform="translate(540, 1140)">
            <rect x="-78" y="-110" width="156" height="180" rx="68" fill="#FFFFFF" stroke="#1E1B4B" stroke-width="8"/>
            <rect x="-78" y="-66" width="156" height="26" fill="#EF4444" stroke="#1E1B4B" stroke-width="4"/>
            <path d="M74 -58 L112 -74 L106 -44 Z" fill="#EF4444" stroke="#1E1B4B" stroke-width="4"/>
            <circle cx="-26" cy="-16" r="8" fill="#1E1B4B" class="mascot-eye"/>
            <circle cx="26" cy="-16" r="8" fill="#1E1B4B" class="mascot-eye"/>
            <path d="M-16 14 Q0 28 16 14" stroke="#1E1B4B" stroke-width="6" fill="none" stroke-linecap="round"/>
          </g>
          <rect x="290" y="1210" width="500" height="28" rx="8" fill="#92400E" stroke="#451A03" stroke-width="6"/>
          <rect class="room-laptop-glow" x="595" y="1142" width="132" height="68" rx="10" fill="#334155" stroke="#0F172A" stroke-width="6"/>
          <rect x="615" y="1160" width="92" height="8" rx="4" fill="#38BDF8" opacity="0.7"/>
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
      ? `<img class="overlay-photo anim-item" data-phase="0.08" src="${STATE.overlayUrls[idx]}" alt="" />`
      : '';

    const useOval = (style === 'MINIMAL_BLUEPRINT' || style === 'CREAM_GRID_EDU' || style === 'PAPER_COLLAGE');
    const hlHtml = highlightText(scene.headline || '', scene.highlightWord || '', useOval, accent);
    const subHtml = scene.subheadline ? `<div class="subheadline anim-item" data-phase="0.14">${esc(scene.subheadline)}</div>` : '';

    if (layout === 'HERO_HOOK') {
      const chipCards = cards.length ? cards.slice(0, 3) : [{ title: 'سریع و هوشمند' }, { title: 'کیفیت حرفه‌ای' }];
      const chips = chipCards.map((c, i) => `
        <div class="clean-card anim-item anim-focus-chip" data-phase="${0.18 + i * 0.22}" data-ci="${i}" style="padding:16px 30px;border-radius:999px;display:flex;align-items:center;gap:12px;font-size:28px;font-weight:900;">
          ${iconFor(i, accent)} <span>${esc(c.title)}</span>
        </div>`).join('');
      const heroGraphic = overlayImg || `
        <div style="position:relative;width:440px;height:400px;display:flex;align-items:center;justify-content:center;">
          <div class="hero-radar-ring anim-radar" data-offset="0"></div>
          <div class="hero-radar-ring anim-radar" data-offset="0.5"></div>
          <svg class="anim-hero-svg" width="440" height="400" viewBox="0 0 440 400" fill="none" style="position:relative;z-index:2;">
            <circle cx="220" cy="200" r="176" stroke="${accent}" stroke-width="3" stroke-dasharray="10 10" opacity="0.48"/>
            <circle class="anim-stroke" cx="220" cy="200" r="142" stroke="${accent}" stroke-width="5" stroke-linecap="round"/>
            <rect class="anim-stroke" x="115" y="68" width="210" height="264" rx="30" stroke="currentColor" stroke-width="6" fill="var(--card-bg)"/>
            <rect class="anim-stroke" x="148" y="116" width="144" height="72" rx="14" stroke="${accent}" stroke-width="4" fill="${accent}1E"/>
            <rect class="anim-code-svg" data-i="0" x="148" y="212" width="144" height="12" rx="6" fill="${accent}" opacity="0.85"/>
            <rect class="anim-code-svg" data-i="1" x="148" y="238" width="110" height="12" rx="6" fill="currentColor" opacity="0.38"/>
            <rect class="anim-code-svg" data-i="2" x="148" y="264" width="128" height="12" rx="6" fill="#10B981" opacity="0.72"/>
            <circle class="anim-orbit-dot" cx="362" cy="200" r="13" fill="${accent}"/>
            <circle class="anim-orbit-dot2" cx="78" cy="200" r="9" fill="#38BDF8"/>
          </svg>
        </div>`;
      return `<div class="kicker-pill anim-item" data-phase="0.02">${esc(scene.timeLabel || 'نکته کلیدی')}</div>
        <div class="headline anim-item" data-phase="0.05">${hlHtml}</div>
        ${heroGraphic}
        ${subHtml}
        <div style="display:flex;flex-wrap:wrap;justify-content:center;gap:16px;margin-bottom:46px;">${chips}</div>`;
    }

    if (layout === 'SPLIT_TABLET_DIFF') {
      const c0 = safeCard(0, 'تحلیل سناریو', 'ساخت ساختار صحنه‌ها');
      const c1 = safeCard(1, 'رندر مدرن', 'انیمیشن پیوسته و تمیز');
      const c2 = safeCard(2, 'تأیید نهایی', 'آماده انتشار');
      return `<div class="headline anim-item" data-phase="0.03">${hlHtml}</div>
        <div class="tablet-mock anim-item" data-phase="0.10" style="margin-bottom:44px;">
          <div class="scan-line anim-scanline"></div>
          <div style="display:flex;justify-content:space-between;font-size:21px;color:#94A3B8;font-weight:700;padding:0 12px 10px;border-bottom:1px solid rgba(148,163,184,0.2);">
            <span>${esc(scene.subheadline || 'پیش‌نمایش هوشمند')}</span>
            <span class="anim-live-badge" style="color:#10B981;">● زنده</span>
          </div>
          <div class="tablet-grid">
            <div class="tab-pane anim-pane" data-pi="0">
              <div style="font-size:24px;font-weight:900;color:#FBBF24;">${esc(c0.title)}</div>
              <div style="font-size:21px;color:#CBD5E1;line-height:1.45;">${esc(c0.subtitle || 'پردازش سریع با هوش مصنوعی')}</div>
              <div class="code-bars">
                <div class="code-bar-line"><div class="code-bar-fill anim-cfill" data-i="0" style="width:0%;"></div></div>
                <div class="code-bar-line"><div class="code-bar-fill anim-cfill" data-i="1" style="width:0%;"></div></div>
                <div class="code-bar-line"><div class="code-bar-fill anim-cfill" data-i="2" style="width:0%;"></div></div>
              </div>
              <div class="prog-track" style="margin-top:8px;"><div class="prog-fill anim-prog" style="width:0%;"></div></div>
            </div>
            <div class="tab-pane anim-pane" data-pi="1">
              <div style="font-size:24px;font-weight:900;color:#34D399;">${esc(c1.title)}</div>
              <div style="font-size:21px;color:#CBD5E1;line-height:1.45;">${esc(c1.subtitle || 'آماده بررسی و خروجی')}</div>
              <div class="code-bars">
                <div class="code-bar-line"><div class="code-bar-fill anim-cfill" data-i="3" style="width:0%;background:linear-gradient(90deg,#34D399,#FBBF24);"></div></div>
                <div class="code-bar-line"><div class="code-bar-fill anim-cfill" data-i="4" style="width:0%;background:linear-gradient(90deg,#34D399,#FBBF24);"></div></div>
              </div>
              <div class="anim-approve-btn" style="margin-top:auto;padding:12px 18px;border-radius:14px;background:#10B981;color:#fff;font-size:23px;font-weight:900;text-align:center;">${esc(c2.title)} ✓</div>
            </div>
          </div>
        </div>`;
    }

    if (layout === 'NODE_CONNECTOR') {
      const c0 = safeCard(0, 'مرحله اول', 'ورودی و تحلیل');
      const c1 = safeCard(1, 'نتیجه نهایی', 'خروجی دقیق و سریع');
      return `<div class="headline anim-item" data-phase="0.03">${hlHtml}</div>
        <div class="status-chip-live anim-node-status"><span class="status-dot-live"></span><span class="node-status-txt">ارسال هوشمند...</span></div>
        <div class="nodes-row" style="margin-bottom:18px;">
          <svg viewBox="0 0 920 220" style="position:absolute;inset:0;width:100%;height:100%;overflow:visible;pointer-events:none;z-index:2;">
            <path class="anim-stroke" d="M 390 120 C 440 30, 480 30, 530 120" stroke="${accent}" stroke-width="7" stroke-dasharray="14 10" fill="none" stroke-linecap="round"/>
            <path class="anim-stroke" d="M 530 140 C 480 220, 440 220, 390 140" stroke="#10B981" stroke-width="5" stroke-dasharray="10 10" fill="none" stroke-linecap="round" opacity="0.65"/>
            <circle class="anim-wire-dot" cx="460" cy="70" r="13" fill="${accent}"/>
            <circle class="anim-wire-dot2" cx="460" cy="180" r="10" fill="#10B981"/>
          </svg>
          <div class="clean-card anim-item anim-node-card" data-phase="0.10" data-ni="0" style="text-align:center;">
            <div style="width:94px;height:94px;border-radius:26px;background:${accent}22;margin:0 auto 18px;display:flex;align-items:center;justify-content:center;">${ICONS.device(accent)}</div>
            <div style="font-size:34px;font-weight:900;margin-bottom:10px;">${esc(c0.title)}</div>
            <div style="font-size:25px;font-weight:700;color:var(--muted);line-height:1.45;">${esc(c0.subtitle)}</div>
          </div>
          <div class="clean-card anim-item anim-node-card" data-phase="0.30" data-ni="1" style="text-align:center;">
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
      const stepSpan = 0.62 / Math.max(1, items.length);
      const rows = items.map((c, i) => `
        <div class="list-row anim-item anim-step-row" data-phase="${(0.08 + i * stepSpan).toFixed(2)}" data-si="${i}" style="padding:12px 18px;border-radius:20px;border:2.5px solid transparent;">
          <div class="list-badge anim-step-badge" data-si="${i}">${layout === 'TIMELINE_STEPS' ? toFaNum(i + 1) : ICONS.check('#FFFFFF')}</div>
          <div style="flex:1;">
            <div>${esc(c.title)}</div>
            ${c.subtitle ? `<div style="font-size:23px;font-weight:400;color:var(--muted);">${esc(c.subtitle)}</div>` : ''}
          </div>
        </div>`).join('');
      const boxCls = isPaper ? 'torn-strip' : 'clean-card';
      const tapes = isPaper ? `<div class="tape-bar" style="right:64px;transform:rotate(-7deg);"></div><div class="tape-bar" style="left:64px;transform:rotate(6deg);"></div>` : '';
      return `<div class="headline anim-item" data-phase="0.03">${hlHtml}</div>
        <div class="${boxCls} stack-list anim-item" data-phase="0.06" style="${isPaper ? 'transform:rotate(-1deg);margin-bottom:48px;' : 'margin-bottom:48px;'}">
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
      const heights = [38, 62, 82, 96];
      const barHtml = bars.map((c, i) => {
        const h = heights[i % heights.length];
        return `<div class="bar-col anim-bar-col" data-bi="${i}">
          <div style="font-size:24px;font-weight:900;color:var(--accent);text-align:center;line-height:1.25;">${esc(c.title)}</div>
          <div class="bar-rect anim-bar" data-h="${h}" data-bi="${i}" style="height:0%;"></div>
          <div class="bar-label-sub">${esc(c.subtitle || toFaNum(i + 1))}</div>
        </div>`;
      }).join('');
      const waveBars = Array.from({ length: 18 }, (_, i) => `<rect class="anim-wave" data-i="${i}" x="${i * 22}" y="20" width="10" height="32" rx="5" fill="${accent}"/>`).join('');
      return `<div class="headline anim-item" data-phase="0.03">${hlHtml}</div>
        <div class="clean-card chart-wrap anim-item" data-phase="0.08">
          <svg viewBox="0 0 800 320" preserveAspectRatio="none" style="position:absolute;inset:24px 32px 64px;width:calc(100% - 64px);height:calc(100% - 88px);pointer-events:none;z-index:1;">
            <path class="anim-stroke" d="M 60 270 Q 260 220 420 140 T 740 36" stroke="${accent}" stroke-width="5" stroke-dasharray="12 10" fill="none" opacity="0.55" stroke-linecap="round"/>
          </svg>
          ${barHtml}
        </div>
        <svg width="396" height="58" viewBox="0 0 396 72" style="margin-top:2px;">${waveBars}</svg>
        <div style="margin-bottom:46px;">${subHtml}</div>`;
    }

    if (layout === 'COMMENT_QA') {
      const q = safeCard(0, 'سوال مخاطب', scene.subheadline || 'این ابزار چطور کار می‌کنه؟');
      const a = safeCard(1, 'پاسخ سریع', 'خیلی ساده؛ کافیه موضوع رو بنویسی تا خودش بسازه.');
      return `<div style="display:flex;flex-direction:column;gap:34px;width:100%;max-width:860px;">
        <div class="clean-card anim-item" data-phase="0.04" style="border-color:${accent};align-self:flex-start;width:92%;">
          <div style="font-size:22px;font-weight:700;color:${accent};margin-bottom:8px;">${esc(q.title)}</div>
          <div style="font-size:30px;font-weight:900;line-height:1.42;">${esc(q.subtitle || scene.headline)}</div>
        </div>
        <div class="typing-dots anim-typing" style="align-self:flex-end;">
          <span></span><span></span><span></span>
        </div>
        <div class="torn-strip anim-reply-card" style="align-self:flex-end;width:94%;transform:rotate(-1deg);opacity:0;">
          <div class="tape-bar" style="right:48px;transform:rotate(-6deg);"></div>
          <div class="tape-bar" style="left:48px;transform:rotate(5deg);"></div>
          <div style="font-size:22px;font-weight:700;color:#DC2626;margin-bottom:8px;">${esc(a.title)}</div>
          <div style="font-size:32px;font-weight:900;line-height:1.42;">${esc(a.subtitle || scene.subheadline || scene.headline)}</div>
        </div>
      </div>`;
    }

    if (layout === 'QUOTE_STAMP') {
      return `${overlayImg}
        <div class="clean-card anim-item anim-shake-box" data-phase="0.06" style="max-width:860px;text-align:center;position:relative;padding:58px 52px;margin-bottom:46px;">
          <div class="headline" style="font-size:58px;">${hlHtml}</div>
          ${subHtml ? `<div style="margin-top:20px;">${subHtml}</div>` : ''}
          <svg class="stamp-burst anim-burst" viewBox="0 0 200 200" fill="none">
            <path d="M100 6V28M100 172V194M6 100H28M172 100H194M33 33L49 49M151 151L167 167M167 33L151 49M49 151L33 167" stroke="#B91C1C" stroke-width="6" stroke-linecap="round"/>
          </svg>
          <div class="red-stamp anim-stamp" style="position:absolute;left:-46px;bottom:-68px;transform:rotate(-12deg) scale(0);">تأیید<br>شد!</div>
        </div>`;
    }

    // OUTRO_CTA
    return `<div style="position:relative;width:190px;height:190px;display:flex;align-items:center;justify-content:center;">
        <div class="hero-radar-ring anim-radar" data-offset="0" style="width:210px;height:210px;margin-left:-105px;margin-top:-105px;"></div>
        <div class="anim-item" data-phase="0.04" style="position:relative;z-index:2;width:162px;height:162px;border-radius:42px;background:linear-gradient(135deg,${accent},#6366F1);display:flex;align-items:center;justify-content:center;box-shadow:0 24px 60px rgba(0,0,0,0.28);">
          <svg width="86" height="86" viewBox="0 0 64 64" fill="none"><path d="M32 8L56 50H42L32 31L22 50H8L32 8Z" fill="#FFFFFF"/><circle cx="32" cy="48" r="6" fill="#0F172A"/></svg>
        </div>
      </div>
      <div class="headline anim-item" data-phase="0.10">${hlHtml}</div>
      ${subHtml}
      <div class="cta-pill anim-cta" style="margin-bottom:54px;">${ICONS.play('#0F172A')}<span>${esc(cards[0]?.title || 'همین حالا امتحان کن')}</span></div>`;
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

    buildAmbientLayer();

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

  function resolveActiveCue(activeNode, lt) {
    const cues = activeNode?.entry?.cues || [];
    if (!cues.length) return { cue: null, idx: -1, cueProg: 0 };
    let idx = cues.findIndex(c => lt >= c.startSec && lt < c.endSec);
    if (idx === -1) {
      if (lt >= cues[0].startSec && lt <= cues[cues.length - 1].endSec) {
        idx = cues.length - 1;
      } else {
        return { cue: null, idx: -1, cueProg: 0 };
      }
    }
    const cue = cues[idx];
    const cueProg = prog(lt, cue.startSec, Math.max(0.25, cue.endSec - cue.startSec));
    return { cue, idx, cueProg };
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
    const enter = easeOutBack(prog(local, 0, 0.16));
    // Never fade below 0.80 so captions stay crisp and never flicker on cue swaps
    box.style.opacity = (0.80 + 0.20 * prog(local, 0, 0.08)).toFixed(2);
    box.style.transform = `translateY(${((1 - enter) * 10).toFixed(1)}px)`;
    box.style.borderColor = accent + 'BB';
    box.innerHTML = cue.words.map((w, i) => {
      if (i === resolvedIdx) {
        const lightBg = (accent === '#FBBF24' || accent === '#EAB308' || accent === '#F59E0B');
        return `<span class="cw" style="background:${accent};color:${lightBg ? '#0F172A' : '#FFFFFF'};">${esc(w.text)}</span>`;
      }
      return `<span class="cw" style="color:${i < resolvedIdx ? '#FFFFFF' : 'rgba(255,255,255,0.60)'};">${esc(w.text)}</span>`;
    }).join('');
  }

  function updateLiveActionDock(activeNode, lt, dur, cueInfo) {
    const dock = document.getElementById('live-action-dock');
    const iconEl = document.getElementById('lad-icon');
    const textEl = document.getElementById('lad-text');
    const ringEl = document.getElementById('lad-ring-prog');
    if (!dock || !activeNode || activeNode.layout === 'OUTRO_CTA' || activeNode.style === 'ROOM_MASCOT_QA' || dur < 4.8) {
      if (dock) dock.style.display = 'none';
      return;
    }
    const cards = Array.isArray(activeNode.entry.cards) ? activeNode.entry.cards : [];
    const showAfter = Math.min(2.0, dur * 0.20);
    if (lt < showAfter || (!cards.length && !activeNode.entry.subheadline)) {
      dock.style.display = 'none';
      return;
    }
    // Cycle every ~2.8s or aligned with spoken cue index
    const beatIdx = cueInfo.idx >= 0 ? cueInfo.idx : Math.floor((lt - showAfter) / 2.8);
    const beatCount = Math.max(1, cards.length || 2);
    const card = cards[beatIdx % cards.length];
    const label = card ? (card.badge ? `${card.badge} • ${card.title}` : card.title) : (activeNode.entry.subheadline || activeNode.entry.headline);
    if (!label) {
      dock.style.display = 'none';
      return;
    }
    const accent = activeNode.isAltAmber ? '#FBBF24' : activeNode.accent;
    const localBeat = cueInfo.idx >= 0 ? cueInfo.cueProg : (((lt - showAfter) % 2.8) / 2.8);
    const pop = easeOutBack(clamp(localBeat / 0.18));
    dock.style.display = 'flex';
    dock.style.borderColor = accent + 'CC';
    dock.style.opacity = clamp(localBeat / 0.10, 0.72, 1).toFixed(2);
    dock.style.transform = `translateX(-50%) translateY(${((1 - pop) * 14).toFixed(1)}px) scale(${(0.95 + 0.05 * pop).toFixed(3)})`;
    iconEl.innerHTML = iconFor(beatIdx % Math.max(1, beatCount), accent);
    textEl.textContent = label;
    if (ringEl) {
      ringEl.setAttribute('stroke', accent);
      const circ = 81.68;
      ringEl.setAttribute('stroke-dashoffset', (circ * (1 - localBeat)).toFixed(2));
    }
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
    const activeDur = Math.max(0.5, activeNode.entry.endSec - activeNode.entry.startSec);
    const cueInfo = resolveActiveCue(activeNode, activeLt);

    // Top reel progress ribbon
    const topFill = document.getElementById('top-progress-fill');
    if (topFill) {
      topFill.style.width = `${(time / total * 100).toFixed(2)}%`;
      const accent = activeNode.isAltAmber ? '#0F172A' : activeNode.accent;
      topFill.style.background = `linear-gradient(90deg, ${accent}, #38BDF8)`;
    }

    // Living ambient parallax shapes
    const ambLayer = document.getElementById('ambient-layer');
    if (ambLayer) {
      const isLight = (activeNode.style === 'MINIMAL_BLUEPRINT' || activeNode.style === 'CREAM_GRID_EDU' || activeNode.style === 'PAPER_COLLAGE' || activeNode.style === 'ROOM_MASCOT_QA' || activeNode.style === 'VINTAGE_EDITORIAL' || (activeNode.style === 'MINT_MINIMAL_TALKING' && !STATE.hasBgFrame) || activeNode.isAltAmber);
      ambLayer.style.color = isLight ? '#0F172A' : '#FFFFFF';
      ambLayer.querySelectorAll('.amb-item').forEach(el => {
        const i = parseFloat(el.dataset.i || '0');
        const bx = parseFloat(el.dataset.x || '50');
        const by = parseFloat(el.dataset.y || '50');
        const dx = Math.sin(time * (0.45 + i * 0.08) + i) * 18;
        const dy = Math.cos(time * (0.38 + i * 0.07) + i * 1.7) * 26;
        const rot = (time * (12 + i * 4)) % 360;
        el.style.left = `${bx}%`;
        el.style.top = `${by}%`;
        el.style.transform = `translate(${dx.toFixed(1)}px, ${dy.toFixed(1)}px) rotate(${rot.toFixed(1)}deg)`;
      });
    }

    // Animate scene layers
    STATE.sceneNodes.forEach((n, i) => {
      const start = n.entry.startSec;
      const end = n.entry.endSec;
      const visible = (time >= start - 0.32 && time <= end + 0.32) || i === activeIdx;
      n.el.style.display = visible ? 'block' : 'none';
      if (!visible) return;

      const lt = Math.max(0, time - start);
      const dur = Math.max(0.5, end - start);
      const phase = clamp(lt / dur);
      const isEntering = i > 0 && time < start + 0.36;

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

      // Living camera rig: continuous drift + cue-synced micro beat punch!
      const cueLocal = (i === activeIdx && cueInfo.cue) ? (lt - cueInfo.cue.startSec) : 99;
      const beatPunch = cueLocal >= 0 && cueLocal < 0.36 ? Math.sin(cueLocal / 0.36 * Math.PI) * 0.022 : 0;
      const camScale = 1 + phase * 0.055 + Math.sin(lt * 0.7) * 0.006 + beatPunch;
      const panX = Math.sin(lt * 0.42 + i) * 10;
      const panY = Math.cos(lt * 0.34 + i) * 8;
      // Subtle paper stop-motion feel on PAPER_COLLAGE
      const jitter = n.style === 'PAPER_COLLAGE' ? Math.sin(Math.floor(lt * 4) * 12.9) * 0.35 : 0;
      n.el.style.transform = `translate(${panX.toFixed(1)}px, ${panY.toFixed(1)}px) scale(${camScale.toFixed(4)}) rotate(${jitter.toFixed(2)}deg)`;
      n.el.style.opacity = i === activeIdx ? 1 : 0.9;

      // Living style backgrounds
      if (n.style === 'NIGHT_TO_DAWN') {
        const skyP = easeInOutCubic(clamp(time / total));
        const r1 = Math.round(lerp(8, 251, skyP));
        const g1 = Math.round(lerp(13, 146, skyP));
        const b1 = Math.round(lerp(36, 60, skyP));
        const r2 = Math.round(lerp(15, 30, skyP));
        const g2 = Math.round(lerp(23, 58, skyP));
        const b2 = Math.round(lerp(62, 138, skyP));
        n.el.style.background = `linear-gradient(180deg, rgb(${r2},${g2},${b2}) 0%, rgb(${r1},${g1},${b1}) 100%)`;
        n.el.querySelectorAll('.anim-twinkle').forEach(s => {
          const si = parseFloat(s.dataset.i || '0');
          s.setAttribute('opacity', (0.25 + 0.7 * Math.abs(Math.sin(lt * 2.1 + si * 0.8))).toFixed(2));
        });
        n.el.querySelectorAll('.anim-zzz').forEach(z => {
          const zi = parseFloat(z.dataset.i || '0');
          const zp = (lt * 0.42 + zi * 0.33) % 1;
          z.setAttribute('transform', `translate(${(Math.sin(zp * Math.PI * 2) * 8).toFixed(1)}, ${(-zp * 28).toFixed(1)})`);
          z.setAttribute('opacity', (Math.sin(zp * Math.PI)).toFixed(2));
        });
        const nightBar = n.el.querySelector('.anim-night-bar');
        if (nightBar) nightBar.setAttribute('width', (40 + ((lt * 0.25) % 1) * 300).toFixed(1));
        const clk = n.el.querySelector('.anim-clock-hand');
        if (clk) clk.setAttribute('transform', `rotate(${(lt * 90) % 360} 618 90)`);
      }
      if (n.style === 'MINT_MINIMAL_TALKING') {
        n.el.classList.toggle('talking-dark', STATE.hasBgFrame);
      }
      if (n.style === 'ROOM_MASCOT_QA') {
        const isDay = phase > 0.48;
        const win = n.el.querySelector('.room-window');
        const cel = n.el.querySelector('.room-celestial');
        const cloud = n.el.querySelector('.room-cloud');
        if (win) win.setAttribute('fill', isDay ? '#7DD3FC' : '#1E293B');
        if (cel) {
          cel.setAttribute('fill', isDay ? '#FACC15' : '#FEF08A');
          cel.setAttribute('cy', (885 - Math.sin(phase * Math.PI) * 52).toFixed(1));
        }
        if (cloud) cloud.setAttribute('transform', `translate(${(Math.sin(lt * 0.4) * 32).toFixed(1)}, 0)`);
        const blink = (lt % 2.9) > 2.74;
        n.el.querySelectorAll('.mascot-eye').forEach(e => e.setAttribute('r', blink ? '1.5' : '8'));
        const mascot = n.el.querySelector('.room-mascot');
        if (mascot) mascot.setAttribute('transform', `translate(540, ${(1140 + Math.sin(lt * 2.8) * 10).toFixed(1)}) rotate(${(Math.sin(lt * 1.4) * 3).toFixed(1)})`);
      }

      n.el.querySelectorAll('.anim-pgrid').forEach(el => { el.style.backgroundPosition = `0 ${lt * 78}px`; });
      n.el.querySelectorAll('.anim-stripes').forEach(el => { el.style.transform = `translateX(${lt * 46}px)`; });
      n.el.querySelectorAll('.anim-sqgrid').forEach(el => { el.style.backgroundPosition = `${lt * 14}px ${-lt * 14}px`; });
      n.el.querySelectorAll('.anim-half').forEach(el => { el.style.transform = `rotate(${lt * 10}deg)`; });
      n.el.querySelectorAll('.anim-rot-slow').forEach(el => { el.style.transform = `rotate(${lt * 9}deg)`; });
      n.el.querySelectorAll('.anim-rot-rev').forEach(el => { el.style.transform = `rotate(${-lt * 7}deg)`; });

      // Staggered entrances paced across ACTUAL speaking duration (phase 0..1)
      n.el.querySelectorAll('.anim-item').forEach(el => {
        const dp = el.dataset.phase ? parseFloat(el.dataset.phase) : 0;
        const startT = dp * Math.min(dur, 9.0);
        const p = easeOutBack(prog(lt, startT, 0.46));
        el.style.opacity = prog(lt, startT, 0.22);
        el.style.transform = `translateY(${((1 - p) * 36).toFixed(1)}px)`;
      });

      // Radar rings pulsing continuously on HERO_HOOK / OUTRO_CTA
      n.el.querySelectorAll('.anim-radar').forEach(el => {
        const off = parseFloat(el.dataset.offset || '0');
        const rp = (lt * 0.55 + off) % 1;
        el.style.transform = `scale(${(0.75 + rp * 0.95).toFixed(3)})`;
        el.style.opacity = ((1 - rp) * 0.55).toFixed(3);
      });

      // SVG live strokes & hand-drawn ovals
      n.el.querySelectorAll('.anim-stroke').forEach((el, si) => {
        const len = parseFloat(el.dataset.len || '0');
        if (len > 0) el.style.strokeDashoffset = `${(len * (1 - easeInOutCubic(prog(lt, 0.12 + si * 0.12, 0.95)))).toFixed(1)}`;
      });
      n.el.querySelectorAll('.anim-oval').forEach(el => {
        const len = parseFloat(el.dataset.len || '0');
        if (len > 0) el.style.strokeDashoffset = `${(len * (1 - easeInOutCubic(prog(lt, 0.55, 0.78)))).toFixed(1)}`;
      });
      n.el.querySelectorAll('.anim-marker').forEach(el => {
        el.style.width = `${(easeOutCubic(prog(lt, 0.35, 0.65)) * 108).toFixed(1)}%`;
      });

      // Hero SVG live typing lines + orbiting dots
      n.el.querySelectorAll('.anim-code-svg').forEach(el => {
        const ci = parseFloat(el.dataset.i || '0');
        const baseW = ci === 0 ? 144 : (ci === 1 ? 110 : 128);
        const cp = (lt * 0.48 + ci * 0.28) % 1;
        const w = ci === 2 ? baseW * (0.3 + 0.7 * Math.sin(cp * Math.PI)) : baseW * (0.55 + 0.45 * Math.sin(cp * Math.PI));
        el.setAttribute('width', w.toFixed(1));
      });
      n.el.querySelectorAll('.anim-orbit-dot').forEach(el => {
        const a = lt * 1.9;
        el.setAttribute('cx', (220 + Math.cos(a) * 142).toFixed(1));
        el.setAttribute('cy', (200 + Math.sin(a) * 142).toFixed(1));
      });
      n.el.querySelectorAll('.anim-orbit-dot2').forEach(el => {
        const a = -lt * 1.35 + 1.2;
        el.setAttribute('cx', (220 + Math.cos(a) * 176).toFixed(1));
        el.setAttribute('cy', (200 + Math.sin(a) * 176).toFixed(1));
      });

      // Active focus chip cycling on HERO_HOOK
      const focusChips = n.el.querySelectorAll('.anim-focus-chip');
      if (focusChips.length) {
        const activeCi = Math.floor(lt / 2.4) % focusChips.length;
        focusChips.forEach((chip, ci) => {
          const isAct = ci === activeCi && lt > 1.2;
          chip.style.borderColor = isAct ? n.accent : '';
          chip.style.boxShadow = isAct ? `0 0 0 4px ${n.accent}33, 0 18px 36px rgba(0,0,0,0.22)` : '';
        });
      }

      // SPLIT_TABLET_DIFF live continuous motion
      n.el.querySelectorAll('.anim-scanline').forEach(el => {
        const sp = (lt * 0.42) % 1;
        el.style.top = `${(sp * 100).toFixed(1)}%`;
        el.style.opacity = Math.sin(sp * Math.PI).toFixed(2);
      });
      n.el.querySelectorAll('.anim-cfill').forEach(el => {
        const ci = parseFloat(el.dataset.i || '0');
        const cp = (lt * 0.36 + ci * 0.19) % 1;
        el.style.width = `${(18 + easeInOutCubic(Math.min(1, cp * 1.4)) * 82).toFixed(1)}%`;
      });
      n.el.querySelectorAll('.anim-prog').forEach(el => {
        const pp = (lt * 0.25) % 1;
        el.style.width = `${(easeInOutCubic(Math.min(1, pp * 1.25)) * 100).toFixed(1)}%`;
      });
      n.el.querySelectorAll('.anim-approve-btn').forEach(btn => {
        const cycle = lt % 4.2;
        const pressed = cycle > 1.55 && cycle < 1.85;
        btn.style.transform = `scale(${pressed ? 0.92 : 1})`;
        btn.style.background = cycle > 1.65 && cycle < 3.4 ? '#059669' : '#10B981';
        btn.style.boxShadow = cycle > 1.65 && cycle < 3.4 ? '0 0 0 6px rgba(16,185,129,0.32)' : 'none';
      });
      n.el.querySelectorAll('.anim-live-badge').forEach(b => {
        b.style.opacity = (0.55 + 0.45 * Math.sin(lt * 5.0)).toFixed(2);
      });

      // NODE_CONNECTOR bi-directional data flow + alternating card spotlight
      n.el.querySelectorAll('.anim-wire-dot').forEach(el => {
        const p = (lt * 0.78) % 1;
        el.setAttribute('cx', (390 + p * 140).toFixed(1));
        el.setAttribute('cy', (120 - Math.sin(p * Math.PI) * 62).toFixed(1));
      });
      n.el.querySelectorAll('.anim-wire-dot2').forEach(el => {
        const p = (lt * 0.62 + 0.5) % 1;
        el.setAttribute('cx', (530 - p * 140).toFixed(1));
        el.setAttribute('cy', (140 + Math.sin(p * Math.PI) * 58).toFixed(1));
      });
      const nodeCards = n.el.querySelectorAll('.anim-node-card');
      if (nodeCards.length >= 2) {
        const focusNi = Math.floor(lt / 2.8) % 2;
        nodeCards.forEach((card, ni) => {
          const isAct = ni === focusNi;
          card.style.borderColor = isAct ? (ni === 0 ? n.accent : '#10B981') : '';
          card.style.boxShadow = isAct ? `0 0 0 5px ${(ni === 0 ? n.accent : '#10B981')}35, 0 26px 54px rgba(0,0,0,0.22)` : '';
        });
        const statusTxt = n.el.querySelector('.node-status-txt');
        if (statusTxt) {
          const sp = Math.floor(lt / 2.8) % 3;
          statusTxt.textContent = sp === 0 ? 'ارسال خودکار...' : (sp === 1 ? 'در حال همگام‌سازی...' : 'همگام شد ✓');
        }
      }

      // CHECKLIST_NOTE / TIMELINE_STEPS active speaking spotlight
      const stepRows = n.el.querySelectorAll('.anim-step-row');
      if (stepRows.length) {
        const activeSi = Math.min(stepRows.length - 1, Math.floor(clamp((phase - 0.08) / 0.72) * stepRows.length));
        stepRows.forEach((row, si) => {
          const isAct = si === activeSi && phase >= 0.08;
          row.style.background = isAct ? `${n.accent}1A` : 'transparent';
          row.style.borderColor = isAct ? n.accent : 'transparent';
        });
        n.el.querySelectorAll('.anim-step-badge').forEach((badge, si) => {
          const isAct = si === activeSi && phase >= 0.08;
          badge.style.transform = `scale(${isAct ? (1.1 + 0.08 * Math.sin(lt * 7)).toFixed(3) : '1'})`;
        });
      }

      // CHART_METRICS staggered bars + active bar glow + live wave
      const bars = n.el.querySelectorAll('.anim-bar');
      if (bars.length) {
        const activeBi = Math.floor(lt / 2.2) % bars.length;
        bars.forEach((el, bi) => {
          const target = parseFloat(el.dataset.h || '60');
          const barStart = (0.08 + bi * 0.12) * Math.min(dur, 8.0);
          const surge = easeOutBack(prog(lt, barStart, 0.72));
          const breathe = 1 + 0.03 * Math.sin(lt * 3.5 + bi);
          el.style.height = `${clamp(target * surge * breathe, 0, 100).toFixed(1)}%`;
          el.style.boxShadow = bi === activeBi && lt > 1.2 ? `0 0 0 5px ${n.accent}55, 0 14px 32px rgba(0,0,0,0.28)` : '0 12px 26px rgba(0,0,0,0.18)';
        });
      }
      n.el.querySelectorAll('.anim-wave').forEach(el => {
        const wi = parseFloat(el.dataset.i || '0');
        const h = 14 + Math.abs(Math.sin(lt * 5.8 + wi * 0.78)) * 46;
        el.setAttribute('height', h.toFixed(1));
        el.setAttribute('y', ((72 - h) / 2).toFixed(1));
      });

      // COMMENT_QA typing dots -> reply snap
      const replyAt = Math.min(2.4, dur * 0.32);
      n.el.querySelectorAll('.anim-typing').forEach(tbox => {
        const showTyping = lt >= 0.45 && lt < replyAt;
        tbox.style.display = showTyping ? 'inline-flex' : 'none';
        if (showTyping) {
          tbox.querySelectorAll('span').forEach((dot, di) => {
            const dy = Math.sin(lt * 10 - di * 1.1) * 6;
            dot.style.transform = `translateY(${dy.toFixed(1)}px)`;
          });
        }
      });
      n.el.querySelectorAll('.anim-reply-card').forEach(rc => {
        const rp = easeOutBack(prog(lt, replyAt, 0.48));
        rc.style.opacity = prog(lt, replyAt, 0.18);
        rc.style.transform = `rotate(-1deg) translateY(${((1 - rp) * 34).toFixed(1)}px) scale(${(0.92 + 0.08 * rp).toFixed(3)})`;
      });

      // QUOTE_STAMP slam + burst + micro screen-shake
      const stampAt = Math.min(2.2, dur * 0.34);
      n.el.querySelectorAll('.anim-stamp').forEach(el => {
        const sp = easeOutBack(prog(lt, stampAt, 0.38));
        el.style.transform = `rotate(-12deg) scale(${sp.toFixed(3)})`;
        el.style.opacity = prog(lt, stampAt, 0.12);
      });
      n.el.querySelectorAll('.anim-burst').forEach(el => {
        const bp = prog(lt, stampAt + 0.06, 0.55);
        el.style.opacity = (bp > 0 && bp < 1 ? (1 - bp) * 0.9 : 0).toFixed(2);
        el.style.transform = `scale(${(0.65 + bp * 0.55).toFixed(3)})`;
      });
      n.el.querySelectorAll('.anim-shake-box').forEach(el => {
        const st = lt - stampAt;
        if (st >= 0 && st < 0.28) {
          const decay = (1 - st / 0.28);
          el.style.transform = `translate(${(Math.sin(st * 85) * 9 * decay).toFixed(1)}px, ${(Math.cos(st * 70) * 6 * decay).toFixed(1)}px)`;
        }
      });

      // OUTRO_CTA pulse
      n.el.querySelectorAll('.anim-cta').forEach(el => {
        const pulse = lt > 0.7 ? 1 + 0.05 * Math.sin((lt - 0.7) * 6.5) : 1;
        el.style.transform = `scale(${(easeOutBack(prog(lt, 0.35, 0.45)) * pulse).toFixed(3)})`;
      });
    });

    // Update top HUD (display:none when hidden so dots never shrink!)
    const pill = document.getElementById('hud-pill');
    const showPill = payload.showHeaderPill !== false && Boolean(payload.headerLabel);
    pill.style.display = showPill ? 'inline-block' : 'none';
    const isLight = (activeNode.style === 'MINIMAL_BLUEPRINT' || activeNode.style === 'CREAM_GRID_EDU' || activeNode.style === 'PAPER_COLLAGE' || activeNode.style === 'ROOM_MASCOT_QA' || activeNode.style === 'VINTAGE_EDITORIAL' || (activeNode.style === 'MINT_MINIMAL_TALKING' && !STATE.hasBgFrame) || activeNode.isAltAmber);
    if (showPill) {
      pill.textContent = payload.headerLabel;
      pill.style.color = isLight ? '#0F172A' : '#F8FAFC';
      pill.style.background = isLight ? 'rgba(255,255,255,0.82)' : 'rgba(15,23,42,0.72)';
      pill.style.borderColor = isLight ? 'rgba(15,23,42,0.2)' : 'rgba(255,255,255,0.24)';
    }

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
      d.style.width = i === activeDot ? '48px' : '14px';
      d.style.background = i === activeDot ? activeNode.accent : (i < activeDot ? (isLight ? '#0F172A' : '#FFFFFF') : (isLight ? 'rgba(15,23,42,0.22)' : 'rgba(255,255,255,0.28)'));
    }

    // Repeating cursor & tap cue on OUTRO_CTA and SPLIT_TABLET_DIFF
    const cursor = document.getElementById('cursor');
    const ring = document.getElementById('tap-ring');
    const isLand = document.getElementById('stage').classList.contains('landscape');
    if (activeNode.layout === 'SPLIT_TABLET_DIFF') {
      const cyc = activeLt % 4.2;
      if (cyc >= 0.7 && cyc <= 2.3) {
        const mp = easeInOutCubic(prog(cyc, 0.7, 0.75));
        const cx = (isLand ? 1160 : 720) - mp * (isLand ? 310 : 280);
        const cy = (isLand ? 700 : 1220) - mp * (isLand ? 130 : 165);
        const tapP = cyc >= 1.50 ? prog(cyc, 1.50, 0.55) : 0;
        cursor.style.display = 'block';
        cursor.style.left = `${cx.toFixed(1)}px`;
        cursor.style.top = `${cy.toFixed(1)}px`;
        cursor.style.transform = `scale(${tapP > 0 && tapP < 0.35 ? 0.84 : 1})`;
        if (tapP > 0 && tapP < 1) {
          ring.style.display = 'block';
          ring.style.left = `${(cx + 6).toFixed(1)}px`;
          ring.style.top = `${(cy + 6).toFixed(1)}px`;
          ring.style.borderColor = '#10B981';
          ring.style.transform = `translate(-50%, -50%) scale(${(0.25 + tapP * 1.45).toFixed(2)})`;
          ring.style.opacity = (1 - tapP).toFixed(2);
        } else {
          ring.style.display = 'none';
        }
      } else {
        cursor.style.display = 'none';
        ring.style.display = 'none';
      }
    } else if (activeNode.layout === 'OUTRO_CTA') {
      const cyc = activeLt % 3.2;
      if (cyc >= 0.6 && cyc <= 2.2) {
        const mp = easeInOutCubic(prog(cyc, 0.6, 0.75));
        const cx = (isLand ? 1240 : 780) - mp * (isLand ? 280 : 240);
        const cy = (isLand ? 860 : 1480) - mp * (isLand ? 160 : 200);
        const tapP = cyc >= 1.40 ? prog(cyc, 1.40, 0.55) : 0;
        cursor.style.display = 'block';
        cursor.style.left = `${cx.toFixed(1)}px`;
        cursor.style.top = `${cy.toFixed(1)}px`;
        cursor.style.transform = `scale(${tapP > 0 && tapP < 0.35 ? 0.84 : 1})`;
        if (tapP > 0 && tapP < 1) {
          ring.style.display = 'block';
          ring.style.left = `${(cx + 6).toFixed(1)}px`;
          ring.style.top = `${(cy + 6).toFixed(1)}px`;
          ring.style.borderColor = activeNode.accent;
          ring.style.transform = `translate(-50%, -50%) scale(${(0.25 + tapP * 1.45).toFixed(2)})`;
          ring.style.opacity = (1 - tapP).toFixed(2);
        } else {
          ring.style.display = 'none';
        }
      } else {
        cursor.style.display = 'none';
        ring.style.display = 'none';
      }
    } else {
      cursor.style.display = 'none';
      ring.style.display = 'none';
    }

    updateLiveActionDock(activeNode, activeLt, activeDur, cueInfo);
    updateCaption(activeNode, activeLt, cueInfo);
  };
})();
