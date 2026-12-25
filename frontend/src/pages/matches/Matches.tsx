import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
	Activity,
	ArrowRight,
	RefreshCw,
	Radio,
	Trophy,
	Wifi,
	WifiOff,
} from 'lucide-react'

import { getMatches } from '../../api/matches.api'
import type { Match } from '../../types/match.types'

export default function Matches() {
	const navigate = useNavigate()

	const [matches, setMatches] = useState<Match[]>([])
	const [loading, setLoading] = useState(true)
	const [error, setError] = useState<string | null>(null)
	const [refreshing, setRefreshing] = useState(false)

	const fetchMatches = useCallback(async (isRefresh = false) => {
		try {
			if (isRefresh) setRefreshing(true)
				else setLoading(true)

					setError(null)

					const data = await getMatches()
					setMatches(data)
		} catch {
			setError('Unable to fetch matches. Check your connection and try again.')
		} finally {
			setLoading(false)
			setRefreshing(false)
		}
	}, [])

	useEffect(() => {
		void fetchMatches()
	}, [fetchMatches])

	const liveMatches = matches.filter((match) => !match.completed)
	const completedMatches = matches.filter((match) => match.completed)

	return (
		<div className="min-h-screen bg-[#090B10] text-white">
		<div className="mx-auto max-w-360 px-5 py-10 md:px-10">

		{/* Heading */}
		<div className="mb-10 flex flex-col justify-between gap-5 sm:flex-row sm:items-end">
		<div>
		<div className="mb-3 flex items-center gap-2">
		<Radio size={15} className="text-red-400" />
		<span className="text-[10px] font-bold tracking-[0.22em] text-red-400">
		KRICKET • LIVE COVERAGE
		</span>
		</div>

		<h1 className="font-display text-4xl font-bold tracking-tight md:text-5xl">
		MATCH <span className="text-red-400">CENTRE.</span>
		</h1>

		<p className="mt-3 text-sm text-zinc-500">
		Follow every delivery. Stay ahead of the game.
			</p>
		</div>

		<button
		onClick={() => void fetchMatches(true)}
		disabled={loading || refreshing}
		className="flex items-center justify-center gap-2 self-start rounded-lg border border-white/10 bg-white/[0.03] px-4 py-2.5 text-xs font-semibold text-zinc-300 transition hover:border-red-400/30 hover:text-white disabled:opacity-50 sm:self-auto"
		>
		<RefreshCw
		size={14}
		className={refreshing ? 'animate-spin' : ''}
		/>
		Refresh
		</button>
		</div>

		{/* Stats */}
		<div className="mb-10 grid grid-cols-2 gap-3 md:grid-cols-3">
		<StatCard
		label="TOTAL MATCHES"
		value={matches.length}
		icon={<Trophy size={17} />}
		/>
		<StatCard
		label="LIVE MATCHES"
		value={liveMatches.length}
		icon={<Activity size={17} />}
		accent
		/>
		<div className="col-span-2 md:col-span-1">
		<StatCard
		label="COMPLETED"
		value={completedMatches.length}
		icon={<Wifi size={17} />}
		/>
		</div>
		</div>

		{/* Error */}
		{error && (
			<div className="mb-8 flex flex-col gap-3 rounded-xl border border-red-400/20 bg-red-400/[0.05] p-5 sm:flex-row sm:items-center sm:justify-between">
			<div className="flex items-center gap-3">
			<WifiOff size={18} className="text-red-400" />
			<p className="text-sm text-zinc-300">{error}</p>
			</div>
			<button
			onClick={() => void fetchMatches()}
			className="text-left text-xs font-bold text-red-400 hover:text-red-300"
			>
			TRY AGAIN
			</button>
			</div>
		)}

		{/* Loading */}
		{loading ? (
			<div className="grid gap-4 md:grid-cols-2">
			{[1, 2].map((item) => (
				<div
				key={item}
				className="h-52 animate-pulse rounded-xl border border-white/[0.06] bg-white/[0.025]"
				/>
			))}
			</div>
		) : (
		<>
		{/* Live matches */}
		<section className="mb-12">
		<SectionHeading
		title="LIVE MATCHES"
		count={liveMatches.length}
		live
		/>

		{liveMatches.length > 0 ? (
			<div className="grid gap-4 md:grid-cols-2">
			{liveMatches.map((match) => (
				<MatchCard
				key={match.id}
				match={match}
				onClick={() => navigate(`/matches/${match.id}`)}
				/>
			))}
			</div>
		) : (
		<EmptyState message="No live matches at the moment." />
		)}
		</section>

		{/* Completed matches */}
		<section>
		<SectionHeading
		title="COMPLETED MATCHES"
		count={completedMatches.length}
		/>

		{completedMatches.length > 0 ? (
			<div className="grid gap-4 md:grid-cols-2">
			{completedMatches.map((match) => (
				<MatchCard
				key={match.id}
				match={match}
				onClick={() => navigate(`/matches/${match.id}`)}
				/>
			))}
			</div>
		) : (
		<EmptyState message="No completed matches available." />
		)}
		</section>
		</>
		)}
		</div>
		</div>
	)
}

