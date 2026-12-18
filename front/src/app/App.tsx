import { Navigate, Route, Routes, useLocation } from 'react-router';
import { administrationPath } from './paths';
import { SessionScreen } from './SessionScreen';

function LegacyAdministration() {
  const { search } = useLocation();
  return <Navigate to={administrationPath + search} replace />;
}

export function App() {
  return (
    <Routes>
      <Route path="/" element={<SessionScreen />} />
      <Route path="/admin" element={<LegacyAdministration />} />
      <Route path={administrationPath} element={<SessionScreen administration />} />
      <Route path="/prospects/:prospectId?" element={<SessionScreen prospects />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
