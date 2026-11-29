
import { useCallback, useEffect, useState } from 'react';
import { Loader2, Construction } from 'lucide-react';

import { Sidebar } from './components/Sidebar';
import { Header } from './components/Header';

import { LoginPage } from './pages/LoginPage';
import { MassProvisioningPage } from './pages/MassProvisioningPage';
import { AcademicTermsPage } from './pages/AcademicTermsPage';

import { DashboardPage } from './pages/DashboardPage';
import { StudentDirectoryPage } from './pages/StudentDirectoryPage';
import { AttendancePage } from './pages/AttendancePage';
import { CRManagementPage } from './pages/CRManagementPage';
import { TimetablePage } from './pages/TimetablePage';
import { NoticesPage } from './pages/NoticesPage';
import { ContentManagementPage } from './pages/ContentManagementPage';
import { DataExplorerPage } from './pages/DataExplorerPage';
import { SettingsPage } from './pages/SettingsPage';
import { ProfilePage } from './pages/ProfilePage';
import { AboutMyGPMPage } from './pages/AboutMyGPMPage';

import { supabase } from './lib/supabase';

type AuthState = 'checking' | 'signed-out' | 'authorized';

const Placeholder = ({ title }: { title: string }) => (
  <div className="flex min-h-[calc(100vh-80px)] items-center justify-center p-6">
    <div className="rounded-xl border border-slate-200 bg-white px-10 py-12 text-center shadow-sm">
      <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-lg bg-amber-50 text-amber-600">
        <Construction className="h-6 w-6" />
      </div>

      <h2 className="text-lg font-semibold text-slate-800">{title}</h2>

      <p className="mt-2 text-sm text-slate-500">
        This module is not available yet.
      </p>
    </div>
  </div>
);

function App() {
  const [activeTab, setActiveTab] = useState('dashboard');
  const [authState, setAuthState] = useState<AuthState>('authorized');

  const verifyAccess = useCallback(async () => {
    const { data: sessionData } = await supabase.auth.getSession();

    if (!sessionData.session) {
      setAuthState('signed-out');
      return;
    }

    const { error } = await supabase.rpc('admin_get_provisioning_metadata');

    if (error) {
      setAuthState('signed-out');
      throw new Error(error.message);
    }

    setAuthState('authorized');
  }, []);

  useEffect(() => {
    void verifyAccess().catch(() => undefined);

    const { data } = supabase.auth.onAuthStateChange(
      (_event, session) => {
        if (!session) setAuthState('signed-out');
      }
    );

    return () => data.subscription.unsubscribe();
  }, [verifyAccess]);

  if (authState === 'checking') {
    return (
      <main className="flex min-h-screen items-center justify-center bg-slate-50">
        <Loader2 className="h-8 w-8 animate-spin text-blue-600" />
      </main>
    );
  }

  // Temporarily bypassed for frontend development.
  // Restore the intended login condition before final deployment.
  if (false) {
    return <LoginPage onAuthenticated={verifyAccess} />;
  }

  const renderContent = () => {
    switch (activeTab) {
      case 'dashboard':
        return <DashboardPage onNavigate={setActiveTab} />;

      case 'mass-provisioning':
        return <MassProvisioningPage />;

      case 'academic-terms':
        return <AcademicTermsPage />;

      case 'student-directory':
        return <StudentDirectoryPage />;

      case 'attendance-reports':
        return <AttendancePage />;

      case 'cr-management':
        return <CRManagementPage />;

      case 'timetable':
        return <TimetablePage />;

      case 'notices':
        return <NoticesPage />;

      case 'content-management':
        return <ContentManagementPage />;

      case 'data-explorer':
        return <DataExplorerPage />;

      case 'settings':
        return <SettingsPage />;

      case 'profile':
        return <ProfilePage onNavigate={setActiveTab} />;

      case 'about-mygpm':
        return <AboutMyGPMPage />;

      default:
        return <Placeholder title="Module" />;
    }
  };

  return (
    <div className="flex min-h-screen bg-slate-50">
      <Sidebar
        activeTab={activeTab}
        setActiveTab={setActiveTab}
      />

      <div className="min-w-0 flex-1">
        <Header
          activeTab={activeTab}
          setActiveTab={setActiveTab}
        />

        <main>{renderContent()}</main>
      </div>
    </div>
  );
}

export default App;