function StatCard({
	label,
	value,
	icon,
	accent = false,
}: {
		label: string
		value: number
		icon: React.ReactNode
		accent?: boolean
	}) {
		return (
			<div className="rounded-xl border border-white/[0.07] bg-white/[0.025] p-5">
			<div className={`mb-4 ${accent ? 'text-red-400' : 'text-zinc-500'}`}>
			{icon}
			</div>
			<p className="font-display text-3xl font-bold">{value}</p>
			<p className="mt-1 text-[9px] font-bold tracking-[0.18em] text-zinc-500">
			{label}
			</p>
			</div>
		)
	}

	function SectionHeading({
		title,
		count,
		live = false,
	}: {
			title: string
			count: number
			live?: boolean
		}) {
			return (
				<div className="mb-5 flex items-center justify-between">
				<div className="flex items-center gap-3">
				{live && (
					<span className="relative flex h-2 w-2">
					<span className="absolute h-full w-full animate-ping rounded-full bg-red-400 opacity-60" />
					<span className="relative h-2 w-2 rounded-full bg-red-400" />
					</span>
				)}
				<h2 className="text-xs font-bold tracking-[0.16em] text-zinc-200">
				{title}
				</h2>
				</div>
				<span className="font-mono text-xs text-zinc-500">
				{String(count).padStart(2, '0')}
				</span>
				</div>
			)
		}

		function MatchCard({
			match,
			onClick,
		}: {
			match: Match
			onClick: () => void
		}) {
			return (
				<button
				onClick={onClick}
				className="group w-full rounded-xl border border-white/[0.07] bg-white/[0.025] p-5 text-left transition duration-300 hover:border-red-400/30 hover:bg-white/[0.04]"
				>
				<div className="mb-5 flex items-center justify-between">
				<div className="flex items-center gap-2">
				<span
				className={`h-1.5 w-1.5 rounded-full ${
					match.completed ? 'bg-zinc-500' : 'animate-pulse bg-red-400'
				}`}
				/>
				<span className={`text-[9px] font-bold tracking-[0.16em] ${
					match.completed ? 'text-zinc-500' : 'text-red-400'
				}`}>
				{match.completed ? 'COMPLETED' : 'LIVE'}
				</span>
				</div>

				<span className="font-mono text-[10px] text-zinc-600">
				ID: {match.id}
				</span>
				</div>

				<div className="grid grid-cols-[1fr_auto_1fr] items-center gap-3">
				<div>
				<p className="font-display text-lg font-bold leading-tight md:text-xl">
				{match.homeTeam}
				</p>
				<p className="mt-1 text-[10px] text-zinc-600">HOME</p>
				</div>

				<span className="font-display text-xs font-bold text-zinc-600">
				VS
				</span>

				<div className="text-right">
				<p className="font-display text-lg font-bold leading-tight md:text-xl">
				{match.awayTeam}
				</p>
				<p className="mt-1 text-[10px] text-zinc-600">AWAY</p>
				</div>
				</div>

				<div className="my-5 h-px bg-white/[0.06]" />

				<div className="flex items-end justify-between">
				<div>
				<p className="font-display text-3xl font-bold tracking-tight">
				{match.runs}
				<span className="ml-1 text-xl text-zinc-500">/{match.wickets}</span>
				</p>
				<p className="mt-1 font-mono text-[10px] text-zinc-500">
				{match.overs} OVERS
				</p>
				</div>

				<div className="text-right">
				<p className="text-[10px] font-semibold text-zinc-400">
				INNINGS {match.innings}
				</p>
				<p className="mt-1 text-[10px] text-zinc-600">
				CYCLE {match.cycle}
				</p>
				</div>
				</div>

				<div className="mt-5 flex items-center justify-between border-t border-white/[0.06] pt-4">
				<span className="text-[10px] font-semibold text-zinc-500">
				VIEW MATCH CENTRE
				</span>
				<ArrowRight
				size={15}
				className="text-zinc-600 transition group-hover:translate-x-1 group-hover:text-red-400"
				/>
				</div>
				</button>
			)
		}

		function EmptyState({ message }: { message: string }) {
			return (
				<div className="flex min-h-36 flex-col items-center justify-center rounded-xl border border-dashed border-white/[0.08] text-center">
				<Radio size={22} className="mb-3 text-zinc-600" />
				<p className="text-xs text-zinc-500">{message}</p>
				</div>
			)
		}

