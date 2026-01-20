<template>
  <ion-page>
    <ion-header class="custom-header">
      <ion-toolbar>
        <ion-title class="app-title">潮生药愈</ion-title>
      </ion-toolbar>
    </ion-header>
    <ion-content class="custom-content">
      <div class="container">
        <!-- 新增背景图片容器 -->
        <div class="background-image-container">
          <img src="../../picture/zsyybackground2.png" alt="背景图片" class="background-image" @error="handleImageError" />
        </div>
        
        <!-- 欢迎区域 -->
        <div class="welcome-section">
          <h2 class="welcome-title">你好，欢迎使用潮生药愈</h2>
          <p class="welcome-subtitle">让服药更简单，让健康更轻松</p>
        </div>

        <!-- 今日用药概览 -->
        <ion-card class="overview-card">
          <ion-card-header>
            <ion-card-title class="card-title">今日用药概览</ion-card-title>
          </ion-card-header>
          <ion-card-content>
            <div class="overview-content">
              <div class="overview-item" @click="router.push('/medication-reminder')">
                <div class="overview-number">{{ todayRemindersCount }}</div>
                <div class="overview-label">今日提醒</div>
              </div>
              <div class="overview-item" @click="router.push('/medication-reminder')">
                <div class="overview-number">{{ completedCount }}</div>
                <div class="overview-label">已服用</div>
              </div>
              <div class="overview-item" @click="router.push('/medication-reminder')">
                <div class="overview-number">{{ pendingCount }}</div>
                <div class="overview-label">待服用</div>
              </div>
            </div>
          </ion-card-content>
        </ion-card>

        <!-- 快速功能卡片 -->
        <ion-card class="quick-actions-card">
          <ion-card-header>
            <ion-card-title class="card-title">快速功能</ion-card-title>
            <ion-card-subtitle class="card-subtitle">点击功能快速开始</ion-card-subtitle>
          </ion-card-header>
          <ion-card-content>
            <ion-grid>
              <ion-row>
                <ion-col size="4" v-for="item in quickActions" :key="item.id">
                  <div class="quick-action-item" @click="handleQuickAction(item)">
                    <div class="icon-container" :class="`icon-${item.color}`">
                    <ion-icon :icon="item.icon"></ion-icon>
                  </div>
                    <ion-label class="action-label">{{ item.label }}</ion-label>
                  </div>
                </ion-col>
              </ion-row>
            </ion-grid>
          </ion-card-content>
        </ion-card>

        <!-- 近期提醒 -->
        <ion-card class="recent-reminders-card">
          <ion-card-header>
            <ion-card-title class="card-title">近期提醒</ion-card-title>
            <ion-card-subtitle class="card-subtitle">最近的用药提醒</ion-card-subtitle>
          </ion-card-header>
          <ion-card-content>
            <div v-if="recentReminders.length === 0" class="empty-state">
              <ion-icon :icon="notifications" class="empty-icon"></ion-icon>
              <p class="empty-text">暂无用药提醒</p>
              <ion-button fill="outline" @click="router.push('/medication-reminder')">
                添加提醒
              </ion-button>
            </div>
            <div v-else>
              <div v-for="reminder in recentReminders.slice(0, 3)" :key="reminder.id" 
                   class="reminder-item" @click="toggleReminder(reminder.id)">
                <div class="reminder-info">
                  <div class="medication-name">{{ reminder.medicationName }}</div>
                  <div class="medication-details">
                    <span class="dose">{{ reminder.dose }}</span>
                    <span class="time-display">{{ reminder.time }}</span>
                  </div>
                </div>
                <ion-button 
                  :fill="reminder.completed ? 'solid' : 'outline'"
                  :color="reminder.completed ? 'success' : 'primary'"
                  size="small"
                >
                  {{ reminder.completed ? '已完成' : '待服用' }}
                </ion-button>
              </div>
            </div>
          </ion-card-content>
        </ion-card>
      </div>
    </ion-content>
  </ion-page>
</template>

<script setup lang="ts">
import { IonContent, IonHeader, IonPage, IonTitle, IonToolbar, IonCard, IonCardHeader, IonCardTitle, IonCardSubtitle, IonCardContent, IonGrid, IonRow, IonCol, IonIcon, IonLabel, IonButton } from "@ionic/vue";
import { notifications, chatbubbles, shieldCheckmark, clipboard, documentText, sparkles } from 'ionicons/icons';
import { ref, computed, onMounted } from "vue";
import { useRouter } from "vue-router";

