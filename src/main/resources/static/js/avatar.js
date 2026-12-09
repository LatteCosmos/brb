// Memoji avatar, shared by both pages.
// A scene shows either its own Memoji image (see IMAGES) or the default face plus a vector prop drawn on top.
// To add a new pose: export a Memoji sticker from your iPhone, cut out the background,
// save it in /static/avatars/ and add it to IMAGES, e.g.  SLEEP: '/avatars/sleep.png'
// Usage: Avatar.render(divElement, "CODING")
(function () {
  const DEFAULT_IMAGE = '/avatars/default.png';

  const IMAGES = {
    CODING: '/avatars/laptop.png',
    LEETCODE: '/avatars/laptop.png',
  };

  // Props are drawn in a 100 x 100 box laid over the avatar.
  // The face sits at roughly: glasses y 41–59, chin y ~74, hair x 14–86.
  const PROPS = {
    STUDY: `
      <g class="p-book">
        <path d="M10 74 Q30 66 50 73 Q70 66 90 74 L90 101 L10 101 Z" fill="#d9534f"/>
        <path d="M13 73 Q31 65 50 72 L50 100 Q31 93 13 100 Z" fill="#fffaf0"/>
        <path d="M87 73 Q69 65 50 72 L50 100 Q69 93 87 100 Z" fill="#fffdf8"/>
        <path d="M50 72 L50 100" stroke="#e2d9c8" stroke-width="1"/>
        <g stroke="#c9ced6" stroke-width="1.4" stroke-linecap="round" fill="none">
          <path d="M19 78 Q31 73 44 78"/><path d="M19 83 Q31 78 44 83"/><path d="M19 88 Q31 83 40 87"/>
          <path d="M56 78 Q69 73 81 78"/><path d="M56 83 Q69 78 81 83"/><path d="M56 88 Q66 84 78 87"/>
        </g>
      </g>`,
    DRIVING: `
      <g class="p-wheel">
        <circle cx="50" cy="89" r="25" fill="none" stroke="#3d3d4a" stroke-width="6"/>
        <circle cx="50" cy="89" r="7" fill="#3d3d4a"/>
        <path d="M25 89 L43 89 M57 89 L75 89" stroke="#3d3d4a" stroke-width="5" stroke-linecap="round"/>
        <circle cx="50" cy="89" r="2.5" fill="#e46b8a"/>
      </g>`,
    EATING: `
      <g class="p-steam" fill="none" stroke="#ffffff" stroke-width="2" stroke-linecap="round" opacity="0.9">
        <path d="M40 74 q-3 -4 0 -8 q3 -4 0 -8"/><path d="M50 74 q-3 -4 0 -8 q3 -4 0 -8"/><path d="M60 74 q-3 -4 0 -8 q3 -4 0 -8"/>
      </g>
      <path d="M62 62 L80 84 M67 60 L83 82" stroke="#b07d4f" stroke-width="2.2" stroke-linecap="round"/>
      <path d="M22 80 Q24 101 50 101 Q76 101 78 80 Z" fill="#5b8fd6"/>
      <path d="M30 90 Q50 95 70 90" stroke="#ffffff" stroke-width="1.6" fill="none" opacity="0.6"/>
      <ellipse cx="50" cy="80" rx="28" ry="5" fill="#f4d35e"/>
      <path d="M32 80 q4 -3 8 0 t8 0 t8 0 t8 0" stroke="#e0b93f" stroke-width="1.3" fill="none"/>`,
    WORK: `
      <g class="p-bag">
        <path d="M71 70 Q71 60 79 60 Q87 60 87 70" fill="none" stroke="#c9a227" stroke-width="2.5"/>
        <rect x="64" y="69" width="30" height="30" rx="3" fill="#f2a65a"/>
        <rect x="71" y="78" width="16" height="9" rx="2" fill="#fffaf0"/>
      </g>`,
    SLEEP: `
      <rect x="10" y="47" width="80" height="4" rx="2" fill="#5b4fb5"/>
      <rect x="24" y="39" width="52" height="22" rx="10" fill="#7b6cd9"/>
      <g fill="none" stroke="#ffffff" stroke-width="2" stroke-linecap="round">
        <path d="M31 50 Q37 55 43 50"/><path d="M57 50 Q63 55 69 50"/>
        <path d="M33 53 L32 55 M37 54.5 L37 57 M41 53 L42 55"/><path d="M59 53 L58 55 M63 54.5 L63 57 M67 53 L68 55"/>
      </g>`,
    FOCUS: `
      <path d="M13 58 Q11 5 50 5 Q89 5 87 58" fill="none" stroke="#3d3d4a" stroke-width="5" stroke-linecap="round"/>
      <rect x="5" y="46" width="14" height="24" rx="7" fill="#ff8fab"/>
      <rect x="81" y="46" width="14" height="24" rx="7" fill="#ff8fab"/>
      <rect x="8" y="50" width="4" height="16" rx="2" fill="#ffffff" opacity="0.5"/>
      <rect x="84" y="50" width="4" height="16" rx="2" fill="#ffffff" opacity="0.5"/>`,
    HIDDEN: `
      <g class="p-sign">
        <rect x="27" y="75" width="46" height="23" rx="5" fill="#ffffff" stroke="#3d3d4a" stroke-width="2"/>
        <text x="50" y="91" text-anchor="middle" font-size="12" font-weight="800" fill="#3d3d4a"
              font-family="ui-rounded, system-ui, sans-serif">BRB</text>
      </g>`,
    JUST_DONE: `
      <g class="p-phone">
        <rect x="61" y="62" width="24" height="40" rx="5" fill="#2f2f3a"/>
        <rect x="63.5" y="66" width="19" height="30" rx="2" fill="#9be7ff" class="p-screen"/>
        <rect x="66" y="70" width="12" height="6" rx="3" fill="#ffffff"/>
        <rect x="68" y="79" width="12" height="6" rx="3" fill="#e46b8a"/>
        <circle cx="68" cy="91" r="1.4" fill="#2f2f3a"/><circle cx="73" cy="91" r="1.4" fill="#2f2f3a"/><circle cx="78" cy="91" r="1.4" fill="#2f2f3a"/>
      </g>`,
  };

  function render(el, scene) {
    if (el.dataset.scene === scene && el.childElementCount) return; // don't restart animations on every update
    el.dataset.scene = scene;
    const img = IMAGES[scene] || DEFAULT_IMAGE;
    const prop = PROPS[scene]
      ? `<svg class="prop" viewBox="0 0 100 100" preserveAspectRatio="xMidYMid meet" aria-hidden="true">${PROPS[scene]}</svg>`
      : '';
    const zzz = scene === 'SLEEP' ? '<div class="zzz"><span>z</span><span>z</span><span>Z</span></div>' : '';
    el.innerHTML = `<div class="disc"></div><img class="face" alt="" src="${img}">${prop}${zzz}`;
  }

  window.Avatar = { render };
})();
