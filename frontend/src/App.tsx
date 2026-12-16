import { BrowserRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './lib/auth';
import { Navbar } from './components/Navbar';
import { ExplorePage } from './pages/ExplorePage';
import { ListingDetailPage } from './pages/ListingDetailPage';
import { SellPage } from './pages/SellPage';
import { BookingsPage } from './pages/BookingsPage';
import { MechanicPage } from './pages/MechanicPage';

export function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <div className="min-h-screen bg-slate-50 text-slate-900">
          <Navbar />
          <main className="pb-14">
            <Routes>
              <Route path="/" element={<ExplorePage />} />
              <Route path="/listings/:id" element={<ListingDetailPage />} />
              <Route path="/sell" element={<SellPage />} />
              <Route path="/bookings" element={<BookingsPage />} />
              <Route path="/mechanic" element={<MechanicPage />} />
            </Routes>
          </main>
        </div>
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;
