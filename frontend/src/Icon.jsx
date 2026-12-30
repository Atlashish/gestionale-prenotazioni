const PATHS = {
  agenda: 'M4 9h16M8 3v4M16 3v4M5 5h14a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1Z',
  servizi: 'M8.2 8.2 20 20M8.2 15.8 20 4M6 9a3 3 0 1 0 0-6 3 3 0 0 0 0 6ZM6 21a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z',
  team: 'M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM2 21a7 7 0 0 1 14 0M16 3.5a4 4 0 0 1 0 7M18 14.5a7 7 0 0 1 4 6.5',
  prodotti: 'M10 3h4v4h-4zM9.5 7h5c2 .8 3 2.2 3 4.200V20a1 1 0 0 1-1 1h-9a1 1 0 0 1-1-1v-8.800c0-2 1-3.4 3-4.200ZM6.5 13h11M6.5 17h11',
  incassi: 'M4 20h16M7 16v-5M12 16V5M17 16V9',
  prima: 'm14 6-6 6 6 6',
  dopo: 'm10 6 6 6-6 6',
};

export default function Icon({ name }) {
  return (
    <svg className="icon" viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" strokeLinejoin="round">
      <path d={PATHS[name]} />
    </svg>
  );
}
