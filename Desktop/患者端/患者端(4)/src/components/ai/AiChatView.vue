<template>
  <div class="chat-container">
    <div 
      v-for="(msg, index) in messages" 
      :key="index"
      class="msg-wrapper" 
      :class="msg.role"
    >
      <div class="avatar">
        <img 
          v-if="msg.role === 'assistant'" 
          src="https://api.iconify.design/fluent-emoji:man-health-worker-light.svg?bgcolor=%23e1efff" 
          alt="AI助手"
        />
        <img 
          v-else 
          src="https://api.iconify.design/fluent-emoji:person-light.svg?bgcolor=%23f0f0f0" 
          alt="用户"
        />
      </div>
      
      <div class="bubble">
        <div v-if="msg.isLoading" class="loading-dots">
          <span></span><span></span><span></span>
        </div>
        <div v-else-if="msg.isTyping" class="typing-content" v-html="renderMd(msg.displayContent || '')"></div>
        <div v-else v-html="renderMd(msg.content)"></div>
      </div>
    </div>

    <div v-if="suggestions && suggestions.length > 0" class="suggestions">
      <ion-chip 
        v-for="sug in suggestions" 
        :key="sug" 
        @click="$emit('select-suggestion', sug)"
      >
        {{ sug }}
      </ion-chip>
    </div>
  </div>
</template>

<script setup lang="ts">
import { IonChip } from '@ionic/vue';

export interface ChatMessage {
  role: 'user' | 'assistant';
  content: string;
  isLoading?: boolean;
  isTyping?: boolean;
  displayContent?: string;
}

defineProps<{
  messages: ChatMessage[];
  suggestions?: string[];
}>();

defineEmits<{
  'select-suggestion': [text: string]
}>();

// 简单的 Markdown 渲染（支持打字机效果的部分文本）
const renderMd = (text: string): string => {
  if (!text) return '';
  
  // 处理粗体 **text**（支持部分文本）
  let html = text.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>');
  
  // 处理列表（数字列表）
  html = html.replace(/^\d+\.\s+(.+)$/gm, '<p>$1</p>');
  
  // 处理换行，保持段落间距
  // 先处理双换行（段落分隔）
  html = html.replace(/\n\n+/g, '</p><p>');
  // 再处理单换行（行内换行）
  html = html.replace(/\n/g, '<br>');
  
  // 如果没有段落标签，添加
  if (!html.includes('<p>')) {
    html = '<p>' + html + '</p>';
  } else {
    // 确保开头和结尾有正确的段落标签
    if (!html.startsWith('<p>')) {
      html = '<p>' + html;
    }
    if (!html.endsWith('</p>')) {
      html += '</p>';
    }
  }
  
  return html;
};
</script>

<style scoped>
.chat-container {
  padding: 16px;
  padding-bottom: 80px;
}

.msg-wrapper {
  display: flex;
  align-items: flex-start;
  margin-bottom: 20px;
  gap: 10px;
}

.msg-wrapper.user {
  flex-direction: row-reverse;
}

.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  overflow: hidden;
  flex-shrink: 0;
  border: 1px solid #fff;
  box-shadow: 0 2px 5px rgba(0,0,0,0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  background: #e1efff;
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.bubble {
  max-width: 80%;
  padding: 12px 16px;
  border-radius: 16px;
  font-size: 15px;
  line-height: 1.6;
  position: relative;
  word-wrap: break-word;
  /* 确保文本能正确换行 */
  white-space: pre-wrap;
  /* 字体颜色加深，显得更专业 */
  color: #333;
}

.msg-wrapper.assistant .bubble {
  background: #ffffff;
  color: #333;
  border-top-left-radius: 2px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.05);
  /* 专业文本样式 */
  font-weight: 400;
  letter-spacing: 0.2px;
}

.bubble :deep(strong) {
  color: #0066cc;
  font-weight: 700;
}

.bubble :deep(ul) {
  padding-left: 20px;
  margin: 5px 0;
}

.bubble :deep(p) {
  margin: 0 0 8px 0;
  line-height: 1.7;
}

.bubble :deep(p:last-child) {
  margin-bottom: 0;
}

/* 确保段落之间有适当间距 */
.bubble :deep(p + p) {
  margin-top: 8px;
}

.msg-wrapper.user .bubble {
  background: #0066cc;
  color: white;
  border-top-right-radius: 2px;
  box-shadow: 0 2px 8px rgba(0,102,204,0.3);
}

.suggestions {
  margin-top: 8px;
  padding-left: 50px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

ion-chip {
  --background: #e1efff;
  --color: #0066cc;
  font-size: 12px;
  height: 28px;
  margin: 0;
}

.loading-dots {
  display: flex;
  align-items: center;
  gap: 4px;
}

.loading-dots span {
  display: inline-block;
  width: 6px;
  height: 6px;
  background: #ccc;
  border-radius: 50%;
  animation: bounce 1.4s infinite ease-in-out both;
}

.loading-dots span:nth-child(1) {
  animation-delay: -0.32s;
}

.loading-dots span:nth-child(2) {
  animation-delay: -0.16s;
}

.typing-content {
  /* 打字机效果时的样式 */
  min-height: 20px;
}

@keyframes bounce {
  0%, 80%, 100% {
    transform: scale(0);
  }
  40% {
    transform: scale(1);
  }
}
</style>

