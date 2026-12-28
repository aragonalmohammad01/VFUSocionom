import StudentSettings from '../student/StudentSettings.jsx';
import AdminRegions from './AdminRegions.jsx';
import AdminStudents from './AdminStudents.jsx';
import AdminCoordinators from './AdminCoordinators.jsx';
import AdminUnits from './AdminUnits.jsx';
import AdminSupervisors from './AdminSupervisors.jsx';
import AdminMatching from './AdminMatching.jsx';
import AdminCleanup from './AdminCleanup.jsx';
import AdminContent from './AdminContent.jsx';
import AdminNavigation from './AdminNavigation.jsx';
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
      <AdminNavigation path={path} />
      {page}
    </div>
  );
}
