<template>
  <ion-page>
    <ion-header class="ion-no-border">
      <ion-toolbar>
        <ion-buttons slot="start">
          <ion-button v-if="viewState === 'chat'" @click="resetHome">
            <ion-icon :icon="chevronBack"></ion-icon>
            返回
          </ion-button>
        </ion-buttons>
        <ion-title>智能医疗助手</ion-title>
        <ion-buttons slot="end">
          <ion-button>
            <ion-icon slot="icon-only" :icon="time"></ion-icon>
          </ion-button>
        </ion-buttons>
      </ion-toolbar>
    </ion-header>

    <ion-content :ref="contentRef">
      <AiHomeView 
        v-if="viewState === 'home'" 
        @start-chat="startChat"
      />
      <AiChatView 
        v-else 
        :messages="messages" 
        :suggestions="currentSuggestions"
        @select-suggestion="handleSuggestion"
      />
    </ion-content>

    <ion-footer class="ion-no-border input-footer">
      <ion-toolbar>
        <div class="input-wrapper">
          <ion-buttons slot="start">
            <ion-button color="medium">
              <ion-icon slot="icon-only" :icon="mic"></ion-icon>
            </ion-button>
          </ion-buttons>

          <div class="input-box">
            <ion-input 
              type="text" 
              v-model="inputText" 
              placeholder="请输入症状..." 
              @keyup.enter="handleSendClick"
              class="native-input"
            />
          </div>

          <ion-buttons slot="end">
            <ion-button v-if="!inputText" color="medium">
              <ion-icon slot="icon-only" :icon="addCircle"></ion-icon>
            </ion-button>
            <ion-button v-else @click="handleSendClick" color="primary">
              <ion-icon slot="icon-only" :icon="send"></ion-icon>
            </ion-button>
          </ion-buttons>
        </div>
      </ion-toolbar>
    </ion-footer>

    <ion-toast
      :is-open="showToast"
      :message="toastMessage"
      :duration="3000"
      @didDismiss="showToast = false"
      color="danger"
    ></ion-toast>
  </ion-page>
</template>

<script setup lang="ts">
import { ref, nextTick, onMounted, onBeforeUnmount } from 'vue';
import { 
  IonPage, IonHeader, IonToolbar, IonTitle, IonContent, IonFooter,
  IonButtons, IonButton, IonInput, IonIcon, IonToast
} from '@ionic/vue';
import { 
  chevronBack, time, mic, addCircle, send 
} from 'ionicons/icons';
import { aiService, type ChatMessage } from '@/services/aiService';
import AiHomeView from '@/components/ai/AiHomeView.vue';
import AiChatView, { type ChatMessage as ViewMessage } from '@/components/ai/AiChatView.vue';

const viewState = ref<'home' | 'chat'>('home');
const contentRef = ref();
const inputText = ref('');
const messages = ref<ViewMessage[]>([
  { role: 'assistant', content: '您好！我是药愈助手，有什么用药问题可以问我。' }
]);
const isTyping = ref(false);
const showToast = ref(false);
const toastMessage = ref('');
const currentSuggestions = ref<string[]>([]);
const typingIntervals = ref<Map<number, NodeJS.Timeout>>(new Map()); // 存储打字机定时器

const resetHome = () => {
  // 清理所有打字机定时器
  typingIntervals.value.forEach((interval) => {
    clearInterval(interval);
  });
  typingIntervals.value.clear();
  
  viewState.value = 'home';
  messages.value = [
    { role: 'assistant', content: '您好！我是药愈助手，有什么用药问题可以问我。' }
  ];
  currentSuggestions.value = [];
};

const startChat = (question: string) => {
  viewState.value = 'chat';
  sendMessage(question);
};

const handleSuggestion = (text: string) => {
  // 如果当前在首页，先切换到聊天视图
  if (viewState.value === 'home') {
    viewState.value = 'chat';
    nextTick(() => {
      sendMessage(text);
    });
  } else {
    sendMessage(text);
  }
};

const handleSendClick = () => {
  if (!inputText.value.trim()) return;
  
  // 如果当前在首页，先切换到聊天视图
  if (viewState.value === 'home') {
    viewState.value = 'chat';
    // 等待视图切换完成后再发送消息
    nextTick(() => {
      sendMessage(inputText.value);
      inputText.value = '';
    });
  } else {
    sendMessage(inputText.value);
    inputText.value = '';
  }
};

const scrollToBottom = () => {
  nextTick(() => {
    if (contentRef.value && contentRef.value.$el) {
      contentRef.value.$el.scrollToBottom(300);
    }
  });
};

