import StudentSettings from '../student/StudentSettings.jsx';
import AdminRegions from './AdminRegions.jsx';
import './AdminPage.css';

export default function AdminPage({ email }) {
  return (
    <div className="admin-page">
      <p>Inloggad som {email}</p>
      <nav className="admin-navigation" aria-label="Adminfunktioner">
        <a href="#studieorter">Studieorter och kommuner</a>
        <a href="#student-installningar">VFU-önskemål</a>
      </nav>
      <AdminRegions />
      <div id="student-installningar"><StudentSettings /></div>
    </div>
  );
}
