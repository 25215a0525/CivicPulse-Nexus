import { Bell, ChevronDown, Menu, Search } from 'lucide-react'

export default function Header({ onMenu, onSearch, onLogout }) {
  return (
    <header className="topbar">
      <button className="icon-button menu-button" aria-label="Open navigation" onClick={onMenu}><Menu size={20} /></button>
      <div className="breadcrumbs"><span>Workspace</span><b>/</b><strong>Civic operations</strong></div>
      <label className="global-search"><Search size={16} /><input placeholder="Search anything..." onChange={(event) => onSearch(event.target.value)} /><kbd>⌘ K</kbd></label>
      <button className="icon-button notification-button" aria-label="Notifications" onClick={() => window.alert('You’re all caught up.')}><Bell size={18} /><i /></button>
      <button className="profile" type="button" onClick={onLogout} title="Logout"><div className="avatar">MA</div><div className="profile-copy"><strong>Municipal Admin</strong><span>Logout</span></div><ChevronDown size={15} className="profile-chevron" /></button>
    </header>
  )
}
