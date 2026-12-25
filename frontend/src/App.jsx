import { Navigate, Route, Routes } from 'react-router-dom';
import { useGlass, glassClass } from './glass/GlassContext.jsx';
import { useAuth } from './auth/AuthContext.jsx';
import SignIn from './screens/SignIn.jsx';
import Register from './screens/Register.jsx';
import Dashboard from './screens/Dashboard.jsx';
import Expenses from './screens/Expenses.jsx';
import Groups from './screens/Groups.jsx';
import GroupDetail from './screens/GroupDetail.jsx';
import SettleUp from './screens/SettleUp.jsx';
import CreateGroup from './screens/CreateGroup.jsx';
import AddExpense from './screens/AddExpense.jsx';
import Profile from './screens/Profile.jsx';

function RequireAuth({ children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/signin" replace />;
  return children;
}

export default function App() {
  const glass = useGlass();
  return (
    <div className={`spendy-shell min-h-screen w-full bg-background text-on-surface font-body antialiased ${glassClass(glass.on, glass.supported)}`}>
      <Routes>
        <Route path="/signin" element={<SignIn />} />
        <Route path="/register" element={<Register />} />
        <Route path="/dashboard" element={<RequireAuth><Dashboard /></RequireAuth>} />
        <Route path="/expenses" element={<RequireAuth><Expenses /></RequireAuth>} />
        <Route path="/groups" element={<RequireAuth><Groups /></RequireAuth>} />
        <Route path="/groups/new" element={<RequireAuth><CreateGroup /></RequireAuth>} />
        <Route path="/groups/:id" element={<RequireAuth><GroupDetail /></RequireAuth>} />
        <Route path="/groups/:id/settle" element={<RequireAuth><SettleUp /></RequireAuth>} />
        <Route path="/add-expense" element={<RequireAuth><AddExpense /></RequireAuth>} />
        <Route path="/profile" element={<RequireAuth><Profile /></RequireAuth>} />
        <Route path="/" element={<Navigate to="/dashboard" replace />} />
        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </div>
  );
}