interface MedicationReminder {
  id: string;
  medicationName: string;
  dose: string;
  time: string;
  frequency: string;
  startDate: string;
  endDate: string;
  notes: string;
  completed: boolean;
  completedAt?: string;
}

const router = useRouter();
const reminders = ref<MedicationReminder[]>([]);

const quickActions = [
  { id: 1, label: '用药提醒', icon: notifications, color: 'primary', route: '/medication-reminder' },
  { id: 2, label: '服药记录', icon: clipboard, color: 'success', route: '/medication-record' },
  { id: 3, label: '用药求助', icon: chatbubbles, color: 'warning', route: '/tabs/help-order' },
  { id: 4, label: '合理用药', icon: shieldCheckmark, color: 'tertiary', route: '/rational-medication' },
  { id: 5, label: '电子处方', icon: documentText, color: 'danger', route: '/tabs/prescription' },
  { id: 6, label: '药愈助手', icon: sparkles, color: 'secondary', route: '/ai-assistant' }
];

const todayRemindersCount = computed(() => {
  const today = new Date().toISOString().split('T')[0];
  return reminders.value.filter(r => r.startDate <= today && r.endDate >= today).length;
});

const completedCount = computed(() => {
  const today = new Date().toISOString().split('T')[0];
  return reminders.value.filter(r => r.startDate <= today && r.endDate >= today && r.completed).length;
});

const pendingCount = computed(() => {
  return todayRemindersCount.value - completedCount.value;
});

const recentReminders = computed(() => {
  const today = new Date().toISOString().split('T')[0];
  return reminders.value
    .filter(r => r.startDate <= today && r.endDate >= today)
    .sort((a, b) => a.time.localeCompare(b.time));
});

const loadReminders = () => {
  const saved = localStorage.getItem('medicationReminders');
  if (saved) {
    reminders.value = JSON.parse(saved);
  } else {
    // 示例数据
    reminders.value = [
      {
        id: '1',
        medicationName: '阿莫西林',
        dose: '1片',
        time: '08:00',
        frequency: '每天三次',
        startDate: new Date().toISOString().split('T')[0],
        endDate: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString().split('T')[0],
        notes: '饭后服用',
        completed: false
      },
      {
        id: '2',
        medicationName: '维生素C',
        dose: '2片',
        time: '20:00',
        frequency: '每天一次',
        startDate: new Date().toISOString().split('T')[0],
        endDate: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString().split('T')[0],
        notes: '睡前服用',
        completed: true,
        completedAt: new Date().toISOString()
      }
    ];
  }
};

const toggleReminder = (id: string) => {
  const reminder = reminders.value.find(r => r.id === id);
  if (reminder) {
    reminder.completed = !reminder.completed;
    reminder.completedAt = reminder.completed ? new Date().toISOString() : undefined;
    localStorage.setItem('medicationReminders', JSON.stringify(reminders.value));
  }
};

const handleQuickAction = (action: any) => {
  router.push(action.route);
};

const handleImageError = (event: Event) => {
  console.error('背景图片加载失败:', event);
  const img = event.target as HTMLImageElement;
  const container = img.closest('.background-image-container');
  if (container) {
    // 设置备用背景色
    (container as HTMLElement).style.backgroundColor = '#f8f9fa';
    // 添加错误提示
    const errorText = document.createElement('div');
    errorText.className = 'image-error-text';
    errorText.textContent = '图片加载失败';
    errorText.style.cssText = 'position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%); color: #666; font-size: 14px;';
    container.appendChild(errorText);
  }
};

onMounted(() => {
  loadReminders();
  
  // 优化背景图片加载
  const bgImage = document.querySelector('.background-image') as HTMLImageElement;
  if (bgImage) {
    // 图片加载完成后添加loaded类
    bgImage.onload = () => {
      const bgContainer = document.querySelector('.background-image-container');
      if (bgContainer) {
        bgContainer.classList.add('loaded');
      }
    };
    
    // 如果图片已经缓存，立即添加loaded类
    if (bgImage.complete) {
      const bgContainer = document.querySelector('.background-image-container');
      if (bgContainer) {
        bgContainer.classList.add('loaded');
      }
    }
  }
});
</script>

<style scoped>
.custom-header {
  --background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  --color: white;
}

ion-toolbar {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 56px; 
}

ion-title {
  text-align: center;
  margin: 0;
  padding: 0;
  position: static;
  width: auto;
  flex: none;
}

