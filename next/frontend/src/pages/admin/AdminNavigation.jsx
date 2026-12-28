import { useEffect, useRef, useState } from 'react';

const groups = [
  {
    label: 'Lägg till',
    links: [
      { title: 'Studieorter och kommuner', href: '/admin/handle-regions/', description: 'Hantera studieorter och deras kommuner.' },
      { title: 'Studenter', href: '/admin/add-students/', description: 'Lägg till en student eller läs in en klasslista.' },
      { title: 'Verksamheter, platser och handledare', href: '/admin/add-place/', description: 'Hantera VFU-platser och handledare.' },
      { title: 'VFU-samordnare', href: '/admin/add-vfusam/', description: 'Lägg till en samordnare för en studieort.' },
    ],
  },
  {
    label: 'Visa',
    links: [
      { title: 'Studenter', href: '/admin/show-students/', description: 'Sök och granska studenter och deras VFU-val.' },
      { title: 'Handledare', href: '/admin/show_handledare/', description: 'Visa handledare och exportera kontaktuppgifter.' },
      { title: 'VFU-samordnare', href: '/admin/show-vfusam/', description: 'Visa samordnare och deras studieorter.' },
      { title: 'Matchade studenter', href: '/admin/matchade_studenter/', description: 'Visa och exportera studenternas placeringar.' },
    ],
  },
  {
    label: 'Ta bort',
    links: [
      { title: 'Studenter och handledare', href: '/admin/delete-all/', description: 'Rensa konton inför ett nytt läsår.' },
      { title: 'Flera platser', href: '/admin/delete_multi_place/', description: 'Ta bort verksamheter som inte används.' },
    ],
  },
  {
    label: 'Ändra text för användare',
    wide: true,
    links: [
      { title: 'Student förstasida', href: '/admin/edit/show_edit_student_main/', description: 'Redigera studentens startsida.' },
      { title: 'Förhandsvisa student förstasida', href: '/admin/edit/show_edit_student_main_preview/', description: 'Se startsidan före användarna.' },
      { title: 'Student status', href: '/admin/edit/show_edit_student_status/', description: 'Redigera studentens statussida.' },
      { title: 'Förhandsvisa student status', href: '/admin/edit/show_edit_student_status_preview/', description: 'Se statussidan före användarna.' },
      { title: 'Handledare förstasida och filer', href: '/admin/edit/show_edit_handledare_main/', description: 'Redigera text och hantera filer.' },
      { title: 'Förhandsvisa handledare', href: '/admin/edit/show_edit_handledare_main_preview/', description: 'Se handledarens startsida.' },
      { title: 'VFU-samordnare förstasida', href: '/admin/edit/show_edit_VFU_samordnare_main/', description: 'Redigera samordnarens startsida.' },
      { title: 'Förhandsvisa VFU-samordnare', href: '/admin/edit/show_edit_VFU_samordnare_main_preview/', description: 'Se samordnarens startsida.' },
    ],
  },
];

function MenuLink({ title, href, description, active, onClick }) {
  return <a className="admin-menu-link" href={href} aria-current={active ? 'page' : undefined} onClick={onClick}>
    <span className="admin-menu-link-title">{title}</span>
    <span className="admin-menu-link-description">{description}</span>
  </a>;
}

export default function AdminNavigation({ path }) {
  const [mobileOpen, setMobileOpen] = useState(false);
  const [openGroup, setOpenGroup] = useState(null);
  const shell = useRef(null);
  const hamburger = useRef(null);

  useEffect(() => {
    function closeOutside(event) {
      if (!shell.current?.contains(event.target)) {
        setOpenGroup(null);
        setMobileOpen(false);
      }
    }
    function closeEscape(event) {
      if (event.key !== 'Escape') return;
      setOpenGroup(null);
      setMobileOpen(false);
      hamburger.current?.focus();
    }
    document.addEventListener('pointerdown', closeOutside);
    document.addEventListener('keydown', closeEscape);
    return () => {
      document.removeEventListener('pointerdown', closeOutside);
      document.removeEventListener('keydown', closeEscape);
    };
  }, []);

  function closeMenu() {
    setOpenGroup(null);
    setMobileOpen(false);
  }

  return <div className="admin-navigation-shell" ref={shell}>
    <button className="admin-menu-toggle" type="button" ref={hamburger}
      aria-controls="admin-navigation" aria-expanded={mobileOpen}
      onClick={() => { setMobileOpen(current => !current); setOpenGroup(null); }}>
      <span className="admin-hamburger" aria-hidden="true"><span /><span /><span /></span>
      <span>Meny</span>
    </button>
    <nav id="admin-navigation" className={`admin-navigation${mobileOpen ? ' admin-navigation--open' : ''}`}
      aria-label="Adminfunktioner">
      <a className="admin-navigation-direct" href="/admin/" aria-current={path === '/admin' ? 'page' : undefined}
        onClick={closeMenu}>Översikt</a>
      {groups.slice(0, 2).map(group => <MenuGroup key={group.label} group={group}
        path={path} open={openGroup === group.label} onToggle={() => setOpenGroup(current =>
          current === group.label ? null : group.label)} onNavigate={closeMenu} />)}
      <a className="admin-navigation-direct" href="/admin/match/"
        aria-current={path === '/admin/match' ? 'page' : undefined} onClick={closeMenu}>Matchning</a>
      {groups.slice(2).map(group => <MenuGroup key={group.label} group={group}
        path={path} open={openGroup === group.label} onToggle={() => setOpenGroup(current =>
          current === group.label ? null : group.label)} onNavigate={closeMenu} />)}
      {path === '/admin' && <a className="admin-navigation-direct" href="#student-installningar"
        onClick={closeMenu}>VFU-önskemål</a>}
    </nav>
  </div>;
}

function MenuGroup({ group, path, open, onToggle, onNavigate }) {
  const id = `admin-menu-${group.label.replaceAll(' ', '-').toLocaleLowerCase('sv-SE')}`;
  const active = group.links.some(link => link.href.replace(/\/$/, '') === path);
  return <div className={`admin-navigation-item${group.wide ? ' admin-navigation-item--wide' : ''}`}>
    <button className="admin-navigation-trigger" type="button"
      aria-expanded={open} aria-controls={id} onClick={onToggle}
      data-active={active ? 'true' : undefined}>
      {group.label}<span className="admin-chevron" aria-hidden="true" />
    </button>
    <div id={id} className="admin-navigation-content" hidden={!open}>
      <div className="admin-navigation-links">
        {group.links.map(link => <MenuLink key={link.href} {...link}
          active={link.href.replace(/\/$/, '') === path} onClick={onNavigate} />)}
      </div>
    </div>
  </div>;
}
