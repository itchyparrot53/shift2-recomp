// The first thing on the page: rain on a track at night, and a car that brakes. The page works the same without it.

const DROPS = 170;

/** Draws the rain on the canvas in the stage, and lights the brakes: now and then, and when someone is about to download. */
export function start(stage, buttons) {
  const still = matchMedia('(prefers-reduced-motion: reduce)'), canvas = stage.querySelector('canvas'), pen = canvas.getContext('2d');
  const drops = Array.from({ length: DROPS }, () => ({ x: Math.random(), y: Math.random(), far: Math.random() }));
  let before = 0, frame = 0, seen = true, held = false, wide = 0, high = 0;

  function draw(now) {
    const passed = Math.min(.05, (now - before) / 1000);
    before = now;
    const k = Math.min(devicePixelRatio || 1, 1.5), w = Math.round(stage.clientWidth * k), h = Math.round(stage.clientHeight * k);
    if (w !== wide || h !== high) { canvas.width = wide = w; canvas.height = high = h; }
    pen.clearRect(0, 0, w, h);
    pen.lineCap = 'round';
    for (const drop of drops) {
      // Near drops are longer, brighter and faster.
      const near = 1 - drop.far, long = (10 + 34 * near * near) * k;
      drop.y += passed * (.7 + 1.1 * near);
      if (drop.y > 1.08) { drop.y = -.08; drop.x = Math.random() * 1.25; }
      const x = (drop.x - drop.y * .16) * w, y = drop.y * h;
      pen.globalAlpha = .1 + .34 * near * near;
      pen.lineWidth = (.6 + 1.1 * near) * k;
      pen.strokeStyle = '#b9d8ee';
      pen.beginPath();
      pen.moveTo(x, y);
      pen.lineTo(x - long * .24, y + long);
      pen.stroke();
    }
    frame = requestAnimationFrame(draw);
  }
  function run() {
    cancelAnimationFrame(frame);
    if (seen && !document.hidden && !still.matches) { before = performance.now(); frame = requestAnimationFrame(draw); }
    else if (still.matches) pen.clearRect(0, 0, canvas.width, canvas.height);
  }

  // The brakes. They stay on for as long as a download button is held or pointed at.
  let turn = 0;
  const brake = on => stage.classList.toggle('brake', on || held || still.matches);
  const tap = () => { brake(true); clearTimeout(turn); turn = setTimeout(() => { brake(false); turn = setTimeout(tap, 5200); }, 2600); };
  for (const button of buttons) {
    for (const [name, on] of [['pointerenter', true], ['pointerleave', false], ['focus', true], ['blur', false]]) button.addEventListener(name, () => { held = on; brake(on); });
  }
  turn = setTimeout(tap, 700);
  brake(false);

  new IntersectionObserver(([e]) => { seen = e.isIntersecting; run(); }).observe(stage);
  document.addEventListener('visibilitychange', run);
  still.addEventListener('change', () => { run(); brake(false); });
  run();
}
