import { Loader2 } from 'lucide-react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import Layout from './components/Layout'
import CompliancePage from './pages/CompliancePage'
import DashboardPage from './pages/DashboardPage'
import EquipmentPage from './pages/EquipmentPage'
import IncidentsPage from './pages/IncidentsPage'
import LoginPage from './pages/LoginPage'
import PredictionsPage from './pages/PredictionsPage'
import SensorsPage from './pages/SensorsPage'
import SludgePage from './pages/SludgePage'
import TwinPage from './pages/TwinPage'
import AuditPage from './pages/AuditPage'
import { AuthProvider, PlantProvider, useAuth } from './state'

function Boot({ children }: { children: React.ReactNode }) {
  const { user, booting } = useAuth()
  if (booting) {
    return (
      <div className="boot-screen">
        <div className="boot-mark">H</div>
        <Loader2 className="spin" />
        <span>Establishing secure plant link</span>
      </div>
    )
  }
  if (!user) return <Navigate to="/login" replace />
  return <>{children}</>
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route
            element={
              <Boot>
                <PlantProvider>
                  <Layout />
                </PlantProvider>
              </Boot>
            }
          >
            <Route index element={<DashboardPage />} />
            <Route path="twin" element={<TwinPage />} />
            <Route path="sensors" element={<SensorsPage />} />
            <Route path="predictions" element={<PredictionsPage />} />
            <Route path="equipment" element={<EquipmentPage />} />
            <Route path="sludge" element={<SludgePage />} />
            <Route path="compliance" element={<CompliancePage />} />
            <Route path="incidents" element={<IncidentsPage />} />
            <Route path="audit" element={<AuditPage />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
