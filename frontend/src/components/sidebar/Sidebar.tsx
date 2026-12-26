import {
  Activity,
  ChartNoAxesCombined,
  Trophy,
  MessageCircle,
  BrainCircuit,
  User,
  LogOut,
  Radio,
  type LucideIcon,
  LogIn,
} from "lucide-react";
import { NavLink, useNavigate, useLocation } from "react-router-dom";
import { useAuthStore } from "../../stores/auth.store";
import { logoutUser } from "../../api/auth.api";
import GlassSurface from "@/components/GlassSurface";

const itemBase =
  "flex w-full items-center gap-4 border px-3 py-2 text-left text-sm transition-colors focus-visible:outline focus-visible:outline-2 focus-visible:outline-white/70";

const itemIdle =
  "border-transparent text-white/80 hover:bg-red-900/25 hover:text-white";

const itemActive = "border-red-200/20 bg-red-900/35 text-white";

type SidebarProps = {
  chatOpen: boolean;
  onChatToggle: () => void;
};

type MenuItem = {
  id: string;
  label: string;
  icon: LucideIcon;
  path?: string;
  end?: boolean;
};

export default function Sidebar({ chatOpen, onChatToggle }: SidebarProps) {
  const { pathname } = useLocation();
  const matchId = pathname.match(/^\/matches\/([^/]+)/)?.[1];
  const navigate = useNavigate();

  const user = useAuthStore((state) => state.user);
  const token = useAuthStore((state) => state.token);
  const logout = useAuthStore((state) => state.logout);

  const menu: MenuItem[] = [
    {
      id: "start",
      label: "Matches",
      icon: Radio,
      path: "/matches",
      end: true,
    },
    ...(matchId
      ? [
          {
            id: "overview",
            label: "Overview",
            icon: Activity,
            path: `/matches/${matchId}`,
            end: true,
          },
          {
            id: "predictions",
            label: "Predictions",
            icon: ChartNoAxesCombined,
            path: `/matches/${matchId}/predictions`,
          },
          {
            id: "leaderboard",
            label: "Leaderboard",
            icon: Trophy,
            path: `/matches/${matchId}/leaderboard`,
          },
          {
            id: "chat",
            label: "Chat",
            icon: MessageCircle,
          },
          {
            id: "ask",
            label: "Ask AI",
            icon: BrainCircuit,
            path: `/matches/${matchId}/ask`,
          },
        ]
      : []),
  ];

  const handleLogout = async () => {
    try {
      await logoutUser();
    } catch (error) {
      console.error("Server logout failed:", error);
    } finally {
      logout();
      navigate("/login", { replace: true });
    }
  };

  return (
    <aside className="h-full min-h-150 w-64 shrink-0 text-neutral-200">
      <GlassSurface
        width="100%"
        height="100%"
        borderRadius={0}
        tint="#171717"
        tintOpacity={0.7}
        frost={10}
        elasticity={0}
        followPointer={false}
      >
        <div className="flex h-full w-full flex-col self-stretch overflow-y-auto">
          <div className="flex gap-1.5 border-b border-white/15 px-4 py-3">
            <span className="h-2.5 w-2.5 rounded-full bg-red-500" />
            <span className="h-2.5 w-2.5 rounded-full bg-amber-400" />
            <span className="h-2.5 w-2.5 rounded-full bg-green-500" />
          </div>

          <div className="flex flex-1 flex-col px-4 pb-4">
            <div className="flex items-center gap-3 border-b border-white/10 py-5">
              <div className="flex h-12 w-12 shrink-0 items-center justify-center overflow-hidden border border-white/15 bg-neutral-700/40">
                <User className="h-5 w-5 text-white/70" />
              </div>

              <div className="min-w-0">
                <p className="truncate text-lg leading-tight">
                  {user?.name ?? "Guest"}
                </p>
                <p className="truncate text-xs text-white/50">
                  {user?.email ?? "Not signed in"}
                </p>
              </div>
            </div>

            <nav className="border-b border-white/10 py-4">
              <p className="mb-2 px-3 text-xs tracking-wide text-white/70">
                MENU
              </p>

              <ul className="space-y-1">
                {menu.map(({ id, label, icon: Icon, path, end }) => (
                  <li key={id}>
                    {path ? (
                      <NavLink
                        to={path}
                        end={end}
                        className={({ isActive }) =>
                          `${itemBase} ${isActive ? itemActive : itemIdle}`
                        }
                      >
                        <Icon className="h-4 w-4 shrink-0" />
                        <span className="flex-1">{label}</span>
                      </NavLink>
                    ) : (
                      <button
                        type="button"
                        onClick={onChatToggle}
                        aria-pressed={chatOpen}
                        className={`${itemBase} ${
                          chatOpen ? itemActive : itemIdle
                        } cursor-pointer`}
                      >
                        <Icon className="h-4 w-4 shrink-0" />
                        <span className="flex-1">{label}</span>
                        {chatOpen && (
                          <span
                            aria-hidden="true"
                            className="h-2 w-2 rounded-full bg-red-400"
                          />
                        )}
                      </button>
                    )}
                  </li>
                ))}
              </ul>
            </nav>

            <div className="mt-auto space-y-1 pt-4">
              {token ? (
                <button
                  type="button"
                  onClick={handleLogout}
                  className={`${itemBase} ${itemIdle} cursor-pointer`}
                >
                  <LogOut className="h-4 w-4" />
                  Log out
                </button>
              ) : (
                <NavLink to="/login" className={`${itemBase} ${itemIdle}`}>
                  <LogIn className="h-4 w-4" />
                  Log in
                </NavLink>
              )}
            </div>
          </div>
        </div>
      </GlassSurface>
    </aside>
  );
}
