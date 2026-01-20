<template>
  <div class="home-container">
    <div class="mascot-area">
      <div class="mascot-img">
        <img src="https://api.iconify.design/fluent-emoji:man-health-worker-light.svg?bgcolor=%23e1efff" alt="小团医生" />
      </div>
      <div class="welcome-text">
        <h2>描述症状，为您找药</h2>
        <p>我是药愈医生，时刻待命</p>
      </div>
    </div>

    <div class="feature-card">
      <div class="tab-header">
        <button 
          v-for="tab in tabs" 
          :key="tab" 
          class="tab-btn" 
          :class="{active: currentTab === tab}"
          @click="currentTab = tab"
        >
          {{ tab }}
        </button>
      </div>

      <ion-list lines="none">
        <ion-item 
          button 
          v-for="(q, idx) in currentQuestions" 
          :key="idx" 
          @click="$emit('start-chat', q)"
        >
          <div class="rank-badge" :class="{top: idx < 3}">{{ idx + 1 }}</div>
          <ion-label class="question-text">{{ q }}</ion-label>
          <ion-icon :icon="chevronForward" color="medium" slot="end" size="small"></ion-icon>
        </ion-item>
      </ion-list>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue';
import { IonList, IonItem, IonLabel, IonIcon } from '@ionic/vue';
import { chevronForward } from 'ionicons/icons';

defineEmits<{
  'start-chat': [question: string]
}>();

const currentTab = ref('热门问题');

const tabs = ['热门问题', '对症找药', '用药科普'];

const questionsData = {
  '热门问题': [
    '咳嗽3天了，可以吃什么药？', 
    '感冒发烧吃什么药？', 
    '怎么治疗腹泻？', 
    '最近失眠很严重'
  ],
  '对症找药': [
    '嗓子疼', 
    '头痛欲裂', 
    '皮肤过敏红肿', 
    '胃酸烧心'
  ],
  '用药科普': [
    '抗生素能随便吃吗？', 
    '布洛芬一天最多吃几粒？', 
    '高血压药能停吗？'
  ]
};

const currentQuestions = computed(() => questionsData[currentTab.value as keyof typeof questionsData]);
</script>

<style scoped>
.home-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 30px 16px;
}

.mascot-area {
  text-align: center;
  margin-bottom: 30px;
}

.mascot-img {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  background: #e1efff;
  padding: 10px;
  margin: 0 auto 15px;
  box-shadow: 0 8px 20px rgba(0, 102, 204, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.mascot-img img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.welcome-text h2 {
  font-size: 20px;
  font-weight: 700;
  color: #333;
  margin: 0 0 5px 0;
}

.welcome-text p {
  font-size: 14px;
  color: #888;
  margin: 0;
}

.feature-card {
  background: #fff;
  border-radius: 20px;
  width: 100%;
  padding: 5px;
  box-shadow: 0 4px 15px rgba(0,0,0,0.05);
  overflow: hidden;
}

.tab-header {
  display: flex;
  border-bottom: 1px solid #eee;
}

.tab-btn {
  flex: 1;
  padding: 15px 0;
  text-align: center;
  background: none;
  border: none;
  font-size: 14px;
  font-weight: 600;
  color: #999;
  cursor: pointer;
  position: relative;
}

.tab-btn.active {
  color: #0066cc;
}

.tab-btn.active::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 30px;
  height: 3px;
  background: #0066cc;
  border-radius: 3px;
}

ion-item {
  --padding-start: 10px;
  --inner-padding-end: 10px;
  --border-color: #f0f0f0;
}

.rank-badge {
  font-weight: bold;
  color: #ccc;
  margin-right: 12px;
  width: 20px;
  text-align: center;
}

.rank-badge.top {
  color: #ffab00;
}

.question-text {
  font-size: 15px;
  color: #444;
}
</style>

