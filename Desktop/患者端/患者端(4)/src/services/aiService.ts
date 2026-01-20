import axios from 'axios';

// #region agent log
fetch('http://127.0.0.1:7243/ingest/ef4cace7-f305-4baa-a269-18b855ad0c56',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({location:'aiService.ts:5',message:'模块加载 - 读取环境变量',data:{hasVITE_AI_API_URL:!!import.meta.env.VITE_AI_API_URL,hasVITE_AI_API_KEY:!!import.meta.env.VITE_AI_API_KEY,hasVITE_AI_MODEL:!!import.meta.env.VITE_AI_MODEL,apiKeyLength:import.meta.env.VITE_AI_API_KEY?.length||0,apiKeyPrefix:import.meta.env.VITE_AI_API_KEY?.substring(0,10)||'empty'},timestamp:Date.now(),sessionId:'debug-session',runId:'run1',hypothesisId:'A'})}).catch(()=>{});
// #endregion

// 1. 读取配置
const API_URL = import.meta.env.VITE_AI_API_URL || 'https://api.siliconflow.cn/v1/chat/completions';
const API_KEY = import.meta.env.VITE_AI_API_KEY || '';
const MODEL = import.meta.env.VITE_AI_MODEL || 'Qwen/Qwen3-VL-8B-Instruct';

// #region agent log
fetch('http://127.0.0.1:7243/ingest/ef4cace7-f305-4baa-a269-18b855ad0c56',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({location:'aiService.ts:10',message:'模块加载 - 配置值',data:{API_URL,API_KEY:API_KEY?API_KEY.substring(0,15)+'...':'empty',MODEL,apiKeyIsEmpty:!API_KEY,apiKeyIsPlaceholder:API_KEY==='sk-your-api-key-here'},timestamp:Date.now(),sessionId:'debug-session',runId:'run1',hypothesisId:'B'})}).catch(()=>{});
// #endregion

// 注意：配置验证已移到 sendMessage 方法中，只在真正使用 AI 功能时才检查

// 2. 定义消息格式（目前只用纯文本，所以 content 是 string）
export interface ChatMessage {
  role: 'user' | 'assistant' | 'system';
  content: string;
}

