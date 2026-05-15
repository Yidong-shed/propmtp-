import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Card,
  Button,
  Modal,
  Form,
  Input,
  List,
  Typography,
  Tag,
  Space,
  Popconfirm,
  App,
  Empty,
  Avatar,
  theme,
  Select,
} from 'antd';
import {
  PlusOutlined,
  EditOutlined,
  DeleteOutlined,
  UserAddOutlined,
  UserOutlined,
  CrownOutlined,
} from '@ant-design/icons';
import { useProjectStore } from '../stores/projectStore';
import { projectApi, authApi } from '../api/client';
import type { ProjectResponse, MemberInfo, UserInfo } from '../types';

export default function ProjectsPage() {
  const { projects, loading, fetchList, create, remove } = useProjectStore();
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [editModalOpen, setEditModalOpen] = useState(false);
  const [memberModalOpen, setMemberModalOpen] = useState(false);
  const [selectedProject, setSelectedProject] = useState<string | null>(null);
  const [selectedProjectName, setSelectedProjectName] = useState('');
  const [editingProject, setEditingProject] = useState<ProjectResponse | null>(null);
  const [members, setMembers] = useState<MemberInfo[]>([]);
  const [membersLoading, setMembersLoading] = useState(false);
  const [allUsers, setAllUsers] = useState<UserInfo[]>([]);
  const [createForm] = Form.useForm();
  const [editForm] = Form.useForm();
  const [memberForm] = Form.useForm();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const { token } = theme.useToken();

  const showError = (e: unknown, fallback: string) => {
    const msg = (e as { response?: { data?: { message?: string } } })?.response?.data?.message;
    message.error(msg || fallback);
  };

  useEffect(() => {
    fetchList();
  }, [fetchList]);

  const handleCreate = async (values: { name: string; description?: string }) => {
    try {
      await create(values.name, values.description);
      setCreateModalOpen(false);
      createForm.resetFields();
      message.success('项目创建成功');
    } catch (e) {
      showError(e, '创建项目失败');
    }
  };

  const openEditModal = (project: ProjectResponse, e: React.MouseEvent) => {
    e.stopPropagation();
    setEditingProject(project);
    editForm.setFieldsValue({
      name: project.name,
      description: project.description || '',
    });
    setEditModalOpen(true);
  };

  const handleEdit = async (values: { name: string; description?: string }) => {
    if (!editingProject) return;
    try {
      await projectApi.update(editingProject.id, values);
      setEditModalOpen(false);
      editForm.resetFields();
      setEditingProject(null);
      fetchList();
      message.success('项目已更新');
    } catch (e) {
      showError(e, '更新项目失败');
    }
  };

  const openMemberModal = async (project: ProjectResponse, e: React.MouseEvent) => {
    e.stopPropagation();
    setSelectedProject(project.id);
    setSelectedProjectName(project.name);
    setMemberModalOpen(true);
    setMembersLoading(true);
    try {
      const [{ data: membersRes }, { data: usersRes }] = await Promise.all([
        projectApi.getMembers(project.id),
        authApi.listUsers(),
      ]);
      setMembers(membersRes.data);
      setAllUsers(usersRes.data);
    } catch (e) {
      showError(e, '获取成员列表失败');
    } finally {
      setMembersLoading(false);
    }
  };

  const handleAddMember = async (values: { username: string; role: string }) => {
    if (!selectedProject) return;
    try {
      await projectApi.addMember(selectedProject, values);
      memberForm.resetFields();
      // 重新加载成员列表
      const { data: res } = await projectApi.getMembers(selectedProject);
      setMembers(res.data);
      fetchList();
      message.success('成员添加成功');
    } catch (e) {
      showError(e, '添加成员失败');
    }
  };

  const handleRemoveMember = async (userId: string) => {
    if (!selectedProject) return;
    try {
      await projectApi.removeMember(selectedProject, userId);
      const { data: res } = await projectApi.getMembers(selectedProject);
      setMembers(res.data);
      fetchList();
      message.success('成员已移除');
    } catch (e) {
      showError(e, '移除成员失败');
    }
  };

  const roleLabel = (role: string) => {
    switch (role) {
      case 'OWNER': return '拥有者';
      case 'EDITOR': return '编辑者';
      case 'VIEWER': return '查看者';
      default: return role;
    }
  };

  const roleColor = (role: string) => {
    switch (role) {
      case 'OWNER': return 'gold';
      case 'EDITOR': return 'blue';
      case 'VIEWER': return 'default';
      default: return 'default';
    }
  };

  return (
    <div className="fade-in">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 16 }}>
        <div>
          <Typography.Title level={4} style={{ margin: 0 }}>
            项目管理
          </Typography.Title>
          <Typography.Text type="secondary">
            管理和协作您的 Prompt 项目 · 共 {projects.length} 个项目
          </Typography.Text>
        </div>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setCreateModalOpen(true)}>
          新建项目
        </Button>
      </div>

      <List
        loading={loading}
        dataSource={projects}
        locale={{ emptyText: <Empty description="暂无项目，点击上方按钮创建" /> }}
        grid={{ gutter: 16, xs: 1, sm: 2, md: 3, lg: 3, xl: 4, xxl: 4 }}
        renderItem={(project) => (
          <List.Item>
            <Card
              hoverable
              onClick={() => navigate(`/prompts?projectId=${project.id}`)}
              style={{
                borderTop: '3px solid #4f46e5',
                borderRadius: token.borderRadiusLG,
                transition: 'transform 0.2s, box-shadow 0.2s',
              }}
              styles={{ body: { padding: 20 } }}
              actions={[
                <EditOutlined
                  key="edit"
                  onClick={(e) => openEditModal(project, e)}
                />,
                <UserAddOutlined
                  key="members"
                  onClick={(e) => openMemberModal(project, e)}
                />,
                <Popconfirm
                  key="delete"
                  title="确认删除此项目？"
                  onConfirm={async (e) => {
                    e?.stopPropagation();
                    try {
                      await remove(project.id);
                    } catch (err) {
                      showError(err, '删除项目失败');
                    }
                  }}
                  onCancel={(e) => e?.stopPropagation()}
                >
                  <DeleteOutlined
                    onClick={(e) => e.stopPropagation()}
                  />
                </Popconfirm>,
              ]}
            >
              <Card.Meta
                avatar={
                  <Avatar
                    size={40}
                    style={{ backgroundColor: '#4f46e5' }}
                    icon={<UserOutlined />}
                  >
                    {project.owner?.username?.[0]?.toUpperCase()}
                  </Avatar>
                }
                title={project.name}
                description={
                  <div>
                    <Typography.Paragraph
                      ellipsis={{ rows: 2 }}
                      style={{ marginBottom: 8, minHeight: 44, color: token.colorTextSecondary }}
                    >
                      {project.description || '暂无描述'}
                    </Typography.Paragraph>
                    <Space size={4} wrap>
                      <Tag color="blue">{project.promptCount} 个 Prompt</Tag>
                      <Tag>{project.members.length} 个成员</Tag>
                    </Space>
                  </div>
                }
              />
            </Card>
          </List.Item>
        )}
      />

      {/* 新建项目弹窗 */}
      <Modal
        title="新建项目"
        open={createModalOpen}
        onCancel={() => setCreateModalOpen(false)}
        onOk={() => createForm.submit()}
      >
        <Form form={createForm} layout="vertical" onFinish={handleCreate}>
          <Form.Item name="name" label="名称" rules={[{ required: true, message: '请输入项目名称' }]}>
            <Input placeholder="项目名称" />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <Input.TextArea rows={3} placeholder="项目描述（选填）" />
          </Form.Item>
        </Form>
      </Modal>

      {/* 编辑项目弹窗 */}
      <Modal
        title="编辑项目"
        open={editModalOpen}
        onCancel={() => {
          setEditModalOpen(false);
          setEditingProject(null);
        }}
        onOk={() => editForm.submit()}
      >
        <Form form={editForm} layout="vertical" onFinish={handleEdit}>
          <Form.Item name="name" label="名称" rules={[{ required: true, message: '请输入项目名称' }]}>
            <Input placeholder="项目名称" />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <Input.TextArea rows={3} placeholder="项目描述（选填）" />
          </Form.Item>
        </Form>
      </Modal>

      {/* 成员管理弹窗 */}
      <Modal
        title={`${selectedProjectName} — 成员管理`}
        open={memberModalOpen}
        onCancel={() => setMemberModalOpen(false)}
        footer={null}
        width={500}
      >
        {/* 成员列表 */}
        <Typography.Text strong>现有成员</Typography.Text>
        <List
          loading={membersLoading}
          dataSource={members}
          locale={{ emptyText: '暂无成员' }}
          style={{ marginBottom: 16 }}
          renderItem={(m) => (
            <List.Item
              actions={[
                m.role !== 'OWNER' ? (
                  <Popconfirm
                    key="remove"
                    title="确认移除此成员？"
                    onConfirm={() => handleRemoveMember(m.id)}
                  >
                    <Button size="small" danger>移除</Button>
                  </Popconfirm>
                ) : null,
              ]}
            >
              <List.Item.Meta
                avatar={
                  <Avatar icon={<UserOutlined />} style={{ backgroundColor: roleColor(m.role) }}>
                    {m.role === 'OWNER' ? <CrownOutlined /> : <UserOutlined />}
                  </Avatar>
                }
                title={
                  <Space>
                    {m.username}
                    <Tag color={roleColor(m.role)}>{roleLabel(m.role)}</Tag>
                  </Space>
                }
                description={m.email || '无邮箱'}
              />
            </List.Item>
          )}
        />

        {/* 添加成员表单 */}
        <Typography.Text strong style={{ display: 'block', marginBottom: 8 }}>
          添加成员
        </Typography.Text>
        <Form form={memberForm} layout="inline" onFinish={handleAddMember}>
          <Form.Item name="username" rules={[{ required: true, message: '请选择用户' }]}>
            <Select
              showSearch
              placeholder="选择用户"
              style={{ width: 180 }}
              filterOption={(input, option) =>
                (option?.label as string ?? '').toLowerCase().includes(input.toLowerCase())
              }
              options={allUsers
                .filter((u) => !members.some((m) => m.id === u.id))
                .map((u) => ({
                  value: u.username,
                  label: `${u.username}${u.email ? ` (${u.email})` : ''}`,
                }))}
            />
          </Form.Item>
          <Form.Item name="role" rules={[{ required: true, message: '请选择角色' }]}>
            <Select placeholder="选择角色" style={{ width: 160 }} options={[
              { value: 'EDITOR', label: '编辑者 (EDITOR)' },
              { value: 'VIEWER', label: '查看者 (VIEWER)' },
            ]} />
          </Form.Item>
          <Form.Item>
            <Button type="primary" htmlType="submit">添加</Button>
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
