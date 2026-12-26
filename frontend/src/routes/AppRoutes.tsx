import { Routes, Route, Navigate } from "react-router-dom";

import ProtectedRoute from "../components/auth/ProtectedRoute";
import MatchLayout from "../components/layout/MatchLayout";

import Login from "../pages/auth/Login";
import Signup from "../pages/auth/Signup";

import Matches from "../pages/matches/Matches";
import MatchOverview from "../pages/matches/MatchOverview";
import Predictions from "../pages/matches/Predictions";
import Leaderboard from "../pages/matches/Leaderboard";
import AskMatch from "../pages/matches/AskMatch";

import NotFound from "../pages/NotFound";
import LandingPage from "../pages/landing/LandingPage";

type AppRoutesProps = {
  chatOpen: boolean;
  onCloseChat: () => void;
};

export default function AppRoutes({ chatOpen, onCloseChat }: AppRoutesProps) {
  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />
      <Route path="/login" element={<Login />} />
      <Route path="/signup" element={<Signup />} />

      <Route element={<ProtectedRoute />}>
        <Route path="/" element={<Navigate to="/matches" replace />} />
        <Route path="/matches" element={<Matches />} />

        <Route
          path="/matches/:matchId"
          element={
            <MatchLayout chatOpen={chatOpen} onCloseChat={onCloseChat} />
          }
        >
          <Route index element={<MatchOverview />} />
          <Route path="predictions" element={<Predictions />} />
          <Route path="leaderboard" element={<Leaderboard />} />
          <Route path="ask" element={<AskMatch />} />
        </Route>
      </Route>

      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}