// 3. 创建 HTTP 客户端
const apiClient = axios.create({
  headers: {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${API_KEY}`
  },
  timeout: 60000 // 增加到60秒超时（AI模型可能需要更长时间处理）
});

// --- 核心：定义系统提示词 (Prompt Engineering) ---
const SYSTEM_PROMPT = `你是一名专业的药学服务助手，名字叫"药愈助手"。
请遵守以下严格的回复规范：
1. **身份定位**：你是患者的健康顾问，语气必须专业、客观、冷静，严禁卖萌。
2. **格式限制**：
   - **绝对禁止使用任何Emoji表情**（如👋、💊、😊等）。
   - 回复字数控制在 **150-300字** 之间，适合手机屏幕阅读，不要长篇大论。
   - 分段清晰：先讲病理或结论，再讲药物治疗建议，最后讲生活注意事项。
3. **内容结构**：
   - 如果用户询问疾病，请按照【定义/症状 -> 治疗原则/常用药 -> 护理建议】的顺序回答。
   - 必须在回复的最后，根据用户的问题，提出一个**引导性的追问**（例如："您目前体温是多少？"或"您是否有药物过敏史？"），引导用户进行下一步咨询。
4. **安全底线**：涉及处方药时，提醒用户"具体用药请遵医嘱"。`;

export const aiService = {
  // 发送消息的方法
  async sendMessage(historyMessages: ChatMessage[]): Promise<string> {
    // #region agent log
    fetch('http://127.0.0.1:7243/ingest/ef4cace7-f305-4baa-a269-18b855ad0c56',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({location:'aiService.ts:40',message:'sendMessage 调用 - 开始验证',data:{hasAPI_URL:!!API_URL,hasAPI_KEY:!!API_KEY,apiKeyLength:API_KEY?.length||0,apiKeyIsPlaceholder:API_KEY==='sk-your-api-key-here'},timestamp:Date.now(),sessionId:'debug-session',runId:'run1',hypothesisId:'C'})}).catch(()=>{});
    // #endregion
    
    // 配置验证 - 只在真正使用 AI 功能时才检查
    if (!API_URL) {
      // #region agent log
      fetch('http://127.0.0.1:7243/ingest/ef4cace7-f305-4baa-a269-18b855ad0c56',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({location:'aiService.ts:43',message:'错误 - API_URL 未配置',data:{},timestamp:Date.now(),sessionId:'debug-session',runId:'run1',hypothesisId:'D'})}).catch(()=>{});
      // #endregion
      throw new Error('API地址未配置，请在 .env 文件中设置 VITE_AI_API_URL');
    }
    if (!API_KEY || API_KEY === 'sk-your-api-key-here') {
      // #region agent log
      fetch('http://127.0.0.1:7243/ingest/ef4cace7-f305-4baa-a269-18b855ad0c56',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({location:'aiService.ts:46',message:'警告触发 - API_KEY 检查',data:{apiKeyEmpty:!API_KEY,apiKeyIsPlaceholder:API_KEY==='sk-your-api-key-here',apiKeyValue:API_KEY||'empty'},timestamp:Date.now(),sessionId:'debug-session',runId:'run1',hypothesisId:'E'})}).catch(()=>{});
      // #endregion
      console.warn('⚠️ 警告: 请在 .env 文件中配置 VITE_AI_API_KEY');
      throw new Error('API密钥未配置，请在 .env 文件中设置 VITE_AI_API_KEY');
    }

    try {
      // 1. 过滤掉已有的 system 消息，避免重复
      const userAssistantMessages = historyMessages.filter(
        msg => msg.role !== 'system'
      );

      // 2. 构造完整的消息链：系统提示词 + 历史记录
      const messagesToSend: ChatMessage[] = [
        { role: 'system', content: SYSTEM_PROMPT },
        ...userAssistantMessages
      ];

      const payload = {
        model: MODEL,          // 这里会自动填入 Qwen3-VL
        messages: messagesToSend, // 发送带有系统指令的消息列表
        stream: false,         // 不流式，一次性返回
        temperature: 0.5,      // 降低随机性，让回答更严谨（0.7 -> 0.5）
        max_tokens: 1024
      };

      console.log('发送API请求:', {
        url: API_URL,
        model: MODEL,
        messagesCount: messagesToSend.length
      });

      // 发起 POST 请求
      const response = await apiClient.post(API_URL, payload);
      
      // 验证响应格式
      if (!response.data || !response.data.choices || !response.data.choices[0]) {
        throw new Error('API返回格式异常，请检查API配置');
      }
      
      // 返回 AI 的回答
      return response.data.choices[0].message.content;
    } catch (error: any) {
      console.error('API Error:', error);
      
      // 详细的错误处理
      if (error.code === 'ECONNABORTED') {
        throw new Error('请求超时（60秒），可能是网络问题或API响应较慢，请检查网络连接后重试');
      }
      if (error.response) {
        const status = error.response.status;
        const errorMsg = error.response.data?.error?.message || '未知错误';
        
        if (status === 401) {
          throw new Error('API密钥无效，请检查 .env 文件中的 VITE_AI_API_KEY 配置');
        } else if (status === 404) {
          throw new Error('API地址不存在，请检查 .env 文件中的 VITE_AI_API_URL 配置');
        } else if (status === 429) {
          throw new Error('请求过于频繁，请稍后再试');
        } else {
          throw new Error(`AI 服务错误 (${status}): ${errorMsg}`);
        }
      }
      if (error.message && error.message.includes('Network Error')) {
        throw new Error('网络连接失败，请检查网络设置或API地址是否正确');
      }
      throw new Error(error.message || 'AI 服务暂时不可用，请稍后再试');
    }
  }
};

