import { useEffect, useRef } from 'react';

const GAP = 7;
const STEP = 28;
const REACH = 130;

/** Fine combed strands that drift slowly and part around the pointer. Purely decorative. */
export default function Strands() {
  const ref = useRef(null);

  useEffect(() => {
    const canvas = ref.current;
    const surface = canvas.parentElement;
    const pen = canvas.getContext('2d');
    const still = matchMedia('(prefers-reduced-motion: reduce)');
    const pointer = { x: 0, y: 0, force: 0, target: 0 };
    let width = 0;
    let height = 0;
    let frame = 0;
    let onScreen = true;

    function draw(ms) {
      const t = ms / 9000;
      pointer.force += (pointer.target - pointer.force) * 0.06;
      pen.clearRect(0, 0, width, height);
      const count = Math.ceil(height / GAP) + 24;
      for (let i = 0; i < count; i += 1) {
        const base = (i - 12) * GAP;
        // Every strand has its own weight and shine, always the same one.
        const grain = Math.abs(Math.sin(i * 12.9898) * 43758.5453) % 1;
        pen.beginPath();
        for (let x = -STEP; x <= width + STEP; x += STEP) {
          const u = x / 520;
          let y = base
            + Math.sin(u * 1.7 + t * 2.1 + i * 0.018) * 34
            + Math.sin(u * 3.1 - t * 1.4 + i * 0.045) * 11 * (0.4 + grain);
          if (pointer.force > 0.01) {
            const dx = x - pointer.x;
            const dy = y - pointer.y;
            const near = Math.exp(-(dx * dx + dy * dy) / (REACH * REACH));
            y += Math.tanh(dy / 22) * near * 30 * pointer.force;
          }
          if (x < 0) pen.moveTo(x, y);
          else pen.lineTo(x, y);
        }
        pen.lineWidth = 0.6 + grain * 1.1;
        pen.strokeStyle = `rgb(206 214 220 / ${0.1 + grain * 0.32})`;
        pen.stroke();
      }
    }

    function loop(ms) {
      draw(ms);
      frame = requestAnimationFrame(loop);
    }
    function restart() {
      cancelAnimationFrame(frame);
      if (still.matches) draw(0);
      else if (onScreen) frame = requestAnimationFrame(loop);
    }
    function resize() {
      const ratio = Math.min(devicePixelRatio, 1.5);
      width = surface.clientWidth;
      height = surface.clientHeight;
      canvas.width = width * ratio;
      canvas.height = height * ratio;
      pen.setTransform(ratio, 0, 0, ratio, 0, 0);
      pen.lineJoin = 'round';
      restart();
    }
    function move(event) {
      const box = canvas.getBoundingClientRect();
      pointer.x = event.clientX - box.left;
      pointer.y = event.clientY - box.top;
      pointer.target = 1;
    }
    const leave = () => { pointer.target = 0; };

    const sizes = new ResizeObserver(resize);
    const visibility = new IntersectionObserver(([entry]) => { onScreen = entry.isIntersecting; restart(); });
    sizes.observe(surface);
    visibility.observe(surface);
    surface.addEventListener('pointermove', move);
    surface.addEventListener('pointerleave', leave);
    still.addEventListener('change', restart);
    return () => {
      cancelAnimationFrame(frame);
      sizes.disconnect();
      visibility.disconnect();
      surface.removeEventListener('pointermove', move);
      surface.removeEventListener('pointerleave', leave);
      still.removeEventListener('change', restart);
    };
  }, []);

  return <canvas ref={ref} className="strands" aria-hidden="true" />;
}