.app-title {
  font-weight: 600;
  font-size: 1.2rem;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
}

.custom-content {
  --background: #f8f9fa;
  background-color: #f8f9fa;
  position: relative;
}

/* 添加半透明遮罩层，确保内容可读性 */
.custom-content::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(248, 249, 250, 0.85);
  z-index: 0;
}

.container {
  padding: 16px;
  position: relative;
  z-index: 1;
}

/* 新增背景图片容器样式 */
.background-image-container {
  width: 100vw; /* 使用视口宽度，确保与界面宽度完全一致 */
  height: 300px; /* 增加高度，确保logo完全展示 */
  margin: -56px -16px 20px -16px; /* 负上边距覆盖顶部留白，负左右边距贴合边缘 */
  padding: 56px 0 0 0; /* 顶部内边距补偿头部高度 */
  border-radius: 0; /* 移除圆角，因为现在贴合边缘 */
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  position: relative;
  z-index: 1; /* 降低z-index，确保不会覆盖其他重要元素 */
  background-color: #f8f9fa; /* 添加背景色，防止图片加载前显示空白 */
  display: block; /* 确保容器以块级元素显示 */
  /* 添加过渡效果，使图片加载更平滑 */
  transition: opacity 0.3s ease-in-out;
}

/* 背景图片样式 */
.background-image {
  width: 100%;
  height: 100%;
  object-fit: cover; /* 确保图片填满容器，同时保持纵横比 */
  object-position: center; /* 确保图片居中显示 */
  display: block; /* 确保图片以块级元素显示，消除底部间隙 */
  /* 添加模糊效果，使图片加载更平滑 */
  filter: blur(0px);
  transition: filter 0.3s ease-in-out;
}

/* 在背景图片容器中添加logo展示区域 */
.background-image-container::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 80px;
  background: linear-gradient(transparent, rgba(248, 249, 250, 0.8));
  z-index: 1;
}

/* 图片加载完成后的效果 */
.background-image-container.loaded .background-image {
  filter: blur(0px);
}

/* 高分辨率屏幕优化 */
@media (-webkit-min-device-pixel-ratio: 2), (min-resolution: 192dpi) {
  .background-image {
    /* 高分辨率屏幕下图片优化 */
    image-rendering: -webkit-optimize-contrast;
  }
}

/* 超高分辨率屏幕优化 */
@media (-webkit-min-device-pixel-ratio: 3), (min-resolution: 288dpi) {
  .background-image {
    /* 超高分辨率屏幕下图片优化 */
    image-rendering: -webkit-optimize-contrast;
  }
}



/* 响应式设计 */
/* 桌面端样式 */
@media (min-width: 1024px) {
  .background-image-container {
    height: 350px; /* 桌面端增加高度，提供更好的视觉效果 */
    margin: -56px -16px 24px -16px; /* 负上边距覆盖顶部留白 */
    padding: 56px 0 0 0; /* 顶部内边距补偿头部高度 */
  }
}

/* 平板端样式 */
@media (max-width: 1023px) and (min-width: 768px) {
  .background-image-container {
    height: 320px; /* 平板端适中的高度 */
    margin: -56px -16px 22px -16px; /* 负上边距覆盖顶部留白 */
    padding: 56px 0 0 0; /* 顶部内边距补偿头部高度 */
  }
}

/* 移动设备样式 */
@media (max-width: 767px) {
  .custom-content::before {
    background: rgba(248, 249, 250, 0.9);
  }
  
  .welcome-section {
    min-height: 160px;
    padding: 16px;
    margin-bottom: 20px;
    margin-top: 8px; /* 确保与背景图片容器有适当间距 */
  }
  
  .background-image-container {
    height: 250px; /* 移动设备上使用较小的高度，但仍确保logo完全展示 */
    margin: -56px -16px 20px -16px; /* 负上边距覆盖顶部留白 */
    padding: 56px 0 0 0; /* 顶部内边距补偿头部高度 */
  }
}

/* 小屏幕手机样式 */
@media (max-width: 480px) {
  .container {
    padding: 12px;
  }
  
  .custom-content::before {
    background: rgba(248, 249, 250, 0.92);
  }
  
  .welcome-section {
    min-height: 140px;
    padding: 14px;
    margin-bottom: 16px;
    margin-top: 8px; /* 确保与背景图片容器有适当间距 */
  }
  
  .overview-card, .quick-actions-card, .recent-reminders-card {
    margin-bottom: 12px;
  }
  
  .background-image-container {
    height: 220px; /* 小屏幕设备上使用更小的高度，但仍确保logo完全展示 */
    margin: -56px -12px 16px -12px; /* 负上边距覆盖顶部留白 */
    padding: 56px 0 0 0; /* 顶部内边距补偿头部高度 */
  }
}

