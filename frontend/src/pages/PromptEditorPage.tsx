import { useEffect, useState, useCallback } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import {
  Card,
  Button,
  Input,
  Select,
  Space,
  Typography,
  App,
  List,
  Tag,
  Modal,
  Form,
  Empty,
  Divider,
  theme,
} from 'antd';
import {
  PlusOutlined,
  RollbackOutlined,
  HistoryOutlined,
  ArrowLeftOutlined,
  BugOutlined,
  SearchOutlined,
} from '@ant-design/icons';
import { usePromptStore } from '../stores/promptStore';
import { useProjectStore } from '../stores/projectStore';
import type { PromptVersionResponse } from '../types';

export default function PromptEditorPage() {
  const [searchParams] = useSearchParams();
  const projectId = searchParams.get('projectId') || '';
  const navigate = useNavigate();
  const { message } = App.useApp();

  const { prompts, current, versions, loading, fetchList, fetchOne, create, update, fetchVersions, rollback } =
    usePromptStore();
  const { fetchOne: fetchProject, current: project } = useProjectStore();

  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [content, setContent] = useState('');
  const [model, setModel] = useState('deepseek-chat');
  const [changelog, setChangelog] = useState('');
  const [category, setCategory] = useState('');
  const [editingId, setEditingId] = useState<string | null>(null);
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [versionsOpen, setVersionsOpen] = useState(false);
  const [saving, setSaving] = useState(false);

  const [newName, setNewName] = useState('');
  const [newContent, setNewContent] = useState('');
  const [searchText, setSearchText] = useState('');

  const { token } = theme.useToken();

  useEffect(() => {
    if (projectId) {
      fetchList(projectId);
      fetchProject(projectId);
    }
  }, [projectId, fetchList, fetchProject]);

  const selectPrompt = useCallback(
    async (id: string) => {
      await fetchOne(id);
      setEditingId(id);
    },
    [fetchOne]
  );

  useEffect(() => {
    if (current && editingId === current.id) {
      setName(current.name);
      setDescription(current.description || '');
      setContent(current.content || '');
      setModel(current.defaultModel || 'gpt-4o');
      setCategory(current.category || '');
    }
  }, [current, editingId]);

  const handleSave = async () => {
    if (!editingId) return;
    setSaving(true);
    try {
      await update(editingId, {
        name,
        description,
        content,
        defaultModel: model,
        category: category || undefined,
        changelog: changelog || undefined,
      });
      setChangelog('');
      message.success('已保存，新版本已创建');
    } catch (e) {
      const msg = (e as { response?: { data?: { message?: string } } })?.response?.data?.message;
      message.error(msg || '保存失败');
    } finally {
      setSaving(false);
    }
  };

  const handleCreate = async () => {
    if (!projectId) {
      message.warning('请先从项目管理中选择一个项目');
      return;
    }
    if (!newName.trim() || !newContent.trim()) {
      message.warning('请填写 Prompt 名称和内容');
      return;
    }
    try {
      const prompt = await create(projectId, {
        name: newName,
        content: newContent,
        defaultModel: 'gpt-4o',
      });
      setCreateModalOpen(false);
      setNewName('');
      setNewContent('');
      selectPrompt(prompt.id);
      message.success('Prompt 创建成功');
    } catch (e) {
      const msg = (e as { response?: { data?: { message?: string } } })?.response?.data?.message;
      message.error(msg || '创建 Prompt 失败');
    }
  };

  const handleRollback = async (versionId: string) => {
    if (!editingId) return;
    try {
      await rollback(editingId, versionId);
      message.success('回滚成功');
      setVersionsOpen(false);
    } catch (e) {
      const msg = (e as { response?: { data?: { message?: string } } })?.response?.data?.message;
      message.error(msg || '回滚失败');
    }
  };

  const openVersions = async () => {
    if (!editingId) return;
    await fetchVersions(editingId);
    setVersionsOpen(true);
  };

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 16 }}>
        <Space>
          <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/projects')}>
            返回
          </Button>
          <Typography.Title level={4} style={{ margin: 0 }}>
            {project?.name || 'Prompt 管理'}
          </Typography.Title>
        </Space>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setCreateModalOpen(true)} disabled={!projectId}>
          新建 Prompt
        </Button>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: '300px 1fr', gap: 16 }}>
        <Card size="small" title="Prompt 列表">
          <Input
            prefix={<SearchOutlined />}
            placeholder="搜索..."
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
            allowClear
            size="small"
            style={{ marginBottom: 8 }}
          />
          <List
            loading={loading}
            dataSource={prompts.filter((p) => !searchText || p.name.toLowerCase().includes(searchText.toLowerCase()))}
            locale={{ emptyText: <Empty description="暂无 Prompt" /> }}
            renderItem={(p) => (
              <List.Item
                style={{
                  cursor: 'pointer',
                  padding: '8px 12px',
                  background: editingId === p.id ? '#e6f4ff' : undefined,
                  borderRadius: 4,
                }}
                onClick={() => selectPrompt(p.id)}
              >
                <div>
                  <Typography.Text strong>{p.name}</Typography.Text>
                  <br />
                  <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                    v{p.currentVersionNumber} · {p.environment}
                  </Typography.Text>
                </div>
              </List.Item>
            )}
          />
        </Card>

        <Card
          title={!projectId ? '请先选择项目' : editingId ? '编辑 Prompt' : '请选择一个 Prompt'}
          extra={
            editingId && (
              <Space>
                <Button icon={<BugOutlined />} onClick={() => navigate(`/debug?projectId=${projectId}&promptId=${editingId}`)}>
                  调试
                </Button>
                <Button icon={<HistoryOutlined />} onClick={openVersions}>
                  历史版本
                </Button>
                <Button type="primary" loading={saving} onClick={handleSave}>
                  保存
                </Button>
              </Space>
            )
          }
        >
          {editingId ? (
            <div>
              <Typography.Text type="secondary" strong style={{ display: 'block', marginBottom: 8, fontSize: 13 }}>
                基本信息
              </Typography.Text>
              <Space direction="vertical" style={{ width: '100%' }} size="middle">
                <div style={{ display: 'flex', gap: 12 }}>
                  <Input
                    placeholder="名称"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    style={{ flex: 2 }}
                  />
                  <Input
                    placeholder="分类"
                    value={category}
                    onChange={(e) => setCategory(e.target.value)}
                    style={{ flex: 1 }}
                  />
                  <Select
                    value={model}
                    onChange={setModel}
                    style={{ flex: 1 }}
                    options={[
                      { value: 'deepseek-chat', label: 'DeepSeek V3' },
                      { value: 'deepseek-reasoner', label: 'DeepSeek R1' },
                      { value: 'gpt-4o', label: 'GPT-4o' },
                      { value: 'gpt-4o-mini', label: 'GPT-4o Mini' },
                      { value: 'claude-sonnet-4-5-20250929', label: 'Claude Sonnet 4.5' },
                    ]}
                  />
                </div>
                <Input.TextArea
                  placeholder="描述"
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  rows={2}
                />
                <Divider style={{ margin: '4px 0' }} />
                <Typography.Text type="secondary" strong style={{ display: 'block', fontSize: 13 }}>
                  内容编辑
                </Typography.Text>
                <Input.TextArea
                  placeholder="Prompt 内容 — 使用 {{变量名}} 作为变量占位符"
                  value={content}
                  onChange={(e) => setContent(e.target.value)}
                  rows={16}
                  style={{ fontFamily: 'monospace' }}
                />
                <Typography.Text type="secondary" style={{ fontSize: 12, marginTop: -12 }}>
                  字符数: {content.length}
                </Typography.Text>
                <Input
                  placeholder="更新日志（本次修改说明）"
                  value={changelog}
                  onChange={(e) => setChangelog(e.target.value)}
                />
              </Space>
            </div>
          ) : projectId ? (
            <Empty description="从左侧列表选择一个 Prompt，或点击上方按钮创建新的" />
          ) : (
            <Empty description="请从项目管理页面选择一个项目进入" />
          )}
        </Card>
      </div>

      <Modal
        title="新建 Prompt"
        open={createModalOpen}
        onCancel={() => setCreateModalOpen(false)}
        onOk={handleCreate}
      >
        <Form layout="vertical">
          <Form.Item label="名称" required>
            <Input value={newName} onChange={(e) => setNewName(e.target.value)} placeholder="Prompt 名称" />
          </Form.Item>
          <Form.Item label="内容" required>
            <Input.TextArea
              rows={6}
              value={newContent}
              onChange={(e) => setNewContent(e.target.value)}
              style={{ fontFamily: 'monospace' }}
              placeholder="Prompt 模板内容"
            />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="版本历史"
        open={versionsOpen}
        onCancel={() => setVersionsOpen(false)}
        footer={null}
        width={700}
      >
        <List
          dataSource={versions}
          renderItem={(v: PromptVersionResponse) => (
            <List.Item
              actions={[
                v.isCurrent ? (
                  <Tag color="green">当前版本</Tag>
                ) : (
                  <Button
                    size="small"
                    icon={<RollbackOutlined />}
                    onClick={() => handleRollback(v.id)}
                  >
                    回滚到此版本
                  </Button>
                ),
              ]}
            >
              <List.Item.Meta
                title={`v${v.versionNumber}${v.createdBy ? ` — ${v.createdBy}` : ''}`}
                description={
                  <div>
                    <Typography.Text type="secondary">{v.createdAt}</Typography.Text>
                    {v.changelog && (
                      <>
                        <br />
                        <Typography.Text italic>{v.changelog}</Typography.Text>
                      </>
                    )}
                  </div>
                }
              />
            </List.Item>
          )}
        />
      </Modal>
    </div>
  );
}
