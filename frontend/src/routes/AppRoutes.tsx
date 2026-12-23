import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';

import ProtectedRoute from '../components/auth/ProtectedRoute.tsx';
import MatchLayout from '../components/layout/MatchLayout.tsx';

import Login from '../pages/auth/Login.tsx';
import Signup from '../pages/auth/Signup.tsx';

import Matches from '../pages/matches/Matches.tsx';
import MatchOverview from '../pages/matches/MatchOverview.tsx';
import Predictions from '../pages/matches/Predictions.tsx';
import Leaderboard from '../pages/matches/Leaderboard.tsx';
import Chat from '../pages/matches/Chat.tsx';
import AskMatch from '../pages/matches/AskMatch.tsx';

import NotFound from '../pages/NotFound.tsx';

export default function AppRoutes() {
  return (
    <BrowserRouter>
      <Routes>
        {/* Public routes */}
        <Route path="/login" element={<Login />} />
        <Route path="/signup" element={<Signup />} />

        {/* Protected routes */}
        <Route element={<ProtectedRoute />}>
          <Route path="/" element={<Navigate to="/matches" replace />} />

          <Route path="/matches" element={<Matches />} />

          <Route path="/matches/:matchId" element={<MatchLayout />}>
            <Route index element={<MatchOverview />} />
            <Route path="predictions" element={<Predictions />} />
            <Route path="leaderboard" element={<Leaderboard />} />
            <Route path="chat" element={<Chat />} />
            <Route path="ask" element={<AskMatch />} />
          </Route>
        </Route>

        <Route path="*" element={<NotFound />} />
      </Routes>
    </BrowserRouter>
  );
}


