import React from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Bell, CheckCheck } from 'lucide-react';
import { notificationApi } from '@/api/hrApi';
import { formatDate } from '@/lib/utils';
import { Card, CardContent } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';

export function NotificationsPage() {
  const qc = useQueryClient();

  const { data: notifications = [], isLoading } = useQuery({
    queryKey: ['notifications'],
    queryFn: async () => (await notificationApi.list()).data.data,
  });

  const markReadMut = useMutation({
    mutationFn: (id: number) => notificationApi.markRead(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['notifications'] });
      qc.invalidateQueries({ queryKey: ['notifications-unread'] });
    },
  });

  const markAllMut = useMutation({
    mutationFn: () => notificationApi.markAllRead(),
    onSuccess: () => {
      toast.success('All notifications marked as read');
      qc.invalidateQueries({ queryKey: ['notifications'] });
      qc.invalidateQueries({ queryKey: ['notifications-unread'] });
    },
  });

  return (
    <div className="space-y-5 max-w-4xl">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Notifications</h2>
          <p className="text-xs text-slate-500">Real-time HR workflow alerts and approval notifications</p>
        </div>
        <Button size="sm" variant="outline" onClick={() => markAllMut.mutate()}>
          <CheckCheck className="h-4 w-4" /> Mark All Read
        </Button>
      </div>

      <Card>
        <CardContent className="p-0 divide-y divide-slate-100">
          {isLoading && <div className="p-6 text-center text-xs text-slate-400">Loading...</div>}
          {!isLoading && notifications.length === 0 && (
            <div className="p-10 text-center text-xs text-slate-400">No notifications yet.</div>
          )}
          {notifications.map((n: any) => (
            <div
              key={n.id}
              className={`flex items-start justify-between gap-4 p-4 ${n.read ? 'bg-white' : 'bg-blue-50/40'}`}
            >
              <div className="flex items-start gap-3">
                <Bell className={`h-4 w-4 mt-0.5 ${n.read ? 'text-slate-400' : 'text-blue-700'}`} />
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-sm font-semibold text-slate-900">{n.title}</span>
                    {!n.read && <Badge className="bg-blue-100 text-blue-800">New</Badge>}
                  </div>
                  <p className="text-xs text-slate-600 mt-0.5">{n.message}</p>
                  <div className="text-[11px] text-slate-400 mt-1">{formatDate(n.createdAt)}</div>
                </div>
              </div>
              {!n.read && (
                <Button size="sm" variant="ghost" onClick={() => markReadMut.mutate(n.id)}>
                  Mark read
                </Button>
              )}
            </div>
          ))}
        </CardContent>
      </Card>
    </div>
  );
}
