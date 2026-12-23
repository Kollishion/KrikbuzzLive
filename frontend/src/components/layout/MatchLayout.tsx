import { NavLink, Outlet, useParams, Link } from 'react-router-dom';
import {
	Activity,
	MessageCircle,
	Trophy,
	BrainCircuit,
	ChartNoAxesCombined,
	Radio,
	ChevronRight,
	CircleDot,
} from 'lucide-react';

const navigation = [
	{
		label: 'Overview',
		path: '',
		icon: Activity,
	},
	{
		label: 'Predictions',
		path: '/predictions',
		icon: ChartNoAxesCombined,
	},
	{
		label: 'Leaderboard',
		path: '/leaderboard',
		icon: Trophy,
	},
	{
		label: 'Chat',
		path: '/chat',
		icon: MessageCircle,
	},
	{
		label: 'Ask AI',
		path: '/ask',
		icon: BrainCircuit,
	},
];

export default function MatchLayout() {
	const { matchId } = useParams();

	const basePath = `/matches/${matchId}`;

	return (
		<div className="min-h-screen bg-[#090B10] text-white">
		{/* Background glow */}
		<div className="pointer-events-none fixed inset-0 overflow-hidden">
		<div className="absolute -top-40 left-1/2 h-96 w-96 -translate-x-1/2 rounded-full bg-red-500/5 blur-[120px]" />
		</div>

		{/* Header */}
		<header className="sticky top-0 z-50 border-b border-white/[0.06] bg-[#090B10]/90 backdrop-blur-xl">
		<div className="mx-auto flex h-[72px] max-w-[1440px] items-center justify-between px-5 md:px-10">

		{/* Logo */}
		<Link to="/matches" className="flex items-center gap-2.5">
		<div className="flex h-9 w-9 items-center justify-center rounded-xl bg-red-400 text-[#090B10]">
		<Radio size={21} strokeWidth={2.5} />
		</div>

		<div className="flex flex-col">
		<span className="font-display text-xl font-bold tracking-tight">
		KRIKBUZZ<span className="text-red-400">LIVE</span>
		</span>
		<span className="text-[9px] font-semibold tracking-[0.25em] text-zinc-500">
		THE GAME NEVER STOPS
		</span>
		</div>
		</Link>

		{/* Live indicator */}
		<div className="hidden items-center gap-2 rounded-full border border-red-400/20 bg-red-400/[0.06] px-3 py-1.5 sm:flex">
		<span className="relative flex h-2 w-2">
		<span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-red-400 opacity-60" />
		<span className="relative inline-flex h-2 w-2 rounded-full bg-red-400" />
		</span>
		<span className="text-[10px] font-bold tracking-[0.16em] text-red-400">
		LIVE NOW
		</span>
		</div>

		{/* Match ID */}
		<div className="hidden items-center gap-2 text-sm text-zinc-500 md:flex">
		<CircleDot size={14} className="text-red-400" />
		<span>Match</span>
		<span className="font-mono font-semibold text-zinc-300">
		{matchId}
		</span>
		</div>
		</div>
		</header>

		{/* Main content */}
		<main className="relative mx-auto max-w-[1440px] px-5 pb-12 pt-8 md:px-10">

		{/* Breadcrumb */}
		<div className="mb-7 flex items-center gap-2 text-xs font-medium text-zinc-500">
		<Link to="/matches" className="transition hover:text-white">
		Matches
		</Link>
		<ChevronRight size={13} />
		<span className="text-zinc-300">Match Centre</span>
		<ChevronRight size={13} />
		<span className="font-mono text-red-400">{matchId}</span>
		</div>

		{/* Match heading */}
		<div className="mb-8 flex flex-col justify-between gap-5 sm:flex-row sm:items-end">
		<div>
		<div className="mb-3 flex items-center gap-2">
		<span className="h-1.5 w-1.5 rounded-full bg-red-400" />
		<span className="text-[10px] font-bold tracking-[0.22em] text-red-400">
		MATCH CENTRE
		</span>
		</div>

		<h1 className="font-display text-4xl font-bold tracking-tight md:text-5xl">
		THE LIVE <span className="text-red-400">ARENA.</span>
		</h1>

		<p className="mt-2 text-sm text-zinc-500">
		Every ball. Every moment. All in real time.
			</p>
		</div>

		<div className="flex items-center gap-2 self-start rounded-lg border border-white/[0.07] bg-white/[0.025] px-3 py-2 sm:self-auto">
		<span className="text-[10px] font-semibold uppercase tracking-wider text-zinc-500">
		Match ID
		</span>
		<span className="font-mono text-xs text-zinc-300">
		{matchId}
		</span>
		</div>
		</div>

		{/* Navigation */}
		<div className="mb-7 border-b border-white/[0.07]">
		<nav className="-mb-px flex gap-1 overflow-x-auto scrollbar-none">
		{navigation.map(({ label, path, icon: Icon }) => (
			<NavLink
			key={label}
			to={`${basePath}${path}`}
			end={path === ''}
			className={({ isActive }) =>
				`group flex shrink-0 items-center gap-2.5 border-b-2 px-4 py-4 text-xs font-semibold transition-all ${
					isActive
						? 'border-red-400 text-red-400'
						: 'border-transparent text-zinc-500 hover:text-zinc-200'
				}`
			}
			>
			{({ isActive }) => (
				<>
				<Icon
				size={16}
				className={
					isActive
						? 'text-red-400'
						: 'text-zinc-500 group-hover:text-zinc-300'
				}
				/>
				{label}
				{label === 'Ask AI' && (
					<span className="rounded bg-violet-500/15 px-1.5 py-0.5 text-[9px] font-bold text-violet-400">
					AI
					</span>
				)}
				</>
			)}
			</NavLink>
		))}
		</nav>
		</div>

		{/* Nested route content */}
		<section className="min-h-[400px]">
		<Outlet />
		</section>

		</main>

		{/* Footer */}
		<footer className="relative border-t border-white/[0.06]">
		<div className="mx-auto flex max-w-[1440px] flex-col items-center justify-between gap-2 px-5 py-6 text-[10px] font-medium tracking-wider text-zinc-600 sm:flex-row md:px-10">
		<span>© 2026 KRIKBUZZ LIVE</span>
		<span>BUILT FOR THE LOVE OF CRICKET.</span>
			</div>
		</footer>
		</div>
	);
}

