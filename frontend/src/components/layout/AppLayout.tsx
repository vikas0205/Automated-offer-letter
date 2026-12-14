import React, { useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  LayoutDashboard,
  Users,
  Building2,
  FilePlus2,
  ClipboardCheck,
  UserCheck,
  FileText,
  Calculator,
  BarChart3,
  Bell,
  ShieldCheck,
  Settings,
  ScrollText,
  ChevronLeft,
  ChevronRight,
  LogOut,
  Menu,
  X,
} from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { notificationApi } from '@/api/hrApi';
import { cn } from '@/lib/utils';

interface NavItem {
  label: string;
  to: string;
  icon: React.ComponentType<{ className?: string }>;
  permission?: string;
}

const NAV_ITEMS: NavItem[] = [
  { label: 'Dashboard', to: '/', icon: LayoutDashboard },
  { label: 'Candidates', to: '/candidates', icon: Users, permission: 'CANDIDATE_VIEW' },
  { label: 'Departments', to: '/departments', icon: Building2, permission: 'DEPARTMENT_VIEW' },
  { label: 'Offer Letter Generator', to: '/offers/new', icon: FilePlus2, permission: 'OFFER_DRAFT' },
  { label: 'Offer Approvals', to: '/offers', icon: ClipboardCheck, permission: 'OFFER_VIEW' },
  { label: 'Employees', to: '/employees', icon: UserCheck, permission: 'EMPLOYEE_VIEW' },
  { label: 'Document Templates', to: '/templates', icon: FileText, permission: 'OFFER_VIEW' },
  { label: 'Compensation Settings', to: '/compensation', icon: Calculator, permission: 'COMPENSATION_VIEW' },
  { label: 'Reports', to: '/reports', icon: BarChart3, permission: 'REPORT_VIEW' },
  { label: 'Notifications', to: '/notifications', icon: Bell },
  { label: 'User Management', to: '/users', icon: ShieldCheck, permission: 'USER_MANAGE' },
  { label: 'Company Settings', to: '/settings', icon: Settings, permission: 'SETTINGS_MANAGE' },
  { label: 'Audit Logs', to: '/audit-logs', icon: ScrollText, permission: 'AUDIT_VIEW' },
];

