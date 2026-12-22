import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth.jsx';
import Layout from './components/Layout.jsx';
import Login from './pages/Login.jsx';
import Dashboard from './pages/Dashboard.jsx';
import Pos from './pages/Pos.jsx';
import Invoices from './pages/Invoices.jsx';
import InvoiceDetail from './pages/InvoiceDetail.jsx';
import InvoicePrint from './pages/InvoicePrint.jsx';
import Books from './pages/Books.jsx';
import BookForm from './pages/BookForm.jsx';
import Catalog from './pages/Catalog.jsx';
import Receipts from './pages/Receipts.jsx';
import ReceiptForm from './pages/ReceiptForm.jsx';
import ReceiptView from './pages/ReceiptView.jsx';
import Stats from './pages/Stats.jsx';
import Reports from './pages/Reports.jsx';
import ReportPrint from './pages/ReportPrint.jsx';
import Users from './pages/Users.jsx';
import Settings from './pages/Settings.jsx';
import ActivityLog from './pages/ActivityLog.jsx';
import Traffic from './pages/Traffic.jsx';
import Returns from './pages/Returns.jsx';
import ReturnForm from './pages/ReturnForm.jsx';
import ReturnView from './pages/ReturnView.jsx';

function Guard({ roles, children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(user.role)) return <Navigate to="/" replace />;
  return children;
}

const MGR = ['ADMIN', 'MANAGER'];

// Trang chủ: quản kho và admin xem Dashboard, nhân viên bán hàng vào thẳng màn hình bán hàng
function Home() {
  const { user } = useAuth();
  return user.role === 'STAFF' ? <Navigate to="/pos" replace /> : <Dashboard />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/print/invoice/:id" element={<Guard><InvoicePrint /></Guard>} />
      <Route path="/print/report" element={<Guard roles={MGR}><ReportPrint /></Guard>} />
      <Route element={<Guard><Layout /></Guard>}>
        <Route index element={<Home />} />
        <Route path="pos" element={<Pos />} />
        <Route path="invoices" element={<Guard roles={MGR}><Invoices /></Guard>} />
        <Route path="invoices/:id" element={<Guard roles={MGR}><InvoiceDetail /></Guard>} />
        <Route path="returns" element={<Guard roles={MGR}><Returns /></Guard>} />
        <Route path="returns/new" element={<Guard roles={MGR}><ReturnForm /></Guard>} />
        <Route path="returns/:id" element={<Guard roles={MGR}><ReturnView /></Guard>} />
        <Route path="books" element={<Guard roles={MGR}><Books /></Guard>} />
        <Route path="books/new" element={<Guard roles={MGR}><BookForm /></Guard>} />
        <Route path="books/:id" element={<Guard roles={MGR}><BookForm /></Guard>} />
        <Route path="categories" element={<Guard roles={MGR}><Catalog kind="categories" /></Guard>} />
        <Route path="suppliers" element={<Guard roles={MGR}><Catalog kind="suppliers" /></Guard>} />
        <Route path="receipts" element={<Guard roles={MGR}><Receipts /></Guard>} />
        <Route path="receipts/new" element={<Guard roles={MGR}><ReceiptForm /></Guard>} />
        <Route path="receipts/:id" element={<Guard roles={MGR}><ReceiptView /></Guard>} />
        <Route path="stats" element={<Guard roles={MGR}><Stats /></Guard>} />
        <Route path="reports" element={<Guard roles={MGR}><Reports /></Guard>} />
        <Route path="admin/users" element={<Guard roles={['ADMIN']}><Users /></Guard>} />
        <Route path="admin/settings" element={<Guard roles={['ADMIN']}><Settings /></Guard>} />
        <Route path="admin/activity" element={<Guard roles={['ADMIN']}><ActivityLog /></Guard>} />
        <Route path="admin/traffic" element={<Guard roles={['ADMIN']}><Traffic /></Guard>} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