.welcome-section {
  text-align: center;
  margin-bottom: 24px;
  padding: 20px;
  background-color: #007AFF;
  border-radius: 16px;
  color: white;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  position: relative;
  min-height: 180px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  /* 添加上边距，确保与背景图片容器有适当间距 */
  margin-top: 8px;
}



.welcome-title {
  font-size: 1.5rem;
  font-weight: 600;
  margin: 0 0 8px 0;
}

.welcome-subtitle {
  font-size: 0.9rem;
  opacity: 0.9;
  margin: 0;
}

.overview-card, .quick-actions-card, .recent-reminders-card {
  margin-bottom: 16px;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  background-color: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(5px);
  position: relative;
  overflow: hidden;
}

/* 为卡片添加微妙的背景图效果 */
.overview-card::before, .quick-actions-card::before, .recent-reminders-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image: url('../../picture/zsyybackground2.png');
  background-size: cover;
  background-position: center;
  opacity: 0.05;
  z-index: 0;
}

/* 确保卡片内容在背景图之上 */
.overview-card ion-card-header, .overview-card ion-card-content,
.quick-actions-card ion-card-header, .quick-actions-card ion-card-content,
.recent-reminders-card ion-card-header, .recent-reminders-card ion-card-content {
  position: relative;
  z-index: 1;
}

.card-title {
  font-size: 1.1rem;
  font-weight: 600;
  color: #2c3e50;
}

.card-subtitle {
  font-size: 0.85rem;
  color: #7f8c8d;
}

.overview-content {
  display: flex;
  justify-content: space-around;
  padding: 16px 0;
}

.overview-item {
  text-align: center;
  cursor: pointer;
  transition: transform 0.2s;
}

.overview-item:hover {
  transform: scale(1.05);
}

.overview-number {
  font-size: 2rem;
  font-weight: bold;
  color: #667eea;
  margin-bottom: 4px;
}

.overview-label {
  font-size: 0.85rem;
  color: #7f8c8d;
}

.quick-action-item {
  text-align: center;
  padding: 16px 8px;
  cursor: pointer;
  transition: transform 0.2s;
}

.quick-action-item:hover {
  transform: scale(1.05);
}

.quick-action-item:hover .icon-container {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  transform: translateY(-2px);
  transition: all 0.2s ease-in-out;
}

.icon-container {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 8px;
  position: relative;
  overflow: hidden;
}

ion-icon {
  font-size: 32px;
}

.icon-image {
  width: 32px;
  height: 32px;
  object-fit: contain;
  max-width: 100%;
  max-height: 100%;
  display: block;
}

.icon-danger {
  background: rgba(231, 76, 60, 0.1);
  color: #e74c3c;
}

.icon-primary {
  background: rgba(102, 126, 234, 0.1);
  color: #667eea;
}

.icon-success {
  background: rgba(46, 204, 113, 0.1);
  color: #2ecc71;
}

.icon-warning {
  background: rgba(241, 196, 15, 0.1);
  color: #f1c40f;
}

.icon-tertiary {
  background: rgba(155, 89, 182, 0.1);
  color: #9b59b6;
}

.icon-secondary {
  background: rgba(102, 126, 234, 0.1);
  color: #667eea;
}

.action-label {
  font-size: 0.92rem;
  font-weight: 500;
  color: #2c3e50;
}

.empty-state {
  text-align: center;
  padding: 32px 16px;
}

.empty-icon {
  font-size: 3rem;
  color: #bdc3c7;
  margin-bottom: 16px;
}

.empty-text {
  color: #7f8c8d;
  margin-bottom: 16px;
}

.reminder-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid #ecf0f1;
  cursor: pointer;
}

.reminder-item:last-child {
  border-bottom: none;
}

.reminder-info {
  flex: 1;
}

.medication-name {
  font-weight: 600;
  color: #2c3e50;
  margin-bottom: 4px;
}

.medication-details {
  font-size: 0.85rem;
  color: #7f8c8d;
}

.dose {
  margin-right: 8px;
}

.time-display {
  background: #ecf0f1;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 0.8rem;
}
</style>