// 根据AI回复内容智能生成建议
const generateSuggestions = (reply: string) => {
  const suggestions: string[] = [];
  
  // 根据常见问题关键词生成建议
  if (reply.includes('体温') || reply.includes('发烧') || reply.includes('发热')) {
    suggestions.push('有低烧', '没有发烧', '高烧不退');
  }
  if (reply.includes('咳嗽')) {
    suggestions.push('干咳', '有痰', '咳嗽带血');
  }
  if (reply.includes('医院') || reply.includes('检查') || reply.includes('诊断')) {
    suggestions.push('没有去医院', '医生诊断', '准备去检查');
  }
  if (reply.includes('过敏') || reply.includes('过敏史')) {
    suggestions.push('有过敏史', '没有过敏', '不确定');
  }
  if (reply.includes('疼痛') || reply.includes('痛')) {
    suggestions.push('轻微疼痛', '剧烈疼痛', '持续疼痛');
  }
  if (reply.includes('用药') || reply.includes('药物')) {
    suggestions.push('正在用药', '没有用药', '想了解用药');
  }
  
  // 如果生成了建议，使用它们；否则使用默认建议
  if (suggestions.length > 0) {
    currentSuggestions.value = suggestions.slice(0, 3); // 最多显示3个
  } else {
    // 默认建议
    currentSuggestions.value = ['继续咨询', '还有其他问题', '谢谢'];
  }
};

const sendMessage = async (text: string) => {
  if (!text.trim() || isTyping.value) return;

  // 1. 获取用户输入
  const userText = text.trim();
  
  // 2. 用户消息立刻显示在屏幕上
  messages.value.push({ role: 'user', content: userText });
  scrollToBottom();

  // 3. 添加加载中的 AI 消息
  const loadingIndex = messages.value.length;
  messages.value.push({ 
    role: 'assistant', 
    content: '', 
    isLoading: true 
  });
  scrollToBottom();

  isTyping.value = true;
  currentSuggestions.value = [];

  try {
    // 4. 整理历史消息 (把 'assistant' 保持为 'assistant', 'user' 保持为 'user')
    const apiMessages: ChatMessage[] = messages.value
      .filter(msg => !msg.isLoading && !msg.isTyping) // 排除加载中和打字中的消息
      .map(msg => ({
        role: msg.role === 'assistant' ? 'assistant' : 'user', // 格式转换
        content: msg.content
      }));

    // 5. 调用服务层，等待 AI 回复
    const reply = await aiService.sendMessage(apiMessages);

    // 6. 开始打字机效果显示
    // 先将 loading 状态改为 typing 状态
    messages.value[loadingIndex] = {
      role: 'assistant',
      content: reply,
      isLoading: false,
      isTyping: true,
      displayContent: ''
    };
    
    // 打字机效果：逐字显示
    let i = 0;
    const typingInterval = setInterval(() => {
      if (i < reply.length) {
        messages.value[loadingIndex].displayContent = reply.substring(0, i + 1);
        i++;
        scrollToBottom();
      } else {
        clearInterval(typingInterval);
        typingIntervals.value.delete(loadingIndex);
        // 打字完成，更新为最终状态
        messages.value[loadingIndex] = {
          role: 'assistant',
          content: reply,
          isLoading: false,
          isTyping: false
        };
        
        // 7. 根据回复内容智能生成建议
        generateSuggestions(reply);
        scrollToBottom();
      }
    }, 30); // 每30ms显示一个字符，与 asss.html 保持一致
    
    // 存储定时器引用，以便清理
    typingIntervals.value.set(loadingIndex, typingInterval);
  } catch (error: any) {
    // 8. 出错处理
    // 清理可能的打字机定时器
    if (typingIntervals.value.has(loadingIndex)) {
      clearInterval(typingIntervals.value.get(loadingIndex)!);
      typingIntervals.value.delete(loadingIndex);
    }
    
    toastMessage.value = error.message || '服务暂时不可用';
    showToast.value = true;
    
    // 更新消息为错误提示
    messages.value[loadingIndex] = {
      role: 'assistant',
      content: '抱歉，网络开小差了，请重试。',
      isLoading: false,
      isTyping: false
    };
  } finally {
    isTyping.value = false;
    scrollToBottom();
  }
};

onMounted(() => {
  // 页面加载后滚动到底部（如果是聊天视图）
  if (viewState.value === 'chat') {
    setTimeout(() => {
      scrollToBottom();
    }, 100);
  }
});

onBeforeUnmount(() => {
  // 清理所有打字机定时器，避免内存泄漏
  typingIntervals.value.forEach((interval) => {
    clearInterval(interval);
  });
  typingIntervals.value.clear();
});
</script>

<style scoped>
ion-toolbar {
  --background: #ffffff;
  --border-style: none;
  box-shadow: 0 2px 10px rgba(0,0,0,0.03);
}

ion-title {
  font-weight: 600;
  color: #333;
}

ion-content {
  --background: #f4f7fa;
}

.input-footer {
  --background: #fff;
  box-shadow: 0 -2px 15px rgba(0,0,0,0.04);
  padding: 5px 0;
}

.input-wrapper {
  display: flex;
  align-items: center;
  padding: 0 10px;
}

.input-box {
  background: #f2f4f6;
  border-radius: 24px;
  display: flex;
  align-items: center;
  padding: 0 15px;
  margin: 0 10px;
  height: 44px;
  flex: 1;
}

.native-input {
  --background: transparent;
  --padding-start: 0;
  --padding-end: 0;
  font-size: 15px;
  color: #333;
}
</style>
