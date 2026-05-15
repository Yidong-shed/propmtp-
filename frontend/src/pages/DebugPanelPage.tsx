import { useState, useEffect, useRef } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Card,
  Select,
  Button,
  Input,
  Typography,
  App,
  Empty,
  theme,
  Tag,
  Space,
} from 'antd';
import {
  SendOutlined,
  LoadingOutlined,
  RobotOutlined,
  UserOutlined,
  ClearOutlined,
} from '@ant-design/icons';
import { usePromptStore } from '../stores/promptStore';
import { useProjectStore } from '../stores/projectStore';
import { debugApi } from '../api/client';
import type { LLMChatResponse } from '../types';

interface ChatMessage {
  role: 'user' | 'ai';
  content: string;
  model?: string;
  latencyMs?: number;
  tokens?: number;
}

export default function DebugPanelPage() {
  const [searchParams] = useSearchParams();
  const projectId = searchParams.get('projectId') || '';
  const promptIdFromUrl = searchParams.get('promptId') || '';
  const { message } = App.useApp();
  const { token } = theme.useToken();

  const { prompts, fetchList } = usePromptStore();
  const { fetchOne: fetchProject, current: project } = useProjectStore();

  const [selectedPromptId, setSelectedPromptId] = useState<string | undefined>(promptIdFromUrl || undefined);
  const [model, setModel] = useState('deepseek-chat');
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [inputText, setInputText] = useState('');
  const [running, setRunning] = useState(false);
  const [streamingText, setStreamingText] = useState('');
  const messagesEndRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (projectId) {
      fetchList(projectId);
      fetchProject(projectId);
    }
  }, [projectId, fetchList, fetchProject]);

  useEffect(() => {
    if (promptIdFromUrl && prompts.length > 0) {
      setSelectedPromptId(promptIdFromUrl);
    }
  }, [promptIdFromUrl, prompts]);

  const currentPrompt = prompts.find((p) => p.id === selectedPromptId);

  // Get variables from prompt content
  const getVariables = (): Record<string, string> => {
    const vars: Record<string, string> = {};
    if (currentPrompt?.variableSchema) {
      try {
        const schema = JSON.parse(currentPrompt.variableSchema);
        if (schema && typeof schema === 'object') {
          for (const [key, val] of Object.entries(schema)) {
            vars[key] = typeof val === 'string' ? val : '';
          }
        }
      } catch { /* ignore */ }
    }
    if (Object.keys(vars).length === 0 && currentPrompt?.content) {
      const matches = currentPrompt.content.matchAll(/\{\{(\w+)\}\}/g);
      for (const m of matches) {
        vars[m[1]] = '';
      }
    }
    return vars;
  };

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages, streamingText]);

  const handleSend = async () => {
    if (!inputText.trim() || !selectedPromptId || running) return;

    const userText = inputText.trim();
    setInputText('');

    // Add user message
    const userMsg: ChatMessage = { role: 'user', content: userText };
    setMessages((prev) => [...prev, userMsg]);

    // Build variables: user text goes to first variable (or all single var)
    const vars = getVariables();
    const varKeys = Object.keys(vars);
    const inputVars: Record<string, string> = {};
    if (varKeys.length === 1) {
      inputVars[varKeys[0]] = userText;
    } else if (varKeys.length > 1) {
      // For multi-variable, assign user text to first var
      inputVars[varKeys[0]] = userText;
      for (let i = 1; i < varKeys.length; i++) {
        inputVars[varKeys[i]] = vars[varKeys[i]];
      }
    } else {
      // No variables, pass empty
    }

    setRunning(true);
    try {
      const { data: res } = await debugApi.run({
        promptId: selectedPromptId,
        model,
        inputVariables: inputVars,
      });
      const result = res.data;
      setMessages((prev) => [
        ...prev,
        {
          role: 'ai',
          content: result.content,
          model: result.model,
          latencyMs: result.latencyMs,
          tokens: result.totalTokens,
        },
      ]);
    } catch (e: unknown) {
      const errMsg = (e as { response?: { data?: { message?: string } } })?.response?.data?.message;
      message.error(errMsg || '运行失败');
    } finally {
      setRunning(false);
    }
  };

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  const handleClear = () => {
    setMessages([]);
    setStreamingText('');
  };

  const selectedPromptName = currentPrompt?.name || '';

  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: 'calc(100vh - 140px)' }}>
      {/* Top bar */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <Typography.Title level={4} style={{ margin: 0 }}>
            {selectedPromptName || '选择 Prompt 开始对话'}
          </Typography.Title>
          {project?.name && !selectedPromptName && (
            <Typography.Text type="secondary">项目: {project.name}</Typography.Text>
          )}
        </div>
        <Button icon={<ClearOutlined />} onClick={handleClear} disabled={messages.length === 0}>
          清空对话
        </Button>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: '260px 1fr', gap: 16, flex: 1, minHeight: 0 }}>
        {/* Left sidebar - config */}
        <Card size="small" title="设置" style={{ borderRadius: token.borderRadiusLG, display: 'flex', flexDirection: 'column' }}>
          <div>
            <Typography.Text type="secondary" style={{ fontSize: 12, display: 'block', marginBottom: 4 }}>
              Prompt
            </Typography.Text>
            <Select
              style={{ width: '100%' }}
              placeholder="选择 Prompt"
              value={selectedPromptId}
              onChange={(id) => {
                setSelectedPromptId(id);
                setMessages([]);
              }}
              options={prompts.map((p) => ({
                value: p.id,
                label: p.name,
              }))}
            />
          </div>
          <div style={{ marginTop: 12 }}>
            <Typography.Text type="secondary" style={{ fontSize: 12, display: 'block', marginBottom: 4 }}>
              模型
            </Typography.Text>
            <Select
              style={{ width: '100%' }}
              value={model}
              onChange={setModel}
              options={[
                { value: 'deepseek-chat', label: 'DeepSeek V3' },
                { value: 'deepseek-reasoner', label: 'DeepSeek R1' },
                { value: 'gpt-4o', label: 'GPT-4o' },
                { value: 'gpt-4o-mini', label: 'GPT-4o Mini' },
                { value: 'claude-sonnet-4-5-20250929', label: 'Claude Sonnet 4.5' },
              ]}
            />
          </div>

          {selectedPromptName && (
            <div style={{ marginTop: 16, padding: 12, background: token.colorBgLayout, borderRadius: 8 }}>
              <Typography.Text type="secondary" style={{ fontSize: 11 }}>
                模板变量:
              </Typography.Text>
              <div style={{ marginTop: 4 }}>
                {Object.keys(getVariables()).length > 0 ? (
                  Object.keys(getVariables()).map((k) => (
                    <Tag key={k} color="blue" style={{ marginBottom: 4 }}>{`{{${k}}}`}</Tag>
                  ))
                ) : (
                  <Typography.Text type="secondary" style={{ fontSize: 11 }}>无变量</Typography.Text>
                )}
              </div>
              <Typography.Text type="secondary" style={{ fontSize: 11, display: 'block', marginTop: 8 }}>
                在下方输入框输入内容，自动填入变量
              </Typography.Text>
            </div>
          )}
        </Card>

        {/* Right side - chat area */}
        <Card
          style={{
            borderRadius: token.borderRadiusLG,
            display: 'flex',
            flexDirection: 'column',
            overflow: 'hidden',
          }}
          styles={{ body: { flex: 1, display: 'flex', flexDirection: 'column', minHeight: 0, padding: 0 } }}
        >
          {/* Messages area */}
          <div
            style={{
              flex: 1,
              overflow: 'auto',
              padding: '16px 20px',
              background: token.colorBgLayout,
            }}
          >
            {messages.length === 0 && !running ? (
              <div style={{
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                height: '100%',
              }}>
                <Empty
                  description={
                    selectedPromptName
                      ? `开始和「${selectedPromptName}」对话吧`
                      : '请先在左侧选择一个 Prompt'
                  }
                  image={Empty.PRESENTED_IMAGE_SIMPLE}
                />
              </div>
            ) : (
              <>
                {messages.map((msg, i) => (
                  <div
                    key={i}
                    style={{
                      display: 'flex',
                      flexDirection: msg.role === 'user' ? 'row-reverse' : 'row',
                      marginBottom: 16,
                      gap: 8,
                    }}
                  >
                    {/* Avatar */}
                    <div
                      style={{
                        width: 36,
                        height: 36,
                        borderRadius: '50%',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        flexShrink: 0,
                        background: msg.role === 'user' ? '#4f46e5' : '#10b981',
                        color: '#fff',
                        fontSize: 16,
                      }}
                    >
                      {msg.role === 'user' ? <UserOutlined /> : <RobotOutlined />}
                    </div>
                    {/* Bubble */}
                    <div style={{ maxWidth: '75%' }}>
                      <div
                        style={{
                          padding: '10px 14px',
                          borderRadius: 12,
                          background: msg.role === 'user' ? '#4f46e5' : '#ffffff',
                          color: msg.role === 'user' ? '#fff' : token.colorText,
                          whiteSpace: 'pre-wrap',
                          wordBreak: 'break-word',
                          border: msg.role === 'ai' ? `1px solid ${token.colorBorderSecondary}` : 'none',
                          fontSize: 14,
                          lineHeight: 1.6,
                        }}
                      >
                        {msg.content}
                      </div>
                      {msg.role === 'ai' && msg.latencyMs && (
                        <div style={{ marginTop: 4, paddingLeft: 4 }}>
                          <Typography.Text type="secondary" style={{ fontSize: 11 }}>
                            {msg.model} · {msg.latencyMs}ms · {msg.tokens} tokens
                          </Typography.Text>
                        </div>
                      )}
                    </div>
                  </div>
                ))}
                {/* Streaming placeholder */}
                {running && (
                  <div style={{ display: 'flex', marginBottom: 16, gap: 8 }}>
                    <div style={{
                      width: 36, height: 36, borderRadius: '50%',
                      display: 'flex', alignItems: 'center', justifyContent: 'center',
                      background: '#10b981', color: '#fff', fontSize: 16,
                    }}>
                      <RobotOutlined />
                    </div>
                    <div style={{
                      padding: '10px 14px', borderRadius: 12,
                      background: '#ffffff', border: `1px solid ${token.colorBorderSecondary}`,
                      fontSize: 14, color: token.colorText,
                    }}>
                      <LoadingOutlined spin style={{ marginRight: 8 }} />
                      <Typography.Text type="secondary">正在思考...</Typography.Text>
                    </div>
                  </div>
                )}
                <div ref={messagesEndRef} />
              </>
            )}
          </div>

          {/* Input area */}
          <div
            style={{
              padding: '12px 16px',
              borderTop: `1px solid ${token.colorBorderSecondary}`,
              background: token.colorBgContainer,
              display: 'flex',
              gap: 8,
            }}
          >
            <Input.TextArea
              value={inputText}
              onChange={(e) => setInputText(e.target.value)}
              onKeyDown={handleKeyDown}
              placeholder={selectedPromptName ? `输入内容，回车发送...` : '请先选择 Prompt'}
              disabled={!selectedPromptId}
              autoSize={{ minRows: 1, maxRows: 4 }}
              style={{ flex: 1, resize: 'none' }}
            />
            <Button
              type="primary"
              icon={<SendOutlined />}
              onClick={handleSend}
              loading={running}
              disabled={!selectedPromptId || !inputText.trim() || running}
              style={{ alignSelf: 'flex-end' }}
            >
              发送
            </Button>
          </div>
        </Card>
      </div>
    </div>
  );
}
