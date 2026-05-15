import { useEffect, useState } from 'react';
import { Row, Col, Card, Typography, Timeline, Tag, Spin, Space, theme } from 'antd';
import {
  ProjectOutlined,
  CodeOutlined,
  HistoryOutlined,
  BugOutlined,
  UserOutlined,
  ExperimentOutlined,
} from '@ant-design/icons';
import ReactECharts from 'echarts-for-react';
import { useAuthStore } from '../stores/authStore';
import StatCard from '../components/StatCard';
import {
  getDashboard,
  getTokenUsageTrend,
  type DashboardData,
  type DashboardStatsData,
  type TokenUsagePoint,
  type ModelUsageItem,
  type RecentActivityItem,
} from '../api/dashboard';

export default function DashboardPage() {
  const user = useAuthStore((s) => s.user);
  const { token } = theme.useToken();

  const [stats, setStats] = useState<DashboardStatsData | null>(null);
  const [trend, setTrend] = useState<TokenUsagePoint[]>([]);
  const [modelUsage, setModelUsage] = useState<ModelUsageItem[]>([]);
  const [activities, setActivities] = useState<RecentActivityItem[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      getDashboard(),
      getTokenUsageTrend(),
    ]).then(([dashRes, trendRes]) => {
      const dashData = dashRes.data as DashboardData;
      setStats(dashData.stats);
      setModelUsage(dashData.modelUsage);
      setActivities(dashData.recentActivities);
      setTrend(trendRes.data);
      setLoading(false);
    }).catch((err) => {
      console.error('Dashboard fetch error:', err);
      setLoading(false);
    });
  }, []);

  const lineOption = {
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#fff',
      borderColor: token.colorBorderSecondary,
      textStyle: { color: token.colorText },
      boxShadow: '0 2px 8px rgba(0,0,0,0.08)',
    },
    grid: { left: 40, right: 20, top: 20, bottom: 30 },
    xAxis: {
      type: 'category',
      data: trend.map((p) => p.date),
      axisLine: { lineStyle: { color: token.colorBorderSecondary } },
      axisLabel: {
        color: token.colorTextSecondary,
        interval: 4,
        fontSize: 11,
      },
    },
    yAxis: {
      type: 'value',
      name: 'Tokens',
      nameTextStyle: { color: token.colorTextSecondary, fontSize: 12 },
      axisLabel: { color: token.colorTextSecondary },
      splitLine: { lineStyle: { color: '#f0f0f0' } },
    },
    series: [
      {
        data: trend.map((p) => p.tokens),
        type: 'line',
        smooth: true,
        symbol: 'none',
        lineStyle: { color: '#4f46e5', width: 2 },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(79,70,229,0.2)' },
              { offset: 1, color: 'rgba(79,70,229,0.02)' },
            ],
          },
        },
      },
    ],
  };

  const pieOption = {
    tooltip: {
      trigger: 'item',
      backgroundColor: '#fff',
      borderColor: token.colorBorderSecondary,
      textStyle: { color: token.colorText },
    },
    legend: {
      orient: 'vertical',
      right: 0,
      top: 'center',
      textStyle: { color: token.colorTextSecondary, fontSize: 12 },
    },
    series: [
      {
        type: 'pie',
        radius: ['50%', '78%'],
        center: ['35%', '50%'],
        avoidLabelOverlap: false,
        label: { show: false },
        emphasis: {
          scale: true,
          scaleSize: 8,
        },
        data: modelUsage.map((m, i) => {
          const colors = ['#4f46e5', '#8b5cf6', '#10b981', '#f59e0b', '#ef4444'];
          return {
            value: m.count,
            name: m.model,
            itemStyle: { color: colors[i % colors.length] },
          };
        }),
      },
    ],
  };

  return (
    <div className="fade-in">
      <div style={{ marginBottom: 24 }}>
        <Typography.Title level={3} style={{ margin: 0 }}>
          工作台
        </Typography.Title>
        <Typography.Text type="secondary">
          欢迎回来，{user?.username || '用户'}
        </Typography.Text>
      </div>

      <Row gutter={[16, 16]} style={{ marginBottom: 24 }}>
        <Col xs={12} sm={12} md={6}>
          <StatCard
            title="项目总数"
            value={stats?.totalProjects ?? 0}
            icon={<ProjectOutlined />}
            color="#4f46e5"
            loading={loading}
            suffix="个"
          />
        </Col>
        <Col xs={12} sm={12} md={6}>
          <StatCard
            title="活跃 Prompt"
            value={stats?.activePrompts ?? 0}
            icon={<CodeOutlined />}
            color="#10b981"
            loading={loading}
            suffix="个"
          />
        </Col>
        <Col xs={12} sm={12} md={6}>
          <StatCard
            title="累计版本"
            value={stats?.totalVersions ?? 0}
            icon={<HistoryOutlined />}
            color="#f59e0b"
            loading={loading}
            suffix="个"
          />
        </Col>
        <Col xs={12} sm={12} md={6}>
          <StatCard
            title="调试运行"
            value={stats?.debugRuns ?? 0}
            icon={<BugOutlined />}
            color="#ef4444"
            loading={loading}
            suffix="次"
          />
        </Col>
      </Row>

      <Row gutter={[16, 16]} style={{ marginBottom: 24 }}>
        <Col xs={24} lg={16}>
          <Card
            title="Token 使用趋势"
            style={{ borderRadius: token.borderRadiusLG }}
            loading={loading}
          >
            <ReactECharts option={lineOption} style={{ height: 320 }} />
          </Card>
        </Col>
        <Col xs={24} lg={8}>
          <Card
            title="模型使用分布"
            style={{ borderRadius: token.borderRadiusLG }}
            loading={loading}
          >
            <ReactECharts option={pieOption} style={{ height: 320 }} />
          </Card>
        </Col>
      </Row>

      <Card
        title="最近活动"
        style={{ borderRadius: token.borderRadiusLG }}
        loading={loading}
      >
        <Timeline
          items={activities.map((a) => ({
            dot: (
              <div
                style={{
                  width: 28,
                  height: 28,
                  borderRadius: '50%',
                  background: '#10b98115',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  color: '#10b981',
                }}
              >
                <ExperimentOutlined />
              </div>
            ),
            children: (
              <div>
                <Typography.Text>{a.description}</Typography.Text>
                <div>
                  <Space size={8}>
                    <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                      <UserOutlined /> {a.user}
                    </Typography.Text>
                    <Tag>{a.timestamp}</Tag>
                  </Space>
                </div>
              </div>
            ),
          }))}
        />
      </Card>
    </div>
  );
}
