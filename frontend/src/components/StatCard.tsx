import { Card, Statistic, Skeleton, theme } from 'antd';
import type { ReactNode } from 'react';

interface StatCardProps {
  title: string;
  value: number | string;
  icon: ReactNode;
  color?: string;
  loading?: boolean;
  prefix?: string;
  suffix?: string;
}

export default function StatCard({ title, value, icon, color = '#4f46e5', loading, prefix, suffix }: StatCardProps) {
  const { token } = theme.useToken();

  return (
    <Card
      className="fade-in"
      style={{
        borderTop: `3px solid ${color}`,
        borderRadius: token.borderRadiusLG,
      }}
    >
      {loading ? (
        <Skeleton active paragraph={{ rows: 1 }} />
      ) : (
        <div style={{ display: 'flex', alignItems: 'flex-start', gap: 16 }}>
          <div
            style={{
              width: 48,
              height: 48,
              borderRadius: 12,
              background: `${color}15`,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              fontSize: 22,
              color,
              flexShrink: 0,
            }}
          >
            {icon}
          </div>
          <Statistic
            title={title}
            value={value}
            prefix={prefix}
            suffix={suffix}
            valueStyle={{ fontSize: 28, fontWeight: 600, color: token.colorText }}
          />
        </div>
      )}
    </Card>
  );
}