export function AppLayout() {
  const { user, logout, hasPermission } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);

  const { data: unreadCount = 0 } = useQuery({
    queryKey: ['notifications-unread'],
    queryFn: async () => (await notificationApi.unreadCount()).data.data.count,
    refetchInterval: 30000,
  });

  const visibleNav = NAV_ITEMS.filter((item) => !item.permission || hasPermission(item.permission));

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const renderLinks = () => (
    <nav className="flex-1 space-y-1 px-2.5 py-4 overflow-y-auto">
      {visibleNav.map((item) => {
        const Icon = item.icon;
        const active =
          item.to === '/'
            ? location.pathname === '/'
            : item.to === '/offers'
            ? location.pathname === '/offers' || (location.pathname.startsWith('/offers/') && location.pathname !== '/offers/new')
            : location.pathname.startsWith(item.to);
        return (
          <Link
            key={item.to}
            to={item.to}
            onClick={() => setMobileOpen(false)}
            className={cn(
              'flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-all',
              active
                ? 'bg-blue-900 text-white shadow-sm'
                : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
            )}
            title={collapsed ? item.label : undefined}
          >
            <Icon className={cn('h-4 w-4 shrink-0', active ? 'text-white' : 'text-slate-500')} />
            {!collapsed && <span className="truncate flex-1">{item.label}</span>}
            {!collapsed && item.to === '/notifications' && unreadCount > 0 && (
              <span className="ml-auto rounded-full bg-rose-600 px-1.5 py-0.5 text-[10px] font-bold text-white">
                {unreadCount}
              </span>
            )}
          </Link>
        );
      })}
    </nav>
  );

  return (
    <div className="min-h-screen flex bg-slate-50">
      {/* Desktop Sidebar */}
      <aside
        className={cn(
          'hidden lg:flex flex-col border-r border-slate-200 bg-white transition-all duration-200 no-print',
          collapsed ? 'w-16' : 'w-64'
        )}
      >
        <div className="flex h-16 items-center justify-between border-b border-slate-200 px-3.5">
          {!collapsed && (
            <div className="flex items-center gap-2.5">
              <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-900 text-white font-bold text-sm">
                NC
              </div>
              <div>
                <div className="text-sm font-bold text-slate-900 leading-tight">NexaCraft</div>
                <div className="text-[10px] font-semibold uppercase tracking-wider text-blue-700">HR Suite</div>
              </div>
            </div>
          )}
          <button
            type="button"
            onClick={() => setCollapsed((c) => !c)}
            className="rounded-md p-1.5 text-slate-500 hover:bg-slate-100"
            aria-label="Toggle sidebar"
          >
            {collapsed ? <ChevronRight className="h-4 w-4" /> : <ChevronLeft className="h-4 w-4" />}
          </button>
        </div>

        {renderLinks()}

        <div className="border-t border-slate-200 p-3">
          {!collapsed && user && (
            <div className="mb-2 rounded-lg bg-slate-50 p-2.5">
              <div className="text-xs font-semibold text-slate-900 truncate">{user.fullName}</div>
              <div className="text-[11px] text-slate-500 truncate">{user.roles.join(', ')}</div>
            </div>
          )}
          <button
            type="button"
            onClick={handleLogout}
            className="flex w-full items-center justify-center gap-2 rounded-lg border border-slate-200 px-3 py-2 text-xs font-medium text-slate-700 hover:bg-rose-50 hover:text-rose-700 hover:border-rose-200 transition-colors"
          >
            <LogOut className="h-3.5 w-3.5" />
            {!collapsed && <span>Sign Out</span>}
          </button>
        </div>
      </aside>

      {/* Mobile Drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden no-print">
          <div className="fixed inset-0 bg-slate-900/50" onClick={() => setMobileOpen(false)} />
          <div className="relative z-10 flex w-64 flex-col bg-white shadow-xl">
            <div className="flex h-16 items-center justify-between border-b border-slate-200 px-4">
              <div className="flex items-center gap-2">
                <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-blue-900 text-white font-bold text-xs">
                  NC
                </div>
                <span className="font-bold text-slate-900 text-sm">NexaCraft HR Suite</span>
              </div>
              <button onClick={() => setMobileOpen(false)} className="p-1 text-slate-500">
                <X className="h-5 w-5" />
              </button>
            </div>
            {renderLinks()}
          </div>
        </div>
      )}

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-slate-200 bg-white/95 backdrop-blur px-4 lg:px-6 no-print">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="lg:hidden rounded-md p-2 text-slate-600 hover:bg-slate-100"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div>
              <h1 className="text-sm font-semibold text-slate-900">
                NexaCraft Private Limited — HR &amp; Offer Automation
              </h1>
              {user?.scopedDepartmentCode && (
                <p className="text-[11px] text-blue-700 font-medium">
                  Department Workspace: {user.departmentName || user.scopedDepartmentCode}
                </p>
              )}
            </div>
          </div>

          <div className="flex items-center gap-3">
            <Link
              to="/notifications"
              className="relative rounded-lg p-2 text-slate-600 hover:bg-slate-100"
              title="Notifications"
            >
              <Bell className="h-4 w-4" />
              {unreadCount > 0 && (
                <span className="absolute right-1 top-1 flex h-4 w-4 items-center justify-center rounded-full bg-rose-600 text-[10px] font-bold text-white">
                  {unreadCount > 9 ? '9+' : unreadCount}
                </span>
              )}
            </Link>
            <div className="hidden sm:flex items-center gap-2 border-l border-slate-200 pl-3">
              <div className="h-8 w-8 rounded-full bg-blue-900 text-white flex items-center justify-center text-xs font-bold">
                {user?.fullName?.slice(0, 2).toUpperCase() || 'NC'}
              </div>
              <div className="text-xs">
                <div className="font-semibold text-slate-900">{user?.fullName}</div>
                <div className="text-slate-500">{user?.email}</div>
              </div>
            </div>
          </div>
        </header>

        <main className="flex-1 p-4 lg:p-6 max-w-[1600px] w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
