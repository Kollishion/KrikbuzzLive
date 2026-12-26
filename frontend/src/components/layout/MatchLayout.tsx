import { Outlet, useParams, Link } from "react-router-dom";
import { Radio, ChevronRight, CircleDot } from "lucide-react";
import { useMatchSocket } from "../../hooks/useMatchSocket";
import VoiceCommentary from "../../pages/matches/VoiceCommentary.tsx";
import Chat from "../../pages/matches/Chat";
type MatchLayoutProps = {
  chatOpen: boolean;
  onCloseChat: () => void;
};

export default function MatchLayout({
  chatOpen,
  onCloseChat,
}: MatchLayoutProps) {
  const { matchId } = useParams();
  const { status, latestBall, messages, addMessage } = useMatchSocket(matchId);
  return (
    <div className="min-h-screen bg-[#090B10] text-white">
      <div className="pointer-events-none fixed inset-0 overflow-hidden">
        <div className="absolute -top-40 left-1/2 h-96 w-96 -translate-x-1/2 rounded-full bg-red-500/5 blur-[120px]" />
      </div>

      <header className="sticky top-0 z-50 border-b border-white/6 bg-[#090B10]/90 backdrop-blur-xl">
        <div className="mx-auto flex h-18 max-w-360 items-center justify-between px-5 md:px-10">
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

          <div className="hidden items-center gap-2 rounded-full border border-red-400/20 bg-red-400/6 px-3 py-1.5 sm:flex">
            <span className="relative flex h-2 w-2">
              <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-red-400 opacity-60" />
              <span className="relative inline-flex h-2 w-2 rounded-full bg-red-400" />
            </span>
            <span className="text-[10px] font-bold tracking-[0.16em] text-red-400">
              LIVE NOW
            </span>
          </div>

          <div className="hidden items-center gap-2 text-sm text-zinc-500 md:flex">
            <CircleDot size={14} className="text-red-400" />
            <span>Match</span>
            <span className="font-mono font-semibold text-zinc-300">
              {matchId}
            </span>
          </div>
        </div>
      </header>

      <main className="relative mx-auto max-w-360 px-5 pb-12 pt-8 md:px-10">
        <div className="mb-7 flex items-center gap-2 text-xs font-medium text-zinc-500">
          <Link to="/matches" className="transition hover:text-white">
            Matches
          </Link>
          <ChevronRight size={13} />
          <span className="text-zinc-300">Match Centre</span>
          <ChevronRight size={13} />
          <span className="font-mono text-red-400">{matchId}</span>
        </div>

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
          <VoiceCommentary ball={latestBall} />
          <div className="flex items-center gap-2 self-start rounded-lg border border-white/[0.07] bg-white/2.5 px-3 py-2 sm:self-auto">
            <span className="text-[10px] font-semibold uppercase tracking-wider text-zinc-500">
              Match ID
            </span>
            <span className="font-mono text-xs text-zinc-300">{matchId}</span>
          </div>
        </div>

        <section className="min-h-100">
          <Outlet context={{ latestBall }} />
        </section>
      </main>

      <footer className="relative border-t border-white/6">
        <div className="mx-auto flex max-w-360 flex-col items-center justify-between gap-2 px-5 py-6 text-[10px] font-medium tracking-wider text-zinc-600 sm:flex-row md:px-10">
          <span>© 2026 KRIKBUZZ LIVE</span>
          <span>BUILT FOR THE LOVE OF CRICKET.</span>
        </div>
      </footer>

      {chatOpen && (
        <aside
          aria-label="Match chat"
          className="fixed bottom-0 right-0 top-18 z-40 flex w-full max-w-sm flex-col border-l border-white/10 bg-[#090B10]"
        >
          <Chat
            matchId={matchId!}
            messages={messages}
            status={status}
            onClose={onCloseChat}
            onMessageSent={addMessage}
          />
        </aside>
      )}
    </div>
  );
}
