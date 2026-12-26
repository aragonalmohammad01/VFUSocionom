import StudentSettings from '../student/StudentSettings.jsx';
import AdminRegions from './AdminRegions.jsx';
import AdminStudents from './AdminStudents.jsx';
import AdminCoordinators from './AdminCoordinators.jsx';
import AdminUnits from './AdminUnits.jsx';
import AdminSupervisors from './AdminSupervisors.jsx';
import AdminMatching from './AdminMatching.jsx';
import AdminCleanup from './AdminCleanup.jsx';
import AdminContent from './AdminContent.jsx';
import './AdminPage.css';

const contentRoutes = {
  '/admin/edit/show_edit_student_main': ['student_first', 'edit'],
  '/admin/edit/show_edit_student_main_preview': ['student_first', 'preview'],
  '/admin/edit/show_edit_student_status': ['student_status', 'edit'],
  '/admin/edit/show_edit_student_status_preview': ['student_status', 'preview'],
  '/admin/edit/show_edit_handledare_main': ['supervisor_first', 'edit'],
  '/admin/edit/show_edit_handledare_main_preview': ['supervisor_first', 'preview'],
  '/admin/edit/show_edit_VFU_samordnare_main': ['coordinator_first', 'edit'],
  '/admin/edit/show_edit_VFU_samordnare_main_preview': ['coordinator_first', 'preview'],
};

export default function AdminPage({ email }) {
  const path = window.location.pathname.replace(/\/$/, '');
  const pages = {
    '/admin': <><AdminRegions /><div id="student-installningar"><StudentSettings /></div></>,
    '/admin/handle-regions': <AdminRegions />,
    '/admin/add-students': <AdminStudents mode="add" />,
    '/admin/show-students': <AdminStudents mode="show" />,
    '/admin/add-vfusam': <AdminCoordinators mode="add" />,
    '/admin/show-vfusam': <AdminCoordinators mode="show" />,
    '/admin/add-place': <AdminUnits />,
    '/admin/show_handledare': <AdminSupervisors />,
    '/admin/match': <AdminMatching mode="match" />,
    '/admin/matchade_studenter': <AdminMatching mode="matched" />,
    '/admin/delete-all': <AdminCleanup mode="all" />,
    '/admin/delete_multi_place': <AdminCleanup mode="units" />,
  };
  const content = contentRoutes[path];
  const page = content ? <AdminContent contentKey={content[0]} mode={content[1]} />
    : pages[path] ?? <p>Sidan finns inte.</p>;

  return (
    <div className="admin-page">
      <p>Inloggad som {email}</p>
      <nav className="admin-navigation" aria-label="Adminfunktioner">
        <a href="/admin/">Översikt</a>
        <details><summary>Lägg till</summary><div>
          <a href="/admin/handle-regions/">Studieorter och kommuner</a>
          <a href="/admin/add-students/">Studenter</a>
          <a href="/admin/add-place/">Verksamheter, platser och handledare</a>
          <a href="/admin/add-vfusam/">VFU-samordnare</a>
        </div></details>
        <details><summary>Visa</summary><div>
          <a href="/admin/show-students/">Studenter</a>
          <a href="/admin/show_handledare/">Handledare</a>
          <a href="/admin/show-vfusam/">VFU-samordnare</a>
          <a href="/admin/matchade_studenter/">Matchade studenter</a>
        </div></details>
        <a href="/admin/match/">Matchning</a>
        <details><summary>Ta bort</summary><div>
          <a href="/admin/delete-all/">Studenter och handledare</a>
          <a href="/admin/delete_multi_place/">Flera platser</a>
        </div></details>
        <details><summary>Ändra text för användare</summary><div>
          <a href="/admin/edit/show_edit_student_main/">Student förstasida</a>
          <a href="/admin/edit/show_edit_student_main_preview/">Student förstasida – förhandsvisning</a>
          <a href="/admin/edit/show_edit_student_status/">Student status</a>
          <a href="/admin/edit/show_edit_student_status_preview/">Student status – förhandsvisning</a>
          <a href="/admin/edit/show_edit_handledare_main/">Handledare förstasida och filer</a>
          <a href="/admin/edit/show_edit_handledare_main_preview/">Handledare – förhandsvisning</a>
          <a href="/admin/edit/show_edit_VFU_samordnare_main/">VFU-samordnare förstasida</a>
          <a href="/admin/edit/show_edit_VFU_samordnare_main_preview/">VFU-samordnare – förhandsvisning</a>
        </div></details>
        {path === '/admin' && <a href="#student-installningar">VFU-önskemål</a>}
      </nav>
      {page}
    </div>
  );
}
