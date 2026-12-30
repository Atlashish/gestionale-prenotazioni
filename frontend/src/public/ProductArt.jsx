import { useId } from 'react';

/** Outline of each packaging: [cap, body, label], in a 120 × 150 box standing on y = 138. */
const SHAPES = {
  BOTTLE: ['M49 14h22v20H49z', 'M46 34h28c10 3 14 10 14 20v76a8 8 0 0 1-8 8H40a8 8 0 0 1-8-8V54c0-10 4-17 14-20Z', [32, 70, 56, 40]],
  JAR: ['M26 62h68a4 4 0 0 1 4 4v18H22V66a4 4 0 0 1 4-4Z', 'M25 84h70v44a10 10 0 0 1-10 10H35a10 10 0 0 1-10-10Z', [25, 96, 70, 26]],
  TUBE: ['M46 118h28v18a2 2 0 0 1-2 2H48a2 2 0 0 1-2-2Z', 'M30 14h60l-7 98a6 6 0 0 1-6 6H43a6 6 0 0 1-6-6Z', [35.2, 44, 49.6, 38]],
  SPRAY: ['M44 30h18V20H42a4 4 0 0 1 0-8h30a6 6 0 0 1 6 6v22H44Z', 'M42 40h36c7 3 10 9 10 17v73a8 8 0 0 1-8 8H40a8 8 0 0 1-8-8V57c0-8 3-14 10-17Z', [32, 72, 56, 40]],
};

export default function ProductArt({ packaging }) {
  const id = useId();
  const [cap, body, [x, y, width, height]] = SHAPES[packaging];
  return (
    <svg className="product-art" viewBox="0 0 120 150" aria-hidden="true">
      <defs>
        <linearGradient id={`${id}s`}>
          <stop offset="0" stopColor="#2a3036" /><stop offset=".28" stopColor="#6d7880" /><stop offset=".42" stopColor="#4a535b" /><stop offset="1" stopColor="#22272c" />
        </linearGradient>
        <linearGradient id={`${id}c`}>
          <stop offset="0" stopColor="#9aa4ab" /><stop offset=".3" stopColor="#f3f5f6" /><stop offset=".55" stopColor="#c0c8cd" /><stop offset="1" stopColor="#848e95" />
        </linearGradient>
        <linearGradient id={`${id}l`}>
          <stop offset="0" stopColor="#5c1422" /><stop offset=".3" stopColor="#94304a" /><stop offset="1" stopColor="#5c1422" />
        </linearGradient>
      </defs>
      <ellipse cx="60" cy="139" rx="44" ry="5" fill="#24292e" opacity=".16" />
      <path d={cap} fill={`url(#${id}c)`} />
      <path d={body} fill={`url(#${id}s)`} />
      <rect x={x} y={y} width={width} height={height} fill={`url(#${id}l)`} />
      <path d={`M${60 - width * 0.28} ${y + height * 0.42}h${width * 0.56}M${60 - width * 0.17} ${y + height * 0.66}h${width * 0.34}`} stroke="#fff" strokeWidth="1.6" strokeLinecap="round" opacity=".85" />
    </svg>
  );
}
