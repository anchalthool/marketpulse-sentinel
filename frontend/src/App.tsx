import { BrowserRouter, Routes, Route } from "react-router-dom";

import { QueryClient, QueryClientProvider } from "@tanstack/react-query";

import DashboardLayout from "./layouts/DashboardLayout";

import OverviewPage from "./pages/OverviewPage";
import AnalyticsPage from "./pages/AnalyticsPage";
import HealthPage from "./pages/HealthPage";
import AnomaliesPage from "./pages/AnomaliesPage";
import MetricsPage from "./pages/MetricsPage";
import IncidentsPage from "./pages/IncidentsPage";
import ReplayPage from "./pages/ReplayPage";
const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      staleTime: 1000,
      refetchOnWindowFocus: false,
    },
  },
});

function PlaceholderPage({ title }: { title: string }) {
  return (
    <div>
      <h1 className="text-2xl font-bold text-white">{title}</h1>

      <p className="mt-4 text-slate-400">Integration pending.</p>
    </div>
  );
}

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route element={<DashboardLayout />}>
            <Route index element={<OverviewPage />} />

            <Route path="analytics" element={<AnalyticsPage />} />

            <Route path="health" element={<HealthPage />} />

            <Route path="anomalies" element={<AnomaliesPage />} />

            <Route path="metrics" element={<MetricsPage />} />

            <Route
              path="incidents"
              element={<PlaceholderPage title="Incidents" />}
            />

            <Route
              path="replay"
              element={<PlaceholderPage title="Market Time Travel" />}
            />
            <Route path="incidents" element={<IncidentsPage />} />

            <Route path="replay" element={<ReplayPage />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
}
